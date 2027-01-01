from clouds import *
from PIL import ImageDraw,ImageFont
from math import *
import subprocess,re
W,H=720,1280
def font(n,b=False):return ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans'+('-Bold' if b else '')+'.ttf',n)
small=font(18,1);title=font(40,1);medium=font(23,1)
layers={}
for key,data in re.findall(r'case (\d+):return "([^"]+)";',Path('java/CloudTiles.java').read_text()):
 a=Image.open(io.BytesIO(base64.b64decode(data))).convert('RGBA');a.putalpha(a.getchannel(3).point(lambda n:n*228/255));layers[int(key)]=a
def panel(height):
 a=np.linspace([16,32,58],[65,105,139],height)[:,None,:]
 return Image.fromarray(np.repeat(a,720,1).astype('uint8'))
def heading(s,sub):
 a=Image.new('RGB',(W,H),'#081422');d=ImageDraw.Draw(a)
 d.text((30,23),'ONEWEATHER     /     PHASE 3                        '+sub,font=small,fill='#97ddff')
 d.text((28,54),s,font=title,fill='white')
 return a
def tag(a,y,name,info):
 d=ImageDraw.Draw(a);d.text((30,y),name,font=medium,fill='#eef9ff');d.text((686,y+3),info,font=small,fill='#a2dfff',anchor='ra')
M=[12,17,1,13,16,4,5];labels=['Drizzle','Showers','Rain','Sleet','Freezing rain','Thunderstorm','Tornado']
cloud=heading('Cloud layers','01  /  02')
for i,m in enumerate(M):tag(cloud,119+162*i,labels[i],str(profiles[m][0])+'% target')
base=panel(119)
def cloudy(t):
 a=cloud.copy()
 for i,m in enumerate(M):
  p=base.copy()
  for j in range(2):
   b=layers[2*m+j]
   x=round((t*profiles[m][2]*(.56 if j==0 else 1)+j*163+87)%512-512)
   y=round(168*(.07+.032*sin(.009*t+3*j))-31)
   for k in range(x,720,512):p.paste(b,(k,y),b)
  a.paste(p,(0,155+i*162))
 return a
wind=heading('Wind speeds','02  /  02')
for i,(name,speed) in enumerate(zip(['Light','Medium','Heavy','Medium with gusts'],['15 mph','20 mph','30 mph','20 mph  /  35 mph gusts'])):tag(wind,129+284*i,name,speed)
seed=32
def rnd():
 global seed
 seed=(seed*16807)%2147483647
 return seed/2147483647
grains=[[rnd() for _ in range(5)] for i in range(166)]
def curve(x,y,t):return y+28*sin(.007*x+.009*y-1.9*t)+11*cos(.016*x+.005*y-3*t)+15*sin(.003*y+2*t)
bg=panel(230)
def winds(frame):
 a=wind.copy()
 for k in range(4):
  sec=frame/30;t=sec*[.64,1,1.32,1][k];power=0
  if k==3:
   u=min(1,(sec%5.6)/1.35);power=4*u*(1-u);t+=1.15*(floor(sec/5.6)+u*u*(3-2*u))
  p=bg.copy();d=ImageDraw.Draw(p,'RGBA')
  for g in range(3):
   row=(80+g*127)/390;local=15*row+(1.21+.36*row)*t
   X=(g*347+60+425*t*(.92+.13*sin(g))+26*sin(local))%960-180;Y=row*180+36*sin(g*31)
   for j in range(3):
    start=X-90+j*27;wid=(150+45*(1+cos(local)))*(.9-.17*j)
    for l in range(33):
     x=start+wid*l/32;y=curve(x,Y,t)+j*8*sin(x*.012-t*3+g)+j*7;pt=(x*4/3,y*4/3)
     if l:d.line((prev,pt),fill=(220,246,255,int(132*sin(pi*l/32)*(.65+.35*sin(g+4*t+j))*(1-j*.17))),width=2 if not j else 1)
     prev=pt
  for i,(x,y,z,s,_) in enumerate(grains[:round(60*min(1,[.43,.72,.87,.72][k]+.21*power))]):
   s*=6.28;eddy=s+(1.65+z*1.4)*t
   X=(780*x+60+425*t*(.61+.66*z)+26*sin(15*y+(1.21+.36*y)*t)+19*sin(eddy))%780-120
   Y=curve(X,y*180,t)+12*cos(s+4*t)+power*16*sin(s+X*.029-5*t)
   x=X*4/3;y=Y*4/3;r=1.2+z*z*2.05;tail=4+r*(5+2*cos(eddy))
   color=(226,247,255) if i%10 else (227,183,141)
   d.line((x-tail,y+1,x,y),fill=(*color,56),width=round(r))
   d.polygon([(x-2*r,y),(x,y-r*.65),(x+r*1.5,y),(x,y+r*.65)],fill=(*color,int(238*(.71+.29*cos(4*t+s)))))
  a.paste(p,(0,172+k*284))
 return a
if __name__=='__main__':
 pipe=subprocess.Popen(['ffmpeg','-y','-loglevel','error','-f','rawvideo','-pix_fmt','rgb24','-s','720x1280','-r','30','-i','-','-an','-vcodec','libx264','-threads','3','-crf','17','-preset','veryfast','-pix_fmt','yuv420p','-movflags','+faststart','../OneWeather-Clouds-Wind.mp4'],stdin=subprocess.PIPE)
 for fn in [cloudy,winds]:
  for i in range(240):
   a=fn(i)
   if i==35:a.resize((360,640)).save('/tmp/'+fn.__name__+'.png')
   pipe.stdin.write(a.tobytes())
 pipe.stdin.close();assert pipe.wait()==0
