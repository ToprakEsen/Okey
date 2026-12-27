// ---- the drawing words of the app's Ink class, so that everything here can be ported one to one
const W=1200,H=540,PI=Math.PI,LEFT=0,MID=1,RIGHT=2,WHITE=0xFFFFFFFF,GOLD=0xFFE8B04B;
const SANS='Roboto,"Segoe UI",Arial,sans-serif',SERIF='"Noto Serif","Droid Serif",Cambria,"Times New Roman",serif',COND='"Roboto Condensed","Arial Narrow",Roboto,Arial,sans-serif',FAT='Anton,Impact,sans-serif';
let g,p=new Path2D(),still=matchMedia('(prefers-reduced-motion: reduce)').matches;
const cs=c=>typeof c!=='number'?c:'rgba('+(c>>>16&255)+','+(c>>>8&255)+','+(c&255)+','+((c>>>24)/255).toFixed(3)+')';
const rgba=(r,b,c,a)=>((Math.round(255*Math.max(0,Math.min(1,a)))<<24|r<<16|b<<8|c)>>>0),white=a=>rgba(255,255,255,a),black=a=>rgba(0,0,0,a),at=(c,a)=>((c&0xFFFFFF|Math.round(255*a)<<24)>>>0);
const mix=(a,b,k)=>{let o=0;for(const s of[24,16,8,0])o+=Math.round((a>>>s&255)+((b>>>s&255)-(a>>>s&255))*k)*2**s;return o};
function Rnd(s){let r=s;this.n=()=>{r=r*16807%2147483647;return r/2147483647}}
const save=()=>g.save(),restore=()=>g.restore(),move=(x,y)=>g.translate(x,y),turn=a=>g.rotate(a),zoom=(x,y)=>g.scale(x,y===undefined?x:y),lean=k=>g.transform(1,0,-k,1,0,0),clip=()=>g.clip(p);
const rr=(x,y,w,h,r)=>{p=new Path2D();r=Math.max(0,Math.min(r,w/2,h/2));p.roundRect(x,y,w,h,r)};
const circ=(x,y,r)=>{p=new Path2D();p.arc(x,y,Math.max(0,r),0,7)},oval=(x,y,a,b)=>{p=new Path2D();p.ellipse(x,y,a,b,0,0,7)},arc=(x,y,r,a,b)=>{p=new Path2D();p.arc(x,y,r,a,b)};
const poly=(...v)=>{p=new Path2D();for(let i=0;i<v.length;i+=2)i?p.lineTo(v[i],v[i+1]):p.moveTo(v[0],v[1]);p.closePath()};
const star=(x,y,r,k=.42,rot=0,n=5)=>{const v=[];for(let i=0;i<n*2;i++){const a=i*PI/n-PI/2+rot,d=i%2?r*k:r;v.push(x+d*Math.cos(a),y+d*Math.sin(a))}poly(...v)};
const P=s=>{p=new Path2D(s)};
const fill=c=>{g.fillStyle=cs(c);g.fill(p)},stroke=(c,w)=>{g.strokeStyle=cs(c);g.lineWidth=w;g.lineCap=g.lineJoin='round';g.stroke(p)};
const box=(x,y,w,h,c)=>{g.fillStyle=cs(c);g.fillRect(x,y,w,h)},dot=(x,y,r,c)=>{circ(x,y,r);fill(c)},line=(x,y,a,b,c,w)=>{p=new Path2D();p.moveTo(x,y);p.lineTo(a,b);stroke(c,w)};
const grad=(q,c)=>{c.forEach((x,i)=>q.addColorStop(i/(c.length-1),cs(x)));return q};
const lg=(a,b,...c)=>grad(g.createLinearGradient(0,a,0,b),c),lgx=(a,b,x,y,...c)=>grad(g.createLinearGradient(a,b,x,y),c),rg=(x,y,a,b,...c)=>grad(g.createRadialGradient(x,y,a,x,y,b),c);
const font=(f,z,w='bold')=>g.font=(f===FAT?'':w+' ')+z+'px '+f;
const wid=(s,z,f)=>{font(f,z);return g.measureText(s).width};
const txt=(s,x,y,z,c,al=MID,f=SANS,max=0,w)=>{font(f,z,w);let k=g.measureText(s).width;if(max&&k>max){z*=max/k;font(f,z,w);k=max}g.fillStyle=cs(c);g.textAlign='left';g.fillText(s,al===LEFT?x:al===MID?x-k/2:x-k,y);return k};
const outline=(s,x,y,z,c,al,f,lw)=>{font(f,z);const k=g.measureText(s).width;g.strokeStyle=cs(c);g.lineWidth=lw;g.lineJoin='round';g.strokeText(s,al===LEFT?x:al===MID?x-k/2:x-k,y)};
const shade=(x,y,w,h,r,a,d)=>{for(const e of[10,5,1]){rr(x-e/2,y-e/2+d,w+e,h+e,r+e/2);fill(black(a))}};
function pat(n,z,f){const c=document.createElement('canvas');c.width=c.height=n;const o=g,op=p;g=c.getContext('2d');f(n);g=o;p=op;const q=g.createPattern(c,'repeat');q.setTransform(new DOMMatrix().scale(z));return q}
const PT={};
function weave(){PT.f=PT.f||pat(256,.5,()=>{const r=new Rnd(7);for(let i=0;i<2600;i++){const a=r.n()*6.3,l=3+r.n()*6,x=r.n()*256,y=r.n()*256;line(x,y,x+Math.cos(a)*l,y+Math.sin(a)*l,r.n()<.5?rgba(215,240,230,r.n()*.07):black(r.n()*.13),1.4)}});fill(PT.f)}
function woof(){PT.w=PT.w||pat(8,.5,()=>{box(0,0,8,1.5,black(.1));box(0,4,8,1.5,black(.1));box(0,2,8,1.5,rgba(255,240,210,.07));box(0,6,8,1.5,rgba(255,240,210,.07));box(0,0,1,4,black(.07));box(4,4,1,4,black(.07))});fill(PT.w)}
function tone(a){PT.t=PT.t||pat(24,.5,()=>{dot(6,6,3.4,rgba(18,6,31,.32));dot(18,18,3.4,rgba(18,6,31,.32))});save();g.globalAlpha*=a;fill(PT.t);restore()}
function wood(x,y,w,h,r,seed,k,...c){save();rr(x,y,w,h,r);fill(lg(y,y+h,...c));clip();const R=new Rnd(seed*977+5),n=Math.max(8,h/3.4);for(let i=0;i<n;i++){const yy=y+h*(i+R.n())/n,l=R.n()<.25,ph=R.n()*6,a=R.n();p=new Path2D();for(let j=0;j<25;j++){const v=yy+Math.sin(j*.32+ph)*2.6+Math.sin(j*.8+ph);j?p.lineTo(x+w*j/24,v):p.moveTo(x,v)}stroke(l?rgba(255,222,170,(.04+a*.08)*k):rgba(30,12,2,(.06+a*.16)*k),.6+R.n()*1.7)}restore()}
const blade=(x,y,w,h,k,j)=>poly(x+k,y+j,x+w,y,x+w-k,y+h-j,x,y+h),para=(x,y,w,h,k)=>poly(x,y,x+w-k,y,x+w,y+h,x+k,y+h);
/** Digits brought to one height and squeezed to fit, like TileArt does; f paints them once per layer. */
function digits(s,cx,cy,h,max,fo,paint){font(fo,100);const m=g.measureText(s),t=g.measureText('8'),dh=t.actualBoundingBoxAscent+t.actualBoundingBoxDescent,dw=m.actualBoundingBoxRight+m.actualBoundingBoxLeft,k=h/dh,kx=Math.min(k,max/dw);save();move(cx,cy);zoom(kx,k);g.textAlign='left';paint(s,-dw/2+m.actualBoundingBoxLeft,dh/2,1/k);restore()}
const dark=(c,k=.45)=>mix(0xFF000000,c,k);
/** Engraved: light lip, dark wall, paint. */
function carve(draw,ink,w){const o=Math.max(.7,w*.014);save();move(o*.8,o*1.1);draw(white(.9));restore();draw(dark(ink));save();move(o*.5,o*.7);draw(ink);restore()}
function num(s,ink,w,fh,fo,o={}){digits(s,w/2,fh*(o.y||.36),fh*(o.h||.42),w*(o.w||.7),fo,(q,x,y,u)=>{const lay=(dx,dy,c)=>{g.fillStyle=cs(c);g.fillText(q,x+dx*u,y+dy*u)};const e=Math.max(.7,w*.014);if(o.flat)lay(0,0,ink);else{lay(e*.8,e*1.1,white(.9));lay(0,0,dark(ink));lay(e*.5,e*.7,ink)}})}
/** The block with shadow, side and lit face. */
function block(w,h,face,side,o={}){const d=h*(o.d||.085),r=w*(o.r===undefined?.15:o.r),fh=h-d;save();g.shadowColor='rgba(0,0,0,.5)';g.shadowBlur=w*.12*Z;g.shadowOffsetY=w*.045*Z;g.shadowOffsetX=w*.02*Z;rr(0,0,w,h,r);fill(lg(h-d*2.2,h,...side));restore();rr(0,0,w,fh,r);fill(lgx(0,0,w*.7,fh,...face));if(!o.flat){save();clip();oval(w*.4,0,w*.75,fh*.41);fill(lg(0,fh*.42,white(o.shine||.45),white(0)));restore();const b=Math.max(1,w*.032);rr(b/2,b/2,w-b,fh-b,r-b/2);stroke(lgx(0,0,w,fh,white(.95),white(.2),at(o.low||0xFF806438,.35)),b)}return fh}
let Z=1;
const STAR=(x,y,r,c,w)=>carve(k=>{star(x,y,r,.45);fill(k)},c,w);
const T={};
// ---- one picture per tile and size, as in the app
const cache=new Map();
function tile(style,x,y,w,n,c,o={}){const h=w*1.36,k=scale(),key=[style,n,c,Math.round(w*k)].join();let b=cache.get(key);const pad=w*.16;if(!b){b=document.createElement('canvas');b.width=Math.ceil((w+pad*2)*k);b.height=Math.ceil((h+pad*2)*k);const old=g;g=b.getContext('2d');Z=k;zoom(k);move(pad,pad);T[style].draw(w,h,n,n===0?-1:c);g=old;cache.set(key,b)}
 save();move(x,y);if(o.rot)turn(o.rot);if(o.sx!==undefined)zoom(Math.max(.03,o.sx),1);if(o.a)g.globalAlpha*=o.a;g.drawImage(b,-w/2-pad,-h/2-pad,w+pad*2,h+pad*2);move(-w/2,-h/2);if(o.rim)rim(style,w,h);if(o.fit)fits(style,w,h,o.fit===2);restore()}
