// The camera: lens, film, tape
in vec2 uv; layout(location=0) out vec4 O; uniform sampler2D uHdr, uBloom; uniform vec2 uRes; uniform float uGrain, uTape, uGlitch, uFade, uDread, uHurt, uDark, uUnder, uNV;
vec3 tap(vec2 t){ return aces(texture(uHdr,t).rgb); }
vec3 look(vec2 t){ // sharp edges get smoothed (FXAA)
  vec2 e=1./uRes; vec3 W=vec3(.299,.587,.114); vec3 m=tap(t); float a=dot(tap(t+vec2(-1,-1)*e),W), b=dot(tap(t+vec2(1,-1)*e),W), c=dot(tap(t+vec2(-1,1)*e),W), d=dot(tap(t+vec2(1,1)*e),W), M=dot(m,W); float lo=min(M,min(min(a,b),min(c,d))), hi=max(M,max(max(a,b),max(c,d))); if(hi-lo<.03) return m;
  vec2 k=vec2(-((a+b)-(c+d)),((a+c)-(b+d))); float r=max((a+b+c+d)*.03,.008); k=clamp(k/(min(abs(k.x),abs(k.y))+r),-8.,8.)*e; vec3 A=.5*(tap(t+k*(1./3.-.5))+tap(t+k*(2./3.-.5))); vec3 B=A*.5+.25*(tap(t-k*.5)+tap(t+k*.5)); float l=dot(B,W); return l<lo||l>hi?A:B; }
void main(){
  vec2 q=uv-.5; float r2=dot(q,q); vec2 t=uv+q*r2*.05*uTape; float g=uGlitch; float ln=floor(uv.y*uRes.y/3.);
  if(uTape>0.||g>0.){ float w=h21(vec2(ln,floor(uTime*24.))); t.x+=(w-.5)*(.0009*uTape+.05*g*step(.72,h21(vec2(floor(uv.y*26.),floor(uTime*17.))))); float band=fract(uTime*.11); float bd=smoothstep(.035,0.,abs(uv.y-band)); t.x+=bd*(w-.5)*.012*uTape; if(g>.4) t.y=fract(t.y+(g-.4)*.3*h21(vec2(floor(uTime*9.),2.))); }
  if(uUnder>.5) t+=vec2(sin(uv.y*18.+uTime*2.),cos(uv.x*16.+uTime*1.7))*.0022;
  float ca=(.0011+.0022*uTape+.02*g+.004*uDread)*(r2*3.+.12); vec3 c=look(t); c.r=mix(c.r,tap(t+q*ca*2.).r,.9); c.b=mix(c.b,tap(t-q*ca*2.).b,.9);
  vec3 bl=texture(uBloom,t).rgb; c=1.-(1.-c)*(1.-aces(bl*.085)*.9);
  c=pow(c,vec3(1./2.2)); float l=dot(c,vec3(.3,.59,.11)); c=mix(vec3(l),c,mix(.96,.80,uDread)); 
  if(uNV>0.){ float y=pow(l,.72)*1.25; c=mix(c,vec3(y*.42,y*1.02,y*.50)+vec3(0.,.022,.006),uNV); }
  float n=h21(gl_FragCoord.xy+fract(uTime*7.13)*431.)+h21(gl_FragCoord.yx+fract(uTime*3.7)*217.)-1.; c+=n*uGrain*(.042*(1.-l*.85)+.007)*(1.+1.4*uDark);
  if(uTape>0.) c*=1.-.035*uTape*step(.5,fract(gl_FragCoord.y*.5)); 
  c*=1.-smoothstep(.16,.75,r2)*(.38+.45*uDread); c=mix(c,vec3(l*.35,0,0),uHurt*smoothstep(.05,.5,r2)); c+=g*.12*(h21(vec2(ln,uTime))-.5); O=vec4(max(c,0.)*(1.-uFade)+(h21(gl_FragCoord.xy)-.5)/255.,1);
}
