// Seven independent clipped pieces preserve the reviewed reference without stretching anatomy.
// Android and this proof consume the same local source texture, polygons and rest placements.
const base = '../../../android/app/src/main/res/drawable-nodpi/';
const load = file => new Promise((resolve,reject) => {const image=new Image();image.onload=()=>resolve(image);image.onerror=()=>reject(new Error(file));image.src=base+file;});
const svg = name => `<svg aria-hidden="true"><use href="#${name}"/></svg>`;
const cards = [
 {name:'Corte Solar',rank:'Bronze',metal:'bronze',role:'attack',icon:'sword',type:'Ataque',image:'art_corte_solar.png',text:'10 de dano'},
 {name:'Investida Rubra',rank:'Prata',metal:'silver',role:'attack',icon:'sword',type:'Ataque',image:'art_rhen_provisorio.png',text:'12 de dano · 8 de Guarda'},
 {name:'Postura do Leão',rank:'Ouro',metal:'gold',role:'defense',icon:'shield',type:'Defesa',image:'art_rhen_provisorio.png',text:'Provocar · redução de 35% · contra-ataque 14 · imunidade a efeitos negativos'},
 {name:'Corte Solar',rank:'Prata',metal:'silver',role:'attack',icon:'sword',type:'Ataque',image:'art_corte_solar.png',text:'16 de dano · Chamuscar 1'},
 {name:'Ponte Flamejante',rank:'Bronze',metal:'bronze',role:'bridge',icon:'link',type:'Ponte',image:'art_ponte_flamejante.png',text:'9 de dano · pode enviar'},
 {name:'Investida Rubra',rank:'Bronze',metal:'bronze',role:'attack',icon:'sword',type:'Ataque',image:'art_rhen_provisorio.png',text:'8 de dano · 4 de Guarda'}
];
const hand=document.getElementById('hand');
const rotations=[-3,-2,-1,1,2,3], offsets=[12,4,0,0,4,12];
cards.forEach((card,i)=>{
 const button=document.createElement('button');button.className=`card ${card.metal}`;button.style.cssText=`--i:${i};--r:${rotations[i]}deg;--dy:${offsets[i]}px`;
 button.setAttribute('aria-label',`${card.name}, ${card.type}, ${card.rank}`);
 button.innerHTML=`<div class="card-inner"><img class="card-art" src="${base+card.image}" alt=""><img class="painted-frame" src="${base}ui_solvarra_card_frame.png" alt=""><div class="card-title">${card.name}</div></div><span class="role ${card.role}">${svg(card.icon)}</span>`;
 button.addEventListener('click',()=>{
   document.querySelectorAll('.card.selected').forEach(c=>c.classList.remove('selected'));button.classList.add('selected');
   document.getElementById('card-detail').innerHTML=`<h2>${card.name}</h2><span class="rank-label">${card.rank} · ${card.type}</span><div class="panel-card"><img src="${base+card.image}" alt=""><p>${card.text}</p></div><p>Valores base</p>`;
   document.getElementById('card-shade').classList.add('open');
 });hand.appendChild(button);
});
let toastTimer;
function notify(text){const toast=document.getElementById('toast');toast.textContent=text;toast.classList.add('show');clearTimeout(toastTimer);toastTimer=setTimeout(()=>toast.classList.remove('show'),3500);}
document.getElementById('menu').addEventListener('click',()=>document.getElementById('menu-shade').classList.add('open'));
document.querySelectorAll('.shade').forEach(shade=>{shade.querySelector('.close').addEventListener('click',()=>shade.classList.remove('open'));shade.addEventListener('click',e=>{if(e.target===shade)shade.classList.remove('open');});});
document.querySelectorAll('[data-note]').forEach(button=>button.addEventListener('click',()=>notify(button.dataset.note)));
document.getElementById('plan').addEventListener('click',()=>notify('Nenhuma ação preparada. O movimento grátis fica no menu.'));
document.getElementById('confirm').addEventListener('click',()=>notify('Prévia visual: o turno não é executado nesta tela.'));
document.querySelector('.ultimate').addEventListener('click',()=>notify('Sol Absoluto · disponível ao completar 8 Centelhas.'));
document.addEventListener('keydown',e=>{if(e.key==='Escape')document.querySelectorAll('.shade.open').forEach(s=>s.classList.remove('open'));});

