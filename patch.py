from pathlib import Path
import sys
d=Path(sys.argv[1])/'dev/oneweather/trial'
def edit(name):
 global p,t
 p=d/(name+'.smali'); t=p.read_text()
def sub(a,b):
 global t
 assert t.count(a)==1,(a,t.count(a))
 t=t.replace(a,b)
def after(a,b):sub(a,a+'\n\n    '+b)
def before(a,b):sub(a,b+'\n\n    '+a)
def save():p.write_text(t)
for f in d.glob('*.smali'):
 f.write_text(f.read_text().replace('15.2','1.1.13'))
prefix='Ldev/oneweather/trial/'
W=prefix+'Weather;'
R=prefix+'Weather$Roof;'
M=prefix+'Motion;->'
L=prefix+'Logs;->'
edit('Weather')
i=t.index('.field ')
t=t[:i]+'.field owRestored:Z\n.field skyH:F\n.field skyX:F\n.field skyY:F\n.field skyW:F\n.field skyEdge:F\n.field skyTarget:F\n.field skyStable:I\n'+t[i:]
i=t.index('    sub-float/2addr v5, v6',t.index(':cond_17b',t.index('.method icons(')))
j=t.index('->place(',i);j=t.index('\n',j)
t=t[:i]+'''    invoke-interface {v0}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;
    move-result-object v0
    check-cast v0, '''+R+'''
    invoke-static {p0, v0, v3, v6}, '''+M+'locate('+W+R+'Landroid/view/View;F)V'+t[j:]
after(':try_start_43\n    iget-object v2, p0, '+W+'->clock:Ldev/oneweather/trial/Physics$Clock;', 'invoke-static {p0}, '+M+'start('+W+')V\n    invoke-static {p0}, '+M+'begin('+W+')V')
sub('invoke-virtual {p0, v0, v1}, '+W+'->postInvalidateDelayed(J)V','invoke-static {p0, v0, v1}, '+M+'schedule('+W+'J)V')
after(':goto_142\n    invoke-virtual {p1, v0}, Landroid/graphics/Canvas;->restoreToCount(I)V','invoke-static {p0}, '+M+'end('+W+')V')
after(':catch_137\n    move-exception v1','invoke-static {v1}, '+M+'failure(Ljava/lang/Throwable;)V')
after('.line 541\n    move-object v0, p0','sget v1, '+M[:-2]+'->refracted:I\n    add-int/lit8 v1, v1, 0x1\n    sput v1, '+M+'refracted:I')
after(':cond_97\n    nop','invoke-static {v8, v0}, '+M+'count('+W+'I)I\n    move-result v0')
sub('const v1, 0x3f07ae14    # 0.53f','const v1, 0x3f400000')
sub('const v7, 0x3d851eb8    # 0.065f','const v7, 0x3c9374bc')
sub('mul-float/2addr v6, v10\n\n    const/high16 v7, 0x40c00000    # 6.0f','const v7, 0x3f333333\n    mul-float/2addr v6, v7\n    const/high16 v7, 0x40c00000')
sub('.line 838\n    iget-boolean v5, v0, '+W+'->sunlight:Z','invoke-static {v0, v1, v2}, '+M+'sun('+W+'Landroid/graphics/Canvas;F)V\n    const/4 v5, 0x0')
rules=prefix+'HomePulseRules;->'
sub('invoke-static {p2, p1}, '+prefix+'Physics;->edge(IF)F\n\n    move-result p1',
    'invoke-static {p2, p1}, '+prefix+'Physics;->edge(IF)F\n    move-result p2\n    invoke-static {p2, p1}, '+rules+'edgeDepth(FF)F\n    move-result p1')
i=t.index('.method snowBase(')
j=t.index('.end method',i)
sb=t[i:j]
assert '0x3f733333    # 0.95f' in sb and '0x3e76c8b4    # 0.241f' in sb and '0x3dc6a7f0    # 0.097f' in sb, 'snowBase constants changed!'
sb=sb.replace('0x3f733333    # 0.95f','0x3f71a9fc    # 0.944f',1)
sb=sb.replace('0x3e76c8b4    # 0.241f','0x3e828f5c    # 0.255f',1)
sb=sb.replace('0x3dc6a7f0    # 0.097f','0x3e1eb852    # 0.155f',1)
k=sb.index('    mul-float/2addr p1, v0')
sb=sb[:k]+'    invoke-static {v0}, '+rules+'snowDepth(F)F\n    move-result v0\n'+sb[k:]
t=t[:i]+sb+t[j:]

