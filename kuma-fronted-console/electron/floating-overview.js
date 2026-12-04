const bridge=window.kumaOverview;
const $=id=>document.getElementById(id);
let visible=false,expanded=false,busy=false,timer,revision=0,drag,moved=false;
let memorySupported=false,trimming=false,loadingServices=false,stoppingServices=false;
let orbReading='Kuma',feedbackTimer;
const bytes=value=>{if(!Number.isFinite(value))return '—';const units=['B','KiB','MiB','GiB','TiB'];let i=0;while(value>=1024&&i<units.length-1){value/=1024;i++;}return `${value.toFixed(i?1:0)} ${units[i]}`;};
const percent=value=>Number.isFinite(value)?`${Math.max(0,Math.min(100,value)).toFixed(1)}%`:'—';
function updateOrbReading(text){
  orbReading=text;
  if(!$('orb').dataset.maintenance)$('orb-value').textContent=text;
}
function showOrbFeedback(state,text){
  clearTimeout(feedbackTimer);
  $('orb').dataset.maintenance=state;
  $('orb-value').textContent=text;
  if(state!=='working')feedbackTimer=setTimeout(()=>{
    delete $('orb').dataset.maintenance;
    $('orb-value').textContent=orbReading;
  },3000);
}
function render(h){
  if(!h?.ready||!h.cpu)throw Error('正在等待本机采样');
  const cpu=h.cpu.percent,total=h.memory?.total,used=total-h.memory?.available;
  const memory=total>0&&Number.isFinite(used)?Math.max(0,Math.min(100,used/total*100)):null;
  const memoryLoad=Number.isFinite(memory)?percent(memory):'0%';
  $('orb').style.setProperty('--load',memoryLoad);
  $('cpu').textContent=percent(cpu);
  $('cpu-track').style.width=Number.isFinite(cpu)?percent(cpu):'0%';
  $('cores').textContent=`${h.cpu.logicalCores??'—'} 个逻辑处理器`;
  $('memory').textContent=percent(memory);$('memory-detail').textContent=`${bytes(used)} / ${bytes(total)}`;
  $('memory-track').style.width=memoryLoad;
  const diskTotal=h.disks.reduce((n,d)=>n+d.total,0),diskUsed=h.disks.reduce((n,d)=>n+d.total-d.free,0);
  $('disk').textContent=bytes(diskUsed);$('disk-detail').textContent=`总计 ${bytes(diskTotal)}`;
  $('processes').textContent=h.processCount??'—';
  const hours=Math.floor((h.uptime||0)/3600),minutes=Math.floor((h.uptime||0)%3600/60);
  $('uptime').textContent=`已运行 ${hours} 小时 ${minutes} 分`;
  $('hostname').textContent=[h.hostname,h.os].filter(Boolean).join(' · ');
  $('hostname').title=$('hostname').textContent;
  $('download').textContent=bytes(h.networks.reduce((n,v)=>n+(v.download||0),0))+'/s';
  $('upload').textContent=bytes(h.networks.reduce((n,v)=>n+(v.upload||0),0))+'/s';
  const sampled=new Date(h.sampledAt),stale=!Number.isFinite(sampled.getTime())||Date.now()-sampled.getTime()>15000||!!h.error;
  document.body.dataset.stale=String(stale);
  $('status').textContent=stale?'采样暂未更新 · 保留最近数据':`更新于 ${sampled.toLocaleTimeString('zh-CN',{hour12:false})} · 每 2 秒刷新`;
  updateOrbReading(stale?'数据过期':memory===null?'采样中':`内存 ${Math.round(memory)}%`);
}
async function refresh(){
  if(!visible||busy)return;
  busy=true;const current=revision;
  try{const data=await bridge.host();if(visible&&current===revision)render(data);}
  catch{if(visible&&current===revision){document.body.dataset.stale='true';$('status').textContent='连接暂时不可用 · 正在自动重试';updateOrbReading('未连接');}}
  finally{busy=false;if(visible&&current!==revision)refresh();}
}
bridge.onState(state=>{
  const wasVisible=visible,wasExpanded=expanded;visible=state.visible;expanded=state.expanded;
  memorySupported=state.memorySupported;
  $('trim-memory').disabled=!memorySupported||trimming;
  if(!memorySupported)$('trim-memory').title='内存整理目前支持 Windows 桌面版';
  if(wasExpanded&&!expanded)showServices(false);
  $('overview').hidden=!expanded;$('orb').setAttribute('aria-expanded',String(expanded));
  clearInterval(timer);
  if(visible){if(!wasVisible)revision++;refresh();timer=setInterval(refresh,2000);}
  else{revision++;drag=null;}
});

function updateServiceControls(){
  const locked=loadingServices||stoppingServices;
  const checkboxes=[...$('services-list').querySelectorAll('input')];
  $('refresh-services').disabled=locked;
  $('stop-services').disabled=locked||!checkboxes.some(input=>input.checked);
  checkboxes.forEach(input=>{input.disabled=locked;});
}

