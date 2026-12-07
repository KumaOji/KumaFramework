'use strict';
const $ = id => document.getElementById(id);
const esc = value => String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const bytes = value => { const n = Number(value) || 0; if(n < 1024) return `${n.toFixed(0)} B`; const i = Math.min(4, Math.floor(Math.log(n) / Math.log(1024))); return `${(n / 1024 ** i).toFixed(i > 2 ? 1 : 0)} ${['B','KiB','MiB','GiB','TiB'][i]}`; };
const pct = value => value == null ? '—' : Number(value).toFixed(1);
const time = value => value ? new Date(value).toLocaleTimeString('zh-CN', {hour12:false}) : '—';
const uptime = value => { const n = Number(value) || 0; return n >= 86400 ? `${Math.floor(n/86400)}天 ${Math.floor(n%86400/3600)}时` : n >= 3600 ? `${Math.floor(n/3600)}时 ${Math.floor(n%3600/60)}分` : `${Math.floor(n/60)}分`; };
const badge = (text, kind = '') => `<span class="status ${kind}">${esc(text)}</span>`;
const state = {host:null,cluster:null,projects:null,history:[],lastSample:null,page:'overview',kind:'Pod',rows:[],paused:false,errors:{}};
let pageScrollTimer;
async function api(path, options) {
  const controller = new AbortController(); const timer = setTimeout(() => controller.abort(), 35000);
  try { const response = await fetch(path, {...options,signal:controller.signal}); const data = await response.json(); if(!response.ok) throw Error(data.error || `HTTP ${response.status}`); return data; }
  finally { clearTimeout(timer); }
}
function navigate() {
  const previousPage=state.page;
  const previousOverviewTab=state.overviewTab;
  const requested=location.hash.slice(1),page=['network','overview/network','overview/router'].includes(requested)?'overview':['cluster','server/wsl'].includes(requested)?'server':['components','projects/components','blog','projects/blog','projects/panels','ai'].includes(requested)?'projects':requested;
  state.page = ['overview','server','projects','lab','settings'].includes(page) ? page : 'overview';
  state.overviewTab=requested==='overview/router'?'router':['network','overview/network'].includes(requested)?'network':'system';
  $('overview-system').hidden=state.overviewTab!=='system';$('network').hidden=state.overviewTab!=='network';$('router').hidden=state.overviewTab!=='router';
  document.querySelectorAll('[data-overview-view]').forEach(button=>{const active=button.dataset.overviewView===state.overviewTab;button.setAttribute('aria-selected',String(active));button.tabIndex=active?0:-1;});
  state.infrastructureTab=['cluster','server/wsl'].includes(requested)?'wsl':'remote';
  $('infrastructure-remote').hidden=state.infrastructureTab!=='remote';$('cluster').hidden=state.infrastructureTab!=='wsl';
  document.querySelectorAll('[data-environment]').forEach(button=>{const active=button.dataset.environment===state.infrastructureTab;button.setAttribute('aria-selected',String(active));button.tabIndex=active?0:-1;});
  state.servicesTab=['blog','projects/blog','projects/panels','ai'].includes(requested)?'panels':'projects';
  $('project-services').hidden=state.servicesTab!=='projects';$('public-panels').hidden=state.servicesTab!=='panels';
  document.querySelectorAll('[data-service-view]').forEach(button=>{const active=button.dataset.serviceView===state.servicesTab;button.setAttribute('aria-selected',String(active));button.tabIndex=active?0:-1;});
  document.querySelectorAll('.page').forEach(el => el.hidden = el.id !== state.page);
  document.querySelectorAll('.sidebar [data-page]').forEach(el => {const active=el.dataset.page===state.page;el.classList.toggle('active',active);if(active)el.setAttribute('aria-current','page');else el.removeAttribute('aria-current');});
  $('page-title').textContent = {overview:'本机概览',network:'本机网络',server:'服务器与 WSL',projects:'项目与组件',ai:'AI 工作台',lab:'Lab 实验室',settings:'Console 配置'}[state.page];
  closeDrawer();clearTimeout(pageScrollTimer);
  if(previousPage!==state.page){window.scrollTo(0,0);pageScrollTimer=setTimeout(()=>window.scrollTo(0,0),0);}
  if(state.page==='overview'&&state.overviewTab==='router'&&(previousPage!=='overview'||previousOverviewTab!=='router'))loadRouter();
}
window.addEventListener('hashchange', navigate); navigate();
for(const [id,attribute,paths] of [['overview-tabs','overview-view',{system:'overview',network:'overview/network',router:'overview/router'}],['infrastructure-tabs','environment',{remote:'server',wsl:'server/wsl'}],['service-tabs','service-view',{projects:'projects',panels:'projects/panels'}]]){
  $(id).onclick=event=>{
    const button=event.target.closest(`[data-${attribute}]`);if(!button)return;
    const hash='#'+paths[button.getAttribute(`data-${attribute}`)];if(location.hash===hash)return;
    const oldURL=location.href;
    // Changing tabs must not trigger the browser's fragment-anchor scrolling.
    history.pushState(null,'',hash);
    window.dispatchEvent(new HashChangeEvent('hashchange',{oldURL,newURL:location.href}));
  };
  $(id).onkeydown=event=>{
    const buttons=[...$(id).querySelectorAll('[role="tab"]')];
    const index=buttons.indexOf(event.target);if(index<0||!['ArrowLeft','ArrowRight','Home','End'].includes(event.key))return;
    event.preventDefault();const target=buttons[event.key==='Home'?0:event.key==='End'?buttons.length-1:(index+(event.key==='ArrowRight'?1:-1)+buttons.length)%buttons.length];target.focus({preventScroll:true});target.click();
  };
}
const metricMarks={
  '⌁':{tone:'cpu',path:'<path d="M3 13h5l3-8 4 14 3-7h3"/>'},
  '▦':{tone:'memory',path:'<rect x="4" y="6" width="16" height="12" rx="2"/><path d="M8 10v4M12 10v4M16 10v4M8 3v3M16 3v3M8 18v3M16 18v3"/>'},
  '▱':{tone:'storage',path:'<rect x="3" y="5" width="18" height="14" rx="3"/><path d="M3 13h18M16 16h2"/>'},
  '▤':{tone:'activity',path:'<rect x="4" y="3" width="16" height="18" rx="3"/><path d="M8 8h8M8 12h8M8 16h4"/>'}
};
function metric(label,value,unit,note,percent,icon='▤') {
  const {tone,path}=metricMarks[icon]||metricMarks['▤'];
  const symbol=`<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${path}</svg>`;
  const track=Number.isFinite(percent)?`<div class="mini-track" aria-hidden="true"><i style="width:${Math.max(0,Math.min(100,percent))}%"></i></div>`:'';
  return `<article class="metric" data-tone="${tone}"><div class="metric-top"><span>${esc(label)}</span><span class="metric-icon">${symbol}</span></div><div class="metric-value">${esc(value)}${unit?`<small>${esc(unit)}</small>`:''}</div><div class="metric-note" title="${esc(note)}">${esc(note)}</div>${track}</article>`;
}
function notice(id,text) { $(id).hidden = !text; $(id).textContent = text || ''; }
let serverDetail = 'processes';
function renderServer() {
  const s = state.remote;
  const error = state.errors.remote || s?.error;
  const online = s?.status === 'ONLINE' && !error;
  notice('server-warning', error ? `${error}${s?.ready ? ' · 以下保留最近成功采样，数据暂未更新。' : ''}` : '');
  $('server-badge').textContent = online ? '在线' : error || s?.status === 'OFFLINE' ? '离线' : '—';
  $('server-status').className = `status ${online ? 'ok' : error ? 'bad' : ''}`;
  $('server-status').textContent = online ? '在线' : error || s?.status === 'OFFLINE' ? '连接异常' : '连接中';
  $('server-checked').textContent = time(s?.checkedAt);
  $('server-subtitle').textContent = s?.hostname ? `${s.hostname} · ${s.target} · ${s.os} · 已运行 ${uptime(s.uptime)}` : s?.target || '正在连接服务器…';
  renderServerCluster();
  if (!s?.ready) return;
  $('server-updated').textContent = time(s.sampledAt);
  const used = s.memory.total - s.memory.available, memoryPct = used / s.memory.total * 100;
  const total = s.disks.reduce((n,d)=>n+d.total,0), free = s.disks.reduce((n,d)=>n+d.free,0);
  $('server-metrics').innerHTML = metric('CPU 使用率',pct(s.cpu.percent),'%',`${s.cpu.cores} 个逻辑处理器`,s.cpu.percent,'⌁')
    + metric('物理内存',pct(memoryPct),'%',`${bytes(used)} / ${bytes(s.memory.total)} · 交换 ${bytes(s.memory.swapUsed)}`,memoryPct,'▦')
    + metric('存储已用',bytes(total-free),'',`总计 ${bytes(total)} · 可用 ${bytes(free)}`,total ? (total-free)/total*100 : null,'▱')
    + metric('系统负载',s.cpu.load[0].toFixed(2),'',`1 / 5 / 15 分钟：${s.cpu.load.map(n=>n.toFixed(2)).join(' / ')}`,null,'▤');
  $('server-disks').innerHTML = s.disks.map(d=>`<div class="stack-row"><div class="row-between"><span class="mono">${esc(d.mount)}</span><small>${bytes(d.total-d.free)} / ${bytes(d.total)}</small></div><div class="track"><i style="width:${d.total ? (d.total-d.free)/d.total*100 : 0}%"></i></div><div class="subtle">${esc(d.name)} · ${esc(d.type)} · 可用 ${bytes(d.free)}</div></div>`).join('') || '<div class="empty">暂无磁盘数据</div>';
  $('server-networks').innerHTML = s.networks.map(n=>`<div class="stack-row"><div class="row-between"><span>${esc(n.name)}</span></div><div class="subtle">↓ 接收 ${bytes(n.received)} · ↑ 发送 ${bytes(n.sent)}</div></div>`).join('') || '<div class="empty">暂无网络数据</div>';
  const detail = s[serverDetail]; $('server-detail').textContent = Array.isArray(detail) ? detail.join('\n') : detail || '暂无数据';
}
$('server-tabs').onclick = e => { const b=e.target.closest('[data-detail]'); if(!b)return; serverDetail=b.dataset.detail; document.querySelectorAll('#server-tabs button').forEach(x=>x.classList.toggle('active',x===b)); renderServer(); };
let serverClusterKind = 'Pod';
function renderServerCluster() {
  const c=state.remote?.k3s, stale=state.remote?.status==='OFFLINE'||!!state.errors.remote;
  notice('server-k3s-warning',c?.error||'');
  const items=c?.items||[], nodes=items.filter(x=>x.kind==='Node'), pods=items.filter(x=>x.kind==='Pod');
  const abnormal=pods.filter(x=>!x.healthy&&!x.completed), badNodes=nodes.filter(x=>!x.healthy);
  $('server-k3s-summary').textContent=c?.ready ? `${nodes.filter(x=>x.healthy).length} / ${nodes.length} 个节点就绪 · ${pods.filter(x=>x.healthy).length} / ${pods.length} 个 Pod 就绪 · ${abnormal.length} 个 Pod 异常` : c?.error ? '集群查询失败' : '等待集群采样…';
  $('server-k3s-status').className=`status ${stale?'warn':!c?.ready?(c?.error?'bad':''):abnormal.length||badNodes.length?'bad':'ok'}`;
  $('server-k3s-status').textContent=stale?'数据过期':!c?.ready?(c?.error?'无法读取':'等待采样'):abnormal.length||badNodes.length?'存在异常':'运行正常';
  if(!c?.ready){$('server-k3s-table').innerHTML='<div class="empty">暂无可用的服务器集群数据</div>';return;}
  const ns=$('server-k3s-namespace'), selected=ns.value;
  ns.innerHTML='<option value="">全部命名空间</option>'+[...new Set(items.map(x=>x.namespace).filter(Boolean))].sort().map(n=>`<option value="${esc(n)}">${esc(n)}</option>`).join('');
  ns.value=selected;
  const query=$('server-k3s-search').value.toLowerCase();
  const rows=items.filter(x=>(serverClusterKind==='workload'?['Deployment','StatefulSet','DaemonSet'].includes(x.kind):x.kind===serverClusterKind)&&(!ns.value||x.namespace===ns.value)&&`${x.name} ${x.status} ${x.message||''}`.toLowerCase().includes(query)).sort((a,b)=>Number(a.healthy!==false)-Number(b.healthy!==false)||a.name.localeCompare(b.name));
  $('server-k3s-table').innerHTML=`<table><thead><tr><th>资源</th><th>命名空间</th><th>状态</th><th>就绪 / 重启</th><th>详情</th></tr></thead><tbody>${rows.map(x=>{
    const detail=x.kind==='Pod'?`${x.node} · ${x.ip||'无 IP'}${x.message?' · '+x.message:''}`:x.kind==='Node'?`${x.version} · ${x.address}`:x.kind==='Service'?`${x.address} · ${x.ports}`:x.kind==='Event'?`${x.message} · ${x.count} 次 · ${x.time?new Date(x.time).toLocaleString('zh-CN'):''}`:x.volume||'';
    return `<tr><td><strong>${esc(x.name)}</strong><div class="muted">${esc(x.kind)}</div></td><td>${esc(x.namespace||'集群范围')}</td><td>${badge(x.status,x.completed?'':x.healthy===false||x.kind==='Event'?'bad':x.healthy?'ok':'')}</td><td class="mono">${x.ready!=null?`${x.ready} / ${x.desired}`:'—'}${x.kind==='Pod'?` · 重启 ${x.restarts}`:''}</td><td>${esc(detail)}</td></tr>`;
  }).join('')||'<tr><td colspan="5" class="empty">当前筛选下暂无资源</td></tr>'}</tbody></table>`;
}
$('server-k3s-tabs').onclick=e=>{const b=e.target.closest('[data-kind]');if(!b)return;serverClusterKind=b.dataset.kind;document.querySelectorAll('#server-k3s-tabs button').forEach(x=>x.classList.toggle('active',x===b));renderServerCluster();};
$('server-k3s-namespace').onchange=renderServerCluster;
$('server-k3s-search').oninput=renderServerCluster;
function renderNetwork() {
  const n=state.network;
  notice('network-warning',state.errors.network||n?.error||n?.note||'');
  if(!n?.ready)return;
  $('network-updated').textContent=time(n.sampledAt);
  const adapters=n.adapters||[];
  const list=$('network-adapters'),signature=JSON.stringify(adapters);
  if(list.dataset.signature!==signature){
    const opened=new Set([...list.querySelectorAll('details[open]')].map(el=>el.dataset.adapterKey));
    list.innerHTML=adapters.length?[...adapters].sort((a,b)=>Number(b.status==='Up')-Number(a.status==='Up')||Number(a.virtual)-Number(b.virtual)).map(a=>{
      const key=JSON.stringify([a.index??'',a.name??'',a.mac??'']);
      return `<details class="network-adapter" data-adapter-key="${esc(key)}"${opened.has(key)?' open':''}><summary><span class="network-adapter-summary"><strong>${esc(a.name)}</strong>${badge(a.virtual?'虚拟':'物理')}${a.hidden?badge('隐藏'):''}${badge(a.status,a.status==='Up'?'ok':'')}<span class="muted">${esc(a.speed||'—')}</span></span></summary><div class="network-adapter-details"><div><h3>网卡信息</h3><p>${esc(a.description||'—')}</p><p>MAC <span class="mono">${esc(a.mac||'—')}</span></p><p>MTU ${esc(a.mtu??'—')}</p></div><div><h3>IP 地址</h3><p class="mono">${[...(a.ipv4||[]),...(a.ipv6||[])].map(esc).join('<br>')||'无 IP'}</p></div><div><h3>网关 / DNS</h3><p>网关：${esc((a.gateways||[]).join(' / ')||'—')}</p><p>DNS：${esc((a.dns||[]).join(' / ')||'—')}</p></div></div></details>`;
    }).join(''):'<div class="empty">暂无平台网卡详情，可在「系统概览」查看通用网卡信息。</div>';
    list.dataset.signature=signature;
  }
}
$('network-test').onclick=async()=>{
  const button=$('network-test'),status=$('network-test-status');button.disabled=true;button.setAttribute('aria-busy','true');status.textContent='正在测试直连与代理链路…';
  try {
    const data=await api('/api/host/network/test',{method:'POST'});
    $('network-test-results').innerHTML=`<table><thead><tr><th>网站</th><th>链路</th><th>结果</th><th>DNS / TCP / 总耗时</th><th>远端 IP / 错误</th></tr></thead><tbody>${data.results.map(r=>`<tr><td><strong>${esc(r.name)}</strong><div class="muted">${esc(r.url)}</div></td><td>${esc(r.route)}</td><td>${badge(r.reachable?'可达':'失败',r.reachable?'ok':'bad')}<div>${r.status?'HTTP '+esc(r.status):'无 HTTP 响应'}</div></td><td class="mono">${[r.dnsMs,r.connectMs,r.totalMs].map(v=>v==null?'—':Math.round(v)+' ms').join(' / ')}</td><td>${esc(r.remoteIp||'—')}<div class="muted">${esc(r.error)}</div></td></tr>`).join('')}</tbody></table>`;
    status.textContent='最近测试 '+time(data.testedAt)+' · TCP 为从请求开始到连接建立的累计耗时';
  }catch(e){status.textContent='测试失败：'+e.message+'；下方保留上次结果';}
  finally{button.disabled=false;button.removeAttribute('aria-busy');}
};
function renderRouter() {
  const r=state.router;if(!r)return;
  const local=r.local||{},services=r.services||[],neighbors=local.neighbors||[],routes=local.routes||[];
  const reachable=services.some(s=>s.reachable)||local.pingStatus==='Success';
  const row=(label,value)=>`<div class="stack-row"><strong>${esc(label)}</strong><div class="subtle">${esc(value)}</div></div>`;
  $('router-summary').innerHTML=row('路由器地址',r.address)+row('检测状态',reachable?'可达':'未确认可达（可能禁用 Ping 或管理服务）')+row('Ping',local.pingStatus==='Success'?`${local.pingMs} ms`:local.pingStatus||'未提供')+row('路由器 MAC',neighbors.filter(n=>n.mac&&n.mac!=='00-00-00-00-00-00').map(n=>`${n.mac} · ${n.interface} · ${n.state}`).join(' / ')||'未读取到有效邻居记录');
  $('router-services').innerHTML=`<table><thead><tr><th>管理入口</th><th>结果</th><th>响应耗时</th><th>详情</th></tr></thead><tbody>${services.map(s=>`<tr><td>${esc(s.name)}<div class="muted">${esc(s.url)}</div></td><td>${badge(s.reachable?'可达':'检测失败',s.reachable?'ok':'bad')}</td><td>${s.totalMs==null?'—':esc(Math.round(s.totalMs))+' ms'}</td><td>${s.status?'HTTP '+esc(s.status):esc(s.error||'无 HTTP 响应')}</td></tr>`).join('')}</tbody></table>`;
  const indexes=new Set([...neighbors,...routes].map(n=>n.index));
  const adapters=(r.adapters||[]).filter(a=>(a.gateways||[]).includes(r.address)||indexes.has(a.index));
  $('router-connections').innerHTML=adapters.map(a=>row(a.name,`${a.status} · ${(a.ipv4||[]).join(' / ')||'无 IPv4'} · 网关 ${(a.gateways||[]).join(' / ')||'—'} · DNS ${(a.dns||[]).join(' / ')||'—'}`)).join('')+(!adapters.length?'<div class="empty">未发现关联网卡，当前默认网关可能不是 192.168.0.1。</div>':'')+routes.map(route=>row('IPv4 路由',`${route.destination} → ${r.address} · ${route.interface} · 跃点 ${route.metric}`)).join('')+row('网卡采样时间',r.adaptersSampledAt?new Date(r.adaptersSampledAt).toLocaleString('zh-CN'):'等待本机网络采样');
}
async function loadRouter() {
  if(state.routerBusy)return;
  state.routerBusy=true;
  const button=$('router-refresh');button.disabled=true;button.setAttribute('aria-busy','true');
  $('router-updated').textContent='正在检测…';notice('router-warning','');
  try {
    state.router=await api('/api/host/router/test',{method:'POST'});
    renderRouter();notice('router-warning',state.router.warning||'');
    $('router-updated').textContent='最近检测 '+time(state.router.testedAt);
  }catch(e){notice('router-warning','检测失败：'+e.message+(state.router?'；下方保留上次结果。':''));$('router-updated').textContent=state.router?'最近成功检测 '+time(state.router.testedAt):'检测失败';}
  finally{state.routerBusy=false;button.disabled=false;button.removeAttribute('aria-busy');}
}
$('router-refresh').onclick=loadRouter;
function renderHost() {
  const h = state.host; notice('host-warning',state.errors.host || h?.error);
  if(!h?.ready || !h.cpu) return;
  $('sidebar-host').textContent = h.hostname;
  $('host-subtitle').textContent = `${h.hostname} · ${h.os} · 已运行 ${uptime(h.uptime)}`;
  $('host-updated').textContent = time(h.sampledAt);
  const used = h.memory.total - h.memory.available; const memoryPct = used / h.memory.total * 100;
  const totalDisk = h.disks.reduce((n,d) => n + d.total,0); const freeDisk = h.disks.reduce((n,d) => n + d.free,0);
  $('host-metrics').innerHTML = metric('CPU 使用率',pct(h.cpu.percent),'%',`${h.cpu.physicalCores} 核心 / ${h.cpu.logicalCores} 逻辑处理器`,h.cpu.percent,'⌁')
    + metric('物理内存',pct(memoryPct),'%',`${bytes(used)} / ${bytes(h.memory.total)} · 交换 ${bytes(h.memory.swapUsed)}`,memoryPct,'▦')
    + metric('存储已用',bytes(totalDisk-freeDisk),'',`总计 ${bytes(totalDisk)} · 可用 ${bytes(freeDisk)}`,totalDisk ? (totalDisk-freeDisk)/totalDisk*100 : 0,'▱')
    + metric('运行进程',h.processCount,'个',`${h.threadCount} 线程 · Java ${h.java}`,null,'▤');
  if(state.lastSample !== h.sampledAt && h.cpu.percent != null) {
    state.history.push({cpu:h.cpu.percent,memory:memoryPct,sampledAt:h.sampledAt}); if(state.history.length > 60) state.history.shift(); state.lastSample = h.sampledAt;
  }
  renderChart();
  $('disk-list').innerHTML = h.disks.map(d => { const usedPct = d.total ? (d.total-d.free)/d.total*100 : 0; return `<div class="stack-row"><div class="row-between"><span class="mono">${esc(d.mount)}</span><small>${bytes(d.total-d.free)} / ${bytes(d.total)}</small></div><div class="track"><i style="width:${usedPct}%${usedPct>90?';background:var(--amber)':''}"></i></div><div class="subtle">${esc(d.name)} · ${esc(d.type)} · 可用 ${bytes(d.free)}</div></div>`; }).join('') || '<div class="empty">暂无挂载卷</div>';
  $('network-list').innerHTML = [...h.networks].sort((a,b)=>b.ipv4.length-a.ipv4.length || (b.download+b.upload)-(a.download+a.upload)).map(n => `<div class="stack-row"><div class="row-between"><span>${esc(n.displayName || n.name)}</span><small class="mono">${esc(n.ipv4.join(' / ') || '无 IPv4')}</small></div><div class="subtle"><span class="download">↓ ${bytes(n.download)}/s</span> &nbsp; <span class="upload">↑ ${bytes(n.upload)}/s</span> &nbsp; 累计接收 ${bytes(n.received)} · 发送 ${bytes(n.sent)}</div></div>`).join('') || '<div class="empty">暂无网络接口</div>';
  const hardware=h.hardware||{};const entries=[['设备',hardware.computer],['处理器',hardware.cpu],['主板',hardware.board],['固件',hardware.firmware],['CPU 温度',hardware.cpuTemperature?hardware.cpuTemperature.toFixed(1)+' °C':'传感器未提供'],['风扇',(hardware.fans||[]).length?hardware.fans.join(' / ')+' RPM':'传感器未提供']];
  (hardware.graphics||[]).forEach(g=>entries.push(['显卡',`${g.name} · ${bytes(g.vram)} 显存`]));(hardware.memoryModules||[]).forEach(m=>entries.push(['内存条',`${m.bank} · ${bytes(m.capacity)} · ${m.type} · ${(m.speed/1e6).toFixed(0)} MHz`]));(hardware.batteries||[]).forEach(b=>entries.push(['电池',`${pct(b.percent)}% · ${b.charging?'充电中':b.powerOnline?'外接电源':'电池供电'}`]));
  $('hardware-list').innerHTML=entries.map(([label,value])=>`<div class="hardware-item"><span>${esc(label)}</span><strong>${esc(value||'正在读取…')}</strong></div>`).join('');$('host-ports').textContent=h.ports||'当前平台尚未提供端口数据';
  if(h.dns?.length)$('hardware-list').innerHTML+=`<div class="hardware-item"><span>DNS</span><strong>${esc(h.dns.join(' / '))}</strong></div>`;
  $('cpu-core-load').innerHTML=(h.cpu.cores||[]).map((load,i)=>`<div><span class="muted">CPU ${i}</span> <strong>${pct(load)}%</strong><div class="track"><i style="width:${load}%"></i></div></div>`).join('')||'<span class="muted">等待第二次 CPU 采样</span>';
  $('gpu-metrics').textContent=h.gpuMetrics||'正在读取…';renderWindowsServices();
  renderProcesses(); renderRuntimeProcesses(); renderEnvironment();
}
function renderChart() {
  const points=state.history;
  if(!points.length)return;
  const width=700,height=175;
  const ticks=[100,75,50,25,0];
  const series=['cpu','memory'].map(key=>{
    const valid=points.flatMap((point,index)=>{
      const value=point[key];
      if(!Number.isFinite(value))return [];
      const x=points.length===1?width:index/(points.length-1)*width;
      const y=(1-Math.max(0,Math.min(100,value))/100)*height;
      return [{x,y}];
    });
    const line=valid.map(({x,y},index)=>`${index?'L':'M'}${x.toFixed(1)},${y.toFixed(1)}`).join(' ');
    return {key,valid,line};
  });
  const [cpu]=series;
  const area=cpu.valid.length>1
    ? `<path d="${cpu.line} L${cpu.valid.at(-1).x},${height} L${cpu.valid[0].x},${height} Z" fill="url(#cpu-fill)"/>`
    : '';
  const grid=ticks.map(tick=>{
    const y=height-tick/100*height;
    return `<line x1="0" x2="${width}" y1="${y}" y2="${y}" class="resource-grid-line"/>`;
  }).join('');
  const lines=series.map(({key,line})=>`<path class="resource-line resource-${key}" d="${line}" fill="none" vector-effect="non-scaling-stroke"/>`).join('');
  const markers=series.map(({key,valid})=>{
    const point=valid.at(-1);
    return point?`<i class="resource-marker resource-${key}" style="--plot-x:${point.x/width*100}%;--plot-y:${point.y/height*100}%"></i>`:'';
  }).join('');
  const last=points.at(-1);
  const chart=$('resource-chart');
  chart.classList.add('has-samples');
  chart.innerHTML=`<div class="resource-scale" aria-hidden="true">${ticks.map(tick=>`<span>${tick}%</span>`).join('')}</div>
    <div class="resource-plot" role="img" aria-label="CPU 和内存使用率趋势">
      <svg viewBox="0 0 ${width} ${height}" preserveAspectRatio="none" aria-hidden="true">
        <defs><linearGradient id="cpu-fill" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-opacity=".22"/><stop offset="1" stop-opacity="0"/></linearGradient></defs>
        ${grid}${area}${lines}
      </svg>${markers}
    </div>`;
  for(const {key} of series)$('chart-'+key).textContent=Number.isFinite(last[key])?`${pct(last[key])}%`:'—';
  $('chart-start').textContent=points.length>1?time(points[0].sampledAt):'—';
  $('chart-end').textContent=time(last.sampledAt);
}
function processTable(processes) {
  return processes.map(p => `<tr><td>${esc(p.name)}</td><td class="mono muted">${p.pid}</td><td class="mono">${pct(p.cpu)}${p.cpu==null?'':'%'}</td><td class="mono">${bytes(p.memory)}</td><td>${p.threads}</td><td>${badge(p.state,p.state==='RUNNING'?'ok':'')}</td><td class="muted">${uptime(p.uptime)}</td></tr>`).join('');
}
function renderProcesses() {
  const source = state.host?.processes || []; const query = $('process-search').value.toLowerCase(); const sort = $('process-sort').value;
  const rows = source.filter(p => `${p.name} ${p.pid}`.toLowerCase().includes(query)).sort((a,b) => sort==='pid' ? a.pid-b.pid : (b[sort]??-1)-(a[sort]??-1));
  $('process-count').textContent = source.length; $('process-rows').innerHTML = processTable(rows) || '<tr><td colspan="7" class="empty">没有匹配的进程</td></tr>';
  $('process-footer').textContent = `显示 ${rows.length} / ${source.length} 个可读取进程 · 系统进程总数可能包含当前账户不可读取的进程`;
}
$('process-search').addEventListener('input',renderProcesses); $('process-sort').addEventListener('change',renderProcesses);
function renderWindowsServices(){const source=Array.isArray(state.host?.services)?state.host.services:[];const q=$('service-search').value.toLowerCase();const rows=source.filter(s=>`${s.Name} ${s.DisplayName} ${s.State}`.toLowerCase().includes(q));$('service-count').textContent=`${rows.length} / ${source.length} 个服务`;$('windows-services').innerHTML=`<table><thead><tr><th>服务</th><th>显示名称</th><th>状态</th><th>启动类型</th><th>PID</th></tr></thead><tbody>${rows.map(s=>`<tr><td>${esc(s.Name)}</td><td>${esc(s.DisplayName)}</td><td>${badge(s.State,s.State==='Running'?'ok':'')}</td><td>${esc(s.StartMode)}</td><td class="mono">${s.ProcessId||'—'}</td></tr>`).join('')||'<tr><td colspan="5" class="empty">当前平台暂无服务数据</td></tr>'}</tbody></table>`;}
$('service-search').addEventListener('input',renderWindowsServices);
function renderEnvironment() {
  const c = state.cluster; const projects = state.projects?.projects || []; const readyPods = (c?.items||[]).filter(x => x.kind==='Pod' && podReady(x));
  $('environment-summary').className = 'environment-items';
  const configured=projects.length, healthy=projects.filter(p=>p.status==='HEALTHY').length;
  const reachable=projects.filter(p=>['HEALTHY','REACHABLE','UNHEALTHY'].includes(p.status)).length;
  const running=state.running?.length;
  const rows=[`<div class="environment-row"><span>系统采集</span>${badge(state.host?.ready?'已连接':'采集中',state.host?.ready?'ok':'')}</div>`];
  if(typeof projectCatalog!=='undefined'&&projectCatalog)rows.push(`<a href="#projects" class="environment-row"><span>仓库项目</span><span>${projectCatalog.projects.length} 个 →</span></a>`);
  if(running!=null)rows.push(`<a href="#projects" class="environment-row"><span>发现的项目进程</span><span>${running} 个 →</span></a>`);
  if(configured)rows.push(`<a href="#projects" class="environment-row"><span>服务探测</span><span>${reachable}/${configured} 可达 · ${healthy} 健康 →</span></a>`);
  if(c?.supported!==false&&c?.configured!==false&&c?.runningDistributions?.length)rows.push(`<a href="#server/wsl" class="environment-row"><span>WSL 发行版</span><span>${c.runningDistributions.length} 个运行中 →</span></a>`);
  if(c?.supported!==false&&c?.configured!==false&&c?.ready&&!c.error)rows.push(`<a href="#server/wsl" class="environment-row"><span>集群工作负载</span><span>${readyPods.length} 个 Pod 就绪 →</span></a>`);
  $('environment-summary').innerHTML=rows.join('');
}
const podReady = pod => { const statuses = pod.status?.containerStatuses || []; return pod.status?.phase==='Running' && statuses.length>0 && statuses.every(s=>s.ready); };
function renderCluster() {
  const c = state.cluster; notice('cluster-warning',state.errors.cluster || c?.error || c?.reason);
  if(!c?.ready) {if(c?.reason)$('wsl-distributions').textContent=c.reason;return;}
  $('cluster-updated').textContent = time(c.sampledAt);
  $('wsl-distributions').textContent = c.distributions || '暂无发行版'; $('wsl-system').textContent = c.system || '暂无 Linux 采样';
  $('k3s-metrics').textContent = `NODES\n${c.nodeMetrics||'尚无数据'}\n\nPODS\n${c.podMetrics||'尚无数据'}`;
  const items = c.items||[]; const nodes = items.filter(x=>x.kind==='Node'),pods = items.filter(x=>x.kind==='Pod');
  const ready = pods.filter(podReady).length, issues = items.filter(x=>x.kind==='Event'&&x.type==='Warning').length;
  $('cluster-badge').textContent = nodes.length || '—';
  $('cluster-metrics').innerHTML = metric('集群节点',nodes.length,'个',`${nodes.filter(n=>n.status?.conditions?.some(x=>x.type==='Ready'&&x.status==='True')).length} 个 Ready`,null,'⬡')
    + metric('Pods 就绪',ready,`/ ${pods.length}`,`包含所有命名空间 · 完成的 Job 不计入就绪`,pods.length?ready/pods.length*100:0,'◈')
    + metric('服务发现',items.filter(x=>x.kind==='Service').length,'个','ClusterIP / NodePort / LoadBalancer',null,'⇄')
    + metric('警告事件',issues,'条','当前 Kubernetes Event 对象，不是累计次数',null,'!');
  const namespaces = [...new Set(items.map(x=>x.metadata?.namespace).filter(Boolean))].sort();
  updateOptions('namespace-filter', [['','全部命名空间'], ...namespaces.map(n=>[n,n])]);
  updateOptions('resource-type',(c.resourceTypes||[]).map(n=>[n,n]));updateOptions('wsl-select',(c.runningDistributions||[]).map(n=>[n,n])); renderClusterTable(); renderEnvironment();
}
function updateOptions(id,options) { const el=$(id), before=el.value, signature=JSON.stringify(options); if(el.dataset.signature===signature) return; el.dataset.signature=signature; el.innerHTML=options.map(([v,t])=>`<option value="${esc(v)}">${esc(t)}</option>`).join(''); if(options.some(x=>x[0]===before)) el.value=before; }
let wslData=null,wslSection='SYSTEM';
function renderWslDetails(){$('wsl-detail').textContent=wslData?.sections?.[wslSection]||wslData?.error||'此分类尚无数据';$('wsl-detail-meta').textContent=wslData?`${wslData.distribution} · ${time(wslData.sampledAt)} · 15 秒缓存`:'选择发行版后读取详情';}
$('inspect-wsl').onclick=async()=>{const button=$('inspect-wsl');button.disabled=true;$('wsl-detail').textContent='正在读取系统、CPU、全部进程和服务…';try{wslData=await api('/api/wsl?distribution='+encodeURIComponent($('wsl-select').value));renderWslDetails();}catch(e){$('wsl-detail').textContent=e.message;}finally{button.disabled=false;}};
$('wsl-tabs').onclick=e=>{const b=e.target.closest('[data-section]');if(!b)return;wslSection=b.dataset.section;document.querySelectorAll('#wsl-tabs button').forEach(x=>x.classList.toggle('active',x===b));renderWslDetails();};
function resourceSummary(item) {
  const s=item.status||{},spec=item.spec||{};
  if(item.kind==='Pod') { const statuses=s.containerStatuses||[],ready=statuses.filter(x=>x.ready).length; const waiting=statuses.find(x=>x.state?.waiting)?.state.waiting.reason; return [waiting || (podReady(item)?'Ready':s.phase||'Unknown'),`${ready}/${spec.containers?.length||0} 就绪 · 重启 ${statuses.reduce((n,x)=>n+x.restartCount,0)}`,s.podIP||'—']; }
  if(item.kind==='Service') return [spec.type||'ClusterIP',(spec.ports||[]).map(p=>`${p.port}${p.nodePort?':'+p.nodePort:''}/${p.protocol}`).join(', '),[spec.clusterIP,...(s.loadBalancer?.ingress||[]).map(x=>x.ip||x.hostname)].filter(Boolean).join(' / ')];
  if(item.kind==='Node') return [s.conditions?.some(x=>x.type==='Ready'&&x.status==='True')?'Ready':'NotReady',s.nodeInfo?.kubeletVersion||'—',s.addresses?.find(x=>x.type==='InternalIP')?.address||'—'];
  if(item.kind==='Event') return [item.type||'Normal',item.reason||'',item.message||''];
  if(item.kind==='PersistentVolume'||item.kind==='PersistentVolumeClaim') return [s.phase||'Unknown',spec.storageClassName||'默认存储',s.capacity?.storage||spec.capacity?.storage||'—'];
  if(item.kind==='Ingress') return ['Ingress',(spec.rules||[]).map(x=>x.host||'*').join(', '), (s.loadBalancer?.ingress||[]).map(x=>x.ip||x.hostname).join(', ')||'—'];
  if(item.kind==='Job') return [s.succeeded?'Completed':s.failed?'Failed':'Running',`成功 ${s.succeeded||0} · 失败 ${s.failed||0}`,s.startTime?time(s.startTime):'—'];
  if(item.kind==='CronJob') return [spec.suspend?'Suspended':'Scheduled',spec.schedule||'',s.lastScheduleTime?time(s.lastScheduleTime):'—'];
  const desired=spec.replicas??s.desiredNumberScheduled??0, current=s.readyReplicas??s.numberReady??0;
  return [current===desired?'Ready':'Pending',`${current}/${desired} 就绪`,item.kind];
}
function renderClusterTable() {
  const explorer=state.kind==='explorer'; $('resource-explorer').hidden=!explorer; $('cluster-table').hidden=explorer; if(explorer)return;
  const ns=$('namespace-filter').value,q=$('resource-search').value.toLowerCase();
  const kinds=state.kind==='workload'?['Deployment','StatefulSet','DaemonSet','ReplicaSet','Job','CronJob','Ingress']:state.kind==='storage'?['PersistentVolume','PersistentVolumeClaim']:[state.kind];
  state.rows=(state.cluster?.items||[]).filter(x=>kinds.includes(x.kind)&&(!ns||x.metadata?.namespace===ns)&&`${x.metadata?.name} ${x.metadata?.namespace} ${JSON.stringify(resourceSummary(x))}`.toLowerCase().includes(q));
  $('cluster-table').innerHTML = `<table><thead><tr><th>名称 / 类型</th><th>命名空间</th><th>状态</th><th>详情</th><th>${state.kind==='Event'?'事件内容':'地址 / 信息'}</th></tr></thead><tbody>${state.rows.map((x,i)=>{const [status,detail,extra]=resourceSummary(x),kind=['Ready','Running','Completed','Bound','Normal'].includes(status)?'ok':['Warning','Failed','CrashLoopBackOff','NotReady','Error','ImagePullBackOff'].includes(status)?'bad':'';return `<tr class="clickable" tabindex="0" role="button" data-resource="${i}" aria-label="查看 ${esc(x.metadata?.name)} 详情"><td>${esc(x.metadata?.name)}<div class="subtle">${esc(x.kind)}</div></td><td class="muted">${esc(x.metadata?.namespace||'集群范围')}</td><td>${badge(status,kind)}</td><td>${esc(detail)}</td><td title="${esc(extra)}">${esc(String(extra).slice(0,110))}</td></tr>`;}).join('')||'<tr><td colspan="5" class="empty">暂无资源，或当前筛选没有匹配项</td></tr>'}</tbody></table>`;
}
$('namespace-filter').addEventListener('change',renderClusterTable);$('resource-search').addEventListener('input',renderClusterTable);
$('resource-tabs').addEventListener('click',e=>{const b=e.target.closest('[data-kind]');if(!b)return;state.kind=b.dataset.kind;document.querySelectorAll('#resource-tabs button').forEach(x=>x.classList.toggle('active',x===b));renderClusterTable();});
$('load-resource').addEventListener('click',async()=>{const button=$('load-resource');button.disabled=true;$('explorer-output').textContent='正在查询…';try{$('explorer-output').textContent=JSON.stringify(await api(`/api/cluster/resources?type=${encodeURIComponent($('resource-type').value)}&namespace=${encodeURIComponent($('namespace-filter').value)}`),null,2);}catch(e){$('explorer-output').textContent=e.message;}finally{button.disabled=false;}});
function showResource(index) {
  const item=state.rows[index]; if(!item)return;$('resource-drawer').hidden=false;$('drawer-backdrop').hidden=false;$('drawer-kind').textContent=item.kind;$('drawer-title').textContent=item.metadata?.name;$('drawer-content').textContent=JSON.stringify(item,null,2);$('drawer-tools').replaceChildren();
  if(item.kind==='Pod') {
    const select=document.createElement('select');select.setAttribute('aria-label','容器');for(const c of [...(item.spec?.containers||[]),...(item.spec?.initContainers||[])]){const option=document.createElement('option');option.value=c.name;option.textContent=c.name;select.append(option);}
    const logs=document.createElement('button');logs.className='button primary';logs.textContent='查看容器日志';logs.onclick=async()=>{logs.disabled=true;try{const result=await api(`/api/cluster/logs?namespace=${encodeURIComponent(item.metadata.namespace)}&pod=${encodeURIComponent(item.metadata.name)}&container=${encodeURIComponent(select.value)}`);$('drawer-content').textContent=result.text||'暂无日志';}catch(e){$('drawer-content').textContent=e.message;}finally{logs.disabled=false;}};
    const detail=document.createElement('button');detail.className='button';detail.textContent='资源详情';detail.onclick=()=>{$('drawer-content').textContent=JSON.stringify(item,null,2);};$('drawer-tools').append(select,logs,detail);
  }
}
$('cluster-table').addEventListener('click',e=>{const row=e.target.closest('[data-resource]');if(row)showResource(Number(row.dataset.resource));});
$('cluster-table').addEventListener('keydown',e=>{if((e.key==='Enter'||e.key===' ')&&e.target.dataset.resource){e.preventDefault();showResource(Number(e.target.dataset.resource));}});
function closeDrawer(){$('drawer-content').classList.remove('rich-dependencies');$('resource-drawer').hidden=true;$('drawer-backdrop').hidden=true;}
$('close-drawer').onclick=closeDrawer;$('drawer-backdrop').onclick=closeDrawer;document.addEventListener('keydown',e=>{if(e.key==='Escape')closeDrawer();});
function projectBadge(status) {return badge({HEALTHY:'健康检查通过',REACHABLE:'服务可达 · 健康未确认',UNHEALTHY:'服务可达 · 健康检查异常',OFFLINE:'服务未连接'}[status]||'探测中',status==='HEALTHY'?'ok':status==='REACHABLE'?'warn':status==='OFFLINE'||status==='UNHEALTHY'?'bad':'');}
$('project-status-filter').onchange=()=>renderProjects();
function managedServiceKey(project){const name=project.name?.toLowerCase();return ['uaa','gateway','blog','lab'].includes(name)?name:null;}
function renderManagedServices(){
  const projects=state.projects?.projects||[],startedOnly=$('project-status-filter').value==='started';
  let shown=0;
  document.querySelectorAll('[data-managed-service]').forEach(card=>{
    const project=projects.find(p=>managedServiceKey(p)===card.dataset.managedService);
    const reachable=project&&['HEALTHY','REACHABLE','UNHEALTHY'].includes(project.status);
    card.hidden=startedOnly&&!reachable&&card.dataset.running!=='true';if(!card.hidden)shown++;
    const key=card.dataset.managedService,details=document.querySelector(`[data-service-detail="${key}"]`);
    let probe=details.querySelector('.managed-probe');
    if(!probe){probe=document.createElement('div');probe.className='managed-probe';details.append(probe);}
    const status=card.querySelector('[data-service-status]');status.replaceChildren();
    const statusIds={uaa:['component-uaa-state'],gateway:['component-gateway-state'],blog:['blog-process-state','blog-backend-state'],lab:['lab-process-state'],dsh:['dsh-state']}[key];
    statusIds.forEach((id,index)=>{const source=$(id),copy=source.cloneNode(true);copy.removeAttribute('id');if(key==='blog')copy.textContent=(index?'后端 ':'前端 ')+source.textContent;status.append(copy);});
    card.querySelector('[data-service-address]').textContent=project?.url||({uaa:$('component-uaa-url').textContent,gateway:$('component-gateway-url').textContent,blog:$('blog-url').textContent,lab:'未配置服务地址',dsh:card.dataset.address||'http://localhost:3080'}[key]);
    probe.replaceChildren();
    if(project){
      const summary=document.createElement('div');summary.className='project-message';summary.textContent=`${project.name} · ${project.url} · HTTP ${project.httpStatus||'—'} · ${project.latency??'—'} ms · ${project.message||''}`;
      const health=document.createElement('div');health.innerHTML=projectBadge(project.status);
      const links=document.createElement('div');links.className='project-links';
      for(const [label,path] of [['打开服务 ↗',''],['Swagger ↗','/swagger-ui.html'],['健康检查 ↗','/actuator/health']]){const link=document.createElement('a');link.className='button small';link.textContent=label;link.href=project.url.replace(/\/+$/,'')+path;link.target='_blank';link.rel='noopener noreferrer';links.append(link);}
      const diagnostics=document.createElement('button');diagnostics.className='button small';diagnostics.textContent='运行诊断';diagnostics.onclick=()=>{window.ServiceDialog?.close();showProjectDetails(project);};links.append(diagnostics);
      probe.append(health,summary,links);
    }
  });
  const others=projects.filter(p=>!managedServiceKey(p));
  const visible=others.filter(p=>!startedOnly||['HEALTHY','REACHABLE','UNHEALTHY'].includes(p.status));
  $('project-status-count').textContent=`显示 ${shown+visible.length} / ${document.querySelectorAll('[data-managed-service]').length+others.length}`;
}
function renderProjects() {
  if (typeof renderCatalog === "function") renderCatalog();
  renderManagedServices();
  const data=state.projects;notice('projects-warning',state.errors.projects||data?.error);if(!data?.ready)return;$('projects-updated').textContent=time(data.sampledAt);
  const projects=(data.projects||[]).filter(p=>!managedServiceKey(p)),startedOnly=$('project-status-filter').value==='started';
  const visibleProjects=projects.filter(project=>!startedOnly||['HEALTHY','REACHABLE','UNHEALTHY'].includes(project.status));
  $('project-probe-cards').innerHTML=visibleProjects.map(p=>`<article class="panel project-card"><div class="project-top"><div class="project-name"><span class="project-symbol">${esc(p.name[0])}</span><h2>${esc(p.name)}</h2></div>${projectBadge(p.status)}</div><div class="project-url">${esc(p.url)}</div><div class="project-facts"><span>HTTP<strong>${p.httpStatus||'—'}</strong></span><span>响应<strong>${p.latency} ms</strong></span></div><div class="project-message">${esc(p.message)}</div><div class="project-links"><a href="${esc(p.url)}" target="_blank" rel="noreferrer" class="button small">打开服务 ↗</a><a href="${esc(p.url)}/swagger-ui.html" target="_blank" rel="noreferrer" class="button small">Swagger ↗</a><a href="${esc(p.url)}/actuator/health" target="_blank" rel="noreferrer" class="button small">健康检查 ↗</a>${p.name==='Lab'?'<a href="#lab" class="button small">进入实验室 →</a>':''}</div></article>`).join('')||(projects.length?`<div class="empty">${startedOnly&&projects.length?'暂无 HTTP 可达的已启动服务':'未配置项目服务'}</div>`:'');
  document.querySelectorAll('#project-probe-cards .project-card').forEach((card,i)=>{const button=document.createElement('button');button.className='button small';button.textContent='运行诊断';button.onclick=()=>showProjectDetails(visibleProjects[i]);card.querySelector('.project-links').append(button);});
  $('discovered-projects').innerHTML=`<table><thead><tr><th>主类 / JAR</th><th>PID</th><th>实际监听端口</th><th>进程启动时间</th><th>累计 CPU 时间</th></tr></thead><tbody>${(state.running||[]).map(p=>`<tr><td>${esc(p.name)}</td><td class="mono">${p.pid}</td><td class="mono">${esc(p.ports.join(', ')||'无监听端口')}</td><td>${esc(p.startTime?new Date(p.startTime).toLocaleString('zh-CN'):'—')}</td><td>${p.cpuTime} s</td></tr>`).join('')||'<tr><td colspan="5" class="empty">当前账户未发现运行中的 Kuma 项目 JVM</td></tr>'}</tbody></table>`;
  renderEnvironment();
}
function renderRuntimeProcesses(){const rows=(state.host?.processes||[]).filter(p=>/java|node|python/i.test(p.name)).sort((a,b)=>b.memory-a.memory);$('runtime-processes').innerHTML=`<table><thead><tr><th>进程</th><th>PID</th><th>CPU</th><th>内存</th><th>线程</th><th>状态</th><th>运行时间</th></tr></thead><tbody>${processTable(rows)||'<tr><td colspan="7" class="empty">未发现运行时进程</td></tr>'}</tbody></table>`;}
function showProjectDetails(project){$('resource-drawer').hidden=false;$('drawer-backdrop').hidden=false;$('drawer-kind').textContent='PROJECT DIAGNOSTICS';$('drawer-title').textContent=project.name;$('drawer-tools').replaceChildren();const select=document.createElement('select');select.setAttribute('aria-label','项目诊断端点');for(const endpoint of ['health','info','metrics','metrics/jvm.memory.used','metrics/jvm.threads.live','metrics/process.uptime','metrics/system.cpu.usage','threaddump','httpexchanges']){const option=document.createElement('option');option.value=endpoint;option.textContent=endpoint;select.append(option);}const button=document.createElement('button');button.className='button primary';button.textContent='读取诊断';const read=async()=>{button.disabled=true;$('drawer-content').textContent='正在读取项目运行信息…';try{const r=await api(`/api/projects/details?name=${encodeURIComponent(project.name)}&endpoint=${encodeURIComponent(select.value)}`);let body=r.body;try{body=JSON.stringify(JSON.parse(body),null,2);}catch{}$('drawer-content').textContent=`HTTP ${r.status||'未连接'} · ${r.url}\n${r.truncated?'响应已截断为 1 MiB\n':''}\n${body}\n\n401/403 表示需要项目授权；404 表示该端点未开放。`;}catch(e){$('drawer-content').textContent=e.message;}finally{button.disabled=false;}};button.onclick=read;select.onchange=read;$('drawer-tools').append(select,button);read();}
const presets=[];
function preset(group,name,method,path,body=''){presets.push({kind:'api',group,name,method,path,body:typeof body==='string'?body:JSON.stringify(body,null,2)});}
preset('Kafka','完整实验：生产到 offset 提交','POST','/lab/kafka/scenario',{partitions:3,messageCount:6,replicationFactor:1,message:'Hello Kafka\n观察生产、消费和 offset 提交',demonstrateRebalance:true});preset('Kafka','最近完整实验及进度','GET','/lab/kafka/experiments');preset('Kafka','集群与实际 broker 地址','GET','/lab/kafka/cluster');
preset('Kafka','查看状态','GET','/lab/kafka/status');preset('Kafka','发送测试消息','POST','/lab/kafka/send',{key:'console-demo',message:'Hello from Kuma Console'});preset('Kafka','最近消费消息','GET','/lab/kafka/messages?limit=100&direction=CONSUMED');
preset('Redis','完整读写实验','POST','/lab/redis/scenario');preset('Redis','写入字符串','POST','/lab/redis/string',{key:'console-demo',value:'hello',ttlSeconds:60});
preset('向量库','查看状态','GET','/lab/vector/status');preset('向量库','完整检索实验','POST','/lab/vector/scenario');preset('向量库','相似度检索','POST','/lab/vector/search',{query:'KumaFramework',topK:5,minScore:0});
preset('MySQL','SQL 语法目录','GET','/lab/mysql/syntax');preset('MySQL','GROUP BY','GET','/lab/mysql/group-by');preset('MySQL','窗口函数','GET','/lab/mysql/window');
preset('事务','转账与回滚实验','POST','/lab/transaction/transfer',{fromAccountId:1,toAccountId:2,amount:100,failAfterDebit:false,rollbackAfterExecution:true});
preset('Binlog','查看监听状态','GET','/lab/binlog/status');preset('Binlog','查看事件','GET','/lab/binlog/events');
preset('Spring','IOC 信息','GET','/lab/spring/ioc');preset('Spring','上下文信息','GET','/lab/spring/context');preset('Spring','完整实验','POST','/lab/spring/scenario');
preset('Java Core','类加载器','GET','/lab/javacore/classloader');preset('Java Core','Mark Word','GET','/lab/javacore/markword');preset('Java Core','HashMap 碰撞','GET','/lab/javacore/hashmap/collision');
preset('JNI','完整实验','POST','/lab/jni/scenario');preset('布隆过滤器','完整实验','POST','/lab/bloom/scenario');preset('雪花算法','完整实验','POST','/lab/snowflake/scenario');
preset('LeetCode','题目列表','GET','/lab/leetcode/problems');preset('Starter','查看模块目录','GET','/lab/starter/catalog');preset('Starter','查看探测结果','GET','/lab/starter/probes');
let selected=0;
const collapsedLabGroups=new Set();
function renderPresets(){
  const groups=LabCatalog.groups(presets,$('lab-search').value).map(group=>({...group,items:group.items.filter(({entry})=>!window.LabExplorer||LabExplorer.accepts(entry))})).filter(group=>group.items.length);
  const visible=groups.reduce((count,group)=>count+group.items.length,0);
  $('lab-catalog-count').textContent=`${visible} / ${presets.length}`;
  $('lab-total-count').textContent=presets.length;
  $('lab-api-count').textContent=presets.filter(p=>p.kind!=='learning').length;
  $('lab-learning-count').textContent=presets.filter(p=>p.kind==='learning').length;
  $('lab-presets').innerHTML=groups.map(group=>`<details class="preset-category" data-group="${esc(group.name)}" ${$('lab-search').value.trim()||!collapsedLabGroups.has(group.name)?'open':''}><summary class="preset-group"><span>${esc(group.name)}</span><span class="group-count">${group.items.length}</span></summary>`+group.items.map(({entry:p,index:i})=>{
    const learning=p.kind==='learning', tag=learning?'终端':p.method;
    return `<button class="preset ${selected===i?'active':''}" data-preset="${i}" aria-pressed="${selected===i}" title="${esc(learning?p.runtime:p.path)}"><span class="method-tag ${learning?'learning':p.method.toLowerCase()}">${esc(tag)}</span><span class="preset-label">${esc(p.name)}</span></button>`;
  }).join('')+'</details>').join('')||'<div class="empty"><strong>没有找到相关实验</strong><p>试试 Elasticsearch、Redis 或 JDK 等关键词。</p></div>';
  $('lab-presets').querySelectorAll('details').forEach(group=>group.addEventListener('toggle',()=>{if(group.isConnected&&!$('lab-search').value.trim()){if(group.open)collapsedLabGroups.delete(group.dataset.group);else collapsedLabGroups.add(group.dataset.group);}}));
  if(window.LabExplorer)LabExplorer.render(groups);
}
function showLabMode(learning){$('lab-api-workspace').hidden=learning;$('lab-learning-workspace').hidden=!learning;}
function setLabCatalogCompact(compact){document.querySelector('.lab-catalog').classList.toggle('compact',compact);$('lab-presets').hidden=compact;$('toggle-lab-catalog').textContent=compact?'浏览目录':'收起目录';$('toggle-lab-catalog').setAttribute('aria-expanded',String(!compact));}
async function selectPreset(index){
  const p=presets[index];if(!p)return;selected=index;const learning=p.kind==='learning';showLabMode(learning);renderPresets();
  window.dispatchEvent(new CustomEvent('lab:selected',{detail:p}));
  if(window.matchMedia('(max-width:850px)').matches)setLabCatalogCompact(true);
  if(!learning){$('lab-request-title').textContent=`${p.group} · ${p.name}`;$('lab-method').value=p.method;$('lab-path').value=p.path;$('lab-body').value=typeof p.body==='string'?p.body:JSON.stringify(p.body,null,2);notice('lab-request-error','');return;}
  $('lab-learning-title').textContent=p.name;$('lab-learning-description').textContent=p.description;
  $('lab-learning-runtime').textContent=p.runtime;$('lab-learning-command').textContent=p.commands;
  $('lab-learning-topics').innerHTML=p.topics.map(topic=>`<span class="status">${esc(topic)}</span>`).join('');
  const uiLinks=LabCatalog.uiLinks(p);$('lab-learning-links').hidden=!uiLinks.length;
  $('lab-learning-links').innerHTML=uiLinks.map(link=>`<p><a class="button small" href="${esc(link.url)}" target="_blank" rel="noopener noreferrer">${esc(link.name)} ↗</a> ${esc(link.location)}</p>`).join('');
  $('lab-learning-expected').innerHTML=p.expected.map(text=>`<li>${esc(text)}</li>`).join('');
  $('lab-learning-main').textContent=p.mainClass?`${p.mainClass}${p.mainArgs?` · 参数：${p.mainArgs}`:''}`:'脚本 / 源文件入口';
  $('lab-learning-sources').innerHTML=p.sources.map(source=>`<li><code>${esc(source)}</code></li>`).join('');
  $('copy-lab-command').textContent='复制命令';notice('lab-learning-error','');$('lab-learning-guide').textContent='正在加载实验说明…';
  try{const response=await fetch(p.doc);if(!response.ok)throw Error(`HTTP ${response.status}`);const guide=await response.text();if(selected===index)$('lab-learning-guide').innerHTML=GuideFormat.render(guide);}
  catch(e){if(selected===index)$('lab-learning-guide').textContent='说明加载失败：'+e.message;}
}
$('copy-lab-command').onclick=async()=>{try{await navigator.clipboard.writeText($('lab-learning-command').textContent);$('copy-lab-command').textContent='已复制';notice('lab-learning-error','');}catch{notice('lab-learning-error','复制失败，请手动选择运行命令并复制。');}};
$('lab-presets').onclick=e=>{const button=e.target.closest('[data-preset]');if(button)selectPreset(Number(button.dataset.preset));};$('lab-search').oninput=renderPresets;selectPreset(0);
$('toggle-lab-catalog').onclick=()=>setLabCatalogCompact(!document.querySelector('.lab-catalog').classList.contains('compact'));
const labNarrowScreen=window.matchMedia('(max-width:850px)');setLabCatalogCompact(true);labNarrowScreen.addEventListener('change',event=>{if(event.matches)setLabCatalogCompact(true);});
Promise.allSettled([api('/lab-catalog.json'),api('/lab-learning.json')]).then(results=>{
  const failures=[];results.forEach((result,index)=>{if(result.status==='fulfilled')LabCatalog.merge(presets,result.value);else failures.push(`${index?'终端':'接口'}目录加载失败：${result.reason.message}`);});
  renderPresets();if(selected>=0&&presets[selected]?.kind!=='learning')$('lab-request-title').textContent=`${presets[selected].group} · ${presets[selected].name}`;
  $('lab-discovery-status').textContent=failures.length?failures.join('；'):`已加载 ${presets.length} 个实验，可按知识点浏览或搜索。选择实验后查看运行方式与操作说明。`;
});
let requestHistory=[];try{requestHistory=JSON.parse(localStorage.getItem('kuma-console-history')||'[]');if(!Array.isArray(requestHistory))requestHistory=[];}catch{}
function labResponseTone(status){
  const code=Number(status);
  return code>=200&&code<400?'ok':code>=400&&code<500?'warn':'bad';
}
function renderHistory(){
  $('clear-history').disabled=!requestHistory.length;
  $('lab-history').classList.toggle('empty',!requestHistory.length);
  $('lab-history').innerHTML=requestHistory.map((r,i)=>`<button class="history-row" data-history="${i}"><span>${esc(r.method)}</span><span class="path">${esc(r.path)}</span>${badge(r.status||'失败',labResponseTone(r.status))}<span>${esc(r.duration)} ms</span><span>${esc(r.time)}</span></button>`).join('')||'暂无请求记录';
}
function saveHistory(){try{localStorage.setItem('kuma-console-history',JSON.stringify(requestHistory));}catch{}renderHistory();}
$('clear-history').onclick=()=>{requestHistory=[];saveHistory();};$('lab-history').onclick=e=>{const row=e.target.closest('[data-history]');if(!row)return;const r=requestHistory[Number(row.dataset.history)];showLabMode(false);selected=-1;renderPresets();$('lab-method').value=r.method;$('lab-path').value=r.path;$('lab-body').value='';$('lab-request-title').textContent='历史请求 · 请重新填写正文';};renderHistory();
let lastLabResponse = null;
function renderLabResponse() {
  if (lastLabResponse !== null) $('lab-response').textContent = formatResponse(lastLabResponse, $('response-view').value === 'multiline') || '(空响应)';
}
$('response-view').onchange=renderLabResponse;
$('lab-send').onclick=async()=>{
  const button=$('lab-send'),meta=$('lab-response-meta');notice('lab-request-error','');const method=$('lab-method').value,path=$('lab-path').value.trim(),body=$('lab-body').value.trim();
  try {if(body)JSON.parse(body);if(path.includes('{')||path.includes('}'))throw Error('请先把路径中的 {参数} 替换为实际值。');}catch(e){notice('lab-request-error',`请求未发送：${e.message}`);return;}
  button.disabled=true;button.textContent='请求中…';delete meta.dataset.state;meta.textContent='正在等待 Lab 响应…';
  try {
    const r=await api('/api/lab/request',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({method,path,body:method==='GET'?'':body,authorization:$('lab-auth').value})});
    lastLabResponse=r.body;renderLabResponse();
    meta.dataset.state=labResponseTone(r.status);
    meta.textContent=`HTTP ${r.status||'连接失败'} · ${r.duration} ms · ${time(Date.now())}${r.truncated?' · 响应超过 1 MiB，已截断':''}`;
    requestHistory.unshift({method,path,status:r.status,duration:r.duration,time:time(Date.now())});
    requestHistory=requestHistory.slice(0,20);saveHistory();
  }catch(e){notice('lab-request-error',e.message);meta.dataset.state='bad';meta.textContent='请求失败';}
  finally{button.disabled=false;button.textContent='发送请求 ↗';}
};
$('copy-response').onclick=async()=>{try{await navigator.clipboard.writeText(lastLabResponse ?? $('lab-response').textContent);$('copy-response').textContent='已复制';setTimeout(()=>$('copy-response').textContent='复制原始响应',1500);}catch{$('copy-response').textContent='复制失败';}};
let labControlBusy=false, labPollBusy=false;
function renderLabProcess(data){
  const labels={STOPPED:'已停止',BUILDING:'构建中',STARTING:'启动中',RUNNING:'运行中',STOPPING:'停止中',FAILED:'失败',EXTERNAL:'端口已占用'};
  $('lab-process-state').textContent=labels[data.state]||data.state;
  $('lab-process-state').className='status '+(data.state==='RUNNING'?'ok':data.state==='FAILED'?'bad':'');
  $('lab-process-message').textContent=data.message+(data.pid?` · PID ${data.pid}`:'');
  $('lab-start').disabled=labControlBusy||!data.canStart;$('lab-stop').disabled=labControlBusy||!data.canStop;
  document.querySelector('[data-managed-service="lab"]').dataset.running=String(['RUNNING','EXTERNAL'].includes(data.state));
  renderManagedServices();
}
async function pollLabProcess(){
  if(labPollBusy||labControlBusy)return;labPollBusy=true;
  try{renderLabProcess(await api('/api/lab/process'));notice('lab-process-error','');}
  catch(e){$('lab-start').disabled=true;$('lab-stop').disabled=true;notice('lab-process-error',e.message);}
  finally{labPollBusy=false;}
}
async function controlLab(action){
  if(labControlBusy)return;labControlBusy=true;$('lab-start').disabled=true;$('lab-stop').disabled=true;
  try{await api('/api/lab/process/'+action,{method:'POST'});notice('lab-process-error','');}
  catch(e){notice('lab-process-error',e.message);}
  finally{labControlBusy=false;await pollLabProcess();}
}
$('lab-start').onclick=()=>controlLab('start');$('lab-stop').onclick=()=>controlLab('stop');
$('lab-logs').onclick=async()=>{
  const button=$('lab-logs'),output=$('lab-process-log');
  if(!output.hidden){output.hidden=true;button.textContent='查看日志';button.setAttribute('aria-expanded','false');return;}
  button.disabled=true;
  try{const data=await api('/api/lab/process/logs');output.textContent=data.body;output.hidden=false;button.textContent='收起日志';button.setAttribute('aria-expanded','true');}
  catch(e){notice('lab-process-error',e.message);}
  finally{button.disabled=false;}
};
function isLabServiceViewActive(){return state.page==='projects'&&state.servicesTab==='projects';}
window.addEventListener('hashchange',()=>{if(isLabServiceViewActive())pollLabProcess();});
setInterval(()=>{if(!document.hidden&&isLabServiceViewActive())pollLabProcess();},2000);pollLabProcess();
function sampleValue(schema,schemas,depth=0){if(!schema||depth>4)return null;if(schema.$ref)return sampleValue(schemas[schema.$ref.split('/').pop()],schemas,depth+1);if(schema.example!==undefined)return schema.example;if(schema.default!==undefined)return schema.default;if(schema.enum)return schema.enum[0];if(schema.type==='object'||schema.properties)return Object.fromEntries(Object.entries(schema.properties||{}).map(([k,v])=>[k,sampleValue(v,schemas,depth+1)]));if(schema.type==='array')return [sampleValue(schema.items,schemas,depth+1)];if(schema.type==='boolean')return false;if(schema.type==='integer'||schema.type==='number')return 1;return '';}
$('discover-lab').onclick=async()=>{
  const button=$('discover-lab'),status=$('lab-discovery-status');
  button.disabled=true;button.textContent='同步中…';button.setAttribute('aria-busy','true');
  status.dataset.state='loading';status.textContent='正在读取 Lab 接口定义…';
  try{
    const r=await api('/api/lab/request',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({method:'GET',path:'/v3/api-docs',authorization:$('lab-auth').value})});
    if(r.status!==200)throw Error(`Lab OpenAPI 返回 ${r.status||'连接失败'}`);
    if(r.truncated)throw Error('接口定义过大，响应已截断');
    const doc=JSON.parse(r.body),incoming=[];
    if(!doc?.paths||typeof doc.paths!=='object'||Array.isArray(doc.paths))throw Error('接口定义缺少有效的 paths');
    for(const [path,methods] of Object.entries(doc.paths)){
      if(!path.startsWith('/lab/')||!methods||typeof methods!=='object')continue;
      for(const [method,op] of Object.entries(methods)){
        if(!['get','post','put','delete','patch'].includes(method)||!op||typeof op!=='object')continue;
        const schema=op.requestBody?.content?.['application/json']?.schema;
        const body=schema?sampleValue(schema,doc.components?.schemas||{}):'';
        incoming.push({kind:'api',group:op.tags?.[0]||'其他实验',name:op.summary||path,method:method.toUpperCase(),path,body:typeof body==='string'?body:JSON.stringify(body,null,2)});
      }
    }
    if(!incoming.length)throw Error('未发现可同步的 Lab 实验接口');
    const count=LabCatalog.merge(presets,incoming);renderPresets();
    if(selected>=0&&presets[selected]?.kind!=='learning')$('lab-request-title').textContent=`${presets[selected].group} · ${presets[selected].name}`;
    status.dataset.state='success';status.textContent=`已同步 ${incoming.length} 个接口（新增 ${count} 个），终端实验目录保留。示例 JSON 请按实际业务填写。`;
  }catch(e){status.dataset.state='error';status.textContent='同步失败：'+e.message+'。请确认 Lab 已启动；内置实验仍可浏览。';}
  finally{button.disabled=false;button.textContent='同步接口';button.removeAttribute('aria-busy');}
};
async function refreshDashboard(){
  const keys=['host','cluster','projects','remote'];
  const now=Date.now();
  if(!state.networkAt||now-state.networkAt>30000){keys.push('network');state.networkAt=now;}
  if(!state.runningAt||now-state.runningAt>10000){keys.push('running');state.runningAt=now;}
  const results=await Promise.allSettled(keys.map(async key=>{
    state[key]=await api(key==='running'?'/api/projects/running':key==='network'?'/api/host/network':'/api/'+key);
    delete state.errors[key];
  }));
  results.forEach((result,index)=>{
    if(result.status==='rejected')state.errors[keys[index]]=result.reason.message;
  });
  renderHost();renderNetwork();renderCluster();renderProjects();renderServer();
  const connectionState=state.errors.host?'offline':Object.keys(state.errors).length?'degraded':'connected';
  const connection=$('connection');
  if(connection.dataset.state!==connectionState){
    connection.dataset.state=connectionState;
    $('connection-text').textContent={offline:'本机连接异常',degraded:'部分连接异常',connected:'本机已连接'}[connectionState];
  }
}

let refreshRequest;
function refresh(){
  if(!refreshRequest){
    refreshRequest=refreshDashboard().finally(()=>{refreshRequest=null;});
  }
  return refreshRequest;
}

$('refresh').onclick=async event=>{
  const button=event.currentTarget;
  button.disabled=true;
  button.setAttribute('aria-busy','true');
  try{await refresh();}
  finally{
    button.disabled=false;
    button.removeAttribute('aria-busy');
  }
};
$('pause').onclick=()=>{
  state.paused=!state.paused;
  const button=$('pause');
  button.dataset.paused=String(state.paused);
  button.textContent=state.paused?'恢复刷新':'暂停刷新';
  $('footer-status').textContent=state.paused?'面板刷新已暂停 · 后台仍在采样':'本机 2s / 项目 10s / 集群与服务器 15s';
  if(!state.paused)refresh();
};
setInterval(()=>{$('clock').textContent=new Date().toLocaleString('zh-CN',{hour12:false});},1000);setInterval(()=>{if(!state.paused&&!document.hidden)refresh();},2000);document.addEventListener('visibilitychange',()=>{if(!document.hidden&&!state.paused)refresh();});refresh();
