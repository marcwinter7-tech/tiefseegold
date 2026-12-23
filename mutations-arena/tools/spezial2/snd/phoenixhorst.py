from mixlib import *
# Phönixhorst: fis-Moll, das zur Wiedergeburt nach Fis-Dur aufgeht. Eisen-Xylofon (tiefe Glut), Harfe, Kupfertrompete, Didgeridoo.
X='note/iron_xylophone';D='note/didgeridoo';GT='note/guitar'
N='ambient/nether/';PH='mob/phantom/'
def ruf(m,t,v,pan=0,wet=1.1,p=.62):          # Schrei des Phönix: Phantom, Papagei-hoch und Ghast-Jauchzen übereinander, Tonhöhe fällt
    m.c('mob/ghast/affectionate_scream',t,v*.8,(p*1.05,p*.8),pan,wet,hp=300); m.c(PH+'idle1',t+.03,v*.6,(p*1.35,p*.95),pan,wet); m.c(PH+'idle3',t+.32,v*.4,(p*1.5,p*1.0),pan,wet)
def schlag(m,t,v,pan=(-.3,.3),lp=2200): m.c('mob/enderdragon/wings%d'%rnd.randint(1,7),t,v,.55,pan,.3,lp=lp); m.c(PH+'flap%d'%rnd.randint(1,7),t+.03,v*.4,.5,pan,.3,lp=lp)
def akk(m,t,ns,v,roll=.035):
    for k,n in enumerate(ns): tone(m,H,t+k*roll,n,v,(-1)**k*.13*k,1); tone(m,X,t+k*roll,n,v*.6,-(-1)**k*.13*k,1)
MOT=((0,-12),(.5,-5),(1.0,0),(1.75,2),(2.0,3),(2.5,7))   # Aufstieg der Feder