const scale=()=>Math.min(6,Math.hypot(g.getTransform().a,g.getTransform().b));
const mir=f=>{f();save();zoom(-1,1);f();restore()};
const F=(c,s,w)=>{fill(c);if(s)stroke(s,w||.05)};
const S=(q,c,s,w)=>{P(q);F(c,s,w)},O=(x,y,a,b,c,s,w)=>{oval(x,y,a,b);F(c,s,w)},R=(x,y,w,h,r,c,s,k)=>{rr(x,y,w,h,r);F(c,s,k)},L=(q,c,w)=>{P(q);stroke(c,w)};
// ==== Robot: chrome, gold, lamps
const LAMP=[0xFFFF3B45,0xFFFF8A1F,0xFFFFD23A,0xFF3FE07C,0xFF2FD3F5,0xFF4C7DFF,0xFFA45CFF,0xFFFF4FBE];
/** The colours of the lamps, one after the other and round again; k: 0 to 1. */
const hue=k=>{k=(k%1+1)%1*LAMP.length;const i=Math.floor(k);return mix(LAMP[i%8],LAMP[(i+1)%8],k-i)};
const CH=[0xFFFDFEFF,0xFFC9D3DD,0xFF7D8996,0xFF2B323B,0xFF9AA7B4,0xFFF0F5F9,0xFF8A96A3],GO=[0xFFFFF6CF,0xFFF7CB5C,0xFFC0831F,0xFF5E3606,0xFFD99A2C,0xFFFFE9A0,0xFFA86E16];
// ---- letters of lamps, five by seven; every row is a number
const LF={A:'0e11111f111111',B:'1e11111e11111e',C:'0e11101010110e',D:'1e11111111111e',E:'1f10101e10101f',F:'1f10101e101010',G:'0e11101711110f',H:'1111111f111111',I:'0e04040404040e',J:'0702020202120c',K:'11121418141211',L:'1010101010101f',M:'111b1515111111',N:'11111915131111',O:'0e11111111110e',P:'1e11111e101010',Q:'0e11111115120d',R:'1e11111e141211',S:'0f10100e01011e',T:'1f040404040404',U:'1111111111110e',V:'11111111110a04',W:'11111115151b11',X:'11110a040a1111',Y:'11110a04040404',Z:'1f01020408101f',0:'0e11131519110e',1:'040c040404040e',2:'0e11010608101f',3:'1f02040201110e',4:'02060a121f0202',5:'1f101e0101110e',6:'0608101e11110e',7:'1f010204080808',8:'0e11110e11110e',9:'0e11110f01020c','.':'00000000000c0c',':':'000c0c000c0c00','/':'01010204081010','-':'0000001f000000','+':'0004041f040400','%':'18190204081303','!':'04040404040004','?':'0e110102040004','·':'0000000c0c0000','>':'08040201020408',"'":'04040800000000','♥':'000a1f1f0e0400'};
const LX={'Ç':['C',[[7,2],[8,1]]],'Ş':['S',[[7,2],[8,1]]],'Ğ':['G',[[-3,1],[-3,3],[-2,2]]],'Ö':['O',[[-2,1],[-2,3]]],'Ü':['U',[[-2,1],[-2,3]]],'İ':['I',[[-2,2]]]};
const ledW=(s,z)=>(s.length*6-1)*z;
/** Lamps that spell s; (x, y) is the upper left corner, z the step. c: a colour or a filling. from, to: only what lies between. */
function led(s,x,y,z,c,o={}){const q=new Path2D(),r=z*(o.r||.48);[...s].forEach((ch,i)=>{const e=LX[ch],m=LF[e?e[0]:ch];if(!m)return;const px=x+i*6*z,put=(j,k)=>{const X=px+(k+.5)*z,Y=y+(j+.5)*z;if(o.from!==undefined&&(X<o.from||X>o.to))return;q.moveTo(X+r,Y);q.arc(X,Y,r,0,7)};if(o.from!==undefined&&(px+5*z<o.from||px>o.to))return;for(let j=0;j<7;j++){const v=parseInt(m.substr(j*2,2),16);for(let k=0;k<5;k++)if(v>>4-k&1)put(j,k)}if(e)for(const[j,k]of e[1])put(j,k)});
 p=q;if(o.glow!==0&&typeof c==='number')stroke(at(c,.2*(o.glow||1)),z*.7);fill(c)}
