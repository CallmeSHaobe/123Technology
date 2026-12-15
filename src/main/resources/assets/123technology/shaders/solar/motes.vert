#version 330 core
uniform mat4 projection;
uniform mat4 modelView;
uniform float height;
uniform float elapsed;
uniform int zone;
out float a;
 out float tint;
 float hash(float f){
   uint x=uint(f);x^=x>>16;x*=0x7feb352du;x^=x>>15;x*=0x846ca68bu;x^=x>>16;
   return float(x)/4294967296.;
 }
 vec2 rot(vec2 v,float p){return mat2(cos(p),sin(p),-sin(p),cos(p))*v;}
 void main(){
   float idx=float(gl_VertexID*4+17);
   float theta=hash(idx)*6.283185;
   float y=hash(idx+1.)*2.-1.;
   vec3 d=vec3(cos(theta)*sqrt(1.-y*y),y,sin(theta)*sqrt(1.-y*y));
   float b=hash(idx+2.);
   tint=hash(idx+3.);
   float k=zone==3?.024:zone==1?.033:.009;
   d.xy=rot(d.xy,elapsed*k*(.7+tint));
   d.yz=rot(d.yz,elapsed*k*(.4+.27*b));
   gl_Position=projection*vec4(mat3(modelView)*d,0.);
   gl_Position.z=0.;
   float pulse=.51+.46*sin(elapsed*(.57+tint)+theta*13.);
   a=pulse*(.45+.55*b);
   float sz=zone==4?(5.+32.*pow(b,5.)):zone==3?6.+18.*b*b:3.+11.*b*b;
   gl_PointSize=clamp(sz*height*abs(projection[1][1])/1200.,2.,95.);
 }