i=t.index('.method snowLeft(')
j=t.index('.end method',i)
sl='''.method snowLeft(Ldev/oneweather/trial/Weather$Roof;)F
    .registers 3

    iget v0, p1, Ldev/oneweather/trial/Weather$Roof;->x:F

    iget p1, p1, Ldev/oneweather/trial/Weather$Roof;->w:F

    const v1, 0x3ce56042    # 0.028f

    mul-float/2addr p1, v1

    add-float/2addr v0, p1

    return v0
'''
t=t[:i]+sl+t[j:]

i=t.index('.method snowWidth(')
j=t.index('.end method',i)
sw='''.method snowWidth(Ldev/oneweather/trial/Weather$Roof;)F
    .registers 3

    iget p1, p1, Ldev/oneweather/trial/Weather$Roof;->w:F

    const v0, 0x3f71a9fc    # 0.944f

    mul-float/2addr p1, v0

    return p1
'''
t=t[:i]+sw+t[j:]
sub('if-eqz v4, :cond_1ac\n\n    const v4, 0x3eb33333    # 0.35f','if-eqz v4, :cond_1ac\n\n    invoke-static {v8, v0}, '+M+'rainDeposit('+W+prefix+'Weather$Drop;)F\n    move-result v4')
after(':cond_191\n    iget v0, v8, '+W+'->mode:I\n\n    const/16 v2, 0xe','iget-boolean v2, v8, '+W+'->water:Z\n    if-nez v2, :cond_20a\n    const/16 v2, 0xe')
after('add-int/lit8 v0, v0, 0x12\n\n    .line 593','invoke-static {p0, v0}, '+M+'count('+W+'I)I\n    move-result v0')
before('invoke-static {v0, v1, v2}, '+M+'sun('+W+'Landroid/graphics/Canvas;F)V','invoke-static {v0, v2}, '+M+'strength('+W+'F)F\n    move-result v2')
after(':cond_137\n    :goto_137\n    iget v0, v8, '+W+'->tick:I','invoke-static {v8, v1}, '+M+'rate('+W+'F)F\n    move-result v1')
sub('if-eqz v5, :cond_229\n\n    const v5, 0x3fb33333    # 1.4f','if-eqz v5, :cond_229\n\n    const v5, 0x3fc66666')
sub('const/16 v1, 0x168','invoke-static {v8}, '+M+'spawnLimit('+W+')I\n    move-result v1')
sub('const/16 v1, 0x190\n\n    if-lt v0, v1, :cond_b\n','invoke-static {p0, p6}, '+M+'limit('+W+'I)I\n    move-result v1\n    if-lt v0, v1, :cond_b\n')
after('.line 584\n    :goto_df','invoke-static {v8, v15}, '+M+'thickness('+W+'F)F\n    move-result v15')
save()
edit('Main')
t=t.replace('Samsung follows the weather screen when you leave it.', 'Samsung only refreshes when you open Weather and leave it.')
save()
edit('Main$2')
after('->getResultData()Ljava/lang/String;\n\n    move-result-object p1','invoke-static {p1}, '+L+'home(Ljava/lang/String;)V')
save()
edit('Hook$1')
before('const/4 p2, 0x0\n\n    invoke-virtual {p0, v0, p1, p2}', 'invoke-static {p1}, '+M+'reply(Ljava/lang/String;)Ljava/lang/String;\n    move-result-object p1')
save()
preset=prefix+'Preset;->level(I)I'
edit('Main')
i=t.index('    .line 173\n    const-string p1, "Medium"')
j=t.index('    .line 174',i)
assert t[i:j].count('->row(')==1
t=t[:i]+t[j:]
i=t.index('    .line 147\n    iget-object p1, p0, '+prefix+'Main;->prefs:')
j=t.index('    iput p1, p0, '+prefix+'Main;->power:I',i)
t=t[:i]+'    invoke-static {p1}, '+preset+'\n    move-result p1\n'+t[j:]
i=t.index('    iget-object v0, p0, '+prefix+'Main;->levels:',t.index('.method show()V'))
j=t.index('    .line 41',i)
t=t[:i]+'    iget v1, p0, '+prefix+'Main;->mode:I\n    invoke-static {v1}, '+preset+'\n    move-result v1\n    iput v1, p0, '+prefix+'Main;->power:I\n'+t[j:]
t=t.replace('Storm and Tornado include brief lightning.', 'Intensity is fixed for each effect. Storm and Tornado include brief lightning.')
save()
edit('Conditions')
before('iput p2, p0, '+prefix+'Conditions;->level:I','invoke-static {p1}, '+preset+'\n    move-result p2')
save()
edit('Hook')
i=t.index('    const-string v1, "power"')
j=t.index('    .line 38',i)
assert 'move-result v4' in t[i-50:i] and 'move-result v6' in t[i:j]
t=t[:i]+'    const/4 v5, 0x1\n    invoke-static {v4}, '+preset+'\n    move-result v6\n'+t[j:]
save()
edit('Weather')
i=t.index('.method gusts(')
j=t.index('.end method',i)
t=t[:i]+""".method gusts(Landroid/graphics/Canvas;)V
    .locals 0
    invoke-static {p0,p1}, Ldev/oneweather/trial/Wind;->draw(Ldev/oneweather/trial/Weather;Landroid/graphics/Canvas;)V
    return-void
"""+t[j:]
save()
edit('Main')
D=prefix+'Dashboard;->'
A=prefix+'Main;'
before('.line 188\n    invoke-virtual {p0}, '+A+'->show()V','invoke-static {p0, v2}, '+D+'install('+A+'Landroid/widget/LinearLayout;)V')
i=t.index('.method highlight(')
j=t.index('.end method',i)
t=t[:i]+""".method highlight([Landroid/widget/Button;I)V
    .locals 0
    invoke-static {p1,p2}, """+D+"""highlight([Landroid/widget/Button;I)V
    return-void
"""+t[j:]
for name in ['displayReading','show']:
 i=t.index('.method '+name+'()V')
 j=t.index('.end method',i)
 assert t[i:j].count('return-void')==1
 t=t[:i]+t[i:j].replace('return-void','invoke-static/range {p0 .. p0}, '+D+'update('+A+')V\n    return-void')+t[j:]
