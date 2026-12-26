'use strict';
const $=s=>document.querySelector(s);
const screenView=$('#screen');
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
const defaults={version:2,collection:'night',scene:collections.night.order[0],interval:60,delay:60,duration:2000,drift:true,sound:true,mode:'off',unit:'F',place:null};
const storageKey='summittv-02';
const editor=$('#editor');
let prefs={...defaults};
try {
  const s=JSON.parse(localStorage.getItem(storageKey));
  // Existing profiles chose an opening photo from the full library.
  if(s?.version===2&&collections[s.collection??'all']?.order?.includes(s.scene))
    prefs={...defaults,...s,collection:s.collection??'all'};
} catch{}
let pos=0,last=0,stack=[],sleeping=false,scene=prefs.scene,layer=-1,sequence=0;
let spotTimer, idleTimer, photoTimer, clearPhoto, audioCtx;
const wrap=(n,m)=>(n+m)%m;
const images=Array.from(document.querySelectorAll('#land img'));
function nextScene(){
  const order=collections[prefs.collection].order;
  return photo(order[(order.indexOf(scene)+1)%order.length]);
}
function cycle(){
  clearTimeout(photoTimer);
  if(prefs.interval&&!document.hidden&&!editor.open)
    photoTimer=setTimeout(nextScene,1000*(sleeping?Math.min(30,prefs.interval):prefs.interval));
}
async function photo(i){
  const generation=++sequence;
  scene=wrap(i,scenes.length);
  const next=(layer+1)%2, img=images[next];
  clearTimeout(clearPhoto);
  img.className='';
  img.src=sourceFor(scene);
  try{await img.decode()}catch{if(generation===sequence)cycle();return}
  if(generation!==sequence)return;
  if(layer>=0)images[layer].className='out';
  img.className='shown';
  layer=next;
  screenView.dataset.scene=String(scene);
  clearPhoto=setTimeout(()=>{images[1-layer].className='';images[1-layer].removeAttribute('src')},1250);
  cycle();
}
function dismissSpot(){
  clearTimeout(spotTimer);
  $('#feature').classList.remove('show');
}
function spot(i){
  dismissSpot();
  if(!prefs.duration||stack.length||i>=6||sleeping)return;
  const [,cls,,,glow,mark]=data[i];
  $('#featureMark').className=cls;
  $('#featureMark').innerHTML='<span class="mark">'+mark+'</span>';
  screenView.style.setProperty('--glow',glow);
  $('#feature').classList.add('show');
  spotTimer=setTimeout(dismissSpot,prefs.duration);
}
// One short, low-level filtered noise tick. No media files or background playback.
function tickSound(){
  if(!prefs.sound)return;
  try{
    const Audio=window.AudioContext||window.webkitAudioContext;
    if(!Audio)return;
    const ctx=audioCtx??=new Audio();
    if(ctx.state==='suspended')ctx.resume().catch(()=>{});
    const buffer=ctx.createBuffer(1,Math.ceil(ctx.sampleRate*.033),ctx.sampleRate);
    const samples=buffer.getChannelData(0);
    for(let i=0;i<samples.length;i++){
      const t=i/ctx.sampleRate;
      samples[i]=(Math.random()*2-1)*.09*Math.min(1,t*1500)*Math.exp(-t*165);
    }
    const node=ctx.createBufferSource(),filter=ctx.createBiquadFilter();
    node.buffer=buffer;filter.type='lowpass';filter.frequency.value=1450;
    node.connect(filter).connect(ctx.destination);node.start();
  }catch{}
}
function resetIdle(){
  clearTimeout(idleTimer);
  if(!sleeping&&!editor.open&&!document.hidden&&!stack.length&&prefs.delay)
    idleTimer=setTimeout(enterIdle,prefs.delay*1000);
}
function enterIdle(){
  if(editor.open||stack.length)return;
  dismissSpot();sleeping=true;
  screenView.classList.add('sleeping');
  $('#idle').textContent='Return home';resetIdle();cycle();
}
function wake(){
  if(!sleeping)return false;
  sleeping=false;screenView.classList.remove('sleeping');
  $('#idle').textContent='Idle view';paint();resetIdle();cycle();return true;
}
const make=(node,name,markup,action)=>{
  const b=document.createElement('button');
  b.type='button';b.innerHTML=markup;b.setAttribute('aria-label',name);
  b.onclick=action;node.append(b);return b;
};
data.forEach(([name,cls,light,dark,glow,mark],i)=>{
  const b=make($('#favorites'),name,'<span class="mark">'+mark+'</span>',()=>{
    pos=last=i;openTarget(name,i>3);
  });
  b.className='tile '+cls;
  b.style.setProperty('--light',light);b.style.setProperty('--dark',dark);
  b.onpointerenter=e=>{
    if(e.pointerType!=='mouse'||sleeping||stack.length||editor.open)return;
    const changed=pos!==i;
    pos=i;paint();spot(i);if(changed)tickSound();resetIdle();
  };
});
tools.forEach((label,i)=>{
  const b=make($('#tools'),label,'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-linejoin="round" stroke-width="1.8">'+icons[i]+'</svg>'+label,()=>{pos=i+6;menu(i)});
  b.className='control';
  b.onpointerenter=e=>{
    if(e.pointerType!=='mouse'||sleeping||stack.length||editor.open)return;
    pos=i+6;dismissSpot();paint();resetIdle();
  };
});
const homeButtons=[...document.querySelectorAll('nav button')];
function paint(){
  const t=stack.at(-1), b=t?$('#choices').children[t.index]:homeButtons[pos];
  document.querySelectorAll('main button').forEach(el=>{el.classList.remove('active');el.tabIndex=-1});
  b.classList.add('active');b.tabIndex=0;b.focus({preventScroll:true});
  if(pos<6)last=pos;
}
function show(){
  const t=stack.at(-1);
  dismissSpot();$('#shade').hidden=!t;$('#home').inert=!!t;
  $('#choices').replaceChildren();
  if(t){
    $('#title').textContent=t.title;$('#summary').textContent=t.text;
    $('#choices').className=t.cols===2?'grid':'';
    t.items.forEach(([name,act],i)=>make($('#choices'),name,name,()=>{t.index=i;act()}));
  }
  paint();resetIdle();
}
function dialog(title,text,items,cols=1){stack.push({title,text,items,cols,index:0});show()}
function back(){
  if(stack.length)stack.pop();
  else if(pos>=6)pos=last;
  else pos=0;
  show();
}
function openTarget(name,input){
  dialog(name,input?'Preview of HDMI selection. Choose the real port on the TV.':'On the TV, this opens the installed app. This laptop preview simulates the handoff.',[['Back',back]]);
}
function menu(i){
  if(i===2)dialog('Settings','Adjust the preview or try the idle display.',[
    ['Customize home',openEditor],['Next scene',()=>{back();nextScene()}],
    ['Idle view',()=>{back();enterIdle()}],
    ['TV settings',()=>dialog('TV settings','Picture, sound and network controls stay on the television.',[['Back',back]])],
    ['Back',back]]);
  else{
    const list=i===0?[...data.slice(0,4).map(a=>a[0]),'Apple TV','Plex','Spotify','Appstore']:['Nintendo Switch','Gaming PC','HDMI 3','HDMI 4'];
    dialog(tools[i],i?'Example sources. Ports are assigned on the TV.':'Example app library.',[...list.map(n=>[n,()=>openTarget(n,!!i)]),['Back',back]],2);
  }
}
function move(x,y){
  const t=stack.at(-1),old=t?t.index:pos;
  if(t){
    const count=t.items.length,c=t.index%t.cols;
    if(x&&c+x>=0&&c+x<t.cols&&t.index+x<count)t.index+=x;
    if(y<0&&t.index>=t.cols)t.index-=t.cols;
    if(y>0&&t.index-c+t.cols<count)t.index=Math.min(t.index+t.cols,count-1);
  }else if(pos>=6){
    if(x)pos=6+wrap(pos-6+x,3);
    if(y<0)pos=last;
  }else{
    if(x)pos=wrap(pos+x,6);
    if(y>0)pos=6+Math.floor(pos/2);
  }
  if(old!==(t?t.index:pos)){
    tickSound();if(!t)spot(pos);
  }
  paint();
}
let wakeKey='';
document.addEventListener('keyup',e=>{if(wakeKey===e.key)wakeKey=''});
document.addEventListener('keydown',e=>{
  if(editor.open||e.metaKey||e.ctrlKey||e.altKey)return;
  const key=e.key;
  if(wake()||(e.repeat&&wakeKey===key)){wakeKey=key;e.preventDefault();return}
  resetIdle();
  const arrows={ArrowLeft:[-1,0],ArrowRight:[1,0],ArrowUp:[0,-1],ArrowDown:[0,1]};
  if(arrows[key])move(...arrows[key]);
  else if(['Escape','Backspace'].includes(key))back();
  else if(['i','I'].includes(key)&&!e.repeat)enterIdle();
  else if(['n','N'].includes(key)&&!e.repeat){dismissSpot();nextScene()}
  else if(['Enter',' '].includes(key)){
    if(!e.repeat)(document.activeElement.closest('footer')?document.activeElement:$('button.active')).click();
  }else return;
  e.preventDefault();
});
screenView.addEventListener('click',e=>{if(wake()){e.preventDefault();e.stopPropagation()}else resetIdle()},true);
document.addEventListener('visibilitychange',()=>{
  if(document.hidden)dismissSpot();
  resetIdle();cycle();
  if(!document.hidden)refreshWeather();
});
$('#next').onclick=()=>{wake();dismissSpot();nextScene();paint();resetIdle()};
$('#idle').onclick=()=>{if(!wake()){stack=[];show();enterIdle()}};
$('#full').onclick=async()=>{
  try{await screenView.requestFullscreen()}catch{$('#full').textContent='Use F11'}
  paint();
};
function tick(){
  const now=new Date();
  $('#date').textContent=now.toLocaleDateString('en-US',{weekday:'long',month:'short',day:'numeric'});
  $('time').textContent=now.toLocaleTimeString('en-US',{hour:'numeric',minute:'2-digit'});
}

