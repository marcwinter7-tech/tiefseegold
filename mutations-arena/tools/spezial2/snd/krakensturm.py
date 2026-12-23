from mixlib import *
D='note/didgeridoo'; X='note/iron_xylophone'; BA='note/banjo'; T='note/trumpet'; W='ambient/underwater/additions/bass_whale'
P=lambda a,b:rnd.uniform(a,b)
# Seemannslied in Moll, wiegender Dreiertakt (Grundton -2)
LIED=((0,-2),(1.0,5),(1.5,3),(2.0,1),(3.0,3),(3.5,1),(4.0,-2),(5.0,-4),(5.5,-2),(6.0,-7))
def holz(m,t,v=1,pan=0):   # Planken bersten
    for i,(n,p) in enumerate((('dig/wood1',.55),('dig/wood3',.7),('random/break',.6),('entity/armorstand/break2',.6),('dig/wood4',.45))): m.c(n,t+i*.035,v*(.9-.1*i),p,pan+(-.4,.4,-.2,.3,0)[i],.35)
def platsch(m,t,v=1,pan=0,p=.7):
    m.c('liquid/heavy_splash',t,v,p,pan,.4); m.c('entity/generic/splash' if 0 else 'liquid/splash2',t+.03,v*.7,p*1.05,pan,.35)
def donner(m,t,v,p=.8,pan=0,n=1): m.c('ambient/weather/thunder%d'%n,t,v,p,pan,.5)
def knarz(m,t,v=.5,p=.6,pan=0,n=1): m.c('block/creaking_heart/idle/creaking_heart_idle%d'%n,t,v,p,pan,.45)

def intro():
    m=Mix(17); K=10.2
    m.bed('liquid/water',[(0,.5),(2.4,.5),(3.4,.7),(6,.4),(17,.25)],p=.6,lp=2600)
    m.bed('ambient/weather/rain3',[(0,0),(3.6,0),(5.6,.55),(10,.6),(14,.5),(17,.4)],p=.9,wet=.15)
    m.bed('block/deadbush/sandblock_version/howlingwind1',[(0,.16),(3.3,.15),(6.4,.75),(8,.9),(9.0,.3),(10.2,.5),(17,.35)],p=.8,wet=.25)
    m.bed('block/bubble_column/whirlpool_inside',[(0,0),(3.4,0),(6.5,1.0),(8.2,.8),(9,.3),(17,.4)],p=.55,wet=.2)
    # ruhige See: Spieluhr, Holz arbeitet, Schiffsglocke
    for i,(b,n) in enumerate(LIED[:6]): tone(m,X,.25+b*.62,n,.42,-.25+.1*i,1)
    m.c('block/bell/bell_use01',.15,.35,1.2,.35,.9); knarz(m,.9,.4,.75,.3,3)
    # Blase wächst, platzt
    m.bed('ambient/underwater/underwater_ambience',[(0,0),(2.0,0),(3.2,1.0),(3.38,0),(17,0)],p=.7,lp=700)
    for i in range(9): m.c('block/bubble_column/bubble%d'%(i%3+1),2.15+1.1*(i/9)**.8,.35+.05*i,.6+.05*i,P(-.5,.5),.4)
    m.to(W+'2',3.35,.6,.8); platsch(m,3.36,1.1,.1,.75); m.c('random/pop',3.35,.6,.45,wet=.5)
    # Wasser dreht sich
    m.c('item/trident/riptide3',3.9,.5,(.45,.8),(-1,1),.4); m.c('item/trident/riptide2',4.7,.6,(.5,.9),(1,-1),.4); m.c(W+'1',4.4,.8,.7,(.6,-.4),.8)
    for t,p in ((4.1,-.4),(5.2,.4)): knarz(m,t,.55,.55,p,2)
    # Arme schießen hoch, einer nach dem anderen
    for i,(t,p) in enumerate(((5.75,-.9),(6.05,-.4),(6.4,.8),(6.75,-.6),(6.95,.2),(7.05,1),(7.4,.5),(7.65,.6))): platsch(m,t,.75+.04*i,p,.62+.05*(i%3)); m.c('item/mace/smash_air%d'%(i%3+1),t+.05,.5,.6+.04*i,p,.3); tone(m,D,t,(-14,-14,-12,-12,-11,-11,-9,-7)[i],.6,p*.5,.5)
    # Kopf steigt auf, Blitz
    m.c('mob/warden/emerge',6.7,.7,.75,0,.4); m.to('mob/elder_guardian/x' if 0 else W+'1',8.1,.8,.55)
    m.c('item/trident/thunder1',8.1,1.2,.95,wet=.5); donner(m,8.14,1.1,.8,-.2,2); platsch(m,8.05,.7,0,.5)
    # Augen öffnen sich
    m.c('mob/warden/heartbeat_1',8.75,.9,.65,wet=.4); m.c('mob/warden/heartbeat_1',9.05,.9,.65,wet=.4)
    m.c('block/respawn_anchor/charge1',9.08,.7,.6,wet=.6); m.c('mob/ravager/roar2',9.2,.9,.5,0,.6); m.c('mob/enderdragon/growl2',9.22,.8,.6,0,.6)
    m.c('mob/breeze/inhale1',9.55,.5,.6); m.to('mob/enderdragon/wings3',K,.7,.5)
    # Arm schlägt aufs Deck
    m.hit('item/mace/smash_ground_heavy',K,1.5,.75,wet=.4); m.hit('random/explode4',K,.9,.5,lp=2400); holz(m,K+.01,1.3); m.hit('mob/slime/big1',K+.02,.9,.45,wet=.3); platsch(m,K+.12,.7,.3,.6); m.c('ambient/nether/basalt_deltas/long_debris1',K+.25,.5,.9,(-.5,.5),.4)
    for i in range(7): m.c('dig/wood%d'%(i%4+1),K+.45+i*.13+P(0,.05),.5-.05*i,P(.7,1.1),P(-.8,.8),.35)
    # Schriftzug wirbelt herein und steht bei ~12.0
    m.c('item/trident/riptide1',10.55,.55,(.6,1.1),(-1,1),.4); tk=11.95
    for i in range(10): tone(m,BA,10.75+i*.115,(-14,-7,-2,1,5,1,-2,5,10,13)[i],.28+.015*i,np.sin(i*1.3)*.7,.6)
    m.hit('block/bell/bell_use01',tk,1.0,.6,wet=.8); m.c('item/mace/smash_ground1',tk,.6,.7)
    for k,n in enumerate((-14,-2,1,5,10)): m.put(sus(F,n,2.6,.04,1.2,.003),tk+k*.02,.55,(-1)**k*.15*k,.9); tone(m,X,tk+k*.02,n,.35,-(-1)**k*.12*k,1)
    tone(m,D,tk,-14,.8)
    for b,n in ((1.2,3),(1.75,1),(2.3,-2)): tone(m,X,tk+b,n,.42,P(-.4,.4),1.1)
    donner(m,13.4,.45,.7,.6,3)
    m.out('krakensturm-intro',room=3.0,cut=((3.35,.35,.1),(8.1,.25,.12),(10.2,.12,.16)))