const ledMid=(s,x,y,z,c,o)=>led(s,x-ledW(s,z)/2,y,z,c,o);
// ---- numbers of seven bars, in a box of 60 by 100
const SEG={0:'abcdef',1:'bc',2:'abged',3:'abgcd',4:'fgbc',5:'afgcd',6:'afgedc',7:'abc',8:'abcdefg',9:'abcdfg',O:'abcdef',K:'efk',E:'afged',Y:'fgbcd'};
/** Sets the current shape to a number: wide bars, cut at their ends, hardly a gap between them. */
function bars(s,cx,cy,h,max,T=22){const G=2.4,w1=T+2,wd=q=>q==='1'?w1:60,tw=[...s].reduce((a,q)=>a+wd(q)+15,-15),v=h/100,u=Math.min(v,max/tw);p=new Path2D();let x=-tw/2;const P0=(...a)=>{for(let i=0;i<a.length;i+=2){const X=cx+a[i]*u,Y=cy+(a[i+1]-50)*v;i?p.lineTo(X,Y):p.moveTo(X,Y)}p.closePath()};
 for(const q of s){const l=x,r=x+wd(q),t=T,g=G/2,k=T*.36,H=T/2,on=SEG[q]||'',mid=on.includes('g');
  for(const e of on){if(e==='a')P0(l+k+g,0,r-k-g,0,r-g*.4,k,r-t-g,t,l+t+g,t,l+g*.4,k);if(e==='d')P0(l+k+g,100,r-k-g,100,r-g*.4,100-k,r-t-g,100-t,l+t+g,100-t,l+g*.4,100-k);
   if(e==='g')P0(l+H+g,50,l+t+g,50-H*.94,r-t-g,50-H*.94,r-H-g,50,r-t-g,50+H*.94,l+t+g,50+H*.94);
   const top=q==='1'||q==='4'||q==='Y'||q==='K'?0:k+g,low=q==='1'||q==='4'||q==='7'||q==='K'?100:100-k-g,F=(X,d)=>P0(X,top,X+d*t,top?t+g:0,X+d*t,mid?50-H-g:50-g,X+d*H*.9,50-g,X,50-g),B=(X,d)=>P0(X,low,X+d*t,low<100?100-t-g:100,X+d*t,mid?50+H+g:50+g,X+d*H*.9,50+g,X,50+g);
   if(e==='f')F(l,1);if(e==='b')F(r,-1);if(e==='e')B(l,1);if(e==='c')B(r,-1);
   if(e==='k'){P0(r-20,0,r+4,0,l+t+22,50,l+t+g,50);P0(l+t+g,50,l+t+22,50,r+4,100,r-20,100)}}
  x=r+15}}
