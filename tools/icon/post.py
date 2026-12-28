import sys,numpy as np
from PIL import Image,ImageDraw,ImageFilter
src,out,title=sys.argv[1],sys.argv[2],sys.argv[3]=='1'
a=np.fromfile(src,np.float32); R=int((a.size/3)**.5); a=np.nan_to_num(a.reshape(R,R,3))
q=np.pad(a,((1,1),(1,1),(0,0)),'edge'); st=np.sort(np.stack([q[1+i:R+1+i,1+j:R+1+j] for i in(-1,0,1) for j in(-1,0,1)]),0); a=np.where((a>st[4]*1.8+.02)&(a>st[6]*1.25),st[4],a); K=1024
if R!=K: a=np.stack([np.asarray(Image.fromarray(a[...,c]).resize((K,K),Image.BICUBIC)) for c in range(3)],-1).clip(0)
rng=np.random.default_rng(7)
def blur(x,s):
    r=int(s*3); k=np.exp(-.5*(np.arange(-r,r+1)/s)**2); k/=k.sum(); f=lambda q:np.apply_along_axis(lambda v:np.convolve(np.pad(v,r,'edge'),k,'valid'),0,q)
    if s>12: n=int(s/6); y=np.stack([np.asarray(Image.fromarray(x[...,c]).resize((K//n,K//n),Image.BOX)) for c in range(3)],-1); y=blur(y,s/n); return np.stack([np.asarray(Image.fromarray(y[...,c].astype('f4')).resize((K,K),Image.BICUBIC)) for c in range(3)],-1)
    return f(f(x).transpose(1,0,2)).transpose(1,0,2)
a*=1.0
br=np.maximum(a-1.0,0); br=br/(1+br*.12); a=a+blur(br,5)*.16+blur(br,18)*.11+blur(br,60)*.07
# title: painted light, sliced as if it sank into the floor
G=dict(N=('10001','11001','10101','10011','10001','10001','10001'),O=('01110','10001','10001','10001','10001','10001','01110'),C=('01110','10001','10000','10000','10000','10001','01110'),L=('10000',)*6+('11111',),I=('11111','00100','00100','00100','00100','00100','11111'),P=('11110','10001','10001','11110','10000','10000','10000'))
if title:
    px=19; w=(6*6-1)*px; x0=(K-w)//2; y0=K-78-7*px; m=np.zeros((K,K,3),np.float32)
    for i,c in enumerate('NOCLIP'):
        col=(1.15,1.10,.96) if i<2 else (1.25,.030,.018)
        for r,row in enumerate(G[c]):
            for q,b in enumerate(row):
                if b=='1': m[y0+r*px:y0+r*px+px,x0+(i*6+q)*px:x0+(i*6+q)*px+px]=col
    for y1,y2,dx in ((y0+int(1.8*px),y0+int(2.25*px),13),(y0+int(4.7*px),y0+int(5.3*px),-24)): m[y1:y2]=np.roll(m[y1:y2],dx,1)
    sh=blur((m.max(-1,keepdims=True)>0).astype('f4').repeat(3,-1),13); yy=np.arange(K)[:,None,None]/K; a*=1-.55*np.clip((yy-.66)*3.2,0,1); a*=1-.62*np.clip(sh*1.3,0,1); on=m.max(-1,keepdims=True)>0; a=np.where(on,m,a)+blur(m,7)*.13+blur(m,34)*.13
# lens
y,x=np.mgrid[0:K,0:K]/(K-1)*2-1; a*=(1-.62*np.clip((x**2+y**2)/2,0,1)**1.3)[...,None]
# film curve
a=a*(2.51*a+.03)/(a*(2.43*a+.59)+.14); a=np.clip(a,0,1)**(1/2.2)
l=a.mean(-1,keepdims=True); a=l+(a-l)*1.10; a=np.clip(a,0,1)
# tape
def tear(v,y1,y2,d): v[y1:y2]=np.roll(v[y1:y2],d,1)
a[...,0]=np.roll(a[...,0],2,1); a[...,2]=np.roll(a[...,2],-2,1)
for y1,h,d in ((232,4,14),(236,6,-9),(1002,9,34),(1011,13,-26)): tear(a,y1,y1+h,d)
jit=np.round(np.convolve(rng.normal(0,1,K),np.ones(9)/9,'same')*2.2).astype(int)
for r in range(K): a[r]=np.roll(a[r],jit[r],0)
a*=1-.10*((np.arange(K)//2)%2)[:,None,None]
for k in range(24):
    yy=int(rng.choice([rng.integers(0,K),rng.integers(985,K)],p=[.6,.4])); xx=int(rng.integers(0,K)); L=int(rng.integers(20,210)); s=np.clip(1-np.arange(L)/L,0,1)*rng.uniform(.25,.75); e=min(K,xx+L); a[yy:yy+2,xx:e]+=(s[:e-xx]*(rng.random(e-xx)>.25))[None,:,None]
g=rng.normal(0,.030,(K,K,1))+rng.normal(0,.012,(K,K,3)); a=np.clip(a+g*(1-.5*a),0,1)
Image.fromarray((a*255).astype('u1')).save(out,optimize=True)
