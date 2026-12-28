import sys,numpy as np
from PIL import Image,ImageDraw,ImageFont
import os; M=os.path.expanduser('~')+'/Projects/backrooms/src/main/resources/assets/noclip/mat/'
o=[]
for n in('wallpaper','wallpaper_stained','carpet','ceiling'):
    a=np.asarray(Image.open(M+n+'_a.jpg').convert('RGB').resize((1024,1024)),np.float32)/255; b=np.asarray(Image.open(M+n+'_n.jpg').convert('RGB').resize((1024,1024)),np.float32)/255*2-1
    o+=[a**2.2,b]
im=Image.new('L',(1024,512),0); d=ImageDraw.Draw(im); f=ImageFont.truetype('/usr/share/fonts/liberation/LiberationSans-Bold.ttf',360); d.text((512,262),'EXIT',font=f,fill=255,anchor='mm')
np.concatenate([x.ravel() for x in o]+[np.asarray(im,np.float32).ravel()/255]).tofile('tex.bin')
