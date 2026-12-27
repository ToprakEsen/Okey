// Writes app/src/main/res/raw/art.txt: the tiles and profile icons of the themes as drawing steps (Art.java plays them).
// node tools/art/record.js [demo.html]   With a demo page, its drawing code is first copied to art.js.
'use strict';
const fs = require('fs'), path = require('path');
const src = path.join(__dirname, 'art.js'), robot = path.join(__dirname, 'art-robot.js'), out = path.join(__dirname, '../../app/src/main/res/raw/art.txt');
if (process.argv[2]) {
  const page = fs.readFileSync(process.argv[2], 'utf8').replace(/\r/g, ''), a = page.indexOf('// ---- the drawing words'), b = page.indexOf('// ---- the tables of the seven themes');
  if (a < 0 || b < 0) throw Error('no drawing code in ' + process.argv[2]);
  if (page.includes('IC.robot=')) fs.writeFileSync(robot, page.slice(a, b) + page.split('\n').filter(l => /^function (edge|rim)\(/.test(l)).join('\n') + '\n');
  else fs.writeFileSync(src, page.slice(a, b));
}

let ops = [];
const n = v => { const s = (Math.round(v * 1e4) / 1e4).toString().replace(/^(-?)0\./, '$1.'); return s === '-0' ? '0' : s; };
const N = (...v) => v.map(n).join(' ');
const hex = c => {
  const m = /^rgba\((\d+),(\d+),(\d+),([\d.]+)\)$/.exec(c);
  if (!m) throw Error('colour ' + c);
  return [Math.round(m[4] * 255), +m[1], +m[2], +m[3]].map(x => x.toString(16).padStart(2, '0')).join('');
};

global.Path2D = class {
  constructor(s) { this.s = s instanceof Path2D ? s.s : s || ''; }
  moveTo(x, y) { this.s += 'M' + N(x, y); }
  lineTo(x, y) { this.s += 'L' + N(x, y); }
  quadraticCurveTo(a, b, x, y) { this.s += 'Q' + N(a, b, x, y); }
  bezierCurveTo(...v) { this.s += 'C' + N(...v); }
  closePath() { this.s += 'Z'; }
  rect(x, y, w, h) { this.s += 'R' + N(x, y, w, h, 0); }
  roundRect(x, y, w, h, r) { this.s += 'R' + N(x, y, w, h, r); }
  arc(x, y, r, a, b) { this.s += b - a > 6.28 ? 'E' + N(x, y, r, r) : 'U' + N(x, y, r, a, b); }
  ellipse(x, y, a, b) { this.s += 'E' + N(x, y, a, b); }
  addPath(q, m) { this.s += m ? 'T' + N(...m.v) + ' ' + q.s + 'T1 0 0' : q.s; }
};
// only moved and scaled evenly: scale, x, y
global.DOMMatrix = class { constructor() { this.v = [1, 0, 0]; } translate(x, y) { this.v[1] += x * this.v[0]; this.v[2] += y * this.v[0]; return this; } scale(s) { this.v[0] *= s; return this; } };
global.matchMedia = () => ({ matches: true });

class Pen {
  constructor() { this.globalAlpha = 1; this.kept = []; this.shadowColor = null; this.dash = ''; }
  save() { this.kept.push([this.globalAlpha, this.shadowColor]); ops.push('('); }
  restore() { [this.globalAlpha, this.shadowColor] = this.kept.pop(); ops.push(')'); }
  translate(x, y) { ops.push('t' + N(x, y)); }
  rotate(a) { ops.push('r' + n(a)); }
  scale(x, y) { ops.push('z' + N(x, y)); }
  transform(a, b, c) { ops.push('k' + n(c)); }
  clip(p) { ops.push('P' + p.s, 'c'); }
  setLineDash(v) { ops.push('d' + N(...v)); }
  paint(c) { return typeof c === 'string' ? hex(c) : c; }
  fill(p) {
    ops.push('P' + p.s);
    if (this.shadowColor) ops.push('h' + N(this.shadowBlur, this.shadowOffsetX, this.shadowOffsetY));
    if (this.fillStyle.tex) ops.push('x' + this.fillStyle.tex + ' ' + n(this.globalAlpha)); else ops.push('f' + this.style(this.fillStyle));
  }
  stroke(p) { ops.push('P' + p.s, 's' + n(this.lineWidth) + ' ' + this.style(this.strokeStyle)); }
  fillRect(x, y, w, h) { if (typeof this.fillStyle === 'string') ops.push('b' + N(x, y, w, h) + ' ' + hex(this.fillStyle)); else ops.push('PR' + N(x, y, w, h, 0), 'f' + this.style(this.fillStyle)); }
  style(c) { return typeof c === 'string' ? hex(c) : c.head + ' ' + c.stops.join(' '); }
  gradient(head) { const s = []; return { head, stops: s, addColorStop: (k, c) => s.push(hex(c)) }; }
  createLinearGradient(...v) { return this.gradient('l' + N(...v)); }
  createRadialGradient(x, y, a, x1, y1, b) { return this.gradient('o' + N(x, y, a, b)); }
  createPattern() { throw Error('pattern'); }
  fillText() { throw Error('text'); }
}

const list = [];
const run = (file, make) => {
const code = 'let ops;' + fs.readFileSync(file, 'utf8').replace(/^const (txt|outline)=/gm, 'let $1=') + `
;const st={ki:1,kt:'a'};
// numbers are drawn by the app
const number=()=>{if(ops[ops.length-1]!=='N')ops.push('N')};
weave=()=>{g.fillStyle={tex:'w'};g.fill(p)};
woof=()=>{g.fillStyle={tex:'o'};g.fill(p)};
tone=a=>{g.fillStyle={tex:'t'};const k=g.globalAlpha;g.globalAlpha*=a;g.fill(p);g.globalAlpha=k};
// words: only centred poster letters are in use
const word=(s,x,y,z,c,al,f,lw)=>{if(al!==MID||f!==FAT)throw Error('letters '+s);ops.push('u'+[x,y,z,lw].map(v=>Math.round(v*1e4)/1e4).join(' ')+' '+hex(cs(c))+' '+s.replace(/ /g,'_'))};
txt=(s,x,y,z,c,al,f)=>word(s,x,y,z,c,al,f,0);outline=(s,x,y,z,c,al,f,lw)=>word(s,x,y,z,c,al,f,lw);
const put=(name,f)=>{ops=[];g=new Pen();f();
 // a shape that is set twice is written once
 const o=[];let last='';for(const q of ops){if(q[0]==='P'){if(q===last)continue;last=q}o.push(q)}list.push(name+'='+o.join('|'))};` + make;
new Function('hex', 'Pen', 'take', 'list', code.replace(/\bops=\[\]/g, 'ops=take()'))(hex, Pen, () => ops = [], list);
};
run(src, `const real=lined,TT={...T,kahve:T.kahveA||T.kahve},IK={...IC,kahve:KI[1]||IC.kahve};IC.kahve=IK.kahve;T.kahve=TT.kahve;
['kahve','kece','otag','cini','serit','tuhaf','maske'].forEach((th,k)=>{
 num=digits=stitched=lined=number;
 for(let c=0;c<4;c++)put('t'+k+c,()=>TT[th].draw(100,136,8,c));
 put('t'+k+'*',()=>TT[th].draw(100,136,0,-1));put('t'+k+'-',()=>TT[th].draw(100,136,-1,-1));put('t'+k+'!',()=>rim(th,100,136));
 lined=real;
 if(IK[th].length!==10)throw Error(th+' has '+IK[th].length+' icons');
 IK[th].forEach((v,i)=>{put('i'+k+i+' '+v[0],()=>avatar(th,0,0,1,i))})});`);
// here the number is made of bars; the sign under it is part of the picture
run(robot, `
const real=bars,cut=carve;let skip=0;
bars=()=>{number();skip=1};carve=(f,c,w)=>{if(skip)skip=0;else cut(f,c,w)};
for(let c=0;c<4;c++)put('t7'+c,()=>T.robot.draw(100,136,8,c));
put('t7*',()=>T.robot.draw(100,136,0,-1));put('t7-',()=>T.robot.draw(100,136,-1,-1));put('t7!',()=>rim('robot',100,136));
bars=real;carve=cut;
IC.robot.forEach((v,i)=>put('i7'+i+' '+v[0],()=>avatar('robot',0,0,1,i)));
`);
fs.mkdirSync(path.dirname(out), { recursive: true });
fs.writeFileSync(out, list.join('\n') + '\n');
console.log(list.length + ' pictures, ' + fs.statSync(out).size + ' bytes');
