import re,sys
from pathlib import Path
root=Path(sys.argv[1])/'dev/oneweather/trial'
src={f.stem:f.read_text() for f in root.glob('*.smali')}
assert len(src)>40
missing=set()
for file,body in src.items():
 for cls,sig in re.findall(r' Ldev/oneweather/trial/([^;]+);->([^\s,]+)',body):
  if cls not in src or not re.search(r'^\.(method|field) .*?'+re.escape(sig)+r'(?:$| =)',src[cls],re.M):
   missing.add((file,cls,sig))
for cls in ['Update','Engine','Snapshot','Dashboard','Header','Reading','Sync','Travel','Route']:
 assert cls in src
assert 'Snapshot;->save(' in src['Sync'] and 'scanAt' in src['Hook']
assert '1.1.13' in src['Hook$1'] and '1.1.13' in src['Main$3']
if len(sys.argv)>2:
 old=Path(sys.argv[2])/'dev/oneweather/trial'
 for name in ['Solar','Physics','Spray','Inflow','Preset']:
  assert src[name]==(old/(name+'.smali')).read_text(),name
 inherited=set()
 for f in old.glob('*.smali'):
  inherited.update(re.findall(r' Ldev/oneweather/trial/([^;]+);->([^\s,]+)',f.read_text()))
 from sdk_methods import api
 for _,cls,sig in missing:
  if (cls,sig) in inherited:continue
  superclass=re.search(r'^\.super L([^;]+);',src[cls],re.M).group(1)
  assert superclass.startswith('android/') and sig in api(superclass),(cls,superclass,sig)
  print('Verified inherited SDK method',superclass,sig)
 for name,method in [('Hook','attach'),('Hook','detach'),('Hook','configure'),('Weather','drawing'),('Motion','delay'),('Motion','reply')]:
  assert 'HomePulse;->'+method+'(' in src[name]
 assert 'Update;->foreground(' in src['Main'] and '0x124f80' not in src['Main']
 assert 'setPeriodic(' not in src['Update'] and 'setMinimumLatency(' in src['Update']
 print('Physics, Inflow, Spray, Solar and Preset unchanged, lifecycle hooks present, no new unresolved project references')
if len(sys.argv)>2:
 for method in ['radius07','height07','growth','hit','place','flow']:
  pattern=r'(?ms)^\.method '+method+r'\(.*?^\.end method'
  def extract(s):return re.search(pattern,s).group()
  actual=extract(src['Weather'])
  expected=extract((old/'Weather.smali').read_text())
  if method=='hit':
   change='invoke-static {v8, v0}, Ldev/oneweather/trial/Motion;->rainDeposit(Ldev/oneweather/trial/Weather;Ldev/oneweather/trial/Weather$Drop;)F\n\n    move-result v4'
   assert actual.count(change)==1
   actual=actual.replace(change,'const v4, 0x3ef5c28f    # 0.48f')
   def normalize(body):
    labels={}
    return re.sub(r':(?:cond|goto)_[a-f0-9]+',lambda m:labels.setdefault(m[0],':label'+str(len(labels))),body)
   actual,expected=normalize(actual),normalize(expected)
  assert actual==expected,method
 for method in ['axis07','eye','funnel']:
  part=src['Weather'].split('.method '+method+'(')[1].split('.end method')[0]
  assert 'AtmosTwister;->'+('draw' if method=='funnel' else 'axis') in part
 for method in ['wrap','rim','clouds','bead','flake']:
  assert 'Atmos;->'+method+'(' in src['Weather']
 assert 'Wind;->overlay(' in src['Weather'] and 'Wind;->configure(' in src['Hook']
 print('Funnel radius, growth, collision logic, placement and flow preserved with Rain deposit hook. Phase 3 draw calls present.')
rain=src['Weather'].split('.method rainDrop(')[1].split('.end method')[0]
assert 'AtmosWater;->draw(' in rain and '->mode:I' in rain and 'if-ne' in rain and '->line(' in rain
assert 'AtmosWater;->pool(' in src['Atmos']
if len(sys.argv)>2:
 for cls in ['AtmosTwister','AtmosVapor','AtmosStorm','Atmos','Sky','VeilTexture','AtmosWater']:
  assert src[cls]==(old/(cls+'.smali')).read_text()
 # Only the two particle loops need to grow. Compare the rest without debug line numbers.
 for cls,changed in [('Wind','flow'),('Veil','draw')]:
  def methods(body):
   return {m.split('(')[0].split()[-1]:re.sub(r'(?m)^ +\.line .*?\n','',m) for m in re.findall(r'(?ms)^\.method .*?^\.end method',body)}
  left=methods((old/(cls+'.smali')).read_text());right=methods(src[cls])
  assert left.keys()==right.keys()
  assert {m for m in left if left[m]!=right[m]}=={changed},cls
  assert 'MotionDensity;->scaled' in right[changed]
assert 'MotionDensity;->debris()I' in src['Weather']
assert 'Motion;->snowTarget(F)F' in src['Weather']
assert 'MotionDensity;->receive' in src['HomePulse'] and 'DashboardDensity;->send' in src['DashboardEffects']
print('Renderer checks passed including wind motion, dust velocity, density controls and water beads.')

for hook in ['branch','flash']:
 assert src['Weather'].count('AtmosStorm;->'+hook+'(')==1
assert '->sparks(' not in src['AtmosStorm'] and '->brightness(' in src['AtmosStorm']
print('S2 hooks verified')

flash=src['Weather'].split('.method flash(')[1].split('.end method')[0]
assert flash.count('Weather;->sparks(')==flash.count('Atmos;->strike(')==1
assert flash.index('Weather;->sparks(')<flash.index('Atmos;->strike(')
print('Both original spark calls present in order')

particles=src['Weather'].split('.method particles(')[1].split('.end method')[0]
assert particles.count('Motion;->spawnLimit(')==1
assert 'Motion;->limit(' in src['Weather']
print('Storm and Tornado spawn gates linked. S2 and original spark layer preserved.')

for cls in ['Main','Sync']:
 assert src[cls].count('DashboardEffects;->send(')==1
assert 'HomePulseRules;->enabled(' in src['HomePulse'] and 'HomePulseSurface;->watch(' in src['HomePulse']
assert 'owHidden' in src['DashboardEffects'] and 'owHidden' in src['HomePulse']
print('Weather effects preferences linked in both trial and automatic paths')
assert particles.count('Motion;->inFront(')==1
assert particles.index('Motion;->inFront(')<particles.index('->clipOutPath(')
assert particles.count('Motion;->snowStep(')==1