// ---- the two of them, and their relatives; radius 1, looking at us
const metal=(m,a,b)=>lg(a,b,m[0],m[1],m[2],m[3],m[4],m[5],m[6]);
/** What the visor shows: bars, eyes or running words. e: {eyes, eq (0 to 1 each), text, t (seconds), c} */
function show(e,x0,x1,y0,y1){const mx=(x0+x1)/2,my=(y0+y1)/2,c=e.c||0xFFFF3B45;
 if(e.text){const z=(y1-y0)/11.5,s=e.text+'   ',L=s.length*6*z,o=((e.t||0)*.55)%L;for(let k=0;k<3;k++)led(s,x0-o+k*L,my-3.5*z,z,c,{from:x0,to:x1,glow:.8});return}
 if(e.eq){const n=e.eq.length,w=(x1-x0)/n,hh=y1-y0,N=6;e.eq.forEach((v,i)=>{const k=Math.max(1,Math.round(v*N));for(let j=0;j<k;j++)box(x0+i*w+w*.12,y1-(j+.86)*hh/N,w*.76,hh/N*.72,e.c||hue(.42-j*.085))});return}
 const w=(x1-x0)*.2,h=(y1-y0)*.62;for(const s of[-1,1]){const X=mx+s*(x1-x0)*.24;if(e.eyes==='joy'){P(`M${X-w} ${my+h*.3}Q${X} ${my-h*.95} ${X+w} ${my+h*.3}`);stroke(at(c,.3),h*.62);stroke(c,h*.34)}else if(e.eyes==='wink'&&s>0){line(X-w,my,X+w,my,at(c,.3),h*.62);line(X-w,my,X+w,my,c,h*.34)}else{rr(X-w*.8,my-h*.5,w*1.6,h,w*.4);stroke(at(c,.3),h*.3);fill(c)}}}
const disc=(x,y,r,c)=>{dot(x,y,r,0xFF07080C);circ(x,y,r*.98);stroke(0xFF59636F,r*.09);for(const k of[.8,.66]){circ(x,y,r*k);stroke(0xFF343A44,r*.05)}dot(x,y,r*.42,c);dot(x,y,r*.1,0xFF07080C)};
/** Shoulders in a black jacket whose seams shine. */
function jacket(c,cut=1.25){P(`M-1.2 ${cut}C-1.16 .98-.72 .86-.34 .8L.34 .8C.72 .86 1.16 .98 1.2 ${cut}L1.2 1.7L-1.2 1.7Z`);fill(lg(.78,1.5,0xFF3A3F4C,0xFF1A1C25,0xFF0B0C11));stroke(0xFF05060A,.05);R(-.3,.68,.6,.2,.06,0xFF14161D);for(const y of[.73,.8])line(-.27,y,.27,y,0xFF454C5A,.025);mir(()=>{L('M.3 .84L.1 1.25L.1 1.7',c,.045);L('M.62 .9Q.86 1.0 .9 1.4',at(c,.75),.035)})}
/** Square, silver: a jukebox with a wide window, records for ears. */
function krom(e={},m=CH,ear=0xFFE0313C){mir(()=>disc(.8,-.02,.22,ear));
 const q='M-.6 .72C-.76 .5-.78-.1-.7-.42C-.6-.76-.34-.86 0-.86C.34-.86 .6-.76 .7-.42C.78-.1 .76 .5 .6 .72L.38 .88L-.38 .88Z';P(q);fill(metal(m,-.9,.9));save();clip();
 // light from the left, dark towards the right
 box(-1,-1,2,2,lgx(-.8,0,.8,0,black(.25),white(.28),white(0),black(.38)));restore();P(q);stroke(0xFF11151B,.05);
 for(const x of[-.16,0,.16])L(`M${x*.8}-.84L${x*1.25}-.46`,at(m[3],.75),.045);
 P('M-.73-.34Q0-.5 .73-.34L.73 .2Q.42 .3 .16 .25L0 .14L-.16 .25Q-.42 .3-.73 .2Z');fill(m[5]);stroke(0xFF11151B,.045);
 const v='M-.67-.28Q0-.43 .67-.28L.67 .14Q.4 .23 .19 .19L0 .07L-.19 .19Q-.4 .23-.67 .14Z';P(v);fill(lg(-.4,.25,0xFF252A3A,0xFF0A0B12,0xFF05060A));save();clip();show(e,-.6,.6,-.25,e.text?.08:.1);P('M-.7-.42L-.1-.42L-.38 .3L-.7 .3Z');fill(white(.1));restore();
 for(let i=0;i<3;i++)R(-.27+i*.035,.41+i*.115,.54-i*.07,.055,.027,0xFF151A21);mir(()=>dot(.5,.5,.045,m[3]))}
