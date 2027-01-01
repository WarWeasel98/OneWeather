import numpy as np,base64,io
from PIL import Image
from scipy.ndimage import gaussian_filter,map_coordinates
from pathlib import Path
rng=np.random.default_rng(377)
def noise(a,b):
 f=gaussian_filter(rng.normal(size=(256,256)),(a,b),mode='wrap')
 return f/f.std()
tex=noise(7,15)+.5*noise(3,7)+.26*noise(1,2)
y,u=np.mgrid[0:132,0:88]
u=(u-43.5)/31
p=np.arcsin(np.clip(u,-1,1))
def n(x,y):return map_coordinates(tex,[y,x],order=1,mode='grid-wrap')
sat=lambda a:np.clip(a,0,1)
def tile(t):
 a=n(48*p-256*t-y*.55, y*1.9+9*np.sin(t*np.pi*2)+6*p)
 b=n(83*p-512*t-y*1.55+5*a,y*3+15*np.cos(t*np.pi*2)+9*p+3*a)
 c=n(2*u*42-256*t,y*4+21*np.sin(2*np.pi*t)+4*b)
 f=.62*a+.34*b+.15*c
 q=u+.105*f+.055*c
 d=sat((1-abs(q))*2.2+.23)*sat((y+2*b)/15)*sat((132-y)/6)*sat(y/4)*sat((1.37-abs(u))*8)
 light=119+30*np.clip(u,-1,1)+23*f+8*b+4*c-18*sat(1-u*u)
 alpha=sat(d*(.76+.11*f))
 return Image.fromarray(np.stack([np.clip(light+j,0,255) for j in (-10,6,22)]+[gaussian_filter(alpha,.7)*255],2).astype('uint8'))
out=['package dev.oneweather.trial;','final class AtmosVapor {','static String frame(int i){switch(i){']
for i in range(40):
 b=io.BytesIO();tile(i/40).save(b,'WEBP',quality=86)
 out.append('case %d:return "%s";'%(i,base64.b64encode(b.getvalue()).decode()))
Path('java/AtmosVapor.java').write_text('\n'.join(out+['default:throw new IllegalArgumentException();}}}']))
