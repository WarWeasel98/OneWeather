"""Bake seamless cloud sheets per sky. Only the selected pair is decoded."""
from PIL import Image
import numpy as np, io,base64
from pathlib import Path
profiles={12:(25,198,.09),17:(42,232,.23),7:(46,237,.16),1:(62,154,.21),13:(67,202,.27),16:(73,163,.14),8:(81,145,.19),4:(87,103,.39),5:(95,82,.52)}
# D1 uses the preview's noise, placement and shading, baked at build time.
def broken(mode,j):
 from scipy.ndimage import gaussian_filter
 s=3
 # Seed, brightness, opacity, width and height.
 m,light,opacity,wide,tall={
  8:(0,181,.84,1,1),1:(2,157,.92,1,1),4:(4,111,.96,1.035,1),
  7:(1,214,.83,.78,.88),5:(5,95,.97,1.04,.98),
  12:(6,200,.68,.69,.51),17:(7,208,.86,.89,.63),
  13:(8,181,.93,1.01,.77),16:(9,158,.94,1,.75)}[mode]
 r=np.random.default_rng(801+j*43+s*115+m)
 Y,X=np.mgrid[:430,:1280].astype('float32')
 def noise(h,w):
  n=gaussian_filter(r.standard_normal(Y.shape,dtype='float32'),(h,w),mode='wrap');return n/n.std()
 a,b,c=noise(14,32),noise(5,13),noise(1.7,4)
 u=X+6*a+3*b;v=Y+4*a+2*b+c
 field=np.zeros_like(u)
 for k,cx in enumerate([30,469,886]):
  cy=[(146,211,165),(208,158,215),(145,214,161),(168,198,147),(202,143,182)][j][k]
  w=(.85+((k+j)%3)*.135)
  h=(1+.065*m)*r.uniform(.89,1.09)
  w*=wide;h*=tall
  dx=((u-cx+640)%1280-640)/(175*w)
  dy=(v+9*a+4*b-cy)/(55*h)+.24*dx
  field+=np.exp(-dx*dx-dy*dy)*np.clip(1.15+.46*a+.23*b+.11*c,0,2.4)
 light+=j*6
 tone=np.clip(light+8*a+4*b+2*c+np.gradient(field,axis=0)*340,48,230)
 alpha=(1-np.exp(-field*.98))*opacity
 alpha*=np.clip(np.minimum(Y,429-Y)/32,0,1)
 im=Image.fromarray(np.stack([tone-16,tone+1,tone+23,alpha*255],-1).astype('uint8'))
 im=im.resize((384,128),Image.Resampling.LANCZOS)
 # Fade the lower wisps before the row boundary, including a filter margin.
 if j>0:
  rgba=np.array(im)
  u=np.clip((94-np.arange(128))/25,0,1)
  rgba[:,:,3]=(rgba[:,:,3]*((u*u*(3-2*u))[:,None])).round().astype('uint8')
  im=Image.fromarray(rgba)
 out=io.BytesIO();im.save(out,format='WEBP',quality=88,method=5)
 return out.getvalue()
if __name__=='__main__':
 lines=['package dev.oneweather.trial;','final class CloudTiles {','static float speed(int mode){switch(mode){']
 for m,(cover,l,s) in profiles.items():lines.append('case %s:return %sf;'%(m,s))
 lines+=['default:return 0;}}','static String data(int id){switch(id){']
 for m,(cover,l,s) in profiles.items():
  for j in range(3 if m not in (7,12,17) else 2):
   data=base64.b64encode(broken(m,j)).decode()
   assert len(data)<64000
   lines.append('case %s:return "%s";'%(2*m+j if j<2 else 40+m,data))
 Path('java/CloudTiles.java').write_text('\n'.join(lines+['default:throw new IllegalArgumentException();}}}']))
