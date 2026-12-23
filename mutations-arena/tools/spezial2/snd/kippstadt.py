from mixlib import *
# Kippstadt: Spieluhr-Walzer in D. Unten steigt die Weise auf, oben klingt sie gespiegelt nach unten.
X='note/iron_xylophone';HP='note/harp2';GT='note/guitar';CB='note/cow_bell'
UNTEN=[-4,0,3,5,3,0]; OBEN=[10,6,3,1,3,6]
def klapp(m,t,v,p,pan):   # eine Platte rastet ein
    m.hit('block/heavy_core/break%d'%rnd.randint(1,5),t,v,p,pan,.5); m.hit('tile/piston/in',t,v*.55,p*.8,pan,.4); m.hit('block/deepslate/break%d'%rnd.randint(1,5),t+.02,v*.6,p*.75,pan,.4)
def tick(m,t,v=.3,hoch=True): m.c('random/wood_click',t,v,1.25 if hoch else .95,.1,.35); m.c('block/copper/step2',t,v*.35,1.7,.1,.3)
def glocke(m,t,v,p=.62,pan=0): m.c('block/bell/bell_use01',t,v,p,pan,.9)
def klingel(m,t,v,pan,p=1.5): m.c('block/bell/bell_use02',t,v,p,pan,.4); m.c(CB,t,v*.5,st(8),pan,.4)

def intro():
    m=Mix(16.5); S=8.5
    # friedlicher Abend: Wasser, Uhr, Glocke, Tauben, Spieluhr
    m.bed('liquid/water',[(0,.35),(3.2,.3),(5,.1),(8.3,0),(8.6,.0),(9.4,.75),(13,.45),(16.5,.25)],p=.9,pan=.25,wet=.15)
    glocke(m,.35,.95); glocke(m,1.75,.6,.62,.1)
    for t in (0,1,2): tick(m,t+.02,.42,t%2==0)
    for i,n in enumerate(UNTEN): tone(m,X,.5+i*.36,n,.42,-.2+.08*i,.8)
    tone(m,HP,.5,-16+12,.3,0,.7); tone(m,HP,1.58,-9+12,.26,.1,.7)
    for i in range(9): m.c('mob/parrot/fly%d'%(1+i%8),1.12+i*.13,.34,.8+.05*(i%4),(-.3+i*.05,.3+i*.06),.25)
    m.c('mob/bat/takeoff',1.2,.3,.6,(-.4,.6),.3)
    # die Uhr bleibt stehen
    m.hit('random/wood_click',3.0,.7,.55,0,.8); m.hit('block/grindstone/grindstone1',3.02,.25,.5,0,.6,ln=.35); m.hit('block/chain/break2',3.05,.45,.6,0,.7)
    # Zittern, dann Straße für Straße
    m.bed('minecart/base',[(0,0),(3.3,0),(4.2,.45),(7.8,1.0),(8.15,.35),(8.3,0),(16.5,0)],p=.42,wet=.3,lp=1400)
    for i in range(12): m.c('block/lantern/place%d'%(1+i%6),3.4+i*.13+.02*(i%3),.1+.012*i,.9+.05*(i%5),(-1)**i*.6,.3)
    for c,(t,p) in enumerate(((3.9,.62),(4.4,.68),(4.9,.75),(5.4,.82))):
        pan=(-1)**c*.35; m.c('block/deepslate/break%d'%(c+1),t,.75,p*.8,pan,.5); m.c('tile/piston/out',t,.6,p*.7,pan,.5); m.c('block/grindstone/grindstone%d'%(1+c%3),t+.15,.4,(p*.5,p*.8),(pan,-pan),.5)
        for k in range(5): m.c('dig/stone%d'%(1+(k+c)%4),t+.5+k*.42,.32+.05*k,p*(.7+.07*k),(-1)**k*.6,.4)
        klapp(m,t+2.72,.45+.1*c,.7+.07*c,pan)
    m.c('ambient/cave/cave13',4.2,.35,.8,(-.6,.6),.7)
    for i,t in enumerate(np.linspace(5.6,8.0,14)): tone(m,X if i%2 else HP,t,[-4,0,3,5,8,10,12][i%7]-(12 if i<4 else 0),.16+.014*i,np.sin(i)*.7,.8)   # Weise rollt sich hoch
    # Einrasten
    m.to('block/beacon/deactivate',S,.45,1.2); m.to('mob/breeze/wind_burst1',S,.7,.9)
    m.hit('item/mace/smash_ground_heavy',S,1.4,.62,0,.5); m.hit('block/heavy_core/break1',S,1.2,.5,-.2,.6); m.hit('random/anvil_land',S,.35,.42,.1,.9); m.hit('random/explode4',S,.8,.45,0,.5,lp=900); glocke(m,S+.02,1.35,.5); m.c('block/bell/resonate',S+.05,.6,.6,0,.8)
    for k,n in enumerate((-16+12,3,8,12)): tone(m,GT,S+.03+k*.03,n-(12 if k==0 else 0),.45,(-1)**k*.25,.9)
    for i in range(7): m.c('dig/stone%d'%(1+i%4),S+.35+i*.2,.3-.03*i,.9+.08*i,(-1)**i*.7,.5)
    # jeder Buchstabe kippt in seine Lage
    for i in range(9):
        t=9.0+i*.085+.55; m.c('random/wood_click',t,.4,.8+.03*i,-.6+.15*i,.4); tone(m,X,t,(UNTEN+[-4,3,8])[i]+(0 if i<6 else 0),.36,-.6+.15*i,.8); m.c('tile/piston/in',t,.12,1.5,-.6+.15*i,.3)
    glocke(m,10.55,.75,.75)
    # die Uhren laufen wieder, die Weise von oben
    for t in range(6): tick(m,S+1+t+.02,.3,t%2==0)
    for i,n in enumerate(OBEN): tone(m,X,11.3+i*.36,n,.32,.4-.1*i,1.1)
    tone(m,HP,11.3,-4,.3,0,.8); tone(m,HP,12.38,-9,.28,0,.8); tone(m,HP,13.6,-4,.36,0,.9); tone(m,X,13.6,8,.3,0,1.1)
    klingel(m,12.9,.2,.7); klingel(m,13.1,.2,.7)
    m.out('kippstadt-intro',room=3.0,cut=((S,.08,.2),))

