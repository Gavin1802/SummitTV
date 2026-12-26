// One static drawing, generated locally. Change the seed to explore another ridgeline.
(() => {
  const ctx = document.querySelector('canvas').getContext('2d');
  const W=1920,H=1080;
  let seed=1021;
  function random(){seed=(Math.imul(seed,1664525)+1013904223)>>>0;return seed/4294967296}
  function gradient(y,y2,colors) {
    let g=ctx.createLinearGradient(0,y,0,y2);
    colors.forEach((c,i)=>g.addColorStop(i/(colors.length-1),c));
    return g;
  }
  function circle(x,y,r,color){
    ctx.fillStyle=color;ctx.beginPath();ctx.arc(x,y,r,0,Math.PI*2);ctx.fill();
  }
  function poly(points,fill) {
    ctx.beginPath();for (let p of points) ctx.lineTo(...p);
    ctx.closePath();ctx.fillStyle=fill;ctx.fill();
  }
  function rough(a,b,amount,out) {
    if(b[0]-a[0]<2.7){out.push(a);return}
    const m=[(a[0]+b[0])/2,(a[1]+b[1])/2+amount*(random()-.5)];
    rough(a,m,amount*.62,out);rough(m,b,amount*.62,out);
  }
  function ridge(knots,fill,amt=25,trees=0) {
    const line=[];
    for(let i=1;i<knots.length;i++) rough(knots[i-1],knots[i],amt,line);
    line.push(knots[knots.length-1]);
    poly([...line,[1920,H],[0,H]],fill);
    if (trees) for(const [x,y] of line) {
      let h=trees*(.15+.85*random()),w=h*.16;
      poly([[x-w,y+7],[x,y-h],[x+w,y+7]],fill);
    }
  }
  ctx.fillStyle=gradient(0,570,['#11264c','#3d6195','#998fbc','#efac9c','#ffcf96','#ffd994']);
  ctx.fillRect(0,0,W,H);
  for(let i=0;i<420;i++) circle(random()*W,random()*255,random()*1.4,'rgba(255,255,249,'+random()*.75+')');
  const glow=ctx.createRadialGradient(1278,390,40,1278,390,490);
  ['#ffda8ac2','#ffac7240','#ffb77800'].forEach((c,i)=>glow.addColorStop(i/2,c));
  circle(1278,390,490,glow);
  circle(1278,387,57,'#fff5cb');
  for(let i=0;i<68;i++) {
    const x=random()*2100-200,y=random()*215+204,w=60+random()*330;
    poly([[x,y],[x+w*.7,y-random()*10],[x+w,y+1],[x+w*.36,y+random()*3]],'#ffecdb18');
  }
  ridge([[0,378],[340,291],[520,399],[745,302],[951,435],[1078,365],[1190,450],
    [1300,433],[1432,345],[1523,408],[1650,305],[1920,425]],gradient(295,520,['#ab7e95','#fbb18a']),33);
  ridge([[0,340],[200,395],[343,340],[420,362],[503,270],[578,350],[692,381],[827,427],
    [932,397],[1050,458],[1128,430],[1250,497],[1355,453],[1470,430],[1557,387],[1830,258],[1920,314]],
    gradient(302,560,['#635984','#c4848d']),36);
  // Broken, sunlit facets on the eastern faces.
  function peak(x,y,w,h,a,b){
    const end=[x+w,y+h];
    const left=[], right=[];
    rough([x-w*1.25,y+h],[x,y],w*.15,left);
    rough([x,y],end,w*.16,right);
    const cut=[[x,y],[x+w*.13,y+h*.34],[x+w*.12,y+h*.37],[x+w*.3,y+h*.57],[x+w*.21,y+h*.55],[x+w*.54,y+h]];
    poly([...left,...right,end,[x+w,H],[x-w*1.25,H]],a);
    poly([...right,end,...cut.reverse()],b);
    for(let i=0;i<right.length;i+=2) {
      let [sx,sy]=right[i], d=random()*h*.31;
      poly([[sx,sy],[sx+d*.16,sy+d*.57],[sx+d*.52+7,sy+d],[sx+d*.3,sy+d*.38]],'#ffd3b239');
    }
    for(let i=0;i<left.length;i+=2) {
      let [sx,sy]=left[i], d=random()*h*.26;
      poly([[sx,sy],[sx-d*.5,sy+d*.81],[sx-4,sy+d*.3],[sx+9,sy+6]],'#9a87ae44');
    }
  }
  const west=gradient(197,560,['#34385e','#725b82','#a57589']);
  const east=gradient(197,560,['#ffd6b3','#dc8c87','#905f7d']);
  peak(221,276,235,258,west,east);
  peak(415,189,332,360,west,east);
  peak(612,308,246,241,west,east);
  ridge([[0,405],[227,367],[382,466],[570,387],[680,449],[739,418],[890,510],[1020,464],
    [1180,540],[1410,443],[1460,465],[1620,339],[1780,374],[1920,250]],gradient(320,605,['#393e68','#8d6682']),43);
  ridge([[0,414],[247,460],[435,505],[540,470],[795,568],[918,549],[1050,581],
    [1295,522],[1376,534],[1561,477],[1674,392],[1920,339]],gradient(375,622,['#282e53','#685479']),22,6);
  ctx.fillStyle=gradient(584,824,['#dda58e','#93819c','#263960','#11203d']);ctx.fillRect(0,584,W,430);
  for(let i=0;i<1650;i++) {
    let y=random()*186, x=random()*2000;
    ctx.fillStyle=Math.abs(x-1278)<(18+y*.8)*random()?'#ffd5a586':(random()>.5?'#f7d8bb26':'#25264a1f');
    ctx.fillRect(x,584+y,random()*69+3,random()*1.8);
  }
  ridge([[0,352],[200,440],[370,533],[500,532],[622,570],[760,590],[960,621],
         [1150,633],[1200,850],[1920,915]],gradient(376,673,['#1b2749','#343357']),18,12);
  ridge([[0,934],[1080,880],[1150,661],[1310,630],[1440,592],[1520,563],[1670,509],[1790,436],[1920,418]],'#1f2c4a',19,20);
  ridge([[0,453],[238,555],[317,560],[487,630],[660,690],[890,718],[1140,770],[1400,673],[1550,615],[1760,605],[1920,498]],'#101d34',17,30);
  ridge([[0,533],[242,659],[453,691],[765,757],[1210,804],[1560,722],[1920,606]],'#0a1629',14,60);
  const pixels=ctx.getImageData(0,0,W,H);
  for(let i=0;i<pixels.data.length;i+=4) {
    const d=(random()-.5)*7;
    for(let j=0;j<3;j++) pixels.data[i+j]+=d;
  }
  ctx.putImageData(pixels,0,0);
})();
