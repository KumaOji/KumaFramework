const {execFile}=require('node:child_process');
const {promisify}=require('node:util');
const {setTimeout:delay}=require('node:timers/promises');
const path=require('node:path');

const runFile=promisify(execFile);
const services={
  lab:{label:'Lab 实验室',status:'/api/lab/process',stop:'/api/lab/process/stop'},
  blog:{label:'Blog 前端',status:'/api/blog/process',stop:'/api/blog/process/stop'},
  blogBackend:{label:'Blog 后端',status:'/api/blog/backend',stop:'/api/blog/backend/stop'},
  dsh:{label:'DeepSeek Harness',status:'/api/ai/status',stop:'/api/ai/stop'},
  gateway:{label:'Gateway',status:'/api/components',field:'gateway',stop:'/api/components/gateway/stop'},
  uaa:{label:'UAA',status:'/api/components',field:'uaa',stop:'/api/components/uaa/stop'}
};
const canStop=status=>status?.canStop===true&&['RUNNING','AUTH_REQUIRED'].includes(status.state);

function createServiceMaintenance(origin) {
  async function request(endpoint,method='GET') {
    const response=await fetch(new URL(endpoint,origin),{method,redirect:'error',signal:AbortSignal.timeout(4500)});
    if(!response.ok)throw Error(`服务接口返回 HTTP ${response.status}`);
    return response.json();
  }
  async function read(ids) {
    const requests=new Map();
    return Promise.all(ids.map(async id=>{
      const service=services[id];
      if(!requests.has(service.status))requests.set(service.status,request(service.status));
      try{
        const data=await requests.get(service.status);
        return {id,service,status:service.field?data[service.field]:data};
      }catch{return {id,service};}
    }));
  }
  async function list(){
    const entries=await read(Object.keys(services));
    return {
      services:entries.filter(({status})=>canStop(status)).map(({id,service})=>({id,label:service.label})),
      unavailable:entries.filter(({status})=>!status).length
    };
  }
  async function stop(ids){
    if(!Array.isArray(ids)||!ids.length||ids.length>Object.keys(services).length||
       ids.some(id=>typeof id!=='string'||!Object.hasOwn(services,id))||new Set(ids).size!==ids.length)
      throw Error('请选择有效的本机服务');
    const entries=await read(ids);
    return Promise.all(entries.map(async ({id,service,status})=>{
      let state='unavailable';
      if(status?.state==='STOPPED')state='stopped';
      else if(canStop(status)){
        try{
          let result=await request(service.stop,'POST');
          const deadline=Date.now()+9000;
          while(result.state==='STOPPING'&&Date.now()<deadline){
            await delay(650);
            [{status:result}]=await read([id]);
            if(!result)return {id,label:service.label,state:'pending'};
          }
          state={STOPPED:'stopped',STOPPING:'pending'}[result.state]||'failed';
        }catch{state='failed';}
      }
      return {id,label:service.label,state};
    }));
  }
  return {list,stop};
}

// Use the process creation time on the opened handle so a recycled PID is never trimmed.
const trimScript=String.raw`
$ErrorActionPreference = 'Stop'
Add-Type -Language CSharp -TypeDefinition @'
using System;
using System.Runtime.InteropServices;

public static class KumaWorkingSet {
    [DllImport("kernel32.dll")]
    private static extern IntPtr OpenProcess(uint access, bool inherit, int processId);
    [DllImport("kernel32.dll")]
    private static extern bool CloseHandle(IntPtr handle);
    [DllImport("kernel32.dll")]
    private static extern bool GetProcessTimes(IntPtr handle, out long creation, out long exit,
                                               out long kernel, out long user);
    [DllImport("psapi.dll")]
    private static extern bool EmptyWorkingSet(IntPtr handle);

    public static bool Trim(int pid, long expectedCreation) {
        const uint QueryLimitedInformation = 0x1000;
        const uint SetQuota = 0x0100;
        IntPtr handle = OpenProcess(QueryLimitedInformation | SetQuota, false, pid);
        if (handle == IntPtr.Zero) return false;
        try {
            long creation, exit, kernel, user;
            if (!GetProcessTimes(handle, out creation, out exit, out kernel, out user)) return false;
            long creationMs = new DateTimeOffset(DateTime.FromFileTimeUtc(creation)).ToUnixTimeMilliseconds();
            return Math.Abs(creationMs - expectedCreation) <= 2 && EmptyWorkingSet(handle);
        } finally {
            CloseHandle(handle);
        }
    }
}
'@
$targets = ConvertFrom-Json $env:KUMA_WORKING_SET_TARGETS
$trimmed = 0
foreach ($target in $targets) {
    if ([KumaWorkingSet]::Trim([int]$target.pid, [long]$target.creationTime)) { $trimmed++ }
}
$trimmed
`;

async function trimConsoleMemory(metrics) {
  if(process.platform!=='win32')throw Error('内存整理目前支持 Windows 桌面版');
  const targets=metrics
    .filter(({pid,creationTime})=>Number.isInteger(pid)&&pid>0&&Number.isFinite(creationTime)&&creationTime>0)
    .map(({pid,creationTime})=>({pid,creationTime:Math.trunc(creationTime)}));
  if(!targets.length)throw Error('没有可整理的 Console 进程');
  const powershell=path.join(process.env.SystemRoot||'C:\\Windows','System32','WindowsPowerShell','v1.0','powershell.exe');
  const encoded=Buffer.from(trimScript,'utf16le').toString('base64');
  let stdout;
  try{
    ({stdout}=await runFile(powershell,['-NoLogo','-NoProfile','-NonInteractive','-EncodedCommand',encoded],{
      windowsHide:true,timeout:12000,maxBuffer:16384,
      env:{...process.env,KUMA_WORKING_SET_TARGETS:JSON.stringify(targets)}
    }));
  }catch{throw Error('Windows 内存整理失败');}
  const trimmed=Number.parseInt(stdout.trim(),10);
  if(!Number.isInteger(trimmed)||trimmed<1)throw Error('没有可整理的 Console 工作集');
  return {trimmed,total:targets.length};
}

module.exports={createServiceMaintenance,trimConsoleMemory};