begin='invoke-virtual {v0}, '+W+'->begin()V'
assert t.count(begin)==2
t=t.replace(begin,'invoke-static {p0}, '+D+'resume('+A+')V')
save()
edit('Weather')
i=t.index('    .line 185\n',t.index('.method icons('))
j=t.index('    .line 186\n',i)
assert 'drawCircle' in t[i:j]
t=t[:i]+t[j:]
save()
# Adjust only the preview grid. The real launcher uses measured icon positions.
sub('const v6, 0x3e8a3d71    # 0.27f','const/high16 v6, 0x3e800000')
save()
F=prefix+'Feed;->'
P='Landroid/content/SharedPreferences;'
source=prefix+'Sync;->source('+P+')I'
effective=F+'effective('+P+')I'
edit('Sync')
i=t.index('.method static left('+P+')J')
j=t.index('.end method',i)
t=t[:i]+'.method static left('+P+')J\n    .registers 3\n    invoke-static {p0}, '+prefix+'FeedStatus;->remaining('+P+')J\n    move-result-wide v0\n    return-wide v0\n'+t[j:]
assert t.count('invoke-static {p0}, '+source)==1
t=t.replace('invoke-static {p0}, '+source,'invoke-static {p0}, '+effective)
i=t.index('    const-string v0, "readSky"',t.index('.method static condition('))
j=t.index('    move-result-object v0',i)
t=t[:i]+'    invoke-static {p0}, '+F+'samsung('+P+')'+prefix+'Conditions;\n\n'+t[j:]
save()
edit('Conditions')
before('if-ltz p4, :cond_8b','if-lt p0, v1, :cond_8b')
save()
edit('Main')
for reg in ['v1','p1']:
 sub('invoke-static {'+reg+'}, '+source,'invoke-static {'+reg+'}, '+effective)
before('.line 81\n    if-nez p1, :cond_1e','invoke-static {p0}, '+F+'prepare('+A+')V')
after(':cond_39\n    iget-object v0, p0, '+A+'->diagnostics:Landroid/widget/TextView;', 'invoke-static {p0}, '+F+'prepare('+A+')V')
save()
edit('Hook')
K=prefix+'Hook;->'
# Publish validated samples while Samsung is open as well as on pause.
after('invoke-direct {p0, v0}, '+K+'capture(Landroid/app/Activity;)V\n\n    .line 107','''iget-object v0, p0, '''+K+'''latest:Landroid/os/Bundle;
    if-eqz v0, :cond_15
    const-string v1, "sky"
    invoke-virtual {v0,v1}, Landroid/os/Bundle;->containsKey(Ljava/lang/String;)Z
    move-result v1
    if-eqz v1, :cond_15
    iget-object v1, p0, '''+K+'''app:Landroid/content/Context;
    invoke-direct {p0,v1,v0}, '''+K+'notifyModule(Landroid/content/Context;Landroid/os/Bundle;)V')