def schleife():
    m=Mix(24,True); m.bed('liquid/water',.5,p=.9,pan=.3,wet=.2); m.bed('liquid/water',.3,p=.62,pan=-.5,wet=.3,lp=1500)
    for t in range(24): tick(m,t+.01,.13,t%2==0)
    for t0,mel,pan,w in ((0,UNTEN,-.25,.8),(3,[-2,1,5,7,5,1],-.2,.8),(6,[-4,0,3,8,7,3],-.15,.8),(12,OBEN,.35,1.4),(15,[8,5,1,-2,1,5],.35,1.4),(18,[10,6,3,-2,-1,3],.3,1.4)):
        for i,n in enumerate(mel): tone(m,X if t0<12 else 'note/flute' if i%2==0 and t0==15 else X,t0+i*.5,n,.34 if i%3==0 else .25,pan+rnd.uniform(-.1,.1),w)
    for t,n in ((0,-4),(1.5,3),(3,-9),(4.5,1),(6,-4),(7.5,-9),(9,-4),(12,-4),(13.5,-9),(15,-11),(16.5,1),(18,-9),(19.5,-9),(21,-4)): tone(m,HP,t,n,.26,rnd.uniform(-.3,.3),.7)
    tone(m,X,9,-4,.3,-.2,1); tone(m,X,21,8,.26,.3,1.4)
    glocke(m,10.5,.3,.62,-.2); glocke(m,22.5,.22,.8,.4)
    m.c('minecart/base',9.6,.16,.8,(.9,-.7),.4,ln=4.5,fi=1.6,fo=2,lp=2500); klingel(m,10.9,.13,.4); klingel(m,11.1,.13,.35)
    for t,p in ((2.2,-.6),(14.3,.6),(20.2,.1)):
        for i in range(4): m.c('mob/parrot/fly%d'%(1+i),t+i*.12,.14,.85,(p,p*.3),.35)
    m.out('kippstadt-loop',2.8,rms=.1)