def intro():
    m=Mix(17); T=6.0; Wg=8.2; TI=8.7
    m.bed(N+'soulsand_valley/wind1',[(0,2.4),(2.4,1.5),(3.5,.8),(5.9,.15),(6.1,.1),(9,.3),(17,.3)],p=.8,lp=2200)
    m.bed('block/sand/sand1',[(0,.6),(4,.3),(5.8,0),(17,0)],p=.6,hp=900,lp=5000)             # Asche rieselt
    m.bed('liquid/lava',[(0,0),(3.6,0),(5.6,.7),(6.0,.5),(9,.4),(17,.35)],p=.65,lp=2600)       # Lava steigt
    m.bed('fire/fire',[(0,0),(2.4,0),(3,.1),(5.6,.5),(6.1,.9),(8,.35),(17,.2)],p=.75)
    m.c(N+'basalt_deltas/debris2',.2,.6,.7,-.6,.7)
    m.c('block/campfire/crackle2',1.7,.5,.9,.1,.5); m.c('fire/ignite',2.1,.28,.8,.1,.7)          # der Funke
    for i,t in enumerate((2.5,3.35,4.1,4.7,5.15,5.5)):
        m.c('mob/warden/heartbeat_1',t,.75+.09*i,.8+.035*i,0,.35); tone(m,D,t,(-12,-12,-9,-12,-7,-5)[i]+12,.3+.05*i,0,.7)
        for k in range(5): m.c('block/basalt/break%d'%rnd.randint(1,6),t+.08+k*.07,.16+.03*i,rnd.uniform(.6,.9),(-1)**k*(.15+k*.18),.5)   # Glut reißt den Boden auf, läuft nach außen
        tone(m,X,t+.05,(-12,-9,-5,0,2,3)[i],.28+.03*i,(-1)**i*.3,1)
    m.c('block/respawn_anchor/charge2',4.4,.35,.6,0,.5); m.to('mob/breeze/inhale1',T-.02,.8,.7); m.to(N+'basalt_deltas/plode2',T-.02,.5,.8); m.to('block/amethyst/shimmer',T-.02,.45,1.2)
    # Ausbruch
    m.hit('random/explode2',T,1.0,.6,wet=.5); m.hit('item/mace/smash_ground_heavy',T,1.2,.65,wet=.4); m.hit('mob/blaze/death',T,.5,.5,wet=.5); m.hit('item/totem/use_totem',T+.02,.7,.8,wet=.5); m.hit('fire/ignite',T,.8,.55)
    m.c('mob/ghast/fireball4',T+.05,.9,.6,(0,.3),.4); ruf(m,6.2,1.25,(0,.5))
    m.c(PH+'swoop1',6.35,1.0,(.8,1.05),(.1,.9),.35,lp=6000); schlag(m,6.72,1.3,(.2,1)); m.c('mob/breeze/wind_burst1',6.82,1.0,.7,(.2,-.9),.35); schlag(m,7.35,.8,(0,-.6))   # an der Kamera vorbei
    for i in range(9): m.c('block/basalt/break%d'%rnd.randint(1,6),6.9+i*.13+rnd.uniform(0,.05),.25*(1-i/12),rnd.uniform(.7,1.2),rnd.uniform(-1,1),.4)
    m.to('mob/breeze/inhale2',Wg,.45,.8)
    # Flügel öffnen sich vor der Sonne: Fis-Dur
    m.hit('mob/enderdragon/wings1',Wg,1.4,.42,wet=.6); m.hit('mob/breeze/wind_burst2',Wg,.9,.5,(-.8,.8),.5); m.hit('block/bell/resonate',Wg,.6,.5,wet=.9); m.c('random/fizz',Wg+.05,.3,.6,0,.6)
    akk(m,Wg,(-12,-5,0,4,7,12),.5)
    for k,(n,p) in enumerate(((-12,0),(-5,-.5),(0,.5),(4,-.3),(7,.3))): m.put(sus('note/trumpet_exposed',n,2.6,.12,1.3,.003),Wg,.3,p,1)
    # Name brennt sich aus Asche zusammen, liegt bei 10.3
    for i,t in enumerate(8.8+1.35*np.linspace(0,1,16)): m.c('block/sand/sand%d'%rnd.randint(1,6),t,.16,rnd.uniform(1.1,1.5),-.9+i*.12,.4,ln=.22,hp=700); tone(m,X,t,(-12,-8,-5,0,4,7,12,7)[i%8],.12+.008*i,-.9+i*.12,.9)
    m.hit('fire/ignite',10.3,.55,.6,wet=.5); m.hit('block/respawn_anchor/set_spawn2',10.3,.6,.8,wet=.6); akk(m,10.3,(-12,-5,0,4,12),.42)
    for d,n in ((.8,7),(1.3,4),(1.8,0),(2.6,-5),(3.2,0)): tone(m,H,10.3+d,n,.4,rnd.uniform(-.4,.4),1.1)
    ruf(m,12.2,.4,-.4,1.5,.7)
    for t in (9.9,11.7,13.5): schlag(m,t,.5,lp=1500)
    m.out('phoenixhorst-intro',room=3.4,cut=((T,.05,.16),))

def loop():
    m=Mix(24,True)
    m.bed(N+'soulsand_valley/wind2',.4,p=.9,lp=2000); m.bed('liquid/lava',.42,p=.6,lp=2200); m.bed('fire/fire',.13,p=.7,lp=4000)
    ch=((-12,-5,0,3),(-16,-9,-4,3),(-9,-2,3,7),(-14,-7,-2,2))
    for c,ns in enumerate(ch):
        for k,n in enumerate(ns[:3]): m.put(sus(F,n,6.6,1.7,1.9,.002),c*6,.2,(k-1)*.5,1)
        tone(m,D,c*6,ns[0]+12,.35,0,.8)
        for i,j in ((0,0),(1,1),(2,2),(3.5,3),(5,2)): tone(m,GT,c*6+.6+i*.75,ns[j]+12 if j<2 else ns[j],.3,np.sin(i*1.7+c)*.6,.9)
    for t0,mo in ((.6,MOT),(12.6,((0,-12),(.5,-5),(1.0,2),(1.75,3),(2.0,2),(2.5,0)))):
        for d,n in mo: tone(m,X,t0+d,n,.42,-.3,1.1)
    for t in np.arange(1.0,24,3.0): schlag(m,t,.42,lp=1400)                                         # ruhiger Flügelschlag
    for t,p in ((4.6,.6),(9.3,-.7),(15.2,.2),(21.4,-.4)): m.c('liquid/lavapop',t,.4,.6,p,.5); m.c('liquid/lavapop',t+.21,.25,.75,p,.5)
    ruf(m,17.4,.3,.6,1.7,.7); m.c(N+'basalt_deltas/basaltground2',8.2,.3,.8,-.6,.7); m.c('block/campfire/crackle3',19.5,.3,.9,.5,.4)
    m.out('phoenixhorst-loop',3.2,rms=.1)