# Request the next source on automatic expiry only. Clear the deadline first.
i=t.index('.method synthetic lambda$0$dev-oneweather-trial-Hook()V')
j=t.index('.end method',i)
t=t[:i]+'''.method synthetic lambda$0$dev-oneweather-trial-Hook()V
    .registers 6
    iget-wide v0, p0, '''+K+'''until:J
    const-wide/16 v2, 0x0
    iput-wide v2, p0, '''+K+'''until:J
    const/4 v4, 0x0
    iput-object v4, p0, '''+K+'''saved:Ldev/oneweather/trial/Weather$Accumulation;
    invoke-direct {p0}, '''+K+'''detachLayer()V
    cmp-long v2,v0,v2
    if-lez v2,:doneExpiry
    iget-boolean v2,p0, '''+K+'''retired:Z
    if-nez v2,:doneExpiry
    iget-boolean v2,p0, '''+K+'''automatic:Z
    if-eqz v2,:doneExpiry
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J
    move-result-wide v2
    cmp-long v2,v2,v0
    if-ltz v2,:doneExpiry
    iget-object v0,p0, '''+K+'''app:Landroid/content/Context;
    invoke-direct {p0,v0,v4}, '''+K+'''notifyModule(Landroid/content/Context;Landroid/os/Bundle;)V
    :doneExpiry
    return-void
'''+t[j:]
save()
Y=prefix+'Sky;->'
edit('Sync')
before('invoke-virtual {p0, v4}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V','invoke-static {v4,v0}, '+F+'daylight(Landroid/content/Intent;'+P+')V\n    invoke-static {v4,v0}, '+prefix+'DashboardEffects;->send(Landroid/content/Intent;'+P+')V')
save()
edit('Weather')
sub(':cond_29\n    return v2\n.end method\n\n.method atmosphere',':cond_29\n    iget-boolean v2,p0, '+W+'->sunlight:Z\n    return v2\n.end method\n\n.method atmosphere')
before('.line 923\n    iget v0, p0, '+W+'->mode:I','invoke-static {p0,p1}, '+Y+'draw('+W+'Landroid/graphics/Canvas;)V')
sub('invoke-static {v0, v1, v2}, '+M+'sun('+W+'Landroid/graphics/Canvas;F)V','nop')
sub('const v5, 0x9faec4','invoke-static {v12}, '+M+'overcast(I)I\n    move-result v5')
after('.line 299\n    :cond_14','invoke-static {p0,p2}, '+M+'pool('+W+R+')V')
sub('const v0, 0x799bccdf','const v0, 0x89bfd5e0')
sub('const v0, -0x4e482108','const v0, 0x98cee4ef')
sub('const v5, -0x3d160501','const v5, 0xb6ffffff')
save()
edit('Physics')
sub('const v2, 0x3e6b851f    # 0.23f','const v2, 0x3e051eb8')
sub('const v2, 0x3deb851f    # 0.115f','const v2, 0x3d851eb8')
save()
edit('Main')
sub('"Sunlight"','"Sun & moon"')
sub('if-eq v1, v6, :cond_1c3','if-eq v1, v6, :checkLight')
before('iget-object v1, v0, '+A+'->sun:Landroid/widget/Switch;\n\n    invoke-virtual {v1}, Landroid/widget/Switch;->isChecked()Z\n\n    move-result v1\n\n    if-eqz v1, :cond_1c3\n\n    :cond_1a0',':checkLight')
save()
edit('Hook')
after('move-object/from16 v0, p1\n\n    iget-object v1, v9, '+K+'transition:Ljava/lang/Runnable;','invoke-static {v0}, '+Y+'select(Landroid/content/Intent;)V')
# Automatic changes fade out over two seconds and build for three. Keep manual tests immediate.
sub('v1, 0x226','v1, 0x7d0')
sub('v1, 0x230','v1, 0x7da')
sub('v0, 0x41a','v0, 0xbb8')
sub('v0, 0x5dc','v0, 0x1392')
# Reattach on a matching broadcast even if the launcher missed its first layout.
sub('if-eqz v0, :cond_c1','''if-nez v0, :haveLayer
    invoke-virtual {v9}, '''+K+'''ensureLayer()V
    return-void
    :haveLayer''')
after('invoke-direct {v3, v0}, Landroid/content/IntentFilter;-><init>(Ljava/lang/String;)V','''iget-boolean v0,p0, '''+K+'''weatherProcess:Z
    if-nez v0,:filterReady
    const-string v0,"android.intent.action.USER_PRESENT"
    invoke-virtual {v3,v0}, Landroid/content/IntentFilter;->addAction(Ljava/lang/String;)V
    :filterReady''')
