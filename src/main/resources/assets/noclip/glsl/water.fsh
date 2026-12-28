// Haze + water + eye adaptation inputs: reads the lit picture, writes the final light
in vec2 uv; layout(location=0) out vec4 O; uniform sampler2D uHdr, uDepth, uVol; uniform mat4 uInv, uVP; uniform vec2 uRes; uniform sampler2DArray uAlb; uniform vec3 uWCol, uSkyLow; uniform float uUnder, uWave;
vec2 ripple(vec2 p){ vec2 g=vec2(0); float a=1.,f=1.1; for(int i=0;i<4;i++){ float b=float(i)*1.9+.6; vec2 d=vec2(cos(b),sin(b)); g+=d*cos(dot(p,d)*f+uTime*(.8+.35*float(i)))*a*f; f*=1.85; a*=.44; } return g*.012*uWave; }
vec3 lit(vec2 t){ return texture(uHdr,t).rgb; }
void main(){
  vec4 q=uInv*vec4(vec3(uv,texture(uDepth,uv).r)*2.-1.,1); vec3 P=q.xyz/q.w; float D=length(P); vec3 d=P/D; vec3 c=lit(uv); float dist=D;
  if(uWaterY>-900.&&abs(d.y)>1e-4){
    float t=(uWaterY-uCam.y)/d.y; if(t>0.&&t<D){ vec3 h=uCam+d*t; vec3 w=h+uOrg; ivec3 cell=ivec3(floor(h-vec3(0,.5,0))); bool wet=inBox(h)<=0.?uOutdoor>.5:(texelFetch(uVox,cell,0).g&4u)!=0u;
      if(wet){ vec2 g=ripple(w.xz)*clamp(1.-t/70.,.1,1.); vec3 n=normalize(vec3(-g.x,1,-g.y)); if(d.y>0.) n=-n; float th=D-t; vec2 off=g*clamp(th,0.,2.)*1.2/(1.+t*.2); vec2 u2=clamp(uv+off,.001,.999); vec4 q2=uInv*vec4(vec3(u2,texture(uDepth,u2).r)*2.-1.,1); float D2=length(q2.xyz/q2.w); if(D2<t) { u2=uv; D2=D; } vec3 below=lit(u2); float path=max(D2-t,0.);
        if(d.y<0.){ vec3 ab=exp(-path*uWCol); vec4 A=tA((h-vec3(0,.5,0))/uGrid); vec3 am=mix(uSky*uOutdoor,A.rgb/max(A.a,.1),inBox(h)); below=below*ab+(1.-ab)*am*vec3(.02,.07,.09)*1.4;
          for(int i=0;i<uNL;i++){ vec3 l=uLP[i].xyz-h; float r=length(l); if(r<uLP[i].w){ l/=r; below+=uLC[i].rgb*cookie(-l,uLD[i].xyz,uLD[i].w,0.)/(r*r*.55+.4)*(1.-ab)*vec3(.012,.05,.06); } } }
        vec3 R=reflect(d,n); R.y=d.y<0.?abs(R.y):R.y; float f=.02+.98*pow(1.-max(dot(-d,n),0.),5.); vec3 rc, hp,hn; uvec4 hv;
        vec3 rp=h+vec3(0,.01,0); vec4 sc; bool got=false; vec3 s=rp-uCam; for(int i=0;i<18&&!got;i++){ s+=R*(.25+.22*float(i)); sc=uVP*vec4(s,1); if(sc.w<.05) break; vec2 su=sc.xy/sc.w*.5+.5; if(any(lessThan(su,vec2(.01)))||any(greaterThan(su,vec2(.99)))) break; vec4 z=uInv*vec4(vec3(su,texture(uDepth,su).r)*2.-1.,1); float zd=length(z.xyz/z.w), sd=length(s); if(sd>zd+.05&&sd<zd+1.3){ rc=lit(su); got=true; } }
        if(!got){ if(march(rp,R,46.,hp,hn,hv)){ int m=int(hv.r); vec3 U=abs(hn.x)>.5?vec3(0,0,1):vec3(1,0,0), W=abs(hn.y)>.5?vec3(0,0,1):vec3(0,-1,0); vec3 wp=hp+uOrg; vec3 ha=m>0?pow(textureLod(uAlb,vec3(vec2(dot(wp,U),dot(wp,W))/uMatP[m].x,float(m-1)),2.).rgb,vec3(2.2)):vec3(.2); vec4 A=tA((hp+hn*.52)/uGrid), DD=tD((hp+hn*.52)/uGrid); rc=ha*(A.rgb/max(A.a,.06)+DD.rgb/max(DD.a,.06)*.8); if((hv.g&2u)!=0u&&hn.y<.5) rc=uMatL[m].rgb*ha*float(hv.b)/255.*uPower*.62; } else rc=uOutdoor>.5?uSkyLow:ambientAt(hp)*.3; }
        c=mix(below,rc,clamp(f,0.,1.)); }
    }
  }
  vec2 e=1./vec2(textureSize(uVol,0)); vec4 v=vec4(0); float w=0.; for(int x=-1;x<=1;x++) for(int y=-1;y<=1;y++){ vec2 t=uv+vec2(x,y)*e; vec4 qq=uInv*vec4(vec3(t,texture(uDepth,t).r)*2.-1.,1); float k=1./(.05+abs(length(qq.xyz/qq.w)-D)/D); v+=texture(uVol,t)*k; w+=k; } v/=w;
  c=c*v.a+v.rgb; if(uUnder>.5) c=c*mix(vec3(1),exp(-D*uWCol*.7),1.)*vec3(.55,.92,1.)+vec3(.0008,.004,.005)*min(D,12.)*dot(uSky*uOutdoor+.4,vec3(.33));
  O=vec4(max(c,0.)*uExpo,1);
}
