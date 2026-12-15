#version 330 core
// Emission and absorption, evaluated in the moving local frame of a pole.
// The back face supplies the exit point even if the player is inside the volume.
in vec3 localPosition;
flat in vec3 faceNormal;
flat in vec3 origin;
flat in vec3 bounds;
flat in float span;
flat in float budget;
out vec4 outColor;
uniform vec4 B,normalPhase,axisPhase;
uniform mat4 projection;
uniform sampler3D noiseMap;

float sq(float x){return x*x;}
float len2(vec3 q){return dot(q,q);}
vec3 rnd(vec3 q){return textureLod(noiseMap,q*(1./64.),0.).rgb-.5;}
vec2 turn(vec2 q,float theta){float a=sin(theta),b=cos(theta);return vec2(b*q.x-a*q.y,a*q.x+b*q.y);}

float age,offset,pull,thin,snap,surge;
// Thin spiral sheets pass through one another in depth. They keep rotating as the neck stretches.
float current(vec3 v,float phase,float scale,float spin){
    v/=scale;
    v.yz=turn(v.yz,.43*sin(age*2.8+phase)+.41*spin);
    v.xy=turn(v.xy,phase+spin*(1.95/(.38+dot(v.xy,v.xy))));
    float r=length(v.xy);
    vec3 n=rnd(v*3.15+vec3(1.,offset,age*.81));
    float h=v.z-.28*v.y+.18*v.x+.16*n.r;
    float lines=(r-.74+.11*v.x-.21*v.y+.15*n.b);
    float strand=exp(-sq(lines*17.)-sq(h*6.5));
    float ring=exp(-sq((lines+.095)*24.)-sq((h-.19)*9.));
    float fold=exp(-sq((v.y+.32*v.x+.08*n.g)*14.)-sq((h+.16)*7.));
    return (strand+.63*ring+.87*fold)*(1.-smoothstep(.6,1.10,r));
}

// The short-wavelength wisps are advected with the bulk rotation, including
// the last filament. No faceted surface or rigid outline is drawn.
vec3 turbulence(vec3 v,float phase,float spin){
    v.xy=turn(v.xy,phase+.84/(.42+dot(v.xy,v.xy)));
    v.yz=turn(v.yz,spin+.35*v.x);
    vec3 f=rnd(v*2.18+vec3(offset,1.9,.33*age));
    return .66*f+.235*rnd(v*5.5+1.35*f+vec3(2.31,4.4,offset));
}