after('if-ne v0, p1, :cond_b','const/4 v0,0x0\n    invoke-virtual {p0,v0}, '+K+'recheck(Z)V')
t+='''
.method final ensureLayer()V
    .registers 2
    iget-object v0,p0, '''+K+'''host:Ljava/lang/ref/WeakReference;
    invoke-virtual {v0}, Ljava/lang/ref/WeakReference;->get()Ljava/lang/Object;
    move-result-object v0
    check-cast v0,Landroid/app/Activity;
    if-eqz v0,:done
    invoke-direct {p0,v0}, '''+K+'''attach(Landroid/app/Activity;)V
    :done
    return-void
.end method

.method final recheck(Z)V
    .registers 6
    iget-boolean v0,p0, '''+K+'''retired:Z
    if-nez v0,:done
    iget-object v0,p0, '''+K+'''transition:Ljava/lang/Runnable;
    if-nez v0,:done
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J
    move-result-wide v0
    iget-wide v2,p0, '''+K+'''until:J
    cmp-long v0,v0,v2
    if-gez v0,:request
    if-eqz p1,:done
    iget-boolean v0,p0, '''+K+'''automatic:Z
    if-eqz v0,:done
    :request
    iget-object v0,p0, '''+K+'''app:Landroid/content/Context;
    const/4 v1,0x0
    invoke-direct {p0,v0,v1}, '''+K+'''notifyModule(Landroid/content/Context;Landroid/os/Bundle;)V
    :done
    return-void
.end method
'''
save()
edit('Hook$1')
after(':cond_9\n    :try_start_9','''const-string v0,"android.intent.action.USER_PRESENT"
    invoke-virtual {p2}, Landroid/content/Intent;->getAction()Ljava/lang/String;
    move-result-object v1
    invoke-virtual {v0,v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
    move-result v0
    if-eqz v0,:normalMessage
    iget-object p1,p0, '''+prefix+'''Hook$1;->this$0:''' +prefix+'''Hook;
    const/4 v0,0x1
    invoke-virtual {p1,v0}, '''+K+'''recheck(Z)V
    return-void
    :normalMessage''')
save()
edit('Sync')
after('invoke-static {p1}, '+prefix+'Sync;->apply(Landroid/content/Context;)V','invoke-static {p1}, '+F+'wake(Landroid/content/Context;)V')
save()
edit('Hook')
after('invoke-virtual {p1, v0}, '+W+'->setAlpha(F)V','invoke-static {p1}, '+M+'ramp('+W+')V')
# Skip unnecessary module wakes on normal launcher resumes in manual mode.
before('invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J\n    move-result-wide v0\n    iget-wide v2,p0, '+K+'until:J','''if-nez p1,:onUnlock
    iget-boolean v0,p0, '''+K+'''automatic:Z
    if-eqz v0,:done
    :onUnlock''')
save()
# Boost only overcast after the normal fade. Full-strength alpha remains below 60/255 per pass.
edit('Weather')
before('float-to-int v3, v3\n\n    const/16 v5, 0x18\n\n    shl-int/2addr v3, v5\n\n    if-eqz v4, :cond_234','''if-eqz v4, :lightClouds
    const/high16 v5, 0x40500000    # 3.25f
    mul-float/2addr v3, v5
    :lightClouds''')
save()
# Only overcast: keep the layer's speed constant as it crosses and wraps.
edit('Weather')
before('const v13, 0x3dc28f5c    # 0.095f','''if-eqz v4, :partlySpeed
    const/high16 v13, 0x3e800000    # 0.25f
    mul-float/2addr v12, v13
    const v13, 0x3e428f5c    # 0.19f
    goto :applySpeed
    :partlySpeed''')
before('add-float/2addr v12, v13\n\n    mul-float/2addr v8, v12\n\n    int-to-float v15, v5',':applySpeed')
save()
edit('Main')
before('.line 53\n    new-instance v5, '+prefix+'Main$2;', 'iget-object v0, p0, '+A+'->prefs:'+P+'\n    invoke-static {v3,v0}, '+F+'daylight(Landroid/content/Intent;'+P+')V\n    invoke-static {v3,v0}, '+prefix+'DashboardEffects;->send(Landroid/content/Intent;'+P+')V')
save()
edit('Weather')
before('invoke-static {p0,p1}, '+Y+'draw('+W+'Landroid/graphics/Canvas;)V','invoke-static {p0,p1}, '+prefix+'Veil;->draw('+W+'Landroid/graphics/Canvas;)V')
save()