const iconsWeather={
  sun:'<circle cx="16" cy="16" r="6"/><path d="M16 2v4m0 20v4M2 16h4m20 0h4M6 6l3 3m14 14 3 3m0-20-3 3M6 26l3-3"/>',
  night:'<path d="M22 24A12 12 0 0 1 12 4a12 12 0 1 0 15 18z"/>',
  clouds:'<path d="M8 24a6 6 0 0 1-1-12A9 9 0 0 1 24 14a5 5 0 0 1 0 10z"/>',
  fog:'<path d="M3 10h24M7 16h23M2 22h22"/>',
  rain:'<path d="M8 19a5 5 0 0 1 0-10 8 8 0 0 1 15 1 4.5 4.5 0 0 1 1 9zm2 4-2 5m9-5-2 5m9-5-2 5"/>',
  storm:'<path d="M9 18a5 5 0 0 1 0-10 8 8 0 0 1 15 2 4.5 4.5 0 0 1 0 9m-6-6-6 9h7l-6 8"/>',
  snow:'<path d="M16 2v28M4 9l24 14M4 23 28 9M12 5l4 4 4-4M12 27l4-4 4 4M5 14l5-2-1-5M23 25l-1-5 5-2M5 18l5 2-1 5M23 7l-1 5 5 2"/>'
};
function reading(value,code,day){
  const k=code===0?(day?'sun':'night'):code<=3?'clouds':code<=48?'fog':code>=95?'storm':
    ((code>=71&&code<=77)||code===85||code===86)?'snow':'rain';
  $('#temp').textContent=Math.round(value)+'°'+prefs.unit;
  $('#weather svg').innerHTML=iconsWeather[k];
  $('#weather').title=prefs.place?.name||'';
  $('#weather').hidden=false;
}
let weatherID=0,weatherTimer,refreshAt=0;
async function fetchJSON(url){
  const ctl=new AbortController(),timeout=setTimeout(()=>ctl.abort(),7800);
  try{
    const r=await fetch(url,{signal:ctl.signal,referrerPolicy:'no-referrer',credentials:'omit'});
    if(!r.ok)throw Error('request failed');
    return await r.json();
  }finally{clearTimeout(timeout)}
}
async function refreshWeather(force=false){
  if(!force&&Date.now()<refreshAt)return;
  clearTimeout(weatherTimer);
  const id=++weatherID;
  if(force)$('#weather').hidden=true;
  if(prefs.mode==='demo'){reading(prefs.unit==='F'?34:1,3,1);$('#weather').title='Sample reading';return}
  if(prefs.mode!=='live'||!prefs.place||document.hidden)return;
  const {lat,lon}=prefs.place;
  const params=new URLSearchParams({latitude:lat,longitude:lon,current:'temperature_2m,weather_code,is_day',
    temperature_unit:prefs.unit==='F'?'fahrenheit':'celsius'});
  refreshAt=Date.now()+1800000;
  weatherTimer=setTimeout(()=>refreshWeather(true),1800000);
  try{
    const {current:c}=await fetchJSON('https://api.open-meteo.com/v1/forecast?'+params);
    if(id!==weatherID||!Number.isFinite(c.temperature_2m))return;
    reading(c.temperature_2m,c.weather_code,c.is_day);
    $('#weather').title=prefs.place.name+' · Open-Meteo';
  }catch{if(id===weatherID)$('#weather').hidden=true}
}
let places=[],lookupID=0;
for(const [id,{title,order}] of Object.entries(collections))
  $('#collection').add(new Option(title+' · '+order.length,id));