vec2 sampleVolume(vec3 p) {
    float u=clamp(.5+.5*p.x/span,0.,1.);
    float along=4.*u*(1.-u);
    float distanceToA=p.x+span, distanceToB=p.x-span;
    float wind=age*2.45+offset;
    float other=wind-4.35*max(age-1.64,0.);
    float draw=pull*(1.-snap);
    float kink=along*pull;
    // The midstream sheet buckles, tapers under tension and recoils at two different rates.
    p.y+=kink*(.17*sin(5.3*u+.89*wind)+.070*cos(8.5*u-1.16*wind));
    p.z+=kink*.24*sin(5.1*u-1.04*wind);
    vec3 left=vec3(distanceToA,p.yz);
    vec3 right=vec3(distanceToB,p.yz);
    float tension=draw*along;
    float widen=1.+.21*surge+.18*draw+.13*pull*(1.-snap);
    // The parts facing the neck stretch inwards, the outside flanks stay round.
    float recoil=exp(-sq((age-2.64)/.17));
    left.x*=1.-.4*draw*smoothstep(-.32,.68,distanceToA)+.09*recoil;
    right.x*=1.-.4*draw*smoothstep(-.32,.68,-distanceToB)+.07*recoil;
    left.yz*=1.+.14*tension;
    right.yz*=1.+.23*tension;
    float horizontal=1.+.18*draw+.14*surge;
    vec3 volumeScale=vec3(1./horizontal,widen,1.05*widen);
    float lobe=1.-.13*pull;
    float la=length(left*volumeScale)/lobe;
    float lb=length(right*volumeScale)/(1.-.32*pull);
    float body=min(la,lb);
    if(body>1.7 && (length(p.yz)>.91 || along<.01))return vec2(0.);
    vec3 eddyA=turbulence(left,wind,wind*.54);
    vec3 eddyB=turbulence(right,other,wind*.54+pull);
    vec3 turbulent=mix(eddyA,eddyB,smoothstep(-.47,.64,p.x));

    float radius=.078+.60*(1.-thin)+.43*(1.-along);
    float tearAt=.14+.08*sin(offset);
    float gap=smoothstep(.0,.20,abs(p.x-tearAt)-snap*1.82+.20*(1.-snap));
    float stream=smoothstep(.0,.33,along)*gap*pull*(1.-smoothstep(2.62,2.85,age));
    // Shape of the two rotating density maxima. Narrower transverse
    // support compensates for the stretching of the bulk material.
    vec3 a=left*volumeScale+eddyA*.78;
    vec3 b=right*volumeScale+eddyB*.65;
    float dA=length(a)/lobe, dB=length(b)/(1.-.32*pull);
    float core=min(dA,dB);
    float outer=exp(-3.60*core*core)*(1.-smoothstep(1.14,1.52,body));
    float structure=clamp(.86+2.7*turbulent.r-1.52*turbulent.b,.15,1.55);
    vec3 advected=mix(left,right,smoothstep(-.64,.78,p.x));
    advected.xy=turn(advected.xy,wind+.93/(.34+len2(advected)));
    float detail=rnd(advected*11.45+3.8*turbulent+offset).y;
    float whorl=abs(core-.70+.41*turbulent.g+.16*detail);
    float rim=exp(-sq(whorl*13.));
    float pattern=smoothstep(.45,1.36,structure+.91*detail);
    float absorption=outer*(.12+2.28*pattern*pattern);
    float hot=exp(-5.95*core*core)*structure+rim*2.90*outer;
    float filament=current(left*volumeScale+eddyA*.48,wind,lobe,1.);
    filament=max(filament,current(right*volumeScale+eddyB*.48,other,1.-.32*pull,1.-2.*pull));
    float frost=pow(clamp((.40+detail*.65+turbulent.b*.64),0.,1.),5.)*outer;
    absorption+=filament*.25;
    hot+=filament*(.47+1.32*pattern+.25*detail)+frost*5.4;
    // Suppress the two lobes near the rupture so the break can propagate through the entire sheet.
    float shear=mix(1.,smoothstep(-.18,.13,abs(p.x-tearAt)-.39*snap),smoothstep(2.41,2.59,age));
    absorption*=shear;
    hot*=shear;
    // Varying filament radius and phase make a few fine internal currents
    // remain visible after the surrounding veil has been drawn thin.
    vec2 neck=p.yz+turbulent.yz*(.11+.22*radius);
    float arm=exp(-1.6*dot(neck,neck)/(radius*radius));
    float braid=0.;
    for(int j=0;j<3;j++){
        float t=float(j)*2.094+1.28*wind+6.5*u+1.8*turbulent.x;
        vec2 q=neck-radius*(.45+.14*float(j))*vec2(cos(t),sin(t));
        braid+=exp(-dot(q,q)/sq(.017+radius*.17));
    }
    float thread=stream*(arm*.82+braid*.76);
    absorption+=thread;
    hot+=stream*(.44*arm+2.24*braid);
    return vec2(absorption,hot);
}
void main() {
    vec3 delta=localPosition-origin;
    if(dot(faceNormal,delta)<=0.)discard;
    float leave=length(delta);
    vec3 dir=delta/leave;
    age=B.w;
    offset=axisPhase.w;
    pull=smoothstep(1.10,2.23,age);
    thin=smoothstep(1.68,2.40,age);
    snap=smoothstep(2.425,2.79,age);
    surge=exp(-sq((age-1.50)/.32))-.4*exp(-sq((age-2.65)/.18));
    vec3 inv=(step(vec3(0.),dir)*2.-1.)/max(abs(dir),vec3(.000001));
    vec3 lo=min((-bounds-origin)*inv,(bounds-origin)*inv);
    float enter=max(0.,max(max(lo.x,lo.y),lo.z));
    if(enter>=leave)discard;
    float ds=max(min(.038,(leave-enter)/28.),(leave-enter)/budget);
    float jitter=fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584))));
    vec3 radiance=vec3(0.);
    float trans=1.;
    float first=-1.;
    for(int i=0;i<88;i++){
        float t=enter+(float(i)+.21+.58*jitter)*ds;
        if(t>leave || trans<.006)break;
        vec2 field=sampleVolume(origin+dir*t);
        float absorb=1.-exp(-ds*field.x*4.38);
        float energy=field.y;
        if(first<0. && (absorb+energy*ds>.004 || trans<.98))first=t;
        vec3 emission=vec3(.65,.156,.013)*absorb
            +vec3(1.0,.60,.105)*energy*ds*4.45
            +vec3(1.,.89,.60)*energy*energy*ds*1.54;
        radiance+=trans*emission;
        trans*=1.-absorb;
    }
    vec3 rgb=1.-exp(-radiance*1.28);
    if(max(rgb.r,1.-trans)<.002)discard;
    // Test the first visible part of the cloud against Minecraft's depth buffer.
    // Project the distance along the same ray as the proxy exit (clip.w = -view.z).
    float front = first<0. ? (enter+leave)*.5 : first;
    float w = front/(leave*gl_FragCoord.w);
    if(w<=0.)discard;
    float ndc = -projection[2][2]+projection[3][2]/w;
    if(ndc>1.)discard;
    gl_FragDepth=.5+.5*max(-1.,ndc);
    outColor=vec4(rgb,(1.-trans)*.97)*normalPhase.w;
}