/** Round, gold: a window like a shield, organ pipes at the sides. */
function altin(e={},m=GO){mir(()=>{for(const[x,a,b]of[[.94,-.12,.34],[.86,-.3,.46],[.77,-.46,.54]]){R(x-.055,a,.11,b-a,.055,lgx(x-.06,0,x+.06,0,m[1],m[0],m[2],m[3]));P('');rr(x-.055,a,.11,b-a,.055);stroke(0xFF2A1602,.03)}});
 const q='M0-.92C.5-.92 .78-.6 .78-.1C.78 .42 .5 .9 0 .92C-.5 .9-.78 .42-.78-.1C-.78-.6-.5-.92 0-.92Z';P(q);fill(metal(m,-.95,.95));save();clip();box(-1,-1,2,2,lgx(-.8,0,.8,0,black(.22),white(.34),white(0),black(.36)));restore();P(q);stroke(0xFF2A1602,.05);
 P('M-.62-.5Q0-.8 .62-.5Q.68-.02 .16 .62Q0 .74-.16 .62Q-.68-.02-.62-.5Z');fill(m[5]);stroke(0xFF2A1602,.045);
 const v='M-.55-.45Q0-.7 .55-.45Q.58-.03 .12 .54Q0 .64-.12 .54Q-.58-.03-.55-.45Z';P(v);fill(lg(-.6,.6,0xFF2E2418,0xFF0D0A08,0xFF050403));save();clip();if(e.eq)show(e,-.5,.5,-.4,.3);else show(e,-.47,.47,e.text?-.36:-.42,e.text?.02:.0);P('M-.6-.7L-.02-.7L-.4 .5L-.6 .5Z');fill(white(.12));restore();
 mir(()=>L('M.3 .76Q.5 .6 .6 .36',at(m[3],.55),.035));dot(0,-.8,.05,m[3])}
/** The pyramid: n rows of triangles. f(row, place, up): their colour. */
function pyramid(x,y,w,h,n,f,lw=.02,edge=0xFFB9C4D0){const s=w/n,d=h/n;for(let j=0;j<n;j++)for(let i=0;i<2*j+1;i++){const up=i%2===0,a=x-(j+1)*s/2+i*s/2,t=y+j*d,g=s*.07;if(up)poly(a+g,t+d-g*.6,a+s/2,t+g,a+s-g,t+d-g*.6);else poly(a+g,t+g*.6,a+s-g,t+g*.6,a+s/2,t+d-g);fill(f(j,i,up))}if(lw){poly(x,y,x+w/2,y+h,x-w/2,y+h);stroke(edge,lw)}}
// ---- tiles. The sign under the number: pyramid, record, square of the floor, bars
function sign(c,x,y,r,k,hole){if(c===0){poly(x,y-r*1.08,x+r*1.12,y+r*.86,x-r*1.12,y+r*.86);fill(k)}if(c===1){dot(x,y,r,k);if(hole)dot(x,y,r*.3,hole)}if(c===2){rr(x-r*.92,y-r*.92,r*1.84,r*1.84,r*.25);fill(k)}if(c===3)for(let i=0;i<3;i++){const h=[1.3,2,.85][i]*r;rr(x-r*1.05+i*r*.75,y+r-h,r*.6,h,r*.12);fill(k)}}
function robotBack(w,h,o){const fh=block(w,h,[0xFF2C303D,0xFF14161E,0xFF07080C],[0xFFAAB5C1,0xFF5F6A76,0xFF262C34],{r:.16,shine:.22,low:0xFF000000});rr(w*.075,w*.075,w*.85,fh-w*.15,w*.1);stroke(lgx(0,0,w,fh,0xFFF5F9FC,0xFF66717E,0xFFDCE4EB),w*.02);
 pyramid(w/2,fh*.2,w*.66,fh*.5,4,(j,i)=>hue(.02+(i-j)*.075+j*.1+.12),w*.012,0xFF0A0B10);for(let i=0;i<9;i++)dot(w*(.18+i*.08),fh*.83,w*.022,hue(i/9))}
