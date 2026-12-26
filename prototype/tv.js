'use strict';
const $=s=>document.querySelector(s);
const screenView=$('#screen');
const themes=['Alpine','Grid','Spotlight'];
const data=[
  ['Netflix','netflix','#21191e','#09080b','#a41129','NETFLIX'],
  ['Prime Video','prime','#20aaf8','#064bbb','#1451ac','prime video<svg viewBox="0 0 80 23"><path d="M3 3Q35 25 72 5M61 3Q70 0 77 3L73 14" fill="none" stroke="white" stroke-width="4" stroke-linecap="round"/></svg>'],
  ['Disney+','disney','#095869','#011323','#008b9e','Disney+<svg viewBox="0 0 100 24"><path d="M1 22Q56 -18 94 20" fill="none" stroke="#bcfffb" stroke-width="2.5"/></svg>'],
  ['YouTube','youtube','#fff','#f0f1f4','#992239','<svg viewBox="0 0 40 28"><rect width="40" height="28" rx="8" fill="#ff0026"/><path d="M16 7L28 14L16 21Z" fill="#fff"/></svg>YouTube'],
  ['Nintendo Switch','switch','#f3373c','#c70822','#c32937','<svg viewBox="0 0 36 36"><path d="M15 2H11Q2 2 2 12V24Q2 34 11 34H15Z" fill="none" stroke="white" stroke-width="3"/><circle cx="9" cy="11" r="3" fill="white"/><path fill="white" fill-rule="evenodd" d="M20 1H24Q35 1 35 12V24Q35 35 24 35H20Z M24 21a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0-7 0"/></svg>Nintendo Switch'],
  ['Gaming PC','pc','#475775','#1b2541','#5653aa','<svg viewBox="0 0 42 36" fill="none" stroke="white" stroke-width="2.6" stroke-linecap="round"><rect x="2" y="2" width="38" height="24" rx="3"/><path d="M21 26V33M12 33H30M7 19L15 10M14 20L23 10" /></svg>Gaming PC']
];
const icons=[
  '<rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/>',
  '<path d="M6 3H18V12L15 15H9L6 12ZM9 6V9M12 6V9M15 6V9M12 15V21"/>',
  '<path d="M10 2H14L15 5L18 6L21 6L23 10L20 12L20 14L22 17L19 20L16 19L14 20L13 22L9 22L8 19L5 18L3 18L1 14L4 12L4 10L2 7L5 4L8 5Z"/><circle cx="12" cy="12" r="3.5"/>'
];
const tools=['All apps','Inputs','Settings'];
const grid=(n,m)=>((n%m)+m)%m;
let theme=0, pos=0, last=0, stack=[];
function make(node,name,markup,handler) {
  const b=document.createElement('button');
  b.innerHTML=markup;
  b.setAttribute('aria-label',name);
  b.onclick=handler;
  node.append(b);
  return b;
}
function setTheme(n){
  theme=n;
  screenView.dataset.theme=String(n);
  [...$('#layouts').children].forEach((b,i)=>b.setAttribute('aria-pressed',i===n));
  stack=[];show();
}
themes.forEach((name,i)=>make($('#layouts'),name,(i+1)+'　'+name,()=>setTheme(i)));
data.forEach(([name,cls,light,dark,glow,mark],i)=>{
  const b=make($('#favorites'),name,'<span class="mark">'+mark+'</span>',()=>{pos=i;last=i;openTarget(name,i>3)});
  b.className='tile '+cls;
  b.style.setProperty('--light',light);b.style.setProperty('--dark',dark);
});
tools.forEach((label,i)=>{
  const b=make($('#tools'),label,'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-linejoin="round" stroke-width="1.8">'+icons[i]+'</svg>'+label,()=>{pos=i+6;menu(i)});
  b.className='control';
});
const homeButtons=[...document.querySelectorAll('nav button')];
function paint() {
  const t=stack.at(-1);
  const btns=t?[...$('#choices').children]:homeButtons;
  const focus=t?t.index:pos;
  [...document.querySelectorAll('main button')].forEach(b=>{b.classList.remove('active');b.tabIndex=-1});
  btns[focus].classList.add('active');
  btns[focus].tabIndex=0;
  btns[focus].focus({preventScroll:true});
  if(pos<6)last=pos;
  const [name,cls,,,glow,mark]=data[last];
  $('#featureMark').className=cls;
  $('#featureMark').innerHTML='<span class="mark">'+mark+'</span>';
  screenView.style.setProperty('--glow',glow);
  $('h1').textContent=name;
  $('#kind').textContent=last>=4?'HDMI input':'Streaming app';
}
function show(){
  const t=stack.at(-1);
  $('#shade').hidden=!t;
  $('#home').inert=!!t;
  $('#choices').replaceChildren();
  if(t){
    $('#title').textContent=t.title;$('#summary').textContent=t.text;
    $('#choices').className=t.cols===2?'grid':'';
    t.items.forEach(([name,act],i)=>make($('#choices'),name,name,()=>{t.index=i;act()}));
  }
  paint();
}
function dialog(title,text,items,cols=1){stack.push({title,text,items,cols,index:0});show()}
function back(){
  if(stack.length)stack.pop();
  else if(pos>=6)pos=last;
  else pos=0;
  show();
}
function openTarget(name,input){
  dialog(name,input?'Simulated HDMI handoff. Assign the physical port on the TV.':'Simulated app launch. On the TV this shortcut opens the installed app.',[['Back',back]]);
}
function menu(i) {
  if(i===2)dialog('Settings','Choose a design to preview.',[
    ...themes.map((name,j)=>[name,()=>setTheme(j)]),
    ['TV settings',()=>dialog('TV settings','The TV handles picture, sound and network controls.',[['Back',back]])],
    ['Back',back]]);
  else {
    let list=i===0?[...data.slice(0,4).map(a=>a[0]),'Apple TV','Plex','Spotify','Appstore']:['Nintendo Switch','Gaming PC','HDMI 3','HDMI 4'];
    dialog(i?'Inputs':'All apps',i?'Example inputs. No ports have been assigned.':'Sample catalog for keyboard testing.',[...list.map(n=>[n,()=>openTarget(n,!!i)]),['Back',back]],2);
  }
}
function move(x,y){
  const t=stack.at(-1);
  if(t){
    const count=t.items.length;
    const c=t.index%t.cols;
    if(x&&c+x>=0&&c+x<t.cols&&t.index+x<count)t.index+=x;
    if(y<0&&t.index>=t.cols)t.index-=t.cols;
    if(y>0&&t.index-c+t.cols<count)t.index=Math.min(t.index+t.cols,count-1);
  }else if(pos>=6){
    if(x)pos=6+grid(pos-6+x,3);
    if(y<0)pos=last;
  }else if(theme===1){
    if(x)pos=grid(pos+x,6);
    if(y>0)pos+=3;
    if(y<0&&pos>2)pos-=3;
  }else{
    if(x)pos=grid(pos+x,6);
    if(y>0)pos=6+Math.floor(pos/2);
  }
  paint();
}
document.addEventListener('keydown',event=>{
  let key=event.key;
  if(event.metaKey||event.ctrlKey||event.altKey)return;
  const arrows={ArrowLeft:[-1,0],ArrowRight:[1,0],ArrowUp:[0,-1],ArrowDown:[0,1]};
  if(arrows[key])move(...arrows[key]);
  else if(['Escape','Backspace'].includes(key))back();
  else if(['1','2','3'].includes(key))setTheme(Number(key)-1);
  else if(key==='Enter'||key===' '){
    if(!event.repeat)(document.activeElement.closest('footer')?document.activeElement:$('button.active')).click();
  }else return;
  event.preventDefault();
});
$('#full').onclick=async()=>{
  try{await screenView.requestFullscreen()}catch{$('#full').textContent='Use F11'}
  paint();
};
function tick(){
  const now=new Date();
  $('#date').textContent=now.toLocaleDateString('en-US',{weekday:'long',month:'short',day:'numeric'});
  $('time').textContent=now.toLocaleTimeString('en-US',{hour:'numeric',minute:'2-digit'});
}
tick();setInterval(tick,10000);setTheme(0);
