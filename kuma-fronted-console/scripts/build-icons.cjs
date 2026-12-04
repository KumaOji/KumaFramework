// Rasterize the shared Console mark for Electron and Windows shortcuts.
const {app,BrowserWindow,nativeImage}=require('electron');
const fs=require('node:fs/promises');
const path=require('node:path');
const assets=path.resolve(__dirname,'../renderer/assets');
app.setPath('userData',path.resolve(__dirname,'../build/icon-profile'));
app.commandLine.appendSwitch('disable-gpu');
app.on('window-all-closed',()=>{});
async function rasterizeMark() {
  const svg=await fs.readFile(path.join(assets,'kuma-console.svg'));
  const url='data:image/svg+xml;base64,'+svg.toString('base64');
  const window=new BrowserWindow({show:false,webPreferences:{sandbox:true}});
  try {
    await window.loadURL('data:text/html,<meta charset=utf-8>');
    const png=await window.webContents.executeJavaScript(`(async()=>{
      const mark=new Image();
      mark.src=${JSON.stringify(url)};
      await mark.decode();
      if(mark.naturalWidth!==mark.naturalHeight)throw Error('Console mark must be square.');
      const canvas=document.createElement('canvas');
      canvas.width=canvas.height=256;
      canvas.getContext('2d').drawImage(mark,0,0,256,256);
      return canvas.toDataURL('image/png');
    })()`);
    const image=nativeImage.createFromDataURL(png);
    if(image.isEmpty())throw Error('Console mark could not be rasterized.');
    return image;
  } finally {
    window.destroy();
  }
}
app.whenReady().then(async()=>{
  const image=await rasterizeMark();
  await fs.writeFile(path.join(assets,'kuma-console.png'),image.toPNG());
  const sizes=[16,24,32,48,64,128,256];
  const frames=sizes.map(size=>image.resize({width:size,height:size,quality:'best'}).toPNG());
  const directory=Buffer.alloc(6+16*sizes.length);directory.writeUInt16LE(1,2);directory.writeUInt16LE(sizes.length,4);
  let offset=directory.length;
  sizes.forEach((size,index)=>{
    const entry=6+16*index;
    directory[entry]=directory[entry+1]=size===256?0:size;
    directory.writeUInt16LE(1,entry+4);directory.writeUInt16LE(32,entry+6);
    directory.writeUInt32LE(frames[index].length,entry+8);directory.writeUInt32LE(offset,entry+12);offset+=frames[index].length;
  });
  await fs.writeFile(path.join(assets,'kuma-console.ico'),Buffer.concat([directory,...frames]));
  if(nativeImage.createFromPath(path.join(assets,'kuma-console.ico')).isEmpty())throw Error('Generated Windows icon could not be loaded.');
  console.log('Generated Console PNG and seven-size Windows ICO.');app.quit();
}).catch(error=>{console.error(error);app.exit(1);});