const seal=(x,y,r,c)=>{save();move(x,y);zoom(r);krom({eyes:'joy',c},CH,0xFF1C7C48);restore()};
// A Krom: brushed metal, the number cut in and painted
T.robot={ink:[0xFFD4141F,0xFFCB6E00,0xFF1249C2,0xFF14161B],rim:0xFFFFB71E,r:.16,draw(w,h,n,c){
 if(n<0)return robotBack(w,h);
 const fh=block(w,h,[0xFFFFFFFF,0xFFF1F4F7,0xFFD2D9E1],[0xFFCBD4DD,0xFF7C8895,0xFF333C47],{r:.16,shine:.7,low:0xFF2C3846});
 save();rr(0,0,w,fh,w*.16);clip();const r=new Rnd(17);for(let i=0;i<26;i++){const y=fh*(i+r.n())/26;line(0,y,w,y,r.n()<.5?white(.5):rgba(70,90,110,.07),w*.008)}restore();
 rr(w*.07,w*.07,w*.86,fh-w*.14,w*.105);stroke(rgba(98,114,132,.55),w*.016);
 if(n===0){seal(w/2,fh*.5,w*.37,0xFF3DF09A);return}
 const I=this.ink[c];bars(''+n,w/2,fh*.375,fh*.47,w*.74);const q=p;carve(k=>{p=q;fill(k)},I,w);carve(k=>sign(c,w/2,fh*.8,w*.105,k,c===1&&k===I?0xFFF1F4F7:0),I,w)}};
// B Gece: black glass, the number is made of light
T.robotB={ink:[0xFFFF4A50,0xFFFFC42E,0xFF52A8FF,0xFFF4F7FA],rim:0xFFFFC234,r:.16,draw(w,h,n,c){
 if(n<0)return robotBack(w,h);
 const fh=block(w,h,[0xFF2B2F3C,0xFF161821,0xFF0B0C12],[0xFFD3DCE5,0xFF7F8B98,0xFF39424D],{r:.16,shine:.16,low:0xFF000000});rr(w*.035,w*.035,w*.93,fh-w*.07,w*.13);stroke(lgx(0,0,w,fh,0xFFF5F9FC,0xFF7A8693,0xFFC9D3DD),w*.035);
 if(n===0){seal(w/2,fh*.5,w*.35,0xFF3DF09A);return}
 const I=this.ink[c];bars(''+n,w/2,fh*.375,fh*.47,w*.72);const q=p;for(const[k,a]of[[.12,.1],[.06,.2]]){p=q;stroke(at(I,a),w*k)}p=q;fill(I);sign(c,w/2,fh*.8,w*.1,I,c===1?0xFF14161E:0)}};
