#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
typedef struct{float x,y,z;}V; 
static inline V v(float x,float y,float z){V a={x,y,z};return a;} static inline V add(V a,V b){return v(a.x+b.x,a.y+b.y,a.z+b.z);} static inline V sub(V a,V b){return v(a.x-b.x,a.y-b.y,a.z-b.z);} static inline V mul(V a,float s){return v(a.x*s,a.y*s,a.z*s);} static inline V had(V a,V b){return v(a.x*b.x,a.y*b.y,a.z*b.z);} static inline float dot(V a,V b){return a.x*b.x+a.y*b.y+a.z*b.z;} static inline V nrm(V a){return mul(a,1/sqrtf(dot(a,a)+1e-20f));} static inline V cr(V a,V b){return v(a.y*b.z-a.z*b.y,a.z*b.x-a.x*b.z,a.x*b.y-a.y*b.x);}
static float *T; 
#define W 1.45f
#define HH 2.75f
#define L 6.7f
typedef struct{V a,b;int m;}Box; /* materials: 0 wall 1 floor 2 ceil 3 trim 4 dark metal 5 sign 6 lampframe 7 figure 8 beyond 9 doorframe */
static Box B[]={
 {{-W,0,-2},{-W+.018f,.13f,L},3},{{W-.018f,0,-2},{W,.13f,L},3},{{-W,0,L-.018f},{-.60f,.13f,L},3},{{.60f,0,L-.018f},{W,.13f,L},3},
 {{-.60f,0,L-.05f},{-.50f,2.12f,L+.12f},9},{{.50f,0,L-.05f},{.60f,2.12f,L+.12f},9},{{-.60f,2.05f,L-.05f},{.60f,2.15f,L+.12f},9},
 {{-.46f,2.24f,L-.13f},{.46f,2.64f,L-.02f},5},
 {{-.62f,HH-.03f,3.00f},{-.55f,HH,4.00f},6},{{.55f,HH-.03f,3.00f},{.62f,HH,4.00f},6},{{-.62f,HH-.03f,2.97f},{.62f,HH,3.04f},6},{{-.62f,HH-.03f,3.96f},{.62f,HH,4.03f},6},
 {{-.62f,HH-.03f,5.00f},{-.55f,HH,5.80f},6},{{.55f,HH-.03f,5.00f},{.62f,HH,5.80f},6},{{-.62f,HH-.03f,4.97f},{.62f,HH,5.04f},6},{{-.62f,HH-.03f,5.76f},{.62f,HH,5.83f},6}};