# Replace old service and lambdas with compiled implementation.
for f in d.glob('Update*.smali'): f.unlink()
edit('Sync')
i=t.index('.method static save(')
j=t.index('.end method',i)
sig='(Landroid/content/Context;Landroid/os/Bundle;)Z'
t=t[:i]+'.method static save'+sig+'\n    .registers 2\n    invoke-static {p0,p1}, '+prefix+'Snapshot;->save'+sig+'\n    move-result p0\n    return p0\n'+t[j:]
save()
edit('Hook')
i=t.index('    .line 111',t.index('.method private capture('))
j=t.index('    iput-object p1, p0, '+K+'latest:',i)
t=t[:i]+t[j:]
i=t.index('    const-string v1, "sky"',t.index('.method synthetic lambda$6$'))
t=t[:i]+t[i:].replace('const-string v1, "sky"','const-string v1, "scanAt"',1)
save()
edit('Conditions')
i=t.index('\n',t.index('    .registers',t.index('.method static samsung(')))
t=t[:i]+'''
    invoke-static {p0}, '''+prefix+'''Snapshot;->special(Ljava/lang/String;)I
    move-result v0
    if-ltz v0, :ordinary
    new-instance v1, '''+prefix+'''Conditions;
    const/4 v2, 0x1
    invoke-direct {v1,v0,v2}, '''+prefix+'''Conditions;-><init>(II)V
    return-object v1
    :ordinary
'''+t[i:]
save()
edit('City')
before('const-string v0, "netAt"', 'invoke-static {p3}, '+prefix+'Update;->clearCity(Landroid/content/SharedPreferences$Editor;)V')
save()
# Job age and observation age are different for hourly station reports.
edit('Main')
sub('const-string v3, "netAt"', 'const-string v3, "fetchedAt"')
save()
edit('City')
sub('Search sends the place name to Open-Meteo. Selecting a result sends its coordinates for weather updates about every 15 minutes. No GPS.', 'Search sends the place name to Open-Meteo. Choosing a city stops automatic location and uses city coordinates for weather updates.')
before('invoke-virtual {p1, p0}, '+A+'->select(I)V','invoke-static {p1}, '+prefix+'Travel;->manual('+A+')V')
save()
edit('Main')
after('invoke-super {p0}, Landroid/app/Activity;->onResume()V','invoke-static {p0}, '+prefix+'Travel;->resume('+A+')V')
before('invoke-super {p0}, Landroid/app/Activity;->onPause()V','invoke-static {p0}, '+prefix+'Travel;->pause('+A+')V')
t+="""
.method public onRequestPermissionsResult(I[Ljava/lang/String;[I)V
    .locals 0
    invoke-super {p0,p1,p2,p3}, Landroid/app/Activity;->onRequestPermissionsResult(I[Ljava/lang/String;[I)V
    invoke-static {p0,p1}, Ldev/oneweather/trial/Travel;->permission(Ldev/oneweather/trial/Main;I)V
    return-void
.end method
"""
save()

# 17.11.6f. Replace the old fixed resume timeout with the same gate used by jobs.
edit('Main')
i=t.index('    .line 193',t.index('.method public onResume()'))
j=t.index('    .line 194',i)
t=t[:i]+'    invoke-static {p0}, '+prefix+'Update;->foreground(Landroid/content/Context;)V\n\n'+t[j:]
t=t.replace('Open-Meteo checks a saved city about every 15 minutes.','Weather checks adapt to conditions and screen state.')
save()
H=prefix+'HomePulse;->'
edit('Hook')
before('invoke-virtual {p1, v1}, '+W+'->restore('+prefix+'Weather$Accumulation;)V',
       'if-eqz v1, :owFreshLayer\n    const/4 v2, 0x1\n    iput-boolean v2, p1, '+W+'->owRestored:Z\n    :owFreshLayer')
sub('invoke-virtual {p1}, '+W+'->begin()V','invoke-static {p1}, '+H+'attach('+W+')V')
sub('invoke-virtual {v0}, '+W+'->end()V','invoke-static {v0}, '+H+'detach('+W+')V')
after('invoke-static {v0}, '+Y+'select(Landroid/content/Intent;)V','invoke-static {v0}, '+H+'configure(Landroid/content/Intent;)V')
save()
edit('Weather')
i=t.index('\n',t.index('    .registers',t.index('.method protected onDraw(')))
t=t[:i]+'''
    invoke-static {p0}, '''+H+'drawing('+W+''')Z
    move-result v0
    if-nez v0,:owDraw
    return-void
    :owDraw
'''+t[i:]
save()
edit('Weather')
assert ' onWindowVisibilityChanged(I)V' not in t
t+='''
.method protected onWindowVisibilityChanged(I)V
    .locals 0
    invoke-super {p0,p1}, Landroid/view/View;->onWindowVisibilityChanged(I)V
    invoke-static {p0,p1}, '''+H+'window('+W+'''I)V
    return-void
.end method
'''
save()
# Local wind draft. Preserve the base sky and let the overlay run independently.
edit('Hook')
after('invoke-static {v0}, '+H+'configure(Landroid/content/Intent;)V','invoke-static {v0}, '+prefix+'Wind;->configure(Landroid/content/Intent;)V')
save()
edit('Weather')
after('invoke-static {p0,p1}, '+Y+'draw('+W+'Landroid/graphics/Canvas;)V','invoke-static {p0,p1}, '+prefix+'Wind;->overlay('+W+'Landroid/graphics/Canvas;)V')
i=t.index('\n',t.index('    .registers',t.index('.method animated()Z')))
t=t[:i]+'''
    invoke-static {p0}, '''+prefix+'Wind;->active('+W+''')Z
    move-result v0
    if-eqz v0, :ordinarySky
    return v0
    :ordinarySky
'''+t[i:]
save()

