"""Resolve inherited Android calls in the actual compile SDK, using JVM descriptors."""
import os,zipfile,struct,io,functools
from pathlib import Path
@functools.lru_cache(None)
def api(name):
 with zipfile.ZipFile(Path(os.getenv('KIT','../kit'))/'android-35/android.jar') as sdk:
  f=io.BytesIO(sdk.read(name+'.class'))
 def n(size=2):return int.from_bytes(f.read(size),'big')
 assert n(4)==0xcafebabe
 f.read(4)
 pool=[None]
 count=n()
 while len(pool)<count:
  tag=n(1)
  val=None
  if tag==1:val=f.read(n()).decode('utf8','replace')
  elif tag==7:val=n()
  else:
   f.read({3:4,4:4,5:8,6:8,8:2,9:4,10:4,11:4,12:4,15:3,16:2,17:4,18:4,19:2,20:2}[tag])
   if tag in (5,6):pool.append(None)
  pool.append(val)
 f.read(4)
 parent=n()
 methods=set()
 f.read(n()*2)
 for kind in range(2):
  for _ in range(n()):
   flags=n();label=pool[n()];desc=pool[n()]
   if kind and flags&5:methods.add(label+desc)
   for _ in range(n()):
    n();f.read(n(4))
 if parent:methods.update(api(pool[pool[parent]]))
 return methods