#define NB (int)(sizeof B/sizeof*B)
/* lights: rect at ceiling, facing down; sign facing -z; glow of the room beyond facing -z */
typedef struct{V o,u,w,n,e;}Li; static Li Q[]={{{-.55f,HH-.012f,3.04f},{1.1f,0,0},{0,0,.92f},{0,-1,0},{6.6f,5.9f,3.7f}},{{-.55f,HH-.012f,5.04f},{1.1f,0,0},{0,0,.72f},{0,-1,0},{.10f,.075f,.04f}},{{-.46f,2.24f,L-.131f},{.92f,0,0},{0,.4f,0},{0,0,-1},{.35f,9.5f,3.4f}},{{-1.6f,0,L+2.6f},{3.2f,0,0},{0,2.7f,0},{0,0,-1},{.05f,.62f,.20f}}};
static float cap(V p,V a,V b,float r0,float r1){V pa=sub(p,a),ba=sub(b,a);float h=dot(pa,ba)/dot(ba,ba);h=h<0?0:h>1?1:h;V q=sub(pa,mul(ba,h));return sqrtf(dot(q,q))-(r0+(r1-r0)*h);}
static float smin(float a,float b,float k){float h=fmaxf(k-fabsf(a-b),0)/k;return fminf(a,b)-h*h*k*.25f;}
static float fig(V p){ p.z-=L+.10f; p.x-=.03f; float d; V a=v(p.x-.045f,p.y-1.80f,p.z+.05f); float cs=cosf(.30f),sn=sinf(.30f); V h=v((a.x*cs+a.y*sn)*1.12f,(-a.x*sn+a.y*cs)*.74f,a.z*.95f); d=sqrtf(dot(h,h))-.106f; d=smin(d,cap(p,v(.02f,1.70f,-.03f),v(0,1.50f,0),.045f,.060f),.07f);
 d=smin(d,cap(p,v(-.185f,1.47f,0),v(.185f,1.42f,0),.062f,.062f),.12f); d=smin(d,cap(p,v(0,1.38f,0),v(0,.95f,.01f),.145f,.125f),.12f); d=smin(d,cap(p,v(0,.98f,0),v(0,.72f,0),.130f,.140f),.08f);
 d=smin(d,cap(p,v(-.225f,1.44f,0),v(-.265f,1.0f,-.02f),.052f,.040f),.05f); d=smin(d,cap(p,v(-.265f,1.0f,-.02f),v(-.235f,.52f,-.06f),.040f,.024f),.02f); d=smin(d,cap(p,v(.225f,1.39f,0),v(.275f,.95f,-.02f),.052f,.040f),.05f); d=smin(d,cap(p,v(.275f,.95f,-.02f),v(.25f,.46f,-.07f),.040f,.024f),.02f);
 for(int q=-1;q<=1;q+=2)for(int k=0;k<4;k++){float x=(q<0?-.235f:.25f)+(k-1.5f)*.015f,y=q<0?.52f:.46f;d=fminf(d,cap(p,v(x,y,-.065f),v(x+(k-1.5f)*.012f,y-.20f+.025f*(k==0||k==3),-.08f),.010f,.004f));}
 d=smin(d,cap(p,v(-.075f,.78f,0),v(-.085f,.42f,-.01f),.082f,.055f),.05f); d=smin(d,cap(p,v(-.085f,.42f,-.01f),v(-.09f,.03f,.02f),.055f,.038f),.03f); d=smin(d,cap(p,v(.075f,.78f,0),v(.085f,.42f,-.02f),.082f,.055f),.05f); d=smin(d,cap(p,v(.085f,.42f,-.02f),v(.10f,.03f,.02f),.055f,.038f),.03f);
 d=fminf(d,cap(p,v(-.09f,.03f,.02f),v(-.115f,.025f,-.13f),.035f,.025f)); d=fminf(d,cap(p,v(.10f,.03f,.02f),v(.125f,.025f,-.13f),.035f,.025f)); return d; }
typedef struct{float t;V n;int m;int li;}Hit;
static int figray(V o,V d,float tm,float*t,V*n){ float z0=L-.10f,z1=L+.4f; if(fabsf(d.z)<1e-6f){ if(o.z<z0||o.z>z1) return 0; } float a=(z0-o.z)/d.z,b=(z1-o.z)/d.z; if(fabsf(d.z)<1e-6f){a=0;b=tm;} if(a>b){float c=a;a=b;b=c;} a=fmaxf(a,1e-4f); b=fminf(b,tm); float x0=(-.42f-o.x)/d.x,x1=(.46f-o.x)/d.x; if(fabsf(d.x)>1e-6f){ if(x0>x1){float c=x0;x0=x1;x1=c;} a=fmaxf(a,x0); b=fminf(b,x1);} if(a>=b) return 0;
 for(int i=0;i<90&&a<b;i++){V p=add(o,mul(d,a));float s=fig(p);if(s<.0008f){*t=a;float e=.0015f;*n=nrm(v(fig(v(p.x+e,p.y,p.z))-fig(v(p.x-e,p.y,p.z)),fig(v(p.x,p.y+e,p.z))-fig(v(p.x,p.y-e,p.z)),fig(v(p.x,p.y,p.z+e))-fig(v(p.x,p.y,p.z-e))));return 1;}a+=s*.9f;} return 0; }