def loop():
    m=Mix(24,True)
    m.bed('ambient/weather/rain3',.5,p=.9); m.bed('ambient/weather/rain6',.25,p=.7,pan=.4); m.bed('block/deadbush/sandblock_version/howlingwind1',.55,p=.8,wet=.3); m.bed('block/bubble_column/whirlpool_inside',.5,p=.5,wet=.2)
    for i,(b,n) in enumerate(LIED): tone(m,BA if i%3 else X,2+b*.9,n,.42,P(-.5,.5),1); 
    for t,n in ((2,-14),(4.7,-11),(7.4,-14)): tone(m,D,t,n,.5,0,.5)
    for t,n in ((13,-2),(13.9,1),(14.35,3),(14.8,5),(16.6,3),(17.05,1),(17.5,-2)): m.put(sus(F,n-0,.85,.06,.4,.004),t,.32,.3,1.1)
    tone(m,D,13,-14,.45); tone(m,D,16.6,-9,.45)
    for t,p,n,q in ((1,.65,1,-.5),(6.2,.55,2,.4),(12,.7,3,.6),(18.6,.6,4,-.3)): knarz(m,t,.5,p,q,n)
    donner(m,10.2,.55,.75,-.6,1); donner(m,20.3,.45,.65,.7,3)
    m.c(W+'1',9,.45,.7,(.7,-.3),1); m.c(W+'2',21,.5,.6,(-.6,.4),1)
    for t,p in ((0.4,-.7),(5.5,.6),(11.4,.2),(16,-.5),(19.6,.8),(22.9,-.1)): m.c('liquid/heavy_splash',t,.32,P(.6,.8),p,.4)
    for t in (8.6,15.5,23.3): m.c('block/chain/step%d'%rnd.randint(1,6),t,.35,.6,P(-.7,.7),.5)
    m.c('block/bell/bell_use01',18,.22,1.0,-.6,1); m.out('krakensturm-loop',room=2.8,rms=.1)

