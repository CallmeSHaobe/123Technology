// Orthographic voxel viewer. Depth comes from the shape's outer array, Y runs top to bottom.
const blocks=['Y','Z','y','z','*','@','~','bus','input','items','fluid','side'];
const palette=['#074572','#40b3c2','#faf6ff','#79b2da','#fffdb2','#142c43','#26dfff','#84888d','#333953','#978276','#67688d','#123451'];
function material(c){
 if(c===' '||/[Q-X]/.test(c))return 0;
 if(/[a-h]/.test(c))return 8;
 if(/[i-x]/.test(c))return 9;
 if(/[A-H]/.test(c))return 10;
 if(/[I-P]/.test(c))return 11;
 return blocks.indexOf(c)+1;
}
function model(md){
 const full=md.includes('<ImportStructureLib');
 const cells=[...md.matchAll(/<Block id="([^"]+)" x="(\d+)" y="(\d+)" z="(\d+)"/g)];
 const w=full?data.shape[0][0].length:1+Math.max(...cells.map(c=>+c[2]));
 const h=full?data.shape[0].length:1+Math.max(...cells.map(c=>+c[3]));
 const d=full?data.shape.length:1+Math.max(...cells.map(c=>+c[4]));
 const volume=new Uint8Array(w*h*d);
 if(full){
  data.shape.forEach((slice,z)=>slice.forEach((row,r)=>{
   for(let x=0;x<w;x++)volume[(z*h+h-r-1)*w+x]=material(row[x]);
  }));
 }else{
  const map={23626:8,23627:9,2710:10,2713:11};
  for(const [,id,x,y,z] of cells)volume[(+z*h + +y)*w + +x]=map[id.split(':').pop()]||1;
 }
 return {w,h,d,volume};
}
function makeTiles(){
 const ctx=document.createElement('canvas').getContext('2d',{willReadFrequently:true});
 ctx.canvas.width=ctx.canvas.height=32;ctx.imageSmoothingEnabled=false;
 return blocks.map((name,i)=>{
  const draw=image=>{if(image)ctx.drawImage(image,0,0,image.width,image.width,0,0,32,32)};
  ctx.fillStyle=name==='~'?palette[0]:palette[i];ctx.fillRect(0,0,32,32);
  if(name==='~'||(i>=7&&i<=10))draw(loaded.Y);
  draw(loaded[name]);
  const pixels=ctx.getImageData(0,0,32,32).data;
  return [0.82,0.68,1].map(shade=>{
   const rgb=new Uint32Array(1024);
   for(let p=0;p<1024;p++){
    const k=p*4;
    rgb[p]=0xff000000|(pixels[k]*shade)|((pixels[k+1]*shade)<<8)|((pixels[k+2]*shade)<<16);
   }
   return rgb;
  });
 });
}
let tiles;
function drawModel(canvas,m,view){
 const {w,h,d,volume}=m;
 const {yaw,pitch,scale:s,dx,dy,layer}=view;
 const W=canvas.width,H=canvas.height;
 const ctx=canvas.getContext('2d');
 const frame=ctx.createImageData(W,H),out=new Uint32Array(frame.data.buffer);
 const cs=Math.cos(yaw),sn=Math.sin(yaw),cp=Math.cos(pitch),sp=Math.sin(pitch);
 const X=[cs*s,sn*sp*s], Y=[0,-cp*s], Z=[sn*s,-cs*sp*s];
 const sx=sn<0?-1:1,sy=sp<0?-1:1,sz=cs<0?1:-1;
 // Each affine map takes a projected face back to its 32x32 texture.
 function face([a,b],[c,e],light){
  const det=a*e-b*c;
  if(Math.abs(det)<1e-6)return ()=>{};
  const rx=(Math.abs(a)+Math.abs(c))/2,ry=(Math.abs(b)+Math.abs(e))/2;
  return (x,y,texture)=>{
   const x0=Math.max(0,Math.ceil(x-rx)),x1=Math.min(W-1,Math.floor(x+rx));
   const y0=Math.max(0,Math.ceil(y-ry)),y1=Math.min(H-1,Math.floor(y+ry));
   const tile=tiles[texture-1][light];
   for(let v=y0;v<=y1;v++)for(let u=x0;u<=x1;u++){
    const p=((u-x)*e-(v-y)*c)/det+0.5;
    const q=((v-y)*a-(u-x)*b)/det+0.5;
    if(p>=-1e-8&&p<=1.00000001&&q>=-1e-8&&q<=1.00000001)
     out[v*W+u]=tile[Math.min(31,q*32|0)*32+Math.min(31,p*32|0)];
   }
  };
 }
 const front=face(X,[0,-Y[1]],0),side=face(Z,[0,-Y[1]],1),top=face(X,[-Z[0],-Z[1]],2);
 // Walk far to near on each axis, skipping hidden faces and empty cells.
 for(let iz=0;iz<d;iz++){
  const z=sz>0?iz:d-1-iz;
  for(let iy=0;iy<(layer?1:h);iy++){
   const y=layer?layer-1:sy>0?iy:h-1-iy;
   const row=(z*h+y)*w;
   for(let ix=0;ix<w;ix++){
    const x=sx>0?ix:w-1-ix,i=row+x,t=volume[i];
    if(!t)continue;
    const u=W/2+dx+(x-(w-1)/2)*X[0]+(z-(d-1)/2)*Z[0];
    const v=H/2+dy+(x-(w-1)/2)*X[1]+(z-(d-1)/2)*Z[1]+(layer?0:y-(h-1)/2)*Y[1];
    if(u<-s||u>W+s||v<-s||v>H+s)continue;
    const casing=t===7?12:t>=8&&t<=11?1:t;
    if(x+sx<0||x+sx>=w||!volume[i+sx])side(u+sx*X[0]/2,v+sx*X[1]/2,casing);
    if(layer||y+sy<0||y+sy>=h||!volume[i+sy*w])top(u,v+sy*Y[1]/2,casing);
    if(z+sz<0||z+sz>=d||!volume[i+sz*w*h])front(u+sz*Z[0]/2,v+sz*Z[1]/2,sz<0?t:casing);
   }
  }
 }
 ctx.putImageData(frame,0,0);
}
async function icons(parent){
 await imagesReady;
 tiles??=makeTiles();
 for(const canvas of parent.querySelectorAll('canvas[data-icon]')){
  drawModel(canvas,{w:1,h:1,d:1,volume:[ [7,8,9,6][+canvas.dataset.icon]||1 ]},
   {yaw:Math.PI/4,pitch:Math.PI/6,scale:canvas.width*.61,dx:0,dy:0,layer:0});
 }
}
async function scene(root){
 const md=root.dataset.md,full=md.includes('ImportStructureLib'),m=model(md);
 const width=+md.match(/width="(\d+)"/)[1]*2,height=+md.match(/height="(\d+)"/)[1]*2;
 root.style.width=(width+46)+'px';
 root.innerHTML='<div class="viewport"><canvas></canvas></div><aside></aside>';
 const canvas=root.querySelector('canvas');
 canvas.style.aspectRatio=width+'/'+height;
 const view={};
 let pending=false,slider,label;
 function draw(){
  if(pending)return;
  pending=true;
  requestAnimationFrame(()=>{
   pending=false;
   if(!root.isConnected||!tiles)return;
   const ratio=Math.min(2,window.devicePixelRatio||1);
   canvas.width=Math.round(canvas.clientWidth*ratio);canvas.height=Math.round(canvas.clientHeight*ratio);
   if(!canvas.width||!canvas.height)return;
   view.scale=Math.min(canvas.width/(full?m.w:5),canvas.height/(full?m.h*1.7:m.h))*view.zoom*.94;
   drawModel(canvas,m,view);
  });
 }
 function updateLayer(){
  view.layer=Number(slider.value);
  label.textContent=tr('层数 ','Layer ')+(view.layer||tr('全部','All'));
  draw();
 }
 function reset(){
  Object.assign(view,{yaw:full ? .49 : .70,pitch:full ? .32 : .26,zoom:1,dx:0,dy:0,layer:0});
  if(slider){slider.value=0;updateLayer()}
  draw();
 }
 function button(symbol,title,action){
  const el=document.createElement('button');el.textContent=symbol;el.title=title;el.onclick=action;
  root.querySelector('aside').append(el);
 }
 const zoom=k=>{view.zoom=Math.max(.2,Math.min(30,view.zoom*k));draw()};
 button('+',tr('放大','Zoom in'),()=>zoom(1.25));
 button('−',tr('缩小','Zoom out'),()=>zoom(.8));
 button('↺',tr('重置','Reset'),reset);
 button('▦',tr('正视图','Front view'),()=>{view.yaw=view.pitch=0;draw()});
 button('◇',tr('俯视图','Top view'),()=>{view.yaw=0;view.pitch=Math.PI/2;draw()});
 button('⛶',tr('全屏','Fullscreen'),()=>document.fullscreenElement?document.exitFullscreen():root.requestFullscreen());
 if(md.includes('allowLayerSlider={true}')){
  const line=document.createElement('label');
  line.innerHTML='<input type="range" min="0" max="'+m.h+'" value="0"><span></span>';
  root.querySelector('.viewport').append(line);
  slider=line.firstChild;label=line.lastChild;slider.oninput=updateLayer;
 }
 canvas.title=tr('拖动旋转 · 滚轮缩放 · 右键平移 · 双击重置','Drag to rotate · Wheel to zoom · Right drag to pan · Double-click to reset');
 canvas.oncontextmenu=e=>e.preventDefault();
 canvas.ondblclick=reset;
 canvas.onwheel=e=>{e.preventDefault();zoom(e.deltaY>0 ? .9 : 1/.9)};
 canvas.onpointerdown=e=>canvas.setPointerCapture(e.pointerId);
 canvas.onpointermove=e=>{
  if(!canvas.hasPointerCapture(e.pointerId))return;
  if(e.buttons===2||e.shiftKey){
   view.dx+=e.movementX*canvas.width/canvas.clientWidth;view.dy+=e.movementY*canvas.height/canvas.clientHeight;
  }else{
   view.yaw+=e.movementX*.009;
   view.pitch=Math.max(-Math.PI/2,Math.min(Math.PI/2,view.pitch+e.movementY*.009));
  }
  draw();
 };
 await imagesReady;
 tiles??=makeTiles();reset();
 const observer=new ResizeObserver(draw);
 observer.observe(canvas);
 window.addEventListener('hashchange',()=>observer.disconnect(),{once:true});
}