def kippen():
    m=Mix(14)
    # die Uhr rast, alles klappert
    t=.15; g=.3; i=0
    while t<1.68: tick(m,t,.3+.2*t,i%2==0); t+=g; g*=.84; i+=1
    m.bed('minecart/base',[(0,0),(.6,.1),(1.65,.5),(1.75,0),(14,0)],p=.45,lp=1200)
    for i in range(9): m.c(('block/barrel/close','block/lantern/place2','dig/wood2')[i%3],.65+i*.115,.12+.03*i,1+.06*(i%4),(-1)**i*.6,.3)
    m.to('mob/breeze/wind_burst1',1.7,.7,.8); m.hit('entity/wind_charge/wind_burst1',1.7,1.0,.6,0,.5); m.hit('block/bell/resonate',1.7,.6,.8,0,.7); glocke(m,1.72,.7,.5)
    # aufwärts fallen
    m.c('item/elytra/elytra_loop',1.8,.75,(.55,1.35),(-.3,.3),.3,ln=3.0,fi=1.2,fo=.12)
    for i,t in enumerate(1.9+2.6*np.linspace(0,1,15)**.72): tone(m,X,t,[-12,-9,-4,0,3,5,8][i%7]+(0 if i<7 else 4),.18+.014*i,np.sin(i*1.3)*.8,.8)
    for i in range(6): m.c('entity/player/attack/sweep%d'%(1+i),2.6+i*.33,.2,.6+.06*i,(-.8,.8) if i%2 else (.8,-.8),.4)
    # Landung oben (4.5 bis 5.3)
    m.hit('item/mace/smash_ground1',4.55,1.0,.7,0,.6); glocke(m,4.6,.8,.8)
    for i,(t,p) in enumerate(((4.5,-.5),(4.62,.4),(4.7,-.2),(4.8,.7),(4.88,-.7),(4.97,.2),(5.08,.5),(5.18,-.4),(5.28,0))): m.hit('dig/wood%d'%(1+i%4),t,.65,.65+.04*(i%5),p,.5); m.hit(('block/barrel/close','damage/fallbig','block/lantern/place4')[i%3],t+.01,.45,.8,p,.4)
    # Kampf unter der Decke
    for i,n in enumerate(OBEN): tone(m,X,5.7+i*.42,n,.3,.3,1.3)
    for t,p in ((5.95,-.3),(6.45,.2),(7.05,-.1),(7.5,.3),(8.1,-.2)): m.c('entity/player/attack/sweep%d'%rnd.randint(1,8),t,.4,1,p,.4); m.c('entity/player/attack/strong%d'%rnd.randint(1,7),t+.12,.35,1,p,.4)
    # zurück
    for k in range(4): tick(m,8.3+k*.17,.5,k%2==0)
    m.to('entity/wind_charge/wind_burst2',9.0,.6,.8); m.hit('entity/wind_charge/wind_burst3',9.0,.9,.6,0,.5); glocke(m,9.0,.7,.6)
    m.c('item/elytra/elytra_loop',9.05,.75,(1.3,.6),(.3,-.3),.3,ln=2.2,fi=.7,fo=.12)
    for i,t in enumerate(9.15+1.95*np.linspace(0,1,12)**.8): tone(m,X,t,[12,8,5,3,0,-4][i%6]-(0 if i<6 else 8),.3-.006*i,np.sin(i*1.3)*.8,.8)
    m.hit('item/mace/smash_ground2',11.22,.95,.72,0,.5)
    for i,(t,p) in enumerate(((11.2,.5),(11.3,-.4),(11.38,.2),(11.47,-.6),(11.55,.4),(11.62,0))): m.hit('dig/wood%d'%(1+i%4),t,.6,.7+.04*(i%4),p,.4); m.hit(('block/barrel/close','damage/fallbig')[i%2],t,.4,.85,p,.35)
    glocke(m,12.1,.55,.62); tone(m,X,12.1,-4,.35,0,1); tone(m,HP,12.1,-4,.3,0,1)
    m.out('kippstadt-kippen',room=2.8,cut=((1.7,.1,.05),))