edit('Weather')
V=prefix+'Atmos;->'
C='Landroid/graphics/Canvas;'
after('invoke-static {p0,p1}, '+Y+'draw('+W+C+')V','invoke-static {p0,p1}, '+V+'clouds('+W+C+')V')
# Keep old sky effects except for the two cloud-only banks.
i=t.index('.method sky(')
j=t.index('    .line 851',i)
a="invoke-virtual {p0, p1}, "+W+"->sky("+C+")V"
sub(a,"invoke-static {p0,p1}, "+V+"legacy("+W+C+")V")
after('invoke-virtual {p0, p1}, '+W+'->funnel('+C+')V','invoke-static {p0,p1}, '+V+'wrap('+W+C+')V')
after('invoke-virtual {v8, v9, v0, v2}, '+W+'->rainDrop('+C+prefix+'Weather$Drop;F)V','invoke-static {v9,v0}, '+V+'bead('+C+prefix+'Weather$Drop;)V')
storm=prefix+'AtmosStorm;->'
after('invoke-virtual/range {p0 .. p0}, '+W+'->discharge()V','invoke-static {v0}, '+storm+'branch('+W+')V')
sub('invoke-static {v10, v11}, '+W+'->brightness(J)F','invoke-static {v0,v9,v10,v11}, '+storm+'flash('+W+C+'J)F')
after('invoke-virtual {v0, v9, v10, v11, v12}, '+W+'->sparks('+C+'JF)V','invoke-static {v0,v9,v10,v11,v12}, '+V+'strike('+W+C+'JF)V')
caps=prefix+'MotionCaps;->'
after('if-eqz v6, :cond_12c\n\n    iget-object v7, p0, '+W+'->roofs:Ljava/util/ArrayList;',
      'invoke-static {p0,v6}, '+caps+'begin('+W+C+')Z\n    move-result v9\n    if-eqz v9, :cond_12c')
before('goto :goto_12c\n\n    :cond_122\n    invoke-interface {v7}, Ljava/util/Iterator;->next()Ljava/lang/Object;',
       'invoke-static {v6}, '+caps+'end('+C+')V')
after('invoke-virtual {p0, v6, v9}, '+W+'->cap('+C+R+')V','invoke-static {p0,v6,v9}, '+V+'rim('+W+C+R+')V')
a='invoke-virtual {v9, v2, v0, v1, v3}, Landroid/graphics/Canvas;->drawCircle(FFFLandroid/graphics/Paint;)V'
sub(a,'''iget v4, v8, '''+W+'''->mode:I
    if-eqz v4, :softFlake
    const/16 v5, 0xf
    if-ne v4, v5, :solidPellet
    :softFlake
    invoke-static {v9,v2,v0,v1,v3}, '''+V+'flake('+C+'''FFFLandroid/graphics/Paint;)V
    goto :flakeDone
    :solidPellet
    '''+a+'''
    :flakeDone''')
save()
edit('Weather')
i=t.index('    .registers',t.index('.method begin()V'))
j=t.index('\n',i)
t=t[:j]+'\n    invoke-static {p0}, '+V+'prepare('+W+')V'+t[j:]
save()

# Draw the snow contour from a tapered scratch copy. Keep the collision cache intact.
edit('Weather')
i=t.index('    .line 277',t.index('.method band('))
j=t.index('    .line 281',t.index('    .line 281',i)+1)
target=t[t.index('    .line 282',j):].splitlines()[1].strip()
assert target.startswith(':goto_'),target
t=t[:i]+'    iget-object v8, v0, '+W+'->mantle:Landroid/graphics/Path;\n    invoke-static {v8,v3,v6,v2}, '+V+'rounded(Landroid/graphics/Path;FF[F)V\n    goto '+target+'\n'+t[j:]
i=t.index('    invoke-virtual/range {v0 .. v5}, '+W+'->band(',t.index('.method cap('))
t=t[:i]+'    invoke-static {v6,v7}, '+V+'taper('+W+R+')V\n'+t[i:]
i=t.index('    .line 705',t.index('->rainDrop('+C))
j=t.index('    .line 707',i)
part=t[i:j]
for reg,paint in [('v4','v5'),('v0','v3')]:
 a='invoke-virtual {v9, v1, v2, '+reg+', '+paint+'}, '+C+'->drawCircle'
 assert part.count(a)==1
 part=part.replace(a,'invoke-static {v8,'+reg+'}, '+V+'hail('+W+'F)F\n    move-result '+reg+'\n    '+a)
t=t[:i]+part+t[j:]
i=t.index('    .line 351',t.index('.method hailFloor('))
t=t[:i]+'    invoke-static {p0,v4}, '+V+'hail('+W+'F)F\n    move-result v4\n'+t[i:]
save()

