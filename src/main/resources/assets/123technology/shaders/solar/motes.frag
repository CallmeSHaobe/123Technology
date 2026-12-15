#version 330 core
uniform int zone;
uniform float opacity = 1.0;
in float a;
 in float tint;
 out vec4 frag;
 void main(){
   vec2 p=gl_PointCoord*2.-1.;
   float r=dot(p,p);
   float b=exp(-r*55.)+.17*exp(-r*5.);
   vec3 ink=vec3(1.,.74,.36);
   if(zone==4){
      b+=.62*exp(-abs(p.x*p.y)*75.-3.4*r);
      ink=mix(vec3(.74,.91,1.),vec3(.98,.82,.46),tint);
   }else if(zone==3){
      b=.87*exp(-r*15.)+.16*exp(-r*4.);
   }
   frag=vec4(ink*a*b*opacity,0.);
 }