static int box(Box*b,V o,V d,float*t,V*n){ float a=-1e9f,c=1e9f;int ax=0;float sg=0;float O[3]={o.x,o.y,o.z},D[3]={d.x,d.y,d.z},A[3]={b->a.x,b->a.y,b->a.z},Z[3]={b->b.x,b->b.y,b->b.z}; for(int i=0;i<3;i++){float iv=1/(fabsf(D[i])<1e-9f?1e-9f:D[i]);float p=(A[i]-O[i])*iv,q=(Z[i]-O[i])*iv;float s=-1;if(p>q){float k=p;p=q;q=k;s=1;}if(p>a){a=p;ax=i;sg=s;}if(q<c)c=q;} if(a>c||a<1e-4f||a>=*t) return 0; *t=a;*n=v(ax==0?sg:0,ax==1?sg:0,ax==2?sg:0);return 1; }
static int trace(V o,V d,Hit*h,int shadow){ float tm=h->t; h->m=-1;h->li=-1; float t;
#define P(T,N,M,C) t=T; if(t>1e-4f&&t<h->t){V p=add(o,mul(d,t));if(C){h->t=t;h->n=N;h->m=M;}}
 P((-o.y)/d.y,v(0,1,0),1,1) P((HH-o.y)/d.y,v(0,-1,0),2,1) P((-W-o.x)/d.x,v(1,0,0),0,p.z<L+.01f) P((W-o.x)/d.x,v(-1,0,0),0,p.z<L+.01f) P((-2-o.z)/d.z,v(0,0,1),0,1) P((L-o.z)/d.z,v(0,0,d.z>0?-1:1),0,(p.x<-.55f||p.x>.55f||p.y>2.1f)) P((-1.6f-o.x)/d.x,v(1,0,0),8,p.z>L) P((1.6f-o.x)/d.x,v(-1,0,0),8,p.z>L) P((L+2.62f-o.z)/d.z,v(0,0,-1),8,1)
 for(int i=0;i<NB;i++){V n;if(box(B+i,o,d,&h->t,&n)){h->n=n;h->m=B[i].m;if(shadow)return 1;}}
 for(int i=0;i<4;i++){float dn=dot(d,Q[i].n);if(dn>=0)continue;t=dot(sub(Q[i].o,o),Q[i].n)/dn;if(t<1e-4f||t>=h->t)continue;V p=sub(add(o,mul(d,t)),Q[i].o);float a=dot(p,Q[i].u)/dot(Q[i].u,Q[i].u),b=dot(p,Q[i].w)/dot(Q[i].w,Q[i].w);if(a<0||b<0||a>1||b>1)continue;h->t=t;h->n=Q[i].n;h->li=i;h->m=10;}
 V n; if(figray(o,d,h->t,&t,&n)){h->t=t;h->n=n;h->m=7;h->li=-1;} return h->t<tm; }