async function loadServices(){
  if(loadingServices)return;
  loadingServices=true;
  updateServiceControls();
  $('services-list-status').textContent='正在读取服务…';
  try{
    const {services,unavailable}=await bridge.services();
    const rows=services.map(({id,label})=>{
      const row=document.createElement('li');
      const wrapper=document.createElement('label');
      const checkbox=document.createElement('input');
      checkbox.type='checkbox';
      checkbox.value=id;
      wrapper.append(checkbox,label);
      row.append(wrapper);
      return row;
    });
    $('services-list').replaceChildren(...rows);
    $('services-list-status').textContent=services.length
      ? unavailable?'部分服务状态暂时无法读取。':'勾选需要停止的服务。'
      : unavailable?'暂未读取到可停止的服务，可刷新重试。':'目前没有可停止的服务。';
  }catch{
    $('services-list').replaceChildren();
    $('services-list-status').textContent='暂时无法读取服务，请重试。';
  }finally{
    loadingServices=false;
    updateServiceControls();
  }
}

function showServices(show){
  $('services-pane').hidden=!show;
  $('overview-metrics').hidden=show;
  $('show-services').setAttribute('aria-expanded',String(show));
  $('show-services').textContent=show?'返回概览':'关闭服务';
  if(show&&!stoppingServices)void loadServices();
}

async function organizeMemory(){
  if(trimming||!visible)return;
  if(!memorySupported){showOrbFeedback('failed','暂不支持');return;}
  trimming=true;
  $('trim-memory').disabled=true;
  showOrbFeedback('working','整理中…');
  $('memory-feedback').textContent='正在整理 Windows 系统内存…';
  try{
    const {trimmed,total,fileCache,availableBefore,availableAfter}=await bridge.trimMemory();
    const cacheStatus={
      flushed:'系统文件缓存已整理',
      restricted:'系统文件缓存需管理员权限',
      failed:'系统文件缓存整理失败'
    }[fileCache];
    $('memory-feedback').textContent=`已整理 ${trimmed}/${total} 个 Windows 进程的工作集。 ${cacheStatus}。可用内存 ${bytes(availableBefore)} → ${bytes(availableAfter)}。`;
    if(trimmed||fileCache==='flushed')showOrbFeedback('done','已整理');
    else showOrbFeedback('failed','未整理');
    refresh();
  }catch{
    $('memory-feedback').textContent='暂时无法整理 Windows 系统内存，请重试。';
    showOrbFeedback('failed','整理失败');
  }finally{
    trimming=false;
    $('trim-memory').disabled=!memorySupported;
  }
}
$('trim-memory').onclick=organizeMemory;
$('show-services').onclick=()=>showServices($('services-pane').hidden);
$('refresh-services').onclick=()=>void loadServices();
$('services-list').onchange=updateServiceControls;
$('stop-services').onclick=async()=>{
  const selected=[...$('services-list').querySelectorAll('input:checked')].map(input=>input.value);
  if(loadingServices||stoppingServices||!selected.length)return;
  stoppingServices=true;
  updateServiceControls();
  $('services-feedback').textContent=`正在停止 ${selected.length} 项服务…`;
  try{
    const results=await bridge.stopServices(selected);
    const states={stopped:'已停止',pending:'仍在停止',failed:'停止失败',unavailable:'当前不可停止'};
    $('services-feedback').textContent=results.map(({label,state})=>`${label}${states[state]}`).join('；');
  }catch{
    $('services-feedback').textContent='无法停止所选服务，请刷新列表后重试。';
  }finally{
    if(!$('services-pane').hidden)await loadServices();
    stoppingServices=false;
    updateServiceControls();
  }
};

const safely=promise=>promise.catch(()=>{});
$('orb').addEventListener('pointerdown',event=>{
  if(event.button!==0)return;drag={x:event.screenX,y:event.screenY};moved=false;
  $('orb').setPointerCapture(event.pointerId);safely(bridge.drag('start'));
});
$('orb').addEventListener('pointermove',event=>{
  if(!drag)return;
  if(Math.hypot(event.screenX-drag.x,event.screenY-drag.y)>4)moved=true;
  if(moved)safely(bridge.drag('move'));
});
function endDrag(){if(!drag)return;drag=null;safely(bridge.drag('end'));}
$('orb').addEventListener('pointerup',endDrag);
$('orb').addEventListener('pointercancel',()=>{moved=true;endDrag();});
$('orb').addEventListener('lostpointercapture',endDrag);
$('orb').onclick=event=>{
  if(event.button===0&&event.detail<=1&&(event.detail===0||!moved))void organizeMemory();
  moved=false;
};
$('orb').addEventListener('contextmenu',event=>{
  event.preventDefault();
  safely(bridge.expand(!expanded));
});
$('collapse').onclick=()=>{safely(bridge.expand(false));$('orb').focus();};
$('restore').onclick=()=>safely(bridge.restore());
document.addEventListener('keydown',event=>{if(event.key==='Escape'){safely(bridge.expand(false));$('orb').focus();}});