// ---- icons
const rays=(c,n=12,a0=0)=>{for(let i=0;i<n;i++){const a=a0+i*2*PI/n;poly(0,0,Math.cos(a)*1.7,Math.sin(a)*1.7,Math.cos(a+PI/n)*1.7,Math.sin(a+PI/n)*1.7);fill(c)}};
const K0=0xFF0B0C12;
const IC={};
IC.robot=[['Krom Kafa',0xFF4A2BC4,()=>{rays(white(.09));save();move(0,.02);zoom(.82);jacket(0xFFFF4FBE);krom({c:0xFFFF3B45});restore()}],
['Altın Kafa',0xFFA3123F,()=>{rays(white(.09),12,.13);save();move(0,.03);zoom(.8);jacket(0xFFFFD23A);altin({eq:[.5,.85,1,.67,.4]});restore()}],
['Disko Kafa',0xFFFF5FA8,()=>{line(0,-1.3,0,-.7,K0,.07);R(-.12,-.86,.24,.2,.05,0xFFB9C4D0,K0,.05);save();circ(0,.02,.74);clip();const y0=-.74;for(let j=0;j<8;j++){const a=-PI/2+(j+.5)*PI/8,y=.02+Math.sin(a)*.74,cw=Math.cos(a)*.74,n=9;for(let i=0;i<n;i++){const u=Math.sin(-PI/2+i*PI/n),v=Math.sin(-PI/2+(i+1)*PI/n),k=(i*5+j*3)%7;box(u*cw,.02+Math.sin(a-PI/16)*.74,(v-u)*cw,(Math.sin(a+PI/16)-Math.sin(a-PI/16))*.74,[0xFFF6FAFD,0xFF8FA0B2,0xFF33D0F0,0xFFD5DEE7,0xFF7C5CF0,0xFFFFE27A,0xFFAEBBC8][k])}}
 for(let j=1;j<8;j++){const a=-PI/2+j*PI/8;line(-.8,.02+Math.sin(a)*.74,.8,.02+Math.sin(a)*.74,0xFF2B3140,.028)}for(let i=1;i<9;i++){const u=Math.sin(-PI/2+i*PI/9);P(`M0-.72C${u*.98}-.5 ${u*.98} .54 0 .76`);stroke(0xFF2B3140,.028)}box(-1,-1,2,2,rg(-.28,-.32,.1,1.05,white(.5),white(0),black(.45)));restore();circ(0,.02,.74);stroke(K0,.06);
 S('M-.74-.22L-.06-.16L.06-.16L.74-.22L.62 .2Q.34 .32 .12 .1L0 .0L-.12 .1Q-.34 .32-.62 .2Z',K0,WHITE,.045);mir(()=>L('M.24-.08L.5-.1',0xFFFF4FBE,.07));P('M-.24 .4Q0 .58 .24 .4');stroke(K0,.14);stroke(WHITE,.06)}],
['Kaset Surat',0xFF12A79C,()=>{save();turn(-.07);R(-.84,-.56,1.68,1.14,.12,K0);R(-.78,-.5,1.56,1.02,.08,0xFFF4EFE2);R(-.68,-.41,1.36,.2,.03,0xFFFF5A3C);R(-.68,-.21,1.36,.09,0,0xFFFFC42E);R(-.68,-.12,1.36,.09,0,0xFF2FA8E8);R(-.6,-.18,1.2,.42,.2,K0);
 for(const s of[-1,1]){dot(s*.35,.03,.165,WHITE);for(let i=0;i<6;i++){const a=i*PI/3+.2;line(s*.35+Math.cos(a)*.1,.03+Math.sin(a)*.1,s*.35+Math.cos(a)*.16,.03+Math.sin(a)*.16,K0,.045)}dot(s*.35,.03,.075,K0)}P('M-.13 .0Q0 .14 .13 .0');stroke(0xFFFFC42E,.05);
 S('M-.46 .52L-.38 .32L.38 .32L.46 .52Z',0xFFC9C2B2,K0,.045);for(const x of[-.24,.24])dot(x,.43,.04,K0);restore()}],
['Plak Dede',0xFFFF9A24,()=>{rays(white(.12),10,.2);dot(0,0,.84,K0);for(const r of[.76,.68,.6,.52]){circ(0,0,r);stroke(0xFF3B404C,.026)}for(const a of[-.9,2.24]){P('M0 0L'+(Math.cos(a)*.82).toFixed(3)+' '+(Math.sin(a)*.82).toFixed(3)+'L'+(Math.cos(a+.38)*.82).toFixed(3)+' '+(Math.sin(a+.38)*.82).toFixed(3)+'Z');fill(white(.2))}dot(0,0,.42,0xFFE0313C);circ(0,0,.42);stroke(0xFFFFE9A0,.035);
 mir(()=>{L('M.07-.17Q.16-.26 .27-.15',WHITE,.06);dot(.16,-.05,.05,K0)});S('M0 .06C-.1-.02-.26 .02-.33 .16C-.22 .14-.1 .24 0 .15C.1 .24 .22 .14 .33 .16C.26 .02 .1-.02 0 .06Z',WHITE);L('M.86-.78L.74-.3L.5 .3',0xFF0B0C12,.15);L('M.86-.78L.74-.3L.5 .3',0xFFDCE4EB,.075);save();move(.48,.34);turn(.4);R(-.09,-.1,.18,.24,.04,0xFFDCE4EB,K0,.045);restore()}],
['Işık Piramidi',0xFF141022,()=>{box(-1.3,-1.3,2.6,2.6,rg(0,.1,.1,1.25,0xFF7A34E8,0xFF34187A,0xFF0D0A1C));for(let i=0;i<7;i++){const a=PI+PI*(i+.5)/7;poly(0,-.62,Math.cos(a-.05)*2,-.62+Math.sin(a-.05)*2,Math.cos(a+.05)*2,-.62+Math.sin(a+.05)*2);fill(at(hue(i/7),.5))}pyramid(0,-.68,1.6,1.26,4,(j,i)=>hue(.98+j*.1+Math.abs(i-j)*.05),.05,0xFFFFFFFF);box(-1.3,.62,2.6,.05,0xFFFFFFFF)}],
['Miyav 3000',0xFF1C74EE,()=>{rays(white(.09),12,.1);mir(()=>{S('M.18-.5L.66-.92L.74-.2Z',0xFF2A2F3B,K0,.06);S('M.38-.52L.6-.7L.62-.36Z',0xFFFF4FBE)});const q='M-.74-.2C-.72-.58-.36-.66 0-.66C.36-.66 .72-.58 .74-.2C.78 .3 .56 .66 0 .66C-.56 .66-.78 .3-.74-.2Z';P(q);fill(lg(-.7,.7,0xFF5B6373,0xFF2A2F3B,0xFF12141B));stroke(K0,.06);R(-.62,-.32,1.24,.46,.2,0xFF05060A,0xFFC9D3DD,.05);
 mir(()=>{P('M.12-.06Q.3-.34 .48-.06');stroke(at(0xFF3DF09A,.3),.2);stroke(0xFF3DF09A,.1)});S('M-.09 .22L.09 .22L0 .33Z',0xFFFF4FBE);L('M0 .33Q-.06 .47-.2 .42M0 .33Q.06 .47 .2 .42',0xFFDCE4EB,.045);mir(()=>L('M.36 .28L.92 .18M.36 .38L.9 .44',0xFFDCE4EB,.035));for(let i=0;i<5;i++)dot(-.2+i*.1,-.5,.032,hue(i/5))}],
['Tuş Sırıtış',0xFFFFCB1F,()=>{rays(rgba(255,120,0,.16),12);mir(()=>{L('M.3-.66L.44-.98',K0,.09);dot(.44,-.98,.1,0xFFE0313C);R(.66,-.2,.2,.4,.07,0xFF8B98A6,K0,.05)});P('M-.7-.36Q-.66-.74 0-.74Q.66-.74 .7-.36L.72 .5Q.7 .78 .4 .78L-.4 .78Q-.7 .78-.72 .5Z');fill(lgx(-.7,-.7,.6,.8,0xFFFF6B5E,0xFFD81E2C,0xFF7E0914));stroke(K0,.06);R(-.54,-.52,1.08,.44,.12,K0);show({eyes:'wink',c:0xFF2FD3F5},-.48,.48,-.46,-.14);
 R(-.6,.06,1.2,.52,.1,K0);for(let i=0;i<6;i++)R(-.545+i*.183,.105,.17,.43,.03,WHITE);for(const i of[0,1,3,4])R(-.545+(i+1)*.183-.065,.105,.115,.25,.02,K0)}],
['Demir El',0xFF23B35F,()=>{rays(white(.1),14);save();move(-.02,.06);turn(.08);
 save();move(.24,-.38);turn(.16);R(-.3,-.44,.6,.8,.1,K0);R(-.25,-.39,.5,.7,.07,0xFFF4F7FA);bars('7',0,-.12,.36,.28);fill(0xFFD4141F);restore();
 S('M-.36 1.3L-.3 .62L.42 .62L.5 1.3Z',0xFF23262F,K0,.06);R(-.38,.56,.86,.16,.06,0xFFF7CB5C,K0,.05);S('M-.42 .1C-.42-.06 .5-.06 .5 .12L.44 .58L-.32 .58Z',lg(-.1,.6,0xFFF5F9FC,0xFF9AA7B4,0xFF5A6673),K0,.06);
 for(let i=0;i<3;i++){const x=.0+i*.2;R(x-.1,-.12+i*.03,.19,.36,.08,0xFFC9D3DD,K0,.05);line(x-.06,.05+i*.03,x+.05,.05+i*.03,K0,.035)}save();move(-.36,.24);turn(-.55);R(-.12,-.62,.23,.64,.1,0xFFDCE4EB,K0,.055);for(const y of[-.4,-.2])line(-.09,y,.08,y,K0,.035);dot(0,-.5,.045,0xFF2FD3F5);restore();dot(.06,.4,.075,0xFFE0313C);restore()}],
['Semaver 3000',0xFFE2542B,()=>{rays(white(.1),12,.2);S('M-.26-.82L.26-.82L.2-.58L-.2-.58Z',0xFFF4EFE2,K0,.055);L('M-.2-.7L.2-.7',0xFFE0313C,.05);L('M-.1-.9C-.2-1-.02-1.06-.12-1.2M.12-.9C.02-1 .2-1.06 .1-1.2',white(.85),.06);mir(()=>{circ(.68,-.12,.16);stroke(K0,.17);stroke(0xFFF7CB5C,.08)});const q='M-.42-.58L.42-.58C.68-.42 .72 .0 .56 .28L.34 .56L-.34 .56L-.56 .28C-.72 .0-.68-.42-.42-.58Z';P(q);fill(metal(GO,-.6,.6));stroke(K0,.06);
 R(-.52,-.36,1.04,.4,.17,K0,0xFFFFF0B8,.045);show({eyes:'joy',c:0xFF2FD3F5},-.44,.44,-.32,.02);R(-.44,.56,.88,.14,.05,0xFFC0831F,K0,.05);R(-.07,.18,.14,.16,.04,0xFFE0313C,K0,.045);L('M0 .34L0 .44L.1 .5',K0,.1);save();move(.58,.62);S('M-.17-.28C-.17-.08-.08-.06-.09 .02C-.1 .12-.18 .14-.16 .28L.16 .28C.18 .14 .1 .12 .09 .02C.08-.06 .17-.08 .17-.28Z',0xFFC8391A,K0,.05);L('M-.12-.2L.12-.2',0xFFFFB08A,.05);restore()}]];
