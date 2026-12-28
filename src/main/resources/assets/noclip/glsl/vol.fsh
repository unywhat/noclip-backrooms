// Haze and light beams, half size. rgb = light added, a = how much of the picture stays
in vec2 uv; layout(location=0) out vec4 O; uniform sampler2D uDepth; uniform mat4 uInv; uniform float uFrame, uUnder;
void main(){
  vec4 c=uInv*vec4(vec3(uv,texture(uDepth,uv).r)*2.-1.,1); vec3 P=c.xyz/c.w; float D=length(P); vec3 d=P/D; float far=min(D,uOutdoor>.5?90.:52.); float j=fract(ign(gl_FragCoord.xy)+uFrame*.61803); vec3 sum=vec3(0); float T=1.; const int N=22; float prev=0.;
  for(int i=0;i<N;i++){
    float k=(float(i)+j)/float(N); float t=far*k*k; float dt=max(t-prev,0.); prev=t; vec3 p=uCam+d*t; float den=uFogC.a; if(uOutdoor<.5) den*=.65+.9*vn(vec3(p.x+uOrg.x,(p.y+uOrg.y)*1.6,p.z+uOrg.z)*.45+vec3(uTime*.05,0,uTime*.03)); else den*=clamp(1.3-(p.y-uCam.y)*.05,.15,1.4);
    float ib=inBox(p); vec4 a=tA(p/uGrid), di=tD(p/uGrid); vec3 l=mix(uSky*uOutdoor*.8,(a.rgb+di.rgb*.32)/max(max(a.a,di.a),.15),ib); if(uOutdoor>.5) l+=uSunC*.10*pow(max(dot(d,uSunD),0.),6.);
    for(int q=0;q<uNL;q++){ vec3 v=uLP[q].xyz-p; float r=length(v); if(r>uLP[q].w) continue; v/=r; if(uLC[q].a>.5){ l+=uLC[q].rgb/(r*r*.55+.35)*.06; continue; } float ck=cookie(-v,uLD[q].xyz,uLD[q].w,0.); if(ck<=0.) continue; float g=.55, m=dot(d,-uLD[q].xyz); float ph=(1.-g*g)/pow(1.+g*g-2.*g*(-m)*-1.,1.5)*.25; float near=smoothstep(.15,1.6,length(p-uCam)); l+=uLC[q].rgb*ck/(r*r*.5+1.6)*(.10+ph*.25)*ray(p,uLP[q].xyz)*mix(.25,1.,near)*2.2; }
    float s=exp(-den*dt); sum+=T*(1.-s)*l*uFogC.rgb; T*=s; if(uUnder>0.){ T*=exp(-dt*.09*uUnder); }
  }
  O=vec4(sum,T);
}
