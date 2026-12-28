// Lights everything the game itself has drawn. Flat block faces get their real material here.
in vec2 uv; layout(location=0) out vec4 O;
uniform sampler2D uColor, uDepth; uniform sampler2DArray uAlb, uNrm; uniform mat4 uInv; uniform vec2 uRes; uniform vec3 uSkyTop, uSkyLow; uniform int uSkyMode;
vec3 posAt(vec2 t){ vec4 c=uInv*vec4(vec3(t,texture(uDepth,t).r)*2.-1.,1); return c.xyz/c.w; }  // relative to the camera
vec3 dirAt(vec2 t){ vec4 a=uInv*vec4(t*2.-1.,1,1); return normalize(a.xyz/a.w); }
void face(vec3 n, out vec3 U, out vec3 V){ if(abs(n.y)>.5){ U=vec3(1,0,0); V=vec3(0,0,1); } else if(abs(n.x)>.5){ U=vec3(0,0,1); V=vec3(0,-1,0); } else { U=vec3(1,0,0); V=vec3(0,-1,0); } }
vec3 sky(vec3 d){
  float t=clamp(d.y,0.,1.); vec3 c=mix(uSkyLow,uSkyTop,pow(t,.45));
  if(uSkyMode==1){ vec3 g=floor(d*170.); float s=h31(g); c+=step(.9975,s)*h31(g+3.)*vec3(.5,.55,.7)*.25*smoothstep(.05,.3,d.y); float m=dot(d,uSunD); c+=smoothstep(.9994,.9997,m)*vec3(1.4,1.35,1.2)+pow(max(m,0.),180.)*.12; }
  if(uSkyMode==2||uSkyMode==3){ vec3 q=d/max(d.y+.12,.05); float f=fbm(vec3(q.xz*1.1+uTime*.004,uTime*.006)); c*=.75+.55*f; }
  return c;
}
void main(){
  float z=texture(uDepth,uv).r; vec3 rd=dirAt(uv);
  if(z>=1.){ O=vec4(uSkyMode==0?vec3(0):sky(rd),0); return; }
  vec3 P=posAt(uv); float dist=length(P); vec2 e=1./uRes;
  vec3 r=posAt(uv+vec2(e.x,0))-P, l=P-posAt(uv-vec2(e.x,0)), u=posAt(uv+vec2(0,e.y))-P, d=P-posAt(uv-vec2(0,e.y));
  vec3 gn=normalize(cross(dot(r,r)<dot(l,l)?r:l, dot(u,u)<dot(d,d)?u:d)); if(dot(gn,rd)>0.) gn=-gn;
  vec3 g=P+uCam, V=-rd, n=gn, alb=pow(texture(uColor,uv).rgb,vec3(2.2))*1.25; float ro=.82; vec3 emi=vec3(0); float gloss=0., ao=1.;
  vec3 an=abs(gn); vec3 ax=an.x>an.y&&an.x>an.z?vec3(sign(gn.x),0,0):an.y>an.z?vec3(0,sign(gn.y),0):vec3(0,0,sign(gn.z));
  float pl=dot(g,abs(ax)); if(dot(gn,ax)>.97&&abs(pl-round(pl))<.0035+dist*dist*2.2e-5+dist*.0002){
    vec3 gs=g; gs+=abs(ax)*(round(pl)-pl); uvec4 vx=texelFetch(uVox,ivec3(floor(gs-ax*.3)),0); int m=int(vx.r);
    if(m>0&&inBox(g)>0.){
      gn=ax; n=ax; g=gs; vec3 U,W; face(ax,U,W); vec4 mp=uMatP[m]; vec3 wp=gs+uOrg; vec2 t=vec2(dot(wp,U),dot(wp,W))/mp.x;
      vec3 rx=dirAt(uv+vec2(e.x,0)), ry=dirAt(uv+vec2(0,e.y)); float h=dot(P,ax); vec3 px=rx*(h/dot(rx,ax))-rd*dist, py=ry*(h/dot(ry,ax))-rd*dist; vec2 gx=vec2(dot(px,U),dot(px,W))/mp.x, gy=vec2(dot(py,U),dot(py,W))/mp.x;
      vec3 q=vec3(t,float(m-1)); alb=pow(textureGrad(uAlb,q,gx,gy).rgb,vec3(2.2)); vec4 nr=textureGrad(uNrm,q,gx,gy); vec2 nn=(nr.ag*2.-1.)*mp.y; ro=nr.r; float big=fbm(wp*.31), mid=fbm(wp*1.7+9.);
      alb*=mix(1.,.62+.76*big,.55)*(.90+.2*mid);                                             // breaks up the tiling
      if(uMatQ[m].a>.5&&ax.y==0.&&uFloorY>-900.){ float y=g.y-uFloorY; if(y>=0.&&y<.115){ alb=pow(uMatQ[m].rgb,vec3(2.2))*(.8+.3*mid)*mix(.45,1.,smoothstep(0.,.05,y)); ro=.45; nn=vec2(0,(smoothstep(.095,.115,y))*.8); } else if(y<.8) alb*=mix(.72,1.,smoothstep(.1,.8,y+big*.5-.2)); }
      float wet=mp.w; if(wet>0.&&ax.y>.5){ float pd=smoothstep(.56-.10*wet,.66,fbm(wp*vec3(.23,1,.23)+4.)+.05*mid); if(pd>0.){ float full=wet>.45?pd:pd*.4; alb*=mix(1.,.38,full); ro=mix(ro,.05,full*step(.45,wet)); ro=mix(ro,.5,full*(1.-step(.45,wet))); nn*=1.-full*.96; gloss=full*step(.45,wet); } }
      n=normalize(ax+U*nn.x-W*nn.y); if(mp.z>.5){ gloss=max(gloss,1.-ro*1.4); ro=max(ro,.04); }
      if((vx.g&2u)!=0u&&ax.y<.5){ float s=float(vx.b)/255.*uPower; float a=dot(alb,vec3(.33)); emi=uMatL[m].rgb*alb*s*smoothstep(.12,.4,a)*.62; alb*=.7; }
    }
  }
  // contact shadows from the depth picture
  float o=0.; float ph=ign(gl_FragCoord.xy)*6.283; float rad=clamp(.55/dist,.004,.12);
  for(int i=0;i<10;i++){ float a=ph+float(i)*2.4, k=(float(i)+.6)/10.; vec2 t=uv+vec2(cos(a),sin(a)*uRes.x/uRes.y)*rad*k; vec3 w=posAt(t)-P; float dd=length(w); o+=max(0.,dot(w/max(dd,1e-4),gn)-.12)*smoothstep(.75,.1,dd); } ao=clamp(1.-o*.21,0.,1.)*capAo(g,gn);
  Lit L=light(g,gn,n,V,ro,ao,gl_FragCoord.xy,0.); vec3 c=alb*L.dif+L.spc+emi;
  if(gloss>.02){ // mirror image, traced through the voxels
    vec3 R=reflect(rd,normalize(mix(gn,n,.35))); vec3 hp,hn; uvec4 hv; float fr=(.035+.965*pow(1.-max(dot(n,V),0.),5.))*gloss; vec3 rc;
    if(march(g+gn*.01,R,40.,hp,hn,hv)){ int m=int(hv.r); vec3 U,W; face(hn,U,W); vec3 wp=hp+uOrg; vec3 ha=m>0?pow(textureLod(uAlb,vec3(vec2(dot(wp,U),dot(wp,W))/uMatP[m].x,float(m-1)),2.+ro*6.).rgb,vec3(2.2)):vec3(.2); vec4 A=tA((hp+hn*.52)/uGrid), D=tD((hp+hn*.52)/uGrid); rc=ha*(A.rgb/max(A.a,.06)+D.rgb/max(D.a,.06)*.8); if((hv.g&2u)!=0u&&hn.y<.5) rc=uMatL[m].rgb*ha*float(hv.b)/255.*uPower*.62; 
      for(int i=0;i<uNL;i++){ vec3 l=uLP[i].xyz-hp; float DD=length(l); if(DD<uLP[i].w){ l/=DD; float k=cookie(-l,uLD[i].xyz,uLD[i].w,0.); if(k>0.) rc+=ha*uLC[i].rgb*k/(DD*DD*.42+3.4)*max(dot(hn,l),0.)*ray(hp+hn*.02,uLP[i].xyz); } } }
    else rc=uSkyMode==0?ambientAt(hp)*.3:sky(vec3(R.x,abs(R.y),R.z)); c+=rc*fr;
  }
  O=vec4(c,1);
}
