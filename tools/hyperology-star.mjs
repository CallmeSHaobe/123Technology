// Run from the repository root with Node 22+. Coordinates are for a south-facing controller.
import { gzipSync, gunzipSync, deflateSync, crc32 } from 'node:zlib';
import { copyFileSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';

const root = 'src/main/resources/assets/123technology';
const exportAll = process.argv.includes('--export');
const exportTemple = exportAll || process.argv.includes('--temple');
const controllerY=19, coreFront=21;
const {abs,min,max,cos,sin,hypot,sqrt,atan2,round,floor,PI}=Math;
const names=['HyperologyGodMachine','AtomicSplitter','AtomicConstructor','FinalHyperologyReactor',
             'SupercriticalFieldEmitter','LogPolymerization','LogObservation'];
const keys = '0123456789ABCDEFGHIJKLMNOP~';
// J is the solid gold-colored Divine Antimony Crown Machine Casing on all seven parts.
const colors = ['6c737c','6c878b','8c9590','7c748b','71697f','6e8590','777f90','656f7f','6c7685','93b0a8',
                '719a9b','8a8ca4','9e9e84','6d7282','707a8a','697481','30536a','93b0a8',
                '12171c','e8b449','b1c2e3','fff1b2','fff1b2','fff1b2','fff1b2','12171c','f4525c'];
// The controller and three stabilizers of each tower occupy the four raised core sockets.
const sockets = new Set();
const grid = new Uint16Array(205 * 205 * 127);
const index = (x,y,z) => (y * 205 + z + 102) * 205 + x + 102;
const bounds = names.map(() => [102,-102,102,-102,0]);
let owner = 0;
function put(x,y,z,k) {
  if (max(abs(x),abs(z))>102 || y<0 || y>126 || k.length!==1 || !keys.includes(k)) throw Error([x,y,z,k]);
  const i=index(x,y,z);
  if (grid[i] && !(owner && grid[i]===keys.indexOf('P')+1 && (k==='~'||k==='I'))) throw Error('overlap '+[x,y,z]);
  if (k==='P') sockets.add(i);
  grid[i]=(owner<<5)+keys.indexOf(k)+1;
}

function profile(y, ...points) {
  if (y <= points[0]) return points[1];
  for (let i=2;i<points.length;i+=2) {
    if (y <= points[i]) {
      const t=(y-points[i-2])/(points[i]-points[i-2]);
      return points[i-1]+t*(points[i+1]-points[i-1]);
    }
  }
  return points.at(-1);
}

function temple(x,y,z) {
  const a=Math.abs(x), b=Math.abs(z), u=Math.max(a,b), w=Math.min(a,b);
  const octagon=Math.max(u,.7071*(a+b));
  let k='';
  if (y<=9) {
    // Exact axial distances keep the eight ribs symmetric at integer cutoffs across JS engines.
    const r=hypot(a,b), diagonal=w>u*(Math.SQRT2-1);
    const along=diagonal?(a+b)*Math.SQRT1_2:u, side=diagonal?(u-w)*Math.SQRT1_2:w;
    const radius=[26,26,25,24,24,24,25,24,22,22][y];
    if (octagon<=radius && (octagon>radius-4 || y===0 || y===6 || side<3 || r<7))
      k='I93IIJ93IJ'[y];
    if (along>=16 && along<25 && side<=5 && y>=1)
      k=side>=4?'9':y===9?'J':y===8?'I':side<=1 && y>=5?'K':'3';
    if (along>=19 && along<25 && side<=3 && y>=2 && y<=8)
      k=side>2?'J':y===8?'J':y===2?'9':'D';
    // Close the plinth below the terrace with the same bands as the rest of the base.
    if (y<=4 && z>=23 && z<=26 && a<=9) k=a===9?'9':a===8 || y===4?'J':'I93I'[y];
  }
  if (y>=7 && y<=38) {
    const r=profile(y,7,22,12,22,17,19,32,14,38,14);
    const trim=Math.min(w,u-w);
    if (octagon<r && (octagon>=r-3 || y<11 || y>=36 || octagon<6)) {
      k=trim<1.6?'K':trim<2.8?'J':trim<4?'9':octagon<r-1.6?'3':'I';
      if (y%4===0 || y===10 || y===35) k='J';
      else if (y===38) k='9';
    }
  }
  if ((y>=34 && y<=46) || (y>=76 && y<=101)) {
    const upper=y>=76, t=upper?y-76:46-y;
    const radius=(upper?4:5)+Math.floor(t/3)*4;
    const edge=Math.max(u,(u+w)*.602);
    if (edge<=radius && (edge>radius-5 || t%3===0 || w<3)) {
      k='JI3'[t%3];
      if (w<2) k='K';
      else if (w<4) k='J';
      else if (u-w<2) k='8';
      if (t<3) k='A';
    }
    if (y>=79 && w<2 && u>=7) k='';
    if (y>=85 && y<=100 && w===0 && u<=radius-2) k='K';
  }
  if (y>=70 && y<=105) k=cornerPendant(u,w,y) || k;
  if (y>=102) {
    const r=profile(y,102,34,104,34,105,26,108,23,109,18,111,17,112,12,113,12,114,6,119,1);
    if (Math.max(u,(a+b)*.6)<=r && (u>=r-4 || y===102 || y===104 || w<=3 || y>=112)) {
      k=[102,104,108,111,113].includes(y) || y>=116?'J':w===0?'K':'I';
      if (y===103) k='9';
    }
  }
  if (y>=15 && y<=36 && w>5 && w<=11 && Math.abs(u-profile(y,15,20,28,16,36,14))<=1.55)
    k=w===8?'K':w===6 || w===10?'J':'I';
  if (y>=46 && y<=76 && u<=1 && Math.abs(y-61)>11) k=u===0?'A':'K';
  return k;
}
function isle(x,y,z){
  const a=abs(x),b=abs(z),u=max(a,b),w=min(a,b),s=a+b,d=u-w;
  if(u>15||y<9||y>20)return '';
  const edge=max(u,s*.7071),rib=min(w,d*.7071),r=hypot(a,b);
  let k='';
  if(y<=15){
    const R=[1,3,5,7,9,11,13][y-9];
    if(edge<=R&&(edge>R-2.8||rib<1.6||r<3.6))
      k=y===9?'L':y===10?'J':rib<.8?'K':rib<1.6?'I':y===13?'8':'I';
    if(y>=11&&u>=5&&u<=13&&w<=1&&y>=11+abs(9-u)*.74)
      k=y===11?'J':w===0?'8':'I';
  }
  if(y>=14&&y<=18){
    const R=[12,13,14,14,14][y-14];
    if(edge<=R&&(y>=17||edge>=R-2.4||rib<2||r<5)){
      k=y===14?'8':y===15?'I':y===16&&edge>12&&rib>1.8?'8':'I';
      if(y===17&&edge>13&&rib<1.5)k='J';
      if(y===18){
        k=edge>13?'I':edge>12?'8':'D';
        if(rib<.9&&r>7)k='I';
        if(abs(r-10)<.55)k=rib<1?'J':'K';
        if(abs(r-6.75)<.55)k=rib<1?'8':'I';
        if(r<=4.2)k=r>3?'I':r>1.5?'8':'I';
        if(u===0)k='K';
      }
    }
  }
  if(u>=12&&u<=15&&w<=4&&y>=14&&y<=18&&u-12<=y-12){
    k=w===4?'I':w===3?'K':y===16&&u===15?'L':y===14?'J':y===18&&u===14?'8':'I';
    if(w===3&&u===15&&y>=17)k='J';
  }
  if(w>=9&&u<=12&&s>=20&&y>=13&&y<=20&&
    d<=(y===20?0:y>=19?1:2)&&s<=min(24,21+(y-13))){
    k=y===20||y===14?'J':d===0&&y<18?'8':d===2?'K':'I';
    if(y>=19&&s!==22)k='';
  }
  if(y===18&&w<=3&&u>=8&&u<=14){
    k=max(w,abs(u-11))===2?'J':'I';
    if(!w&&u===11)k='L';
  }
  if(y===controllerY && !w && u===11)k='P';
  return k;
}
const docks=[
  [0,-78],[55,-55],[78,0],[55,55],
  [0,78],[-55,55],[-78,0],[-55,-55]
];
// Example arrangement for the orthographic views only.
const exampleLayout=[2,5,4,8,7,1,3,6];
const heights=[0,39,39,47,49,53,55];
function tower(type,x,y,z){
  const a=abs(x),b=abs(z),u=max(a,b),w=min(a,b),r=hypot(a,b),s=y-controllerY;
  if(s<0||s>=heights[type]||u>13)return '';
  const edge=max(u,.7071*(a+b)),rib=min(w,(u-w)*.7071),t=atan2(z,x);
  let k='';
  // Common eight-sided lower housing. The 17 x 4 hatch panel faces the same direction on all six machines.
  if(s<=6){
    if(edge<=[11,11,10,10,10,11,10][s])k=s===0?'S':s===5?'I':s===6?'D':rib<1?'8':'I';
    if(a>=7&&a<=9&&b>=6&&b<=9&&a+b<=18)k=s===5?'J':a===8?'K':'S';
    if(u>=9&&u<=11&&w<=4)k=w===4?'S':s===2?'8':s===3?'A':'I';
    if(z===11&&a<=9){
      k=a===9?(s===5?'J':'K'):s===0?(!x?'~':'I'):s<5?'H':s===5?'I':a>7?'K':'8';
    }
    if(s===6&&r<=8)k=r>7?'J':'I';
    return k;
  }
  if(type===1){
    // Feed chute and two staggered toothed rolls. Each shaft seats in the end plates.
    if(s<=19){
      const size=profile(s,7,9,10,9,13,7,16,10,19,11);
      if(edge<=size)k=s===10||s===16?'J':s===8?'8':rib<.7?'K':s===13?'A':'I';
      if(a<=8&&b>=6&&b<=9&&s>=14)k=s===19?'S':a%4===0?'K':s===17?'8':'I';
      if(s>=16&&a<=9&&b===10)k=s===17?'J':'I';
    }
    if(s>=10&&s<=21&&a>=8&&a<=10&&b>=4&&b<=7)k=s===12||s===19?'J':b===7?'K':'S';
    if(s>=17&&s<=29&&a>=3&&a<=9&&b>=7&&b<=9){
      const d=hypot(a-6,s-23);
      if(s<=21||d<=3.35)k=d<2.6?'8':d<3.6?'K':s===18?'J':'I';
    }
    if(s>=27&&s<=38){
      const c=round(profile(s,27,9,30,9,34,11,38,12));
      if(a<=12&&a>=c-1&&a<=c+1&&b<=8)k=a<c?'J':b===8?'K':b%4===0?'8':'I';
      if(a>=c-3&&a<=c&&b>=7&&b<=9)k=s===38||s===29?'J':b===9?'K':'I';
      if(a>=c-2&&a<=c&&s%3===0&&b<=6)k=a===c-2?'S':'D';
    }
    const dx=a-6,dy=s-24,d=hypot(dx,dy);
    if(d<=5.7&&b<=7){
      const tooth=cos(atan2(dy,dx)*8+(x<0?0:PI));
      if(d<=4.55||tooth>-.04){
        k=b===7?(d>4.5?'K':d>3.5?'I':'G'):z%3===0?'K':tooth>0?'S':'I';
      }
    }
    if(d<=5.4&&b===10&&(d<4.2||cos(atan2(dy,dx)*8+(x<0?0:PI))>-.1))k=d>=3.3?'K':d>=2.4?'J':'I';
    if(d<2.4&&b<=11)k=d<=1.1?'8':b===11?'S':'I';
  }
  if(type===2){
    // Forging frame, four tie rods and stepped dies.
    if(s<=17){
      const size=profile(s,7,10,10,10,13,8,15,7,17,9);
      if(edge<=size)k=s===11||s===16?'J':s===10?'S':s===17?'K':rib<.7?'8':'I';
    }
    if(s>=7&&s<=34&&a>=6&&a<=10&&b>=5&&b<=9){
      const d=hypot(a-8,b-7);
      if(d<=2.5)k=s<=13||s>=28?(s===12||s===29?'J':d>2?'K':'I'):d<=1.5?'K':a===8?'8':'S';
      if(s>=15&&s<=25&&d>1.5)k='';
      if((s===15||s===26)&&d<=2.5)k='J';
    }
    if(s>=9&&s<=30&&a>=10&&a<=12&&b<=3)k=s===12||s===27?'J':a===11&&b===3?'K':b===0?'8':'I';
    if(s>=17&&s<=19&&a<=6&&b<=5)k=s===19?'S':s===18?'I':'K';
    if(s>=22&&s<=24&&a<=6&&b<=5)k=s===22?'S':s===23?'I':'J';
    if(s>=24&&s<=32&&r<=(s===27||s===29?5:3.75))k=s===27?'J':s===29?'I':rib<1?'K':'S';
    if(s>=29&&s<=38){
      const size=[10,11,12,12,11,9,8,6,5,4][s-29];
      if(edge<=size&&b<=11)k=s===31||s===36?'J':s===32?'S':s===34?'8':rib<.88?'K':'I';
      if(r<=3&&s===38)k=r<2?'B':'J';
    }
  }
  if(type===3){
    // Three independently banded pressure vessels with alternating pitches.
    if(s<40){
      const h=(s-7)%11;
      const R=[8,9,8,7.8,7,7,7,7.8,8,9,8][h];
      if(r<=R)k=h===1||h===9?'S':h===2||h===8?'J':h<2||h>8?'I':rib<.7?'I':rib<1.45?'K':h===5?'G':'T';
      if(r>=8.7&&r<10.5&&rib<.85)k=s%11===1?'J':w<1?'8':'I';
      if(h===0&&r<10)k='I';
    }
    for(let j=0;j<3;j++){
      const tilt=(j===1?-1:1)*.32;
      const v=abs(s-12-11*j-tilt*x);
      if(r>=8.2&&r<12.5&&v<1.74)k=v<.61?(r>=10.4?'J':'8'):v<1.2?'I':'K';
    }
    if(s>=39&&s<=46){
      const R=[10,11,10,9,8,7,5,4][s-39];
      if(r<=R&&r>=2.6)k=s===40||s===45?'J':rib<.65?'K':s===43?'8':'I';
      if(r<2.6&&s<44)k=s===43?'G':'B';
    }
    if((s<=11||s>=36&&s<=43)&&a>=6&&a<=8&&b>=6&&b<=8)
      k=s===43||s===11?'J':a===7?'K':'I';
  }
  if(type===4){
    // Two axial windings. Recessed pole pieces and separate support yokes.
    const d=min(abs(s-16),abs(s-36)),e=hypot(x,d);
    if(d>=8){
      if(edge<=(d===8?6:d===9?9:d===10?10:d===11?7:4))k=d===9?'J':d===10?'I':d===8?'8':'S';
      if(r<2.7&&s>=46)k=s===48?'L':'8';
    }
    if(e>7.7&&e<11.45&&b<=3)k=e>10.2?'I':e<8.85?'J':b===3?'K':'8';
    if(e>9.6&&e<=12.2&&b<=1)k=b===0?'S':'I';
    if(a>=9&&a<=12&&d<=3&&b<=4)k=a===12?'S':d===3?'J':b===4?(a===10?'A':'K'):'I';
    if(s>=24&&s<=28&&edge<=10)k=s===24||s===28?'K':s===26?(rib<1?'J':'8'):'I';
    if(s>=7&&s<=46&&a<=2&&z<0&&abs(z+round(sqrt(max(0,100-d*d))))<=1)k=a===0?'K':'I';
    const upper=s>=26, winding=upper?'K':'8',turn=abs(sin(atan2(s-(upper?36:16),x)*8));
    if(e<8.4&&b<=7) k=b===7?'S':b%3===1?'J':'I';
    if(e<7.55&&e>=4.8&&b<=8)k=turn>.92?'I':turn<.24?'S':winding;
    if(e>=5.4&&e<7.2&&b===9&&turn>.36)k=winding;
    if(e<5&&b>=5)k=e>3.9&&b<8?'J':'';
    if(e<=4.1&&b<=4)k=e>3?'K':e>1.5?'I':winding;
    if(e<2.85&&b<=6)k=e>1.7?'S':'B';
    if(e>=7.7&&e<9.5&&b<=6&&a*d<7)k=b===6?'J':'S';
  }
  if(type===5){
    // Four wound feeds enter a compression die and leave as bundled rods.
    if(s<=14&&edge<=(s<=10?10:9))k=s===9||s===14?'J':rib<.8?'K':s===11?'T':'I';
    if(s>=11&&s<=35){
      const R=profile(s,11,8,18,8.2,25,5,30,4.6,35,6.6);
      if(r<=3.35)k=r<1.6?'B':s%6===0?'J':rib<.8?'V':'B';
      for(let j=0;j<4;j++){
        const theta=.133*(s-12)+j*PI*.5+.38;
        const dx=x-R*cos(theta),dz=z-R*sin(theta);
        const radial=dx*cos(theta)+dz*sin(theta), d=hypot(dx,dz);
        if(d<2.8)k=radial<0?'I':d<1.45?'T':d>2.42?'S':'I';
        if(d<3.2&&radial>1.3&&abs(dx*sin(theta)-dz*cos(theta))<1.32)k=j%2?'J':'K';
      }
      if(s===13||s===14||s===29||s===30||s===33||s===34){
        if(r<R+3.1&&r>R-2.4)k=s===14||s===30||s===34?'J':'I';
      }
    }
    if(s>=33&&s<=42){
      const size=[9,10,11,11,10,9,8,7,6,6][s-33];
      if(edge<=size)k=r<4?'B':s===35||s===40?'J':s===36?'S':rib<.65?'K':'I';
    }
    if(s>=35&&s<=45&&w<=2&&u<=profile(s,35,13,38,12,43,9,45,7)&&u>=5){
      k=s===35||s===44?'J':w===1?'K':'I';
    }
    if(s>=40&&s<=52&&a<=5&&b<=5){
      const p=round(x/4),q=round(z/4);
      const rod=max(abs(x-p*4),abs(z-q*4)),top=52-2*(abs(p)+abs(q));
      if(rod<=1&&s<=top)k=s===top?'J':s===top-1?'I':rod===0?'B':x===p*4||z===q*4?'G':'T';
    }
    if(s>=42&&s<=45&&u<=7&&a+b<=12&&u>=5)k=s===42||s===45?'K':s===43?'I':'J';
  }
  if(type===6){
    // Vertical telescope. Trunnions, segmented outer bezel, iris and central pupil.
    if(s<28){
      const R=profile(s,7,10,11,10,15,7,20,5,24,7,27,6);
      if(edge<=R) k=s===10||s===15||s===23?'J':w===0?'K':rib<1.3?'8':'I';
      if(s>=9&&s<=18&&a>=6&&a<=8&&b>=5&&b<=7)k=s===17?'J':'S';
    }
    if(s>=13&&s<=39){
      const A=round(profile(s,13,6,18,7,26,12,39,12));
      if(abs(a-A)<=1&&b<=3)k=s===19||s===31||s===39?'J':b===3?(a===A?'8':'K'):'I';
    }
    const v=s-37,d=hypot(x,v),theta=atan2(v,x);
    const notch=abs(sin(theta*6));
    if(d<=13.45&&b<=4)k=d>11.8?'I':d>10.9?'J':d>9.3?'S':'B';
    if(d<=13.5&&d>11.1&&notch>.42&&b===5)k=d>12.8?'K':'I';
    if(d<=11.35&&d>9.85&&b===5) k=notch<.21?'K':'J';
    if(d<=10&&d>8.6&&b<=7)k=notch<.32?'K':'I';
    if(d<=8.65&&b<=6){
      const f=sin(theta*8+d*.72);
      k=d<3.1?'B':d<=4?'J':f>.66?'K':f<-.58?'8':'S';
    }
    if(d<=8.5&&d>4.1&&b===7&&sin(theta*8+d*.72)>.05)k=sin(theta*8+d*.72)>.85?'S':'I';
    if(d<3.15&&b>=3)k='';
    if(d<3.15&&b===2)k=d<2?'B':'8';
    if(d>=7.7&&d<=9.65&&b===8)k=notch<.25?'J':'S';
    if(d>=8.45&&d<=9.6&&b===9)k=notch<.35?'K':'I';
    if(d>=9.6&&d<10.8&&b>=6&&b<=8&&abs(sin(theta*4))<.27)k=b===8?'K':'I';
    if(abs(v)<=2&&a>=10&&a<=13&&b<=5) k=b===5?'J':b===4?'K':'I';
    if(s>=48&&s<=54&&a<=54-s&&b<=2)k=s===54?'J':a===0?'K':'I';
    if(s>=48&&s<=52&&a>=6&&a<=7&&b<=1)k=s===52?'J':'S';
  }
  return k;
}

function arc(x,y,z){
  if(y!==15&&y!==16)return '';
  const off=hypot(x,z)-78,v=abs(off);
  if(v>2.5)return '';
  const t=atan2(x,z);
  const step=PI/4,da=abs(t-round(t/step)*step);
  const mid=(PI/8-da)*78;
  if(da*78<14||mid<5.5)return '';
  const tip=mid<8.5,brace=abs(da*78-17.5)<.85;
  if(v>(tip||brace?2.45:1.55))return '';
  for(const [a,b] of docks)if(isle(x-a,y,z-b))return '';
  if(tip)return mid<6.65?(v<.8?'8':'J'):v<1?'8':v>1.5?'K':'I';
  if(brace)return v<.95?'8':v>1.5?'I':'J';
  if(y===15)return v<.85?'8':'I';
  return v<.72?'8':off>0?'K':'D';
}

// Convert the model's material roles to actual casing metadata before encoding the scan.
// 5 marks the foot of a controller. The winding and frame follow the tower's construction tier.
function casing(type,k) {
  const coil=type<=2?'A':type<=4?'B':'C';
  switch(k) {
    case 'L': return '5';
    case 'A': case 'T': return coil;
    case 'S': return type<=2?'3':type<=4?'E':'F';
    case 'G': case 'V': return '4';
    case 'B': return type===6?'F':'7';
    default: return k;
  }
}

// The terrace sits outside the sealed lower hall. Keep its ribs and lamps intact.
function terrace(x,y,z) {
  const a=abs(x), dy=y-controllerY, dz=z-coreFront;
  if (dy>=-1 && dy<=5 && a<=10 && dz>=-5 && dz<=0) {
    if (dy===0 && dz===-1 && a===3) return 'M'; // Light the cavity behind the hatch panel.
    if (dz<0 && a<9 && dy>=0 && dy<5) return '';
    if (a===9 || dy===-1 || dy===5) return 'J';
    if (a===10) return 'I';
    return dy===0 ? (x===0?'~':'9') : 'H';
  }
  if (a<=12 && dz>=-3 && dz<=6 && a+dz<=15) {
    if (dy===-2) return a===12 || dz===6 || a+dz===15?'J':a===9 || a===10?'K':'I';
    if (a>=8 && dy===-3 && dz<=3) return '3';
    if (a>=8 && dy===-4 && dz<=1) return 'J';
  }
  return '';
}

// The quarter-circle fascia and the pendant below it share one vertical axis.
const cornerAxis=26;
function cornerPendant(u,w,y) {
  const dx=u-cornerAxis, dz=w-cornerAxis, distance=hypot(dx,dz);
  if (y<90) {
    const radius=min(5,floor((y-69)/3));
    if (distance>radius+.35) return '';
    if (y<=73 || y===79 || y===87 || y===89) return 'J';
    if (!dx || !dz) return 'K';
    return abs(dx)===abs(dz)?'J':'I';
  }
  // Sweep the two straight cornices around the same centre as the flared collar.
  const outer=profile(y,90,32,97,39,101,40,105,38);
  const edge=dz>0?cornerAxis+distance:u;
  const collar=distance<=min(10,outer-cornerAxis)+.35;
  if (!collar && (w<5 || w<cornerAxis-3*(y-90) || edge<outer-4 || edge>outer+.35)) return '';
  if (y<=96) return y%3===1?'I':'J';
  if (y===104 || y===101 || w<=6 || w===cornerAxis) return 'J';
  if (y===102) return 'K';
  return (dz>0 ? dx===dz || dz===5 : w%6===3)?'9':'I';
}

// Work on the two halls alone. One layer of outside air surrounds the original model,
// including the foundation and finial, so the hollowing pass cannot reach the islands.
function buildTemple() {
  const size=83, layer=size*size, volume=122*layer;
  const cell=(x,y,z)=>(y+1)*layer+(z+41)*size+x+41;
  const blocks=new Array(volume).fill('');
  for(let y=0;y<120;y++) for(let x=-40;x<=40;x++) for(let z=-40;z<=40;z++)
    blocks[cell(x,y,z)]=temple(x,y,z);

  // Flood only from outdoors. Sealed pockets between the old decks join the new cavity.
  const outside=new Uint8Array(volume), queue=new Int32Array(volume);
  let tail=0;
  function visit(i) {
    if(!outside[i] && !blocks[i]) {
      outside[i]=1;
      queue[tail++]=i;
    }
  }
  visit(0);
  for(let head=0;head<tail;head++) {
    const i=queue[head], x=i%size, z=floor(i/size)%size;
    if(x>0) visit(i-1);
    if(x<size-1) visit(i+1);
    if(z>0) visit(i-size);
    if(z<size-1) visit(i+size);
    if(i>=layer) visit(i-layer);
    if(i<volume-layer) visit(i+layer);
  }

  // Include edge neighbours to keep the sloping walls and stepped eaves face-connected.
  const faces=[1,-1,size,-size,layer,-layer], shell=[...faces];
  for(const a of faces) for(const b of faces) if(abs(a)<abs(b)) shell.push(a+b);
  // One octant per level, mirrored around the axis. Each lamp replaces buried masonry.
  // Distinct keys let an existing tower keep the exact original block at each light.
  const lampKey={I:'L', J:'M', '9':'N', A:'O'};
  const lamps=[
    [1, [5,0], [7,7], [15,0], [15,9], [24,4], [22,11]],
    [2, [17,16]],
    [8, [21,0], [21,8], [16,16]],
    [16, [17,0], [13,12]],
    [20, [18,7]],
    [24, [15,0], [11,10], [17,9]],
    [28, [16,7]],
    [30, [15,7]],
    [32, [12,0], [9,8]],
    [35, [15,3], [14,10]],
    [42, [7,4]],
    [45, [3,0]],
    [77, [3,0]],
    [80, [6,4], [25,25]],
    [83, [10,6], [28,28], [24,24]],
    [86, [14,8]],
    [89, [18,5], [17,13]],
    [92, [22,6], [21,15], [22,22], [30,30]],
    [93, [33,23]],
    [95, [26,5], [26,13], [28,18]],
    [97, [36,30]],
    [98, [30,5], [30,14], [38,10], [38,18]],
    [101, [33,9]],
    [102, [33,20]],
    [103, [7,2], [17,0], [27,2]],
    [105, [23,7], [23,16]],
    [110, [3,2]],
    [116, [2,0]],
  ];
  for(const [y,...points] of lamps) for(const [a,b] of points) {
    for(const [u,v] of a===b ? [[a,b]] : [[a,b],[b,a]]) {
      for(const x of u ? [u,-u] : [0]) for(const z of v ? [v,-v] : [0]) {
        const i=cell(x,y,z), key=lampKey[blocks[i]];
        if(!key || shell.some(d=>outside[i+d])) throw Error('invalid lamp '+[x,y,z]);
        put(x,y,z,key);
      }
    }
  }
  for(let y=0;y<120;y++) for(let x=-40;x<=40;x++) for(let z=-40;z<=40;z++) {
    const i=cell(x,y,z);
    let k=blocks[i] && shell.some(d=>outside[i+d])?blocks[i]:'';
    if (y>=controllerY-4 && y<=controllerY+5 && outside[i]) k=terrace(x,y,z);
    if (k) put(x,y,z,k);
  }
}

buildTemple();
for(const [X,Z] of docks) {
  for(let y=9;y<=20;y++) for(let x=-15;x<=15;x++) for(let z=-15;z<=15;z++) {
    const k=isle(x,y,z);
    if(k) put(X+x,y,Z+z,casing(0,k));
  }
}
for(let y=15;y<=16;y++) for(let x=-81;x<=81;x++) for(let z=-81;z<=81;z++) {
  const k=arc(x,y,z);
  if(k) put(x,y,z,k);
}
for(owner=1;owner<names.length;owner++) {
  const [X,Z]=docks[exampleLayout.indexOf(owner)];
  for(let y=controllerY;y<controllerY+heights[owner];y++) for(let x=-13;x<=13;x++) for(let z=-13;z<=13;z++) {
    const k=tower(owner,x,y,z);
    if(k) put(X+x,y,Z+z,casing(owner,k));
  }
}

const counts = names.map(()=>0);
for(let y=0;y<127;y++) for(let z=-102;z<=102;z++) for(let x=-102;x<=102;x++){
  const id=grid[index(x,y,z)];
  if(!id) continue;
  const i=id>>5,b=bounds[i];
  b[0]=Math.min(b[0],x); b[1]=Math.max(b[1],x);
  b[2]=Math.min(b[2],z); b[3]=Math.max(b[3],z); b[4]=Math.max(b[4],y);
  counts[i]++;
}
console.log('Core and towers 1–6',counts.reduce((s,n)=>s+n));
if(sockets.size!==32)throw Error('expected four sockets per island');
counts[0]+=Array.from(sockets).filter(i=>grid[i]>>5).length;
for(const [i,name] of names.entries()){
  const [x,z]=i===0?[0,0]:docks[exampleLayout.indexOf(i)], d=i===0?coreFront:11, bottom=i===0?0:controllerY;
  const [l,r,back,front,top]=bounds[i];
  if(grid[index(x,controllerY,z+d)]!==(i<<5)+keys.indexOf('~')+1) throw Error('controller offset '+name);
  console.log(name,counts[i],'offset',x-l,top-controllerY,front-z-d,'dimensions',r-l+1,top-bottom+1,front-back+1);
  if(exportAll || (i===0 && exportTemple)){
    const shape=[];
    for(let c=front;c>=back;c--){
      const layer=[];
      for(let b=top;b>=bottom;b--){
        let row='';
        for(let a=l;a<=r;a++){
          const pos=index(a,b,c), id=grid[pos];
          row+=i===0 && sockets.has(pos) ? 'P' : id && (id>>5)===i ? keys[(id&31)-1] : ' ';
        }
        layer.push(row);
      }
      shape.push(layer);
    }
    writeFileSync(root+'/structures/ote/OTE'+name+'_shapeMain.shape.gz',gzipSync(JSON.stringify(shape),{level:9}));
  }
}

// The particle towers have a separate generator. Only read their production scans for the views.
for (const [i,name] of [[7,'BeamlineBackflow'],[8,'ParticleCollider']]) {
  owner=i;
  const [X,Z]=docks[exampleLayout.indexOf(i)];
  const scan=JSON.parse(gunzipSync(readFileSync(root+'/structures/ote/OTE'+name+'_shapeMain.shape.gz')));
  let blocks=0;
  scan.forEach((plane,z)=>plane.forEach((row,y)=>{
    for(let x=0;x<row.length;x++) if(row[x]!==' '){
      put(X+x-(row.length>>1),controllerY+plane.length-1-y,Z+(scan.length>>1)-z,row[x]);
      blocks++;
    }
  }));
  console.log(name,blocks,'including the four shared sockets');
}
console.log('Total',grid.reduce((n,id)=>n+Number(id!==0),0));

// Lossless diagnostic views from the same grid, with true depth ordering.
function word(n){const b=Buffer.alloc(4);b.writeUInt32BE(n);return b}
function png(path,w,h,pixel){
  const chunk=(s,data)=>Buffer.concat([word(data.length),Buffer.from(s),data,word(crc32(Buffer.concat([Buffer.from(s),data])))]);
  const raw=Buffer.alloc(h*(4*w+1));
  for(let y=0;y<h;y++)for(let x=0;x<w;x++){
    const [r,g,b,a=255]=pixel(x,y);
    raw.set([r,g,b,a],y*(4*w+1)+1+4*x);
  }
  writeFileSync(path,Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),
    chunk('IHDR',Buffer.concat([word(w),word(h),Buffer.from([8,6,0,0,0])])),
    chunk('IDAT',deflateSync(raw)),chunk('IEND',Buffer.alloc(0))]));
}
mkdirSync('build/hyperology',{recursive:true});
for(const [stage,modules] of [['UHV',[0,1,2,7]],['UIV',[0,1,2,3,4,7]],['UXV',[0,1,2,3,4,5,6,7,8]]]){
  const size=217, buf=new Map();
  function plot(x,y,d,id){
    const q=y*size*3+x;
    if((buf.get(q)?.d??-1000)<d) buf.set(q,{id,d});
  }
  for(let y=0;y<127;y++)for(let z=-102;z<=102;z++)for(let x=-102;x<=102;x++){
    const pos=index(x,y,z), block=grid[pos];
    if(!block)continue;
    const v=modules.includes(block>>5)?block:sockets.has(pos)?keys.indexOf('P')+1:0;
    if(!v)continue;
    const id=(v&31)-1;
    plot(x+108,z+108,y,id);
    plot(x+108+size,172-y,z,id);
    plot(-z+108+2*size,172-y,x,id);
  }
  png('build/hyperology/'+stage+'.png',size*6,size*2,(x,y)=>{
    const u=x>>1,v=y>>1,q=v*size*3+u,p=buf.get(q);
    if(!p) return u%size===0?[50,64,80]:(u-108)%16===0||(v-108)%16===0?[19,32,49]:[10,18,31];
    const factor=(buf.get(q-size*3)?.d!==p.d ? 1.17:1)*(buf.get(q-1)?.d>p.d ? 0.68:1)
      *(.83+p.d*.0015);
    return colors[p.id].match(/../g).map(s=>Math.min(255,parseInt(s,16)*factor));
  });
  if(exportTemple)
    copyFileSync('build/hyperology/'+stage+'.png','docs/machines/hyperology-'+stage+'.png');
}

// The casing sprites are maintained separately, alongside the original Rodin coils.
if(exportAll){
  png(root+'/textures/gui/hyperology/star.png',128,128,(x,y)=>{
    const u=x-63.5,v=y-63.5,r=Math.hypot(u,v);
    if(r<6)return [246,180,83];
    if(abs(r-14)<2)return [58,105,125];
    const t=atan2(u,v), delta=t-round(t*4/PI)*PI/4;
    if(hypot(r*cos(delta)-54,r*sin(delta))<9)return [70,109,128];
    if(abs(r-54)<2 && abs(delta)<.31)return [58,105,125];
    return [0,0,0,0];
  });
  png(root+'/textures/items/logPrecursor.png',16,16,(x,y)=>{
    const r=Math.hypot(x-7.5,y-7.5);
    if(r>7)return [0,0,0,0];
    if(Math.abs(x+y-15)<2)return [132,245,240];
    if(r>6 || (x+y)%3===1)return [98,60,65];
    return r<3 ? [252,235,174]:[210,148,91];
  });
}