static unsigned long long rs(unsigned long long*s){unsigned long long x=*s;x^=x<<13;x^=x>>7;x^=x<<17;return *s=x;} static inline float rnd(unsigned long long*s){return (rs(s)>>40)*(1.f/16777216);}
static V tx(int k,float a,float b){ a=(a-floorf(a))*1024;b=(b-floorf(b))*1024;int i=(int)a&1023,j=(int)b&1023,i1=(i+1)&1023,j1=(j+1)&1023;float f=a-floorf(a),g=b-floorf(b);float*q=T+(size_t)k*3*1024*1024;V o;float*O=&o.x;for(int c=0;c<3;c++)O[c]=(q[(j*1024+i)*3+c]*(1-f)+q[(j*1024+i1)*3+c]*f)*(1-g)+(q[(j1*1024+i)*3+c]*(1-f)+q[(j1*1024+i1)*3+c]*f)*g;return o; }
static float h2(int x,int y){unsigned n=x*374761393u+y*668265263u;n=(n^(n>>13))*1274126177u;return ((n^(n>>16))&0xffffff)/16777216.f;}
static float ns(float x,float y){int i=floorf(x),j=floorf(y);float f=x-i,g=y-j;f=f*f*(3-2*f);g=g*g*(3-2*g);return (h2(i,j)*(1-f)+h2(i+1,j)*f)*(1-g)+(h2(i,j+1)*(1-f)+h2(i+1,j+1)*f)*g;}
static float fb(float x,float y){float s=0,a=.5f;for(int i=0;i<5;i++){s+=a*ns(x,y);x=x*2.03f+17;y=y*2.03f+5;a*=.5f;}return s;}
static V emit(int i,V p){ if(i==2){float a=(p.x+.46f)/.92f,b=(2.64f-p.y)/.4f;int X=a*1023,Y=b*511;float t=T[(size_t)8*3*1024*1024+Y*1024+X];V g=v(.03f,2.3f,.62f),w=v(5,9,6.5f);float e=fminf(fminf(a,1-a)*18,fminf(b,1-b)*8);if(e<.35f)return v(.02f,.3f,.1f);return add(mul(g,1-t),mul(w,t));} if(i==3){float r=hypotf(p.x*.9f,(p.y-1.25f)*.75f);return mul(Q[3].e,5.2f*expf(-r*r*1.6f)+.05f);} if(i==0){float a=(p.x+.55f)/1.1f,b=(p.z-3.04f)/.92f;float k=.93f+.07f*sinf(a*3.14f)*sinf(b*3.14f);return mul(Q[0].e,k);} return Q[i].e; }
static void surf(Hit*h,V p,V*al,V*n,float*sp){ V t=v(1,0,0),b=v(0,1,0);*sp=0;V q;float k=0; switch(h->m){
 case 0:{float u=fabsf(h->n.x)>.5f?p.z:p.x,w=-p.y;float s=fb(u*.9f+(h->n.x>0?3:31),p.y*.8f+7);float st=fminf(1,fmaxf(0,(s-.46f)*5));float run=fmaxf(0,1-fabsf(fb(u*3.1f,p.y*.35f+2)-.5f)*7)*fmaxf(0,p.y/HH-.15f);st=fminf(1,st+.5f*run);*al=add(mul(tx(0,u/1.6f,w/1.6f),1-st),mul(tx(2,u/1.6f,w/1.6f),st));*al=had(*al,v(1.42f,1.50f,1.05f));*al=mul(*al,.72f+.5f*fb(u*2,p.y*2));float gr=expf(-p.y*3.5f)*.45f+expf(-(HH-p.y)*5)*.35f;*al=had(*al,v(1-gr,1-gr*1.05f,1-gr*1.1f));q=tx(1,u/1.6f,w/1.6f);t=fabsf(h->n.x)>.5f?v(0,0,1):v(1,0,0);b=v(0,-1,0);k=.8f;break;}
 case 1:{*al=mul(had(tx(4,p.x/1.1f,p.z/1.1f),v(1.35f,1.18f,.85f)),.75f+.55f*fb(p.x*1.7f,p.z*1.7f));float d=fb(p.x*.8f+9,p.z*.8f);*al=mul(*al,1-.55f*fminf(1,fmaxf(0,(d-.5f)*6)));q=tx(5,p.x/1.1f,p.z/1.1f);b=v(0,0,1);k=1.1f;break;}
 case 2:{*al=had(tx(6,p.x/1.2f,p.z/1.2f),v(1.15f,1.08f,.88f));float d=fb(p.x*1.1f+4,p.z*1.1f);*al=mul(*al,1-.5f*fminf(1,fmaxf(0,(d-.52f)*7)));q=tx(7,p.x/1.2f,p.z/1.2f);b=v(0,0,1);k=.9f;break;}
 case 3:*al=mul(v(.42f,.38f,.27f),.7f+.5f*fb(p.z*4+p.x*4,p.y*9));*sp=.05f;return; case 4:*al=v(.05f,.05f,.05f);return; case 5:*al=v(.03f,.04f,.035f);return; case 6:*al=v(.30f,.27f,.20f);return; case 7:*al=v(.004f,.004f,.004f);*sp=.012f;return; case 8:*al=v(.05f,.06f,.05f);return; default:*al=mul(v(.10f,.095f,.075f),.7f+.5f*fb(p.y*5,p.x*5));*sp=.04f;return;}
 *n=nrm(add(h->n,add(mul(t,q.x*k),mul(b,q.y*k)))); if(dot(*n,h->n)<.1f)*n=h->n; }