/** The frame: a chrome dial with a ring of lamps. */
function avatar(th,x,y,r,i,o={}){const[,bg,f]=IC[th][i];save();move(x,y);const K=o.k===undefined?1:o.k;zoom(r*K);dot(.03,.07,1,black(.45));circ(0,0,1);fill(lgx(-.7,-.7,.7,.7,0xFFFFFFFF,0xFF8F9BA8,0xFFF1F5F9,0xFF4A535E));dot(0,0,.945,0xFF0A0B10);for(let j=0;j<20;j++){const a=j*PI/10-PI/2;dot(Math.cos(a)*.87,Math.sin(a)*.87,.045,o.c?at(o.c,1):hue(j/20))}
 save();circ(0,0,.79);clip();box(-1,-1,2,2,bg);box(-1,-1,2,2,rg(-.25,-.35,.1,1.15,white(.2),white(0),black(.3)));zoom(.79);f();restore();circ(0,0,.79);stroke(0xFF0A0B10,.035);restore()}

function edge(s,w,h,o){rr(-o,-o,w+o*2,h+o*2,w*.16+o)}
function rim(s,w,h){const fh=h*.92;edge(s,w,fh,-w*.035);stroke(0xFFFFB71E,w*.08);edge(s,w,fh,-w*.035);stroke(0xFFFFF4C4,w*.02);for(const x of[.12,.88])for(const y of[.12,fh/w-.12]){dot(x*w,y*w,w*.062,0xFF0A0B10);dot(x*w,y*w,w*.042,0xFFFF3B45)}}