def bahn():
    m=Mix(13)
    for t,v in ((.15,.35),(.4,.35),(1.25,.5),(1.5,.5),(2.35,.75),(2.55,.75),(2.95,.95),(3.12,.95)): klingel(m,t,v,(.7 if t<2 else .4))
    # rollt an, stürzt die Wand herunter, vorbei, wieder hinauf
    m.bed('minecart/base',[(0,0),(.5,.12),(1.6,.35),(2.8,.9),(3.5,1.45),(3.9,1.0),(4.6,.6),(6,.35),(8,.22),(10,.08),(10.6,0),(13,0)],p=.95,pan=0,wet=.2)
    m.bed('minecart/inside',[(0,0),(2,.1),(3.4,.8),(4,.5),(5,.12),(6,0),(13,0)],p=.7,wet=.2)
    for i,t in enumerate(np.concatenate([1.2+2.1*np.linspace(0,1,9)**.7,3.95+np.cumsum(np.linspace(.17,.42,16))])): m.c('block/copper/step%d'%(1+i%6),t,.3 if t<3.9 else .26,.7,.5 if t<3 else -.5,.35); m.c('block/copper/step%d'%(1+(i+2)%6),t+.07,.22,.75,.5 if t<3 else -.5,.35)
    # rauscht durch die Kisten
    m.hit('entity/wind_charge/wind_burst2',3.32,.8,.7,(.6,-.8),.3); m.hit('mob/breeze/slide2',3.3,.5,.7,(.7,-.7),.3)
    for i,(t,p) in enumerate(((3.32,.4),(3.38,.2),(3.44,.1),(3.5,-.1),(3.56,-.3),(3.62,-.4))): m.hit('dig/wood%d'%(1+i%4),t,1.0,.6+.05*i,p,.4); m.hit('block/barrel/open%d'%(1+i%2),t,.5,.7+.06*i,p,.3); m.hit('random/break',t+.03,.35,.7+.05*i,p,.4)
    for i in range(8): m.c('dig/wood%d'%(1+i%4),4.35+i*.13+.03*(i%3),.3-.02*i,.85+.05*(i%4),(-1)**i*.6,.35)
    # Sprung aufs Dach
    m.c('entity/player/attack/sweep3',3.1,.45,.8,(.2,-.3),.3); m.hit('damage/fallbig',3.96,.7,.8,-.4,.35); m.hit('block/copper/break2',3.97,.6,.7,-.4,.4)
    # die Weise steigt mit der Bahn nach oben und dreht sich dort um
    for i,n in enumerate(UNTEN+[8,10]): tone(m,X,4.5+i*.36,n,.34,-.5+.08*i,.9)
    for i,n in enumerate(OBEN[:4]): tone(m,X,7.4+i*.36,n,.28,.2,1.3)
    # Absprung oben, freier Fall, Landung; Bahn bremst an der Haltestelle
    m.c('entity/player/attack/sweep1',8.6,.45,.8,0,.4); m.c('item/elytra/elytra_loop',8.65,.6,(.7,1.4),0,.25,ln=1.95,fi=.8,fo=.05)
    m.c('block/grindstone/grindstone2',9.4,.16,(1.1,.7),.5,.6,hp=900); m.hit('damage/fallbig',10.6,.8,.8,-.2,.35); m.hit('dig/stone2',10.6,.7,.7,-.2,.35)
    m.c('tile/piston/in',10.65,.25,1.2,.5,.6); klingel(m,10.9,.35,.5); klingel(m,11.1,.35,.5); tone(m,X,11.1,8,.3,0,1); tone(m,HP,11.1,-4,.3,0,1)
    m.out('kippstadt-strassenbahn',room=2.2,cut=())
for f in (intro,schleife,kippen,bahn): f()