function listScenes(){
  const select=$('#scene');
  select.replaceChildren();
  for(const index of collections[$('#collection').value].order)
    select.add(new Option(scenes[index][1],index));
}
$('#collection').onchange=listScenes;
scenes.forEach(([,title,by,url,license])=>{
  const row=document.createElement('p'),a=document.createElement('a');
  a.href=url;a.target='_blank';a.rel='noreferrer';a.textContent=title;
  row.append(a,' · '+by+' · '+license);$('#sources').append(row);
});
$('#credits').onclick=()=>{$('#sources').hidden=!$('#sources').hidden};
$('#find').onclick=async()=>{
  const term=$('#city').value.trim(),id=++lookupID;
  if(term.length<2){$('#result').textContent='Enter a city name first.';return}
  $('#result').textContent='Looking up cities…';
  $('#cityOptions').replaceChildren();$('#cityOptions').hidden=true;places=[];
  try{
    const response=await fetchJSON('https://geocoding-api.open-meteo.com/v1/search?count=8&language=en&name='+encodeURIComponent(term));
    if(id!==lookupID)return;
    places=(response.results||[]).map(r=>({name:[r.name,r.admin1,r.country_code].filter(Boolean).join(', ').slice(0,85),
      lat:+r.latitude.toFixed(2),lon:+r.longitude.toFixed(2)}));
    places.forEach((p,j)=>$('#cityOptions').add(new Option(p.name,j)));
    $('#cityOptions').hidden=!places.length;
    $('#result').textContent=places.length?'Choose the matching city and apply.':'No city found. Try a nearby town.';
  }catch{if(id===lookupID)$('#result').textContent='City search unavailable. Check your connection and try again.'}
};
$('#city').onkeydown=e=>{if(e.key==='Enter'){e.preventDefault();$('#find').click()}};
$('#mode').onchange=()=>{$('#weatherForm').hidden=$('#mode').value!=='live'};
function openEditor(){
  wake();dismissSpot();clearTimeout(idleTimer);clearTimeout(photoTimer);
  $('#collection').value=prefs.collection;
  listScenes();
  for(const k of ['scene','interval','duration','delay','unit','mode'])$('#'+k).value=prefs[k];
  for(const k of ['drift','sound'])$('#'+k).checked=prefs[k];
  places=prefs.place?[prefs.place]:[];
  $('#cityOptions').replaceChildren();
  if(places.length)$('#cityOptions').add(new Option(places[0].name,0));
  $('#cityOptions').hidden=!places.length;$('#city').value='';$('#result').textContent='';
  $('#mode').onchange();$('#sources').hidden=true;
  $('#info').textContent='Changes stay in this browser. Export a settings file for the Android preview.';
  if(document.fullscreenElement)document.fullscreenElement.append(editor);
  editor.showModal();
}
$('#edit').onclick=openEditor;
$('#close').onclick=()=>editor.close();
editor.onclose=()=>{++lookupID;document.body.append(editor);stack=[];show();cycle()};
function settings(){
  const p={...defaults};
  p.collection=$('#collection').value;
  for(const k of ['scene','interval','duration','delay'])p[k]=Number($('#'+k).value);
  for(const k of ['drift','sound'])p[k]=$('#'+k).checked;
  p.unit=$('#unit').value;p.mode=$('#mode').value;
  if(p.mode==='live'){
    p.place=places[$('#cityOptions').selectedIndex];
    if(!p.place){$('#result').textContent='Search for your city, then choose a result.';return null}
  }
  return p;
}
$('#export').onclick=()=>{
  const p=settings();if(!p)return;
  const url=URL.createObjectURL(new Blob([JSON.stringify(p,null,2)],{type:'application/json'}));
  const a=document.createElement('a');a.href=url;a.download='summittv-settings.json';a.click();
  setTimeout(()=>URL.revokeObjectURL(url),5000);
  $('#info').textContent='Exported. Keep this file private if you selected a city. Apply to save here too.';
};
$('#configure').onsubmit=e=>{
  e.preventDefault();
  const p=settings();if(!p)return;
  prefs=p;
  try{localStorage.setItem(storageKey,JSON.stringify(prefs))}catch{}
  editor.close();start();
};
function start(){
  screenView.classList.toggle('motion',prefs.drift);
  show();photo(prefs.scene);refreshWeather(true);
}
tick();setInterval(tick,15000);start();
