import sys,os
from PIL import Image,ImageDraw
W=int(os.environ.get('W',640)); C=int(os.environ.get('C',2)); f=sys.argv[2:]; H=W*9//16; o=Image.new('RGB',(W*C,(H+12)*((len(f)+C-1)//C)))
for i,p in enumerate(f): o.paste(Image.open(p).convert('RGB').resize((W,H)),(i%C*W,i//C*(H+12)+12)); ImageDraw.Draw(o).text((i%C*W+2,i//C*(H+12)),os.path.basename(p),fill='white')
o.save(sys.argv[1])
