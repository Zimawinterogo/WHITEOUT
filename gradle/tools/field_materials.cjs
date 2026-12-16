/* Deterministic GUI materials. Run with node tools/field_materials.cjs. */
const fs = require("node:fs");
const path = require("node:path");
const zlib = require("node:zlib");
const dir = path.resolve(__dirname, "../src/main/resources/assets/whiteout/textures/gui/field");
fs.mkdirSync(dir, {recursive: true});
function chunk(name, data) {
  const body = Buffer.concat([Buffer.from(name), data]);
  let crc = -1;
  for (const byte of body) {
    crc ^= byte;
    for(let bit=0;bit<8;bit++) crc=(crc>>>1)^((crc&1)?0xedb88320:0);
  }
  const head=Buffer.alloc(4), tail=Buffer.alloc(4);
  head.writeUInt32BE(data.length);tail.writeUInt32BE((~crc)>>>0);
  return Buffer.concat([head,body,tail]);
}
function material(name, rgb, grain) {
  const w=256,h=128, pixels=Buffer.alloc((w*3+1)*h);
  let seed=18473;
  for(let y=0;y<h;y++) for(let x=0;x<w;x++) {
    seed=(Math.imul(1664525,seed)+1013904223)>>>0;
    const noise=seed/4294967296;
    const tone=grain(x,y,noise)+4*Math.sin(x/49+y/33)-5*(y/h);
    for(let k=0;k<3;k++)pixels[y*(w*3+1)+1+x*3+k]=Math.max(0,Math.min(255,Math.round(rgb[k]+tone)));
  }
  const header=Buffer.alloc(13);
  header.writeUInt32BE(w);header.writeUInt32BE(h,4);header[8]=8;header[9]=2;
  fs.writeFileSync(path.join(dir,name+".png"),Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk("IHDR",header),chunk("IDAT",zlib.deflateSync(pixels)),chunk("IEND",Buffer.alloc(0))]));
}
material("keycap",[213,198,158],(x,y,n)=>8*Math.cos(y/21)+4*Math.sin((x+y/5)/6)+(n-.5)*16+((x+3*y)%157===0?8:0));
material("canvas",[53,58,48],(x,y,n)=>((x+y)%5===0?10:-2)+(x%3===0?-3:0)+(n-.5)*10);
material("paper",[221,211,181],(x,y,n)=>(n-.5)*9-11*Math.exp(-x/8)-8*Math.exp(-(255-x)/10)+(y%28===0?-2:0));
material("slate",[62,66,57],(x,y,n)=>(n-.5)*9+(y%23===0?-4:0));
material("steel",[74,84,77],(x,y,n)=>Math.sin(y*2.2)*4+(n-.5)*9+9*Math.sin(x/36));
material("oxide",[98,82,61],(x,y,n)=>Math.sin(y*2.2)*4+(n-.5)*14+9*Math.sin(x/23+Math.sin(y/8)));
material("cork",[123,99,68],(x,y,n)=>(n-.5)*24+4*Math.sin(x*.7+y*.4));
