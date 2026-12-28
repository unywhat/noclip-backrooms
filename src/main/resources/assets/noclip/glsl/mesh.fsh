in vec3 P,N; in vec2 T; flat in vec4 C; layout(location=0) out vec4 O;
uniform sampler2D uTex, uNr; uniform float uSoft, uAlpha, uBump, uWetSkin; uniform vec3 uEye; uniform vec4 uGhost;
void main(){
  vec4 a=texture(uTex,T); if(a.a<uAlpha) discard; vec3 gn=normalize(N); vec3 V=normalize(uCam-P); if(dot(gn,V)<0.&&!gl_FrontFacing) gn=-gn;
  vec3 dx=dFdx(P), dy=dFdy(P); vec2 tx=dFdx(T), ty=dFdy(T); vec3 r1=cross(dy,gn), r2=cross(gn,dx); vec3 tt=r1*tx.x+r2*ty.x, bb=r1*tx.y+r2*ty.y; float iv=inversesqrt(max(max(dot(tt,tt),dot(bb,bb)),1e-12)); vec3 nr=texture(uNr,T).rgb; vec2 q=(nr.xy*2.-1.)*uBump; vec3 n=normalize(gn+tt*iv*q.x-bb*iv*q.y);
  vec3 alb=pow(a.rgb,vec3(2.2))*C.rgb; float ro=clamp(nr.b,.06,1.);
  Lit L=light(P,gn,n,V,ro,1.,gl_FragCoord.xy,uSoft); vec3 c=alb*L.dif+L.spc*(1.+uWetSkin*2.);
  if(uSoft>0.) c+=alb*vec3(1.,.35,.25)*L.dif*pow(1.-max(dot(n,V),0.),3.)*.5*uSoft;
  float lu=dot(a.rgb,vec3(.33)); if(C.a>0.) c+=pow(a.rgb,vec3(2.2))*C.rgb*C.a*smoothstep(.62,.9,max(a.r,max(a.g,a.b)));
  c=mix(c,uGhost.rgb,uGhost.a); O=vec4(c,uAlpha>.35?1.:a.a);
}
