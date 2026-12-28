#version 330 core
// Shared by every pass. Positions are in "grid space": metres from the corner of the voxel box around the camera.
uniform sampler3D uAmb;      // bounced light, rgb premultiplied by a = how much air
uniform sampler3D uDir;      // direct light of the lamps, same layout
uniform sampler3D uDirV;     // mean direction towards the lamps, 0..1
uniform usampler3D uVox;     // r material, g flags (1 blocks light, 2 glows, 4 water), b lamp strength
uniform vec3 uCam, uGrid;    // camera and size of the box
uniform vec3 uOrg;           // origin of the box, wrapped, for the textures
uniform float uTime, uExpo, uPower;  // uPower: 0 during a blackout
uniform vec4 uFogC;          // rgb tint, a density
uniform vec3 uSky, uSunC, uSunD;     // open air light, colour and direction of moon or sun
uniform float uOutdoor;
uniform vec4 uMatP[96];      // tile, normal strength, gloss, wetness
uniform vec4 uMatQ[96];      // skirting rgb, a = has one
uniform vec4 uMatA[96];      // mean colour, a = mean roughness
uniform vec4 uMatL[96];      // light colour * strength
uniform float uFloorY;       // height of the floor inside of the box, or -999
uniform float uWaterY;       // height of the water surface, or -999
uniform int uNL;
uniform vec4 uLP[8];         // flashlights: position, range
uniform vec4 uLD[8];         // direction, cos of the edge
uniform vec4 uLC[8];         // colour * strength, a: 0 cone, 1 bulb
uniform int uNC;
uniform vec4 uCA[40];        // shadow capsules: start, radius
uniform vec4 uCB[40];        // end, a = owner light + 1
const float PI = 3.14159265;
vec4 tA(vec3 p){ vec4 t=texture(uAmb,p); t.rgb*=uPower; return t; }
vec4 tD(vec3 p){ vec4 t=texture(uDir,p); t.rgb*=uPower; return t; }
float h31(vec3 p){ p=fract(p*.1031); p+=dot(p,p.zyx+31.32); return fract((p.x+p.y)*p.z); }
float h21(vec2 p){ vec3 q=fract(p.xyx*.1031); q+=dot(q,q.yzx+33.33); return fract((q.x+q.y)*q.z); }
float ign(vec2 p){ return fract(52.9829189*fract(dot(p,vec2(.06711056,.00583715)))); }
float vn(vec3 p){ vec3 i=floor(p),f=fract(p); f=f*f*(3.-2.*f); return mix(mix(mix(h31(i),h31(i+vec3(1,0,0)),f.x),mix(h31(i+vec3(0,1,0)),h31(i+vec3(1,1,0)),f.x),f.y),mix(mix(h31(i+vec3(0,0,1)),h31(i+vec3(1,0,1)),f.x),mix(h31(i+vec3(0,1,1)),h31(i+vec3(1,1,1)),f.x),f.y),f.z); }
float fbm(vec3 p){ return vn(p)*.5+vn(p*2.03+7.1)*.27+vn(p*4.1+3.7)*.15+vn(p*8.3+1.3)*.08; }
float inBox(vec3 p){ vec3 d=min(p,uGrid-p); return clamp(min(min(d.x,d.z)*.2,d.y+1.),0.,1.); }
bool solid(ivec3 c){ return (texelFetch(uVox,c,0).g&1u)!=0u; }
// walks from a to b through the voxels, 1 = nothing in between
float ray(vec3 a, vec3 b){
  vec3 d=b-a; float L=length(d); d/=L; ivec3 c=ivec3(floor(a)); ivec3 st=ivec3(sign(d)); vec3 inv=1./max(abs(d),vec3(1e-5)); vec3 t=(vec3(st)*(floor(a)-a)+vec3(st)*.5+.5)*inv; ivec3 g=ivec3(uGrid);
  for(int i=0;i<72;i++){
    float m=min(t.x,min(t.y,t.z)); if(m>L) return 1.;
    if(m==t.x){ c.x+=st.x; t.x+=inv.x; } else if(m==t.y){ c.y+=st.y; t.y+=inv.y; } else { c.z+=st.z; t.z+=inv.z; }
    if(any(lessThan(c,ivec3(0)))||any(greaterThanEqual(c,g))) return 1.;
    if(solid(c)) return 0.;
  } return 1.;
}
// same walk, but reports what it hit
bool march(vec3 a, vec3 d, float far, out vec3 hit, out vec3 n, out uvec4 v){
  ivec3 c=ivec3(floor(a)); ivec3 st=ivec3(sign(d)); vec3 inv=1./max(abs(d),vec3(1e-5)); vec3 t=(vec3(st)*(floor(a)-a)+vec3(st)*.5+.5)*inv; ivec3 g=ivec3(uGrid); n=vec3(0); v=uvec4(0); hit=a+d*far;
  for(int i=0;i<96;i++){
    float m=min(t.x,min(t.y,t.z)); if(m>far) return false;
    if(m==t.x){ c.x+=st.x; t.x+=inv.x; n=vec3(-st.x,0,0); } else if(m==t.y){ c.y+=st.y; t.y+=inv.y; n=vec3(0,-st.y,0); } else { c.z+=st.z; t.z+=inv.z; n=vec3(0,0,-st.z); }
    if(any(lessThan(c,ivec3(0)))||any(greaterThanEqual(c,g))) return false;
    v=texelFetch(uVox,c,0); if((v.g&1u)!=0u){ hit=a+d*m; return true; }
  } return false;
}
float capShadow(vec3 a, vec3 b, int light){
  float s=1.; vec3 d=b-a; float dd=dot(d,d);
  for(int i=0;i<uNC;i++){
    if(int(uCB[i].w)==light+1) continue;
    vec3 u=uCB[i].xyz-uCA[i].xyz, r=a-uCA[i].xyz; float uu=dot(u,u)+1e-5, ud=dot(u,d), ur=dot(u,r), dr=dot(d,r), den=dd*uu-ud*ud;
    float p=clamp((ud*ur-uu*dr)/max(den,1e-5),0.,1.), q=clamp((ud*p+ur)/uu,0.,1.); p=clamp((ud*q-dr)/dd,0.,1.);
    float dist=length(r+d*p-u*q), pen=.02+.10*p*(1.-p)*sqrt(dd)*.25; if(p>.985) continue; s*=smoothstep(uCA[i].w-pen,uCA[i].w+pen,dist);
  } return s;
}
float cookie(vec3 l, vec3 d, float edge, float seed){ // pattern of the reflector, r = 0 middle .. 1 edge
  float c=dot(l,d); if(c<edge-.04) return 0.; vec3 u=normalize(cross(d,abs(d.y)<.9?vec3(0,1,0):vec3(1,0,0))), v=cross(d,u); vec2 q=vec2(dot(l,u),dot(l,v)); float r=sqrt(max(0.,1.-c*c))/sqrt(1.-edge*edge), a=atan(q.y,q.x);
  float hot=exp(-r*r*13.)*2.6, body=smoothstep(1.,.80,r)*.42, ring=exp(-pow((r-.70)/.05,2.))*.20+exp(-pow((r-.36)/.045,2.))*.16;
  return (hot+body+ring)*(1.+.10*sin(a*3.+r*9.+seed)+.05*sin(a*11.-seed))+smoothstep(1.25,.9,r)*.035;
}
struct Lit { vec3 dif; vec3 spc; };
float ggx(vec3 n, vec3 v, vec3 l, float ro){ vec3 h=normalize(v+l); float a=max(ro*ro,.012), nh=max(dot(n,h),0.), nl=max(dot(n,l),0.), nv=max(dot(n,v),.05), d=nh*nh*(a*a-1.)+1.; float D=a*a/(PI*d*d), k=a*.5+.03, G=1./((nl*(1.-k)+k)*(nv*(1.-k)+k)*4.); return min(D*G,60.)*(.04+.96*pow(1.-max(dot(h,v),0.),5.)); }
vec3 ambientAt(vec3 p){ vec4 a=tA(p/uGrid); vec3 c=a.rgb/max(a.a,.05); return mix(uSky*uOutdoor,c,inBox(p)); }
Lit light(vec3 p, vec3 gn, vec3 n, vec3 v, float ro, float ao, vec2 px, float soft){
  Lit o; o.dif=vec3(0); o.spc=vec3(0); vec3 q=p+gn*.52; float ib=inBox(p); vec3 uvw=q/uGrid;
  vec4 a=tA(uvw), d=tD(uvw); vec3 am=mix(uSky*uOutdoor,a.rgb/max(a.a,.06),ib), di=d.rgb/max(d.a,.06)*ib; vec3 dv=texture(uDirV,uvw).rgb*2.-1.; float dl=length(dv); dv=dl>.01?dv/dl:gn;
  float corner=mix(1.,smoothstep(.12,.92,a.a),ib); ao*=mix(.38,1.,corner);
  for(int i=0;i<uNC;i++){ vec3 ab=uCB[i].xyz-uCA[i].xyz; vec3 w=uCA[i].xyz+ab*clamp(dot(p-uCA[i].xyz,ab)/(dot(ab,ab)+1e-5),0.,1.)-p; float k=length(w), r=uCA[i].w; if(k>r*1.25&&k<r*7.) ao*=1.-clamp(dot(n,w/k),0.,1.)*r*r/(k*k)*.85; }
  o.dif=am*ao*(.82+.18*n.y);
  float wrap=mix(.55,.12,clamp(dl,0.,1.)), nl=max(0.,(dot(n,dv)+wrap)/(1.+wrap)); o.dif+=di*nl*mix(1.,ao,.55)*1.35; o.spc+=di*ggx(n,v,dv,max(ro,.35))*max(dot(n,dv),0.)*.8;
  if(uOutdoor>0.){ float s=max(dot(n,uSunD),0.); if(s>0.&&dot(uSunC,uSunC)>0.){ float sh=ray(p+gn*.03,p+gn*.03+uSunD*46.); o.dif+=uSunC*s*sh; o.spc+=uSunC*ggx(n,v,uSunD,max(ro,.25))*s*sh; } }
  for(int i=0;i<uNL;i++){
    vec3 l=uLP[i].xyz-p; float D=length(l); if(D>uLP[i].w) continue; l/=D; float c=uLC[i].a>.5?1.:cookie(-l,uLD[i].xyz,uLD[i].w,float(i)*2.3); if(c<=0.) continue;
    float nn=max(0.,mix(dot(n,l),dot(n,l)*.6+.4,soft)); if(nn<=0.||dot(gn,l)<-.05-soft) continue;
    float at=1./(D*D*.42+3.4)*smoothstep(uLP[i].w,uLP[i].w*.4,D); float sh=ray(p+gn*.02+l*.01,uLP[i].xyz); if(sh<=0.) continue; if(uLC[i].a<.5) sh*=capShadow(p+gn*.02,uLP[i].xyz,i);
    vec3 e=uLC[i].rgb*c*at*sh; o.dif+=e*nn; o.spc+=e*ggx(n,v,l,ro)*max(dot(n,l),0.);
  } return o;
}
float capAo(vec3 p, vec3 n){ // the dark patch where something stands or leans
  float o=1.; for(int i=0;i<uNC;i++){ vec3 u=uCB[i].xyz-uCA[i].xyz, r=p-uCA[i].xyz; float q=clamp(dot(r,u)/(dot(u,u)+1e-5),0.,1.); vec3 v=u*q-r; float d=length(v)+1e-4, w=uCA[i].w; if(d>w*9.) continue; o*=1.-clamp(max(dot(n,v)/d+.15,0.)*w*w/(d*d)*1.1,0.,.75)*smoothstep(w*9.,w*3.,d); } return o; }
vec3 aces(vec3 x){ return clamp((x*(2.51*x+.03))/(x*(2.43*x+.59)+.14),0.,1.); }
