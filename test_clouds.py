from PIL import Image
import base64,io,numpy as np,re
from pathlib import Path
tiles={int(i):np.asarray(Image.open(io.BytesIO(base64.b64decode(data))).convert("RGBA"),dtype=float)[:,:,3]/255 for i,data in re.findall(r'case (\d+):return "([^"]+)";',Path('java/CloudTiles.java').read_text())}
assert len(tiles)==24
coverage={}
for m in [12,7,17,1,13,16,8,4,5]:
 layers=[tiles[m*2],tiles[m*2+1]]
 if m not in (12,7,17):layers.append(tiles[40+m])
 for a in layers:
  assert a.shape==(128,384) and a[[0,-1]].max()<.04
  assert np.abs(a[:,0]-a[:,-1]).mean()<.055
 assert sum(a.size for a in layers)<=2*512*144
 y,x=np.mgrid[25:166:4,0:360:4]
 gaps=[];means=[];moon=[]
 for t in np.arange(0,320,.5):
  trans=np.ones(x.shape)
  for j,a in enumerate(layers):
   dx=([99,360,72][j]+(264 if m==1 else 0)+t*[26,46,64][j])%1280*.5
   dy=.42*((-33 if m in (7,17) else -51)+[0,108,194][j]+6*np.sin(.49*t+j))
   if dy>0:dy=min(dy,166*(.39 if j==2 else .18))
   height=min(430*.42,(166-dy)*(1 if j==0 else 128/96))
   if j:assert a[94:].max()==0
   v=((y-dy)*128/height).astype(int).clip(0,127)
   u=np.floor((x-dx)*384/640).astype(int)%384
   trans*=1-a[v,u]*250/255
  gaps.append(np.mean(trans>.85));means.append(1-trans.mean());moon.append(trans[10,67])
 assert min(gaps)>.045 and max(means)<.62
 if m in (7,17):assert max(moon)>.85 and min(moon)<.65
 coverage[m]=np.mean(means)
 print('Mode',m,'mean opacity',round(coverage[m],3),'minimum open fraction',round(min(gaps),3))
assert coverage[12]<coverage[7]<coverage[8]<coverage[1]<coverage[4]
print('D1 texture bounds, openings, opacity order, solar crossings and cache budget passed')