def sturz():
    m=Mix(13.1); Z=5.42
    for t in (.35,.95,1.5,2.05): schlag(m,t,.9*(1-t*.2),(-.1,-.5))                                  # steigt auf
    ruf(m,2.75,.75,(-.4,.1),1.6,.68)
    for i,t in enumerate((1.6,2.15,2.7,3.2,3.65,4.0,4.3,4.55)): tone(m,D,t,0 if i%2==0 else 1,.4+.03*i,0,.5); tone(m,X,t,-12 if i%2==0 else -11,.35+.03*i,(-1)**i*.4,.8); m.c('fire/ignite',t,.14+.02*i,.7,(-1)**i*.3,.4)   # Streifen glüht auf, drängt
    m.bed('fire/fire',[(0,0),(1.6,0),(4,.25),(5.2,.5),(5.5,1.1),(7.5,.8),(9.3,0),(13.1,0)],p=.75)
    for i,t in enumerate((2.4,2.62,2.84,3.06,3.28)): m.c('block/basalt/step%d'%(i+1),t,.3,1.1,-.2-.1*i,.2)     # sie laufen
    m.bed('item/elytra/elytra_loop',[(0,0),(3.4,0),(4.6,.35),(5.35,1.1),(5.8,.35),(7.2,0),(13.1,0)],p=.9)
    m.to(PH+'swoop2',Z,.9,.9); m.to('mob/breeze/wind_burst1',Z,.6,.8)
    m.hit('mob/ghast/fireball4',Z-.05,1.1,.5,(-.2,.7),.4); m.hit('mob/breeze/wind_burst2',Z,1.3,.55,(-.4,.9),.35); m.hit('mob/enderdragon/wings3',Z,1.3,.5,(-.2,.8),.3); m.hit('item/mace/smash_air2',Z,.9,.7); m.hit('fire/ignite',Z+.05,.9,.5); ruf(m,Z+.12,1.0,(.2,.9),1.0,.75)
    for i in range(7): m.c('mob/blaze/breathe%d'%rnd.randint(1,5),Z+.1+i*.14,.3,rnd.uniform(.7,1),(-.6+i*.2),.3)
    m.c('mob/breeze/jump1',5.5,.7,.8,.3,.4); m.c('entity/wind_charge/wind_burst1',5.55,.5,1.2,.3,.5)              # Kämpfer hebt ab
    m.c('damage/fallbig',8.5,.6,.9,.4,.3); m.c('block/basalt/break2',8.52,.3,.8,.4,.3)                               # und landet
    for t,p in ((6.6,.7),(7.2,.5),(7.9,.6),(8.7,.1),(9.5,-.3),(10.3,-.2)): schlag(m,t,.6,(p,p-.3))
    m.c('random/fizz',9.0,.35,.55,-.1,.6); 
    for d,n in ((0,7),(.4,3),(.8,2),(1.3,0)): tone(m,H,9.7+d,n,.4,rnd.uniform(-.3,.3),1.1)
    m.out('phoenixhorst-sturzflug',room=2.8,cut=((Z,.3,.05),))

