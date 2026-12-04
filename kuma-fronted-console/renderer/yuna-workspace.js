'use strict';
(() => {
  const pages={
    overview:{title:'本机概览'},
    server:{title:'服务器与 WSL',thumbnail:'overview/server.webp',scene:'overview/server-observatory.webp',size:[1440,720],art:'星空下的蓝色机房与观测望远镜'},
    projects:{title:'项目与组件',thumbnail:'overview/projects.webp',scene:'overview/projects-observatory.webp',size:[1440,576],art:'晨光中的青绿色模块和项目蓝图'},
    lab:{title:'Lab 实验室',description:'搜索、收藏和运行接口与终端实验。',thumbnail:'overview/lab.webp',scene:'overview/lab-observatory.webp',size:[1440,576],art:'暮色中的金色玻璃棱镜、烧瓶与光谱'},
    settings:{title:'Console 配置',scene:'settings-v1.png',art:'Yuna 在工作台前调整齿轮与滑块组成的悬浮配置面板'}
  };
  const localCluster={scene:'cluster.png',art:'银白发少女观察相互连接的集群立方体'};
  const artworkRoot='/assets/yuna/';
  function createArtwork({scene,size=[1536,1024],art}){
    const artwork=new Image(...size);
    artwork.className='workspace-hero-art';
    artwork.classList.toggle('workspace-hero-panorama',scene.endsWith('.webp'));
    artwork.alt=art;
    artwork.decoding='async';
    artwork.src=artworkRoot+scene;
    return artwork;
  }
  for(const [id,config] of Object.entries(pages)){
    const page=document.getElementById(id);if(!page)continue;
    const nav=document.querySelector(`nav a[data-page="${id}"]`);
    if(nav){
      nav.title=config.title;
      const icon=nav.querySelector('.nav-icon');
      const image=document.createElement('img');image.src=artworkRoot+(config.thumbnail||`${id}.png`);image.alt='';image.width=40;image.height=40;image.decoding='async';
      icon.replaceChildren(image);icon.classList.add('workspace-nav-art');
    }
    if(id==='overview')continue;
    const old=page.querySelector(':scope > .page-heading');
    const hero=document.createElement('div');hero.className='workspace-hero';hero.dataset.workspace=id;
    const artwork=createArtwork(config);
    const copy=document.createElement('div');copy.className='workspace-hero-copy';
    let actions;
    if(old){
      for(const child of [...old.children]){
        if(child.classList.contains('controls')){actions=child;actions.classList.add('workspace-page-actions');}
        else copy.append(child);
      }
    }else{
      const title=document.createElement('h1');title.textContent=config.title;
      const description=document.createElement('p');description.className='workspace-description';description.textContent=config.description;copy.append(title,description);
    }
    hero.append(artwork,copy);
    if(old)old.replaceWith(hero);else page.prepend(hero);
    if(actions)hero.after(actions);
  }
  const preparedArtwork=new Map();
  function rememberArtwork(scene,image){
    if(!preparedArtwork.has(scene)){
      preparedArtwork.set(scene,image.decode().then(()=>image).catch(()=>{preparedArtwork.delete(scene);return null;}));
    }
  }
  const serverHero=document.querySelector('#server .workspace-hero');
  if(!serverHero)return;
  rememberArtwork(pages.server.scene,serverHero.querySelector('.workspace-hero-art'));
  rememberArtwork(localCluster.scene,createArtwork(localCluster));
  function updateWorkspaceArt(){
    const config=state.infrastructureTab==='wsl'?localCluster:pages.server;
    const {scene}=config;
    serverHero.dataset.artScene=scene;
    if(serverHero.querySelector('.workspace-hero-art').getAttribute('src')===artworkRoot+scene)return;
    if(!preparedArtwork.has(scene))rememberArtwork(scene,createArtwork(config));
    // Retain the current image until its replacement can be painted immediately.
    preparedArtwork.get(scene).then(prepared=>{
      if(!prepared||serverHero.dataset.artScene!==scene)return;
      const current=serverHero.querySelector('.workspace-hero-art');
      if(current!==prepared)current.replaceWith(prepared);
    });
  }
  window.addEventListener('hashchange',updateWorkspaceArt);updateWorkspaceArt();
})();