static V direct(V p,V n,unsigned long long*s,int vol){ V o=v(0,0,0); for(int i=0;i<4;i++){V q=add(Q[i].o,add(mul(Q[i].u,rnd(s)),mul(Q[i].w,rnd(s))));V d=sub(q,p);float r2=dot(d,d),r=sqrtf(r2);d=mul(d,1/r);float cl=-dot(d,Q[i].n);if(cl<=0)continue;float c=vol?.0796f:dot(n,d)*.3183f;if(c<=0)continue;Hit h={r-.002f};if(trace(add(p,mul(vol?v(0,0,0):n,.0008f)),d,&h,1))continue;V uu=Q[i].u,ww=Q[i].w;float A=sqrtf(dot(uu,uu)*dot(ww,ww));o=add(o,mul(emit(i,q),c*cl*A/r2*expf(-r*.045f)));}return o; }
int main(int c,char**a){ int R=atoi(a[1]),N=atoi(a[2]); size_t z=(size_t)8*3*1024*1024+1024*512;T=malloc(z*4);FILE*f=fopen("tex.bin","rb");if(fread(T,4,z,f)!=z)return 1;fclose(f);float*im=calloc((size_t)R*R*3,4);
 V eye=v(-.12f,.98f,1.02f),fw=nrm(v(.035f,.075f,1));V up0=v(0,1,0);V r=nrm(cr(up0,fw)),u=cr(fw,r);float ro=-.13f;V rr=add(mul(r,cosf(ro)),mul(u,sinf(ro))),uu=sub(mul(u,cosf(ro)),mul(r,sinf(ro)));float th=tanf(36.5f*3.14159f/180);float sg=.045f;
#pragma omp parallel for schedule(dynamic,4)
 for(int y=0;y<R;y++)for(int x=0;x<R;x++){unsigned long long s=(y*(unsigned long long)R+x+1)*0x9E3779B97F4A7C15ull;for(int k=0;k<6;k++)rs(&s);V sum=v(0,0,0);for(int i=0;i<N;i++){float px=((x+rnd(&s)+rnd(&s)-.5f)/R*2-1)*th,py=(1-(y+rnd(&s)+rnd(&s)-.5f)/R*2)*th;V o=eye,d=nrm(add(fw,add(mul(rr,px),mul(uu,py))));V tp=v(1,1,1),L0=v(0,0,0);int spec=1;
  for(int b=0;b<7;b++){Hit h={1e9f};trace(o,d,&h,0);if(h.m<0)break;float t=-logf(1-rnd(&s)+1e-9f)/sg;if(t<h.t){V p=add(o,mul(d,t));tp=mul(tp,.93f);V e=had(tp,direct(p,p,&s,1));L0=add(L0,e);float zc=1-2*rnd(&s),ph=6.2832f*rnd(&s),q=sqrtf(1-zc*zc);d=v(q*cosf(ph),zc,q*sinf(ph));o=p;spec=0;continue;}
   V p=add(o,mul(d,h.t)); if(h.li>=0){if(spec)L0=add(L0,mul(had(tp,emit(h.li,p)),h.li==0?1.7f:h.li==3?.30f:h.li==1?1.6f:1));break;} V al,n=h.n;float sp;surf(&h,p,&al,&n,&sp);
   if(h.m==7&&b==0){V e1=v(.075f-.031f,1.826f,0),e2=v(.075f+.033f,1.806f,0);float d1=hypotf(p.x-e1.x,p.y-e1.y),d2=hypotf(p.x-e2.x,p.y-e2.y);float m=fminf(d1,d2);if(m<.0095f){L0=add(L0,mul(v(20,21,18),1-m/.0095f*.5f));break;}}
   if(sp>0){float fr=sp+(1-sp)*powf(1-fmaxf(0,-dot(d,n)),5);if(rnd(&s)<fr){V rf=sub(d,mul(n,2*dot(d,n)));float g=h.m==7?.25f:.12f;d=nrm(add(rf,v((rnd(&s)-.5f)*g,(rnd(&s)-.5f)*g,(rnd(&s)-.5f)*g)));if(dot(d,h.n)<=0)break;o=add(p,mul(h.n,.0008f));spec=1;continue;}}
   tp=had(tp,al);V e=had(tp,direct(p,n,&s,0));float mx=fmaxf(e.x,fmaxf(e.y,e.z));if(b>0&&mx>6)e=mul(e,6/mx);L0=add(L0,e);
   float pr=fmaxf(tp.x,fmaxf(tp.y,tp.z));if(b>2){pr=fminf(.95f,pr*1.5f);if(rnd(&s)>pr)break;tp=mul(tp,1/pr);}
   float r1=6.2832f*rnd(&s),r2=rnd(&s),q=sqrtf(r2);V t1=nrm(fabsf(n.x)>.5f?cr(v(0,1,0),n):cr(v(1,0,0),n)),t2=cr(n,t1);d=nrm(add(add(mul(t1,cosf(r1)*q),mul(t2,sinf(r1)*q)),mul(n,sqrtf(1-r2))));if(dot(d,h.n)<=0)break;o=add(p,mul(h.n,.0008f));spec=0;}
  {float mm=fmaxf(L0.x,fmaxf(L0.y,L0.z));if(!(mm>=0&&mm<1e6f))L0=v(0,0,0);else if(mm>22)L0=mul(L0,22/mm);}sum=add(sum,L0);} float*q=im+((size_t)y*R+x)*3;q[0]=sum.x/N;q[1]=sum.y/N;q[2]=sum.z/N;}
 f=fopen(a[3],"wb");fwrite(im,4,(size_t)R*R*3,f);fclose(f);return 0;}
