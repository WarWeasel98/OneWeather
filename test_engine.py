"""Host tests with Java 21, org.json 20240303 and Android boundary substitutes."""
from pathlib import Path
import os, subprocess, tempfile
jar=os.getenv('JSON_JAR','../fixtures/json.jar')
with tempfile.TemporaryDirectory() as d:
 src=Path('java/Update.java').read_text()
 part='package dev.oneweather.trial;\nclass Update {\n'+src[src.index(' static void clearCity'):src.index(' static final Map')]+src[src.index(' static void commit'):src.index(' private void finish')]+'}'
 src=Path('java/Snapshot.java').read_text().replace('import android.content.*;', '').replace('import android.os.Bundle;','')
 files=['java/HeaderMeta.java','java/FeedAge.java']
 for name in ['FeedStatus','FeedAudit']:
  f=Path(d,name+'.java');f.write_text(Path('java',name+'.java').read_text().replace('import android.content.SharedPreferences;',''));files.append(str(f))
 for name,body in [('Update',part),('Snapshot',src)]:
  f=Path(d,name+'.java');f.write_text(body);files.append(str(f))
 subprocess.run(['java','-jar',os.getenv('KIT','../kit')+'/ecj.jar','-17','-nowarn','-proc:none','-cp',jar,'-d',d,'java/Reading.java','java/Solar.java','java/Engine.java','java/WindProfile.java','java/Route.java','java/Preset.java','tests/Test.java',*files],check=True)
 subprocess.run(['java','-ea','-cp',jar+':'+d,'dev.oneweather.trial.Test'],check=True)
