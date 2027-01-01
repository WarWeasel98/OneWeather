from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import base64,io,re,math,subprocess
from clouds import profiles
def tiles(path):
 return {int(i):Image.open(io.BytesIO(base64.b64decode(s))).convert('RGBA') for i,s in re.findall(r'case (\d+):return "([^"]+)";',Path(path,'java/CloudTiles.java').read_text())}
banks=[tiles('../test174b'),tiles('.')]
out=subprocess.Popen(['ffmpeg','-loglevel','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s','760x600','-r','24','-i','-','-vf','scale=1140:900:flags=lanczos','-vcodec','libx264','-crf','16','-pix_fmt','yuv420p','-movflags','faststart','../release174c/Clouds.mp4'],stdin=subprocess.PIPE)
base=Image.new('RGB',(760,600),'#071121')
d=ImageDraw.Draw(base)
def label(x,y,text,size,col='#edfbff'):
 d.text((x,y),text,font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',size),fill=col)
label(14,12,'17.11.4b',20);label(386,12,'17.11.4c',20,'#8ce5ff')
for row,name in enumerate(['PARTLY CLOUDY','RAIN','OVERCAST']):label(14,52+row*182,name,12,'#9bdafa')
for f in range(240):
 im=base.copy();t=f*6
 for row,m in enumerate([7,1,8]):
  for idx,tileset in enumerate(banks):
   panel=Image.new('RGB',(360,144),'#182b43')
   for j in range(2):
    u=t*profiles[m][2]
    dx=round(87+(u+(14*math.sin(u*.017) if j else 0) if idx else u*(1 if j else .56)+j*163))%512
    dy=round(144*(.07+.032*math.sin(t*.009+j*3)))
    a=tileset[m*2+j];mask=a.getchannel('A').point(lambda v:v*207/255)
    for xx in (dx-512,dx):panel.paste(a,(xx,dy),mask)
   im.paste(panel,(14+372*idx,73+row*182))
 out.stdin.write(im.tobytes())
out.stdin.close();assert out.wait()==0
