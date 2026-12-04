const {execFile}=require('node:child_process');
const {promisify}=require('node:util');
const {setTimeout:delay}=require('node:timers/promises');
const path=require('node:path');
const os=require('node:os');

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

const trimScript=String.raw`
$ErrorActionPreference = 'Stop'
Add-Type -Language CSharp -TypeDefinition @'
using System;
using System.Diagnostics;
using System.Runtime.InteropServices;

public static class KumaWorkingSet {
    [StructLayout(LayoutKind.Sequential)]
    private struct TokenPrivilege {
        public uint Count;
        public uint LuidLow;
        public int LuidHigh;
        public uint Attributes;
    }

    [DllImport("kernel32.dll")]
    private static extern IntPtr OpenProcess(uint access, bool inherit, int processId);
    [DllImport("kernel32.dll")]
    private static extern bool CloseHandle(IntPtr handle);
    [DllImport("kernel32.dll")]
    private static extern IntPtr GetCurrentProcess();
    [DllImport("psapi.dll")]
    private static extern bool EmptyWorkingSet(IntPtr handle);
    [DllImport("advapi32.dll", SetLastError = true)]
    private static extern bool OpenProcessToken(IntPtr process, uint access, out IntPtr token);
    [DllImport("advapi32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    private static extern bool LookupPrivilegeValue(string system, string name, out long luid);
    [DllImport("advapi32.dll", SetLastError = true)]
    private static extern bool AdjustTokenPrivileges(IntPtr token, bool disableAll,
        ref TokenPrivilege privileges, uint bufferLength, IntPtr previousState, IntPtr returnLength);
    [DllImport("kernel32.dll", SetLastError = true)]
    private static extern bool SetSystemFileCacheSize(UIntPtr minimum, UIntPtr maximum, uint flags);

    public static bool TrimProcess(int pid) {
        const uint QueryLimitedInformation = 0x1000;
        const uint SetQuota = 0x0100;
        IntPtr handle = OpenProcess(QueryLimitedInformation | SetQuota, false, pid);
        if (handle == IntPtr.Zero) return false;
        try { return EmptyWorkingSet(handle); }
        finally { CloseHandle(handle); }
    }

    public static int FlushFileCache() {
        const uint AdjustPrivilegesAndQuery = 0x0028;
        IntPtr token;
        if (!OpenProcessToken(GetCurrentProcess(), AdjustPrivilegesAndQuery, out token))
            return Marshal.GetLastWin32Error();
        try {
            long luid;
            if (!LookupPrivilegeValue(null, "SeIncreaseQuotaPrivilege", out luid))
                return Marshal.GetLastWin32Error();
            var privilege = new TokenPrivilege {
                Count = 1, LuidLow = unchecked((uint)luid), LuidHigh = (int)(luid >> 32), Attributes = 2
            };
            // This token belongs to the short-lived PowerShell helper.
            AdjustTokenPrivileges(token, false, ref privilege, 0, IntPtr.Zero, IntPtr.Zero);
            int error = Marshal.GetLastWin32Error();
            if (error != 0) return error;
            var flush = UIntPtr.Size == 8 ? new UIntPtr(ulong.MaxValue) : new UIntPtr(uint.MaxValue);
            return SetSystemFileCacheSize(flush, flush, 0) ? 0 : Marshal.GetLastWin32Error();
        } finally {
            CloseHandle(token);
        }
    }
}
'@
$total = 0
$trimmed = 0
foreach ($target in [System.Diagnostics.Process]::GetProcesses()) {
    try {
        $targetId = $target.Id
        if ($targetId -le 0 -or $targetId -eq $PID) { continue }
        $total++
        if ([KumaWorkingSet]::TrimProcess($targetId)) { $trimmed++ }
    } finally { $target.Dispose() }
}
$cacheError = [KumaWorkingSet]::FlushFileCache()
@{ trimmed = $trimmed; total = $total; cacheError = $cacheError } | ConvertTo-Json -Compress
`;

async function trimWindowsMemory() {
  if(process.platform!=='win32')throw Error('内存整理目前支持 Windows 桌面版');
  const powershell=path.join(process.env.SystemRoot||'C:\\Windows','System32','WindowsPowerShell','v1.0','powershell.exe');
  const encoded=Buffer.from(trimScript,'utf16le').toString('base64');
  const availableBefore=os.freemem();
  let result;
  try{
    const {stdout}=await runFile(powershell,['-NoLogo','-NoProfile','-NonInteractive','-EncodedCommand',encoded],{
      windowsHide:true,timeout:20000,maxBuffer:16384
    });
    result=JSON.parse(stdout);
  }catch{throw Error('Windows 内存整理失败');}
  const {trimmed,total,cacheError}=result;
  if(![trimmed,total,cacheError].every(value=>Number.isInteger(value)&&value>=0)||trimmed>total)
    throw Error('无法读取 Windows 内存整理结果');
  const fileCache=cacheError===0?'flushed':[5,1300,1314].includes(cacheError)?'restricted':'failed';
  return {trimmed,total,fileCache,availableBefore,availableAfter:os.freemem()};
}

module.exports={createServiceMaintenance,trimWindowsMemory};