def griff():
    m=Mix(12); K=2.75
    m.c('mob/warden/heartbeat_1',.3,.8,.7,wet=.4); m.c('mob/warden/heartbeat_1',1.1,.95,.75,wet=.4); m.c('mob/warden/heartbeat_1',1.75,1.0,.85,wet=.4); m.c('mob/warden/heartbeat_1',2.2,1.1,.95,wet=.4)
    platsch(m,.35,.7,.4,.6); knarz(m,.6,.7,.5,.2,2); m.c('mob/enderdragon/growl3',.7,.6,.5,.2,.6)
    for t,n in ((.3,-14),(1.1,-13),(1.75,-11),(2.2,-8)): tone(m,D,t,n,.7,0,.5)
    m.to('mob/breeze/wind_burst1',K,.8,.6); m.c('mob/enderdragon/wings2',2.4,.8,.45)
    m.hit('item/mace/smash_ground_heavy',K,1.5,.75,wet=.35); m.hit('random/explode4',K,.8,.5,lp=2400); holz(m,K+.01,1.3); m.hit('mob/slime/big1',K+.02,.9,.45); m.c('ambient/nether/basalt_deltas/long_debris2',K+.2,.5,.9,(-.5,.5),.3)
    m.c('entity/player/attack/knockback1',K+.05,.7,.8,-.3); m.c('entity/player/attack/knockback2',K+.09,.7,.85,.4); m.c('mob/breeze/jump1',K+.1,.6,.8,.3)
    for i in range(6): m.c('dig/wood%d'%(i%4+1),K+.5+i*.17,.45,P(.7,1.1),P(-.8,.8),.3)
    for t,p in ((4.33,-.4),(4.37,.4)): m.c('dig/wood2',t,.7,.7,p); m.c('entity/player/attack/weak1',t,.4,.8,p)
    # Lauf über den Arm, Hiebe
    for i in range(12): m.c('block/honeyblock/step%d'%(i%5+1),4.35+i*.195,.42,.8+.02*i,mixp(i/11),.2)
    for i in range(5):
        t=4.42+i*.571; m.c('entity/player/attack/sweep%d'%(i%7+1),t-.08,.5,P(.9,1.05),-.2); m.c('entity/player/attack/strong%d'%(i%6+1),t,.75,P(.75,.9),-.2); m.c('mob/slime/attack1',t+.02,.45,.6,-.2)
    m.c('mob/ravager/hurt1',4.6,.6,.5,.2,.5); m.c('mob/ravager/hurt3',5.9,.7,.5,.2,.5)
    # Rückzug
    m.c('block/honeyblock/slide1',6.7,.9,.5,(0,.4),.3); m.c('block/honeyblock/slide3',7.3,.8,.5,(0,.4),.3); knarz(m,6.8,.6,.55,.2,4); platsch(m,8.3,.9,.4,.6)
    m.c(W+'1',8.2,.6,.75,.3,.8); 
    for b,n in ((8.9,5),(9.35,3),(9.8,-2)): tone(m,X,b,n,.4,P(-.3,.3),1)
    m.out('krakensturm-griff',room=2.2,cut=((2.75,.2,.12),))
mixp=lambda u:.0+.5*u

def welle():
    m=Mix(13.5); K=6.2
    m.c('event/raid/raidhorn_02',.05,1.2,.85,-.3,.7); m.c('event/raid/raidhorn_02',2.0,1.0,.85,-.3,.7)
    m.c('block/bell/bell_use02',1.2,.6,1.1,.3,.5); m.c('block/bell/bell_use02',1.65,.6,1.1,.3,.5); m.c('block/bell/bell_use02',3.3,.7,1.1,.3,.5); m.c('block/bell/bell_use02',3.75,.7,1.1,.3,.5)
    m.bed('ambient/underwater/underwater_ambience',[(0,.1),(4,.7),(6,1.2),(7,.7),(9,0),(13.5,0)],p=.45,lp=600)
    m.bed('liquid/water',[(0,.1),(3.5,.5),(6.1,1.4),(7.8,1.0),(9.5,.4),(13.5,.1)],p=.4,wet=.3); m.bed('block/deadbush/sandblock_version/howlingwind1',[(0,.2),(5.8,1.0),(6.4,.4),(13.5,.2)],p=.95)
    for i in range(12): m.c('step/wood%d'%(i%6+1),1.7+i*.22,.35,1,.2,.15)
    for t,p,n in ((4.6,.6,2),(5.2,.5,1),(5.6,.65,4)): knarz(m,t,.9,p,P(-.4,.4),n)
    for i,t in enumerate((4.2,4.7,5.1,5.4,5.65,5.85)): tone(m,D,t,-14+2*i,.6,0,.5)
    m.to('liquid/heavy_splash',K,.9,.6); m.hit('liquid/heavy_splash',K,1.5,.5,(-.6,.6),.4); m.hit('item/mace/smash_ground_heavy',K,1.0,.6,wet=.4); donner(m,K,.7,.9,0,2)
    for i,(t,p) in enumerate(((6.45,-.5),(6.75,.5),(7.1,0),(7.5,.6))): platsch(m,t,1.0-.12*i,p,.65+.06*i)
    for i in range(6): m.c('random/wood_click' if i%2 else 'dig/wood%d'%(i%4+1),6.6+i*.19,.6,P(.6,.9),-.6+.25*i,.3)
    m.c('block/chain/break1',6.7,.6,.7,.3,.4); m.c('entity/player/attack/knockback3',6.35,.6,.8,0); platsch(m,8.5,.6,.7,.9)
    knarz(m,8.2,.7,.55,-.3,2); 
    for i in range(7): m.c('ambient/underwater/additions/driplets%d'%(i%2+1),8.8+i*.42,.4,P(.8,1.2),P(-.8,.8),.5)
    for b,n in ((9.6,-2),(10.1,5),(10.4,3),(10.9,1)): tone(m,X,b,n,.42,P(-.3,.3),1)
    m.c('block/bell/bell_use01',11.3,.35,1.2,.3,.9)
    m.out('krakensturm-monsterwelle',room=2.6,cut=((6.2,.4,.1),))
for f in (intro,loop,griff,welle): f(); print(f.__name__,'ok')