def wieder():
    m=Mix(13.3)
    for t,a in ((.18,1),(.62,.9),(.9,1)): m.c('entity/player/attack/strong%d'%rnd.randint(1,6),t,.6*a,1,rnd.uniform(-.2,.2),.2); m.c('entity/player/attack/sweep%d'%rnd.randint(1,7),t-.05,.35,1.1,0,.2)
    m.c('entity/player/attack/crit1',1.15,.9,.8); m.c('damage/hit2',1.15,.7,.85); m.c('damage/fallsmall',1.5,.4,.8)
    for i in range(9): m.c('block/sand/sand%d'%rnd.randint(1,8),1.5+i*.15,.34*(1-i*.06),rnd.uniform(.7,.95),rnd.uniform(-.3,.3),.4,ln=.4)    # zerfällt zu Asche
    m.bed(N+'soulsand_valley/wind1',[(0,0),(1.6,.1),(2.4,.4),(4.6,.2),(5,0),(13.3,0)],p=.8,lp=1800)
    tone(m,D,1.95,0,.45,0,.9); tone(m,H,2.0,-12,.4,0,1.2)
    ruf(m,2.25,.5,.1,1.5,.6)
    # Feder schwebt herab: Tonleiter pendelt links und rechts nach unten
    for i,(t,n) in enumerate(zip(np.linspace(2.5,4.75,10),(12,11,7,8,7,3,2,3,0,-1))): tone(m,X,t,n,.4,(-1)**i*.45*(1-i/12),1.3); tone(m,H,t+.06,n-12,.22,-(-1)**i*.4,1.2)
    m.c('block/amethyst/shimmer',2.6,.4,1.0,(-.4,.1),.9)
    m.hit('mob/allay/item_given1',4.92,.6,.8,wet=.8); m.hit('fire/ignite',4.93,.8,.8,wet=.4); akk(m,4.92,(-12,0,4),.4)
    m.c('mob/breeze/whirl',5.0,.8,.9,(-.6,.6),.4); m.bed('fire/fire',[(0,0),(4.9,0),(6,.8),(6.3,.7),(9,.45),(10.2,0),(13.3,0)],p=.85)
    m.to('block/respawn_anchor/charge1',6.05,.6,1.1); m.to('mob/breeze/inhale1',6.05,.6,.9)
    m.hit('item/totem/use_totem',6.05,1.2,.85,wet=.5); m.hit('mob/ghast/fireball4',6.05,.8,.7,wet=.4); m.hit('mob/breeze/wind_burst3',6.05,.8,.8,(-.5,.8),.4); akk(m,6.05,(-12,-5,0,4,7,12),.5)
    m.c('damage/hit1',6.1,.4,.9,.5)
    for t in (6.55,6.74): m.c('random/orb',t,.45,.8 if t<6.6 else 1.0,0,.6)                          # zwei Herzen
    for t in (7.0,7.8,8.9,9.6): m.c('mob/warden/heartbeat_1',t,.3,1.2,0,.3)
    m.c('entity/player/attack/sweep2',7.75,.5,1,.4,.3); m.hit('random/anvil_land',7.92,.3,1.5,.2,.6); m.hit('item/trident/ground_impact2',7.92,.7,1.1,.2,.5)   # Hieb prallt ab
    m.c('entity/player/attack/strong2',8.12,.7,.9,.1,.3); m.c('entity/player/attack/knockback1',8.15,.6,.9,(.1,.7),.3)
    for d,n in MOT: tone(m,H,8.6+d*.7,{3:4}.get(n,n),.42,rnd.uniform(-.3,.3),1.1); tone(m,X,8.6+d*.7,{3:4}.get(n,n),.25,0,1.1)
    m.c('random/fizz',9.6,.4,.7,0,.6)
    m.out('phoenixhorst-wiedergeburt',room=2.8,cut=((6.05,.35,.06),))
for f in (intro,loop,sturz,wieder): f()
for n in ('intro','loop','sturzflug','wiedergeburt'):
    y=np.load('phoenixhorst-%s.npy'%n).mean(0); w=R//2; print(n,round(len(y)/R,1),'Spitze',round(np.abs(y).max(),2),' '.join('%d'%round(20*np.log10(np.sqrt((y[i:i+w]**2).mean())+1e-5)) for i in range(0,len(y)-w,w)))
