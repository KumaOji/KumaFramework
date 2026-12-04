const {contextBridge,ipcRenderer}=require('electron');
contextBridge.exposeInMainWorld('kumaOverview',Object.freeze({
  expand:value=>ipcRenderer.invoke('overview-float:expand',value),
  restore:()=>ipcRenderer.invoke('overview-float:restore'),
  quit:()=>ipcRenderer.invoke('overview-float:quit'),
  host:()=>ipcRenderer.invoke('overview-float:host'),
  trimMemory:()=>ipcRenderer.invoke('overview-float:trim-memory'),
  services:()=>ipcRenderer.invoke('overview-float:services'),
  stopServices:ids=>ipcRenderer.invoke('overview-float:stop-services',ids),
  drag:phase=>ipcRenderer.invoke('overview-float:drag',phase),
  onState:listener=>ipcRenderer.on('overview-float:state',(_event,state)=>listener(state))
}));