# T1. All collision and particle callers share this interpolated centerline.
edit('Weather')
i=t.index('.field ')
t=t[:i]+'.field twCurve:[F\n.field twTick:I\n'+t[i:]
for method,regs,h in [('eye()F',3,'v0'),('axis07(F)F',3,'p1')]:
 i=t.index('    .registers',t.index('.method '+method))
 j=t.index('.end method',i)
 t=t[:i]+'    .registers 3\n    const/4 v0, 0x0\n    invoke-static {p0, '+h+'}, '+prefix+'AtmosTwister;->axis('+W+'F)F\n    move-result v0\n    return v0\n'+t[j:]
i=t.index('    :cond_f\n',t.index('.method funnel('))+len('    :cond_f\n')
t=t[:i]+'''    invoke-static {p0,p1}, '''+prefix+'AtmosTwister;->draw('+W+C+''')Z
    move-result v3
    if-eqz v3, :originalBody
    const/4 v3, 0x0
    const/high16 v4, 0x3f800000
    const/16 v7, 0x18
    goto/16 :goto_48
    :originalBody
'''+t[i:]
save()

edit('Weather')
i=t.index('    .line 564',t.index('.method rainDrop('))
t=t[:i]+'''    move-object/from16 v0, p0
    iget v0, v0, '''+W+'''->mode:I
    const/4 v1, 0x1
    if-ne v0, v1, :legacyDrop
    invoke-static/range {p1 .. p3}, '''+prefix+'AtmosWater;->draw('+C+prefix+'''Weather$Drop;F)V
    return-void
    :legacyDrop
'''+t[i:]
sub('invoke-static {v9,v0}, '+V+'bead('+C+prefix+'Weather$Drop;)V','invoke-static {v8,v9,v0}, '+V+'bead('+W+C+prefix+'Weather$Drop;)V')
save()

# Render the cap and highlights from one smoothed copy. The original
# roof remains in the simulation and is never swapped out of its list.
edit('Weather$Roof')
i=t.index('.field ')
t=t[:i]+'.field owVisual:'+R+'\n.field owTime:J\n'+t[i:]
save()
edit('Weather')
before('invoke-virtual {p0, v6, v9}, '+W+'->cap('+C+R+')V',
       'invoke-static {p0, v9}, '+prefix+'MotionSnow;->display('+W+R+')'+R+'\n    move-result-object v9')
save()

# 17.11.6f.1: Direct WeatherClock SQLite background reader in com.sec.android.daemonapp
edit('Hook')
sub('    iput-object p1, p0, '+K+'app:Landroid/content/Context;\n\n    iget-boolean v0, p0, '+K+'weatherProcess:Z\n\n    if-nez v0, :cond_41',
    '    iput-object p1, p0, '+K+'app:Landroid/content/Context;\n\n    iget-boolean v0, p0, '+K+'weatherProcess:Z\n\n    if-eqz v0, :owNotWeatherWatch\n    invoke-static {p1}, '+prefix+'SamsungDb;->watch(Landroid/content/Context;)V\n    :owNotWeatherWatch\n    if-nez v0, :cond_41')
save()
edit('Hook$1')
sub('    invoke-static {p2}, '+prefix+'Hook;->access$2('+prefix+'Hook;)Landroid/os/Bundle;\n\n    move-result-object p2',
    '    invoke-static {p2}, '+prefix+'Hook;->access$2('+prefix+'Hook;)Landroid/os/Bundle;\n\n    move-result-object p2\n    invoke-static {p2}, '+prefix+'SamsungDb;->refreshLatest(Landroid/os/Bundle;)Landroid/os/Bundle;\n    move-result-object p2')
save()

# Scale only the debris loop, leaving the atmospheric mesh and lightning alone.
edit('Weather')
sub(':goto_48\n    const/16 v1, 0x10',':goto_48\n    invoke-static {}, '+prefix+'MotionDensity;->debris()I\n    move-result v1')
# The snow feedback compares active flakes to its target independently of the spawn rate.
before('div-float/2addr v2, v0\n\n    sub-float v0, v4, v2','invoke-static {v0}, '+M+'snowTarget(F)F\n    move-result v0')
save()

# v2 still holds particle type. Scale just the vertical step of ambient snow.
edit('Weather')
before('iget v2, v0, '+prefix+'Weather$Drop;->y:F\n\n    add-float/2addr v2, v6',
       'invoke-static {v8, v2, v6}, '+M+'snowStep('+W+'IF)F\n    move-result v6')
save()

# Only change the display of flakes that already bypassed a roof. Branch to
# the existing unmasked path so Canvas.save and restore stay paired.
edit('Weather')
before('const/16 v18, 0x1\n\n    goto :goto_5a8',
       'invoke-static {v8, v0}, '+M+'inFront('+W+prefix+'Weather$Drop;)Z\n    move-result v3\n    if-nez v3, :cond_5a6')
save()
