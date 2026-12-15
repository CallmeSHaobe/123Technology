#version 330 core
in vec3 direction;
uniform float elapsed;
uniform float opacity = 1.0;
uniform sampler3D noiseMap;
uniform int zone;
out vec4 frag;
vec2 rot(vec2 v,float a){return mat2(cos(a),sin(a),-sin(a),cos(a))*v;}
float sq(float x){return x*x;}
vec3 noise3(vec3 x){
 vec3 f=fract(x);
 return textureLod(noiseMap,(floor(x)+f*f*(3.-2.*f)+.5)/64.,0.).rgb*2.-1.;
}
const mat3 spin=mat3(.00,.80,.60,-.80,.36,-.48,-.60,-.48,.64);
vec3 fbm(vec3 p,int N,float b){
 float k=.62;vec3 r=vec3(0.);
 for(int i=0;i<8;i++){
   if(i>=N)break;
   r+=k*noise3(p);p=spin*p*2.043+vec3(2.31,5.6,4.2); k*=b;
 }
 return r;
}
float band(float d,float w){return 1./(1.+sq(d/w));}
vec3 flow(vec3 v, float t){
 vec3 p=v*2.16+vec3(1.15,7.38,11.9);
 if(zone==1){p.xy=rot(v.xy,1.15)*2.95+vec2(1.5,7.15);p.y*=.64;}
 if(zone==2){p.xz=rot(v.xz,.72)*2.+vec2(6.,1.3);p.y*=2.1;}
 if(zone==3){p=spin*v*2.8+vec3(2.7,3.16,4.8);p.x*=.54;}
 if(zone==4)p=spin*spin*v*2.12+vec3(1.8,4.,1.9);
 if(zone==5)p=spin*v*1.8+vec3(1.4,7.15,9.92);
 vec3 speed=vec3(.8,-.62,.13);
 vec3 cell=fbm(p*.93+t*speed,5,.48);
 vec3 bend=fbm(p*1.54+cell*1.11-t*speed,6,.47);
 vec3 q=p*2.2+cell*1.37+bend*.84;
 vec3 flame=fbm(q+speed*t*2.,7,.51);
 vec3 detail=fbm(q*2.03+flame*1.12-t*.75,6,.53);
 float whorl=.57*bend.y+.46*flame.x+.27*detail.z+.21*cell.x;
 float w=cell.r+.41*bend.b+.18*flame.g+.062*detail.r;
 float s=cell.g+.25*bend.g+.09*flame.z+.03*detail.y;
 float light=.26+.34*cell.b+.28*whorl+.105*detail.x;
 light+=.17*band(w,.23)+.13*band(w-.04,.086)+.074*band(w+.055,.019);
 float streak=band(s,.09)*(.64+.56*flame.z+.34*detail.r)+.26*band(s-.03,.014);
 float glow=band(s,.26)*(.28+.15*cell.b)+.34*band(w-.16,.027)*(.65+.46*detail.g);
 return vec3(light,streak,glow);
}
// Curved sheaths of plasma, evaluated in world direction to stay continuous at both poles.
vec2 filament(vec3 v,float t){
 vec3 n=fbm(3.1*v+vec3(7.45,1.1,3.17)-t*.76,5,.48);
 vec3 layer=fbm(v*6.1+.45*n+t*.7,4,.47);
 float warp=zone==2?.042:zone==3?.18:.095;
 float d=dot(v,normalize(vec3(-.46,.92,.23)))+.26*sin(3.1*v.x+.62-v.z*1.1+t*2.1)+warp*(n.y+.29*layer.z);
 float a=v.x+v.z*.41+t*.48;
 float w=.077+.039*n.x+.034*sin(a*5.);
 float twist=sin(a*6.4+t*3.1+.36*n.y);
 float thread=0., mist=0.;
 for(int i=0;i<3;i++){
    float k=float(i);
    float line=d+(k-1.)*.105+w*sin(a*6.+2.09*k+.85*layer.z+t*2.);
    if(zone==2)line=d+(k-1.)*.14+.062*sin(a*5.+2.09*k+.12*layer.z+t*2.);
    float x=line/(w+.055);
    float m=sin(x*16.+twist*2.+k+layer.r*1.1)+.58*sin(x*39.+k*2.+layer.z*1.8)+.39*sin(x*86.+.92*layer.b+t*3.);
    float b=band(x,.36); m*=mix(.57,1.,smoothstep(.035,.095,w));
    float h=.58+.37*sin(7.*a+2.*k+layer.b+t*5.)+.16*n.g;
    thread+=h*b*(.18+sq(max(0.,m))*.45);
    mist+=h*b;
 }
 return vec2(thread,mist);
}
void main(){
 vec3 v=normalize(direction);
 float speed=zone==0?.004:zone==1?.016:zone==2?.011:zone==3?.004:zone==4?.006:.008;
 float t=elapsed*speed;
 v.xz=rot(v.xz,t*.22);
 vec3 f=flow(v,t);
 vec3 streamDir=v;
 if(zone==0)streamDir.xy=rot(v.xy,-.55);
 if(zone==1)streamDir.xy=rot(v.xy,-.48);
 if(zone==2)streamDir.xy=rot(v.xy,1.47);
 if(zone==3)streamDir.xy=rot(v.xy,2.12);
 if(zone==4)streamDir.xy=rot(v.xy,1.16);
 if(zone==5)streamDir.xy=rot(v.xy,-.72);
 vec2 ribbon=filament(streamDir,t);
 float strands=.55*ribbon.x+.16*ribbon.y;
 vec3 low=vec3(.49,.068,.047),mid=vec3(.925,.31,.062),hot=vec3(1.,.724,.246),white=vec3(1.,.973,.768);
 float heat=-.048+.77*f.x+.61*f.y+.63*f.z+strands*.95;
 if(zone==1){
    low=vec3(.55,.044,.056);mid=vec3(1.,.209,.052);hot=vec3(1.,.60,.116);
    heat=-.11+1.05*f.x+.90*f.y+.48*f.z+strands*.81;
 }
 if(zone==2){
    low=vec3(.36,.065,.24);mid=vec3(.73,.133,.286);hot=vec3(1.,.585,.253);
    heat=-.02+.77*f.x+.56*f.y+.57*f.z;
 }
 if(zone==3){
    low=vec3(.46,.104,.052);mid=vec3(.78,.289,.067);hot=vec3(1.,.706,.143);
    heat=.71*f.x+.40*f.y+.38*f.z+strands*.61+.53*band(f.x+.38*f.z-.69,.023);
 }
 if(zone==4){
    low=vec3(.635,.199,.30);mid=vec3(.95,.484,.213);hot=vec3(1.,.872,.57);
    heat=.72*f.x+.67*f.y+.69*f.z+.48*strands;
 }
 if(zone==5){
    low=vec3(.8,.23,.053);mid=vec3(1.,.545,.11);hot=vec3(1.,.884,.422);white=vec3(1.,.998,.938);
    heat=.091+.78*f.x+.78*f.y+.64*f.z+.092*sin(elapsed*.63)+.68*strands;
 }
 vec3 rgb=mix(low,mid,smoothstep(-.23,.59,heat));
 rgb=mix(rgb,hot,smoothstep(.39,1.03,heat));
 rgb=mix(rgb,white,smoothstep(.88,1.42,heat));
 if(zone==2){
   float magnetic=clamp(.36*ribbon.y+.85*ribbon.x,0.,1.);
   rgb=mix(rgb,vec3(.98,.52,1.),magnetic)+vec3(.45,.70,.87)*min(.9,ribbon.x);
 }
 if(zone==4){
    float prism=.5+.5*sin(5.4*v.x+3.2*v.y+f.x*2.1+.1*elapsed);
    vec3 ice=mix(vec3(.87,.50,1.),vec3(.41,.89,1.),prism);
    float glint=clamp(.56*band(f.x-.16,.11)*prism+.56*ribbon.y,0.,.77);
    rgb=mix(rgb,ice,glint)+.09*ribbon.x;
 }
 frag=vec4(rgb,opacity);
}