function path(ctx,points){ctx.beginPath();points.forEach(([x,y],i)=>i?ctx.lineTo(x,y):ctx.moveTo(x,y));ctx.closePath();}
function drawRig(ctx,source,x,y,width){
 const definition=window.ECO_WOLF_REST,scale=width/definition.width;ctx.save();ctx.translate(x,y);ctx.scale(scale,scale);
 for(const part of definition.parts){if(part.footX==null)continue;
   ctx.save();ctx.translate(part.footX,part.footY-3);ctx.scale(part.shadowWidth,14);
   const shadow=ctx.createRadialGradient(0,0,0,0,0,1);shadow.addColorStop(0,'rgba(8,12,15,.69)');shadow.addColorStop(.6,'rgba(8,12,15,.31)');shadow.addColorStop(1,'rgba(8,12,15,0)');ctx.fillStyle=shadow;ctx.beginPath();ctx.arc(0,0,1,0,Math.PI*2);ctx.fill();ctx.restore();
 }
 for(const part of definition.parts){ctx.save();ctx.translate(part.dx,part.dy);path(ctx,definition.contour);ctx.clip();path(ctx,part.polygon);ctx.clip();ctx.drawImage(source,0,0);ctx.restore();}
 ctx.restore();
}
async function render(){
 const [background,atlas,ilsa,button,slate]=await Promise.all([load('bg_vila_combat.jpg'),load('eco_wolf_rig_source.png'),load('art_ilsa_source.jpg'),load('ui_solvarra_button.png'),load('ui_solvarra_slate.png')]);
 const canvas=document.getElementById('arena'),ctx=canvas.getContext('2d');ctx.scale(2,2);ctx.fillStyle='#172b37';ctx.fillRect(0,0,432,600);
 // Reframe the existing tall painting: the lower street, not the tower, sits beneath the feet.
 const bgWidth=475,bgHeight=background.height*bgWidth/background.width;ctx.drawImage(background,(432-bgWidth)/2,-240,bgWidth,bgHeight);
 ctx.fillStyle='rgba(27,48,61,.09)';ctx.fillRect(0,0,432,600);
 drawRig(ctx,atlas,180,232,250);
 drawRig(ctx,atlas,-15,268,280);
 applyMaterials(button,slate);
 const portrait=document.createElement('canvas');portrait.width=125;portrait.height=150;portrait.getContext('2d').drawImage(ilsa,510,615,125,150,0,0,125,150);document.getElementById('ilsa-portrait').src=portrait.toDataURL();
 document.documentElement.dataset.ready='true';
}
render().catch(error=>{console.error(error);document.documentElement.dataset.error=error.message;});

function material(image,width,height,button=false){
 const canvas=document.createElement('canvas');canvas.width=width*2;canvas.height=height*2;
 const ctx=canvas.getContext('2d');ctx.scale(2,2);
 const top=Math.round(image.height*(button?.13:.04)),bottom=Math.round(image.height*(button?.83:.93)),side=Math.round(image.width*(button?.20:.14)),cap=Math.round((bottom-top)*.21);
 const cx=Math.min(button?24:13,width/3),cy=Math.min(button?12:13,height/3);
 const sx=[0,side,image.width-side,image.width],sy=[top,top+cap,bottom-cap,bottom],dx=[0,cx,width-cx,width],dy=[0,cy,height-cy,height];
 for(let r=0;r<3;r++)for(let c=0;c<3;c++)ctx.drawImage(image,sx[c],sy[r],sx[c+1]-sx[c],sy[r+1]-sy[r],dx[c],dy[r],dx[c+1]-dx[c],dy[r+1]-dy[r]);
 return canvas.toDataURL();
}
function applyMaterials(button,slate){
 for(const [selector,image,isButton] of [['.confirm',button,true],['.ultimate',slate,false],['.menu-button',slate,false],['.panel',slate,false]]){
   document.querySelectorAll(selector).forEach(el=>{const width=el.offsetWidth||350,height=el.offsetHeight||400;el.style.backgroundImage=`url(${material(image,width,height,isButton)})`;el.style.backgroundSize='100% 100%';});
 }
}
