from mixlib import *
U='note/guitar'; XY='note/iron_xylophone'
AZ='block/azalea_leaves/break%d'; CH='block/cherry_leaves/break%d'; HR='block/hanging_roots/break%d'; MR='block/mangrove_roots/break%d'; TR='block/creaking_heart/hurt/trail%d'
DB='block/deadbush/sandblock_version/'; GW='block/dry_grass/wind%d'; FB='block/firefly_bush/firefly_bush%d'; HN='item/goat_horn/call%d'
r=np.random.RandomState(41)
MO=[0,7,9,14,12,7,9,4]                 # Motiv: steigt wie ein Ast, fällt wie ein Blatt
def horn(m,t,v,p=.8,pan=-.35):          # Ruf des Hirsches
    m.c(HN%1,t,v,p,pan,.9); m.c(HN%1,t+.04,v*.45,p*1.5,pan+.2,1)
def stamp(m,t,v=1): m.hit('item/mace/smash_ground2',t,.95*v,.72,-.2,.5); m.hit('block/moss/break2',t,.7*v,.6); m.hit('block/amethyst/resonate2',t+.02,.5*v,.75,-.2,1)

def intro():
    m=Mix(16.2); S=2.15; K=6.92
    m.bed('ambient/nether/soulsand_valley/wind2',[(0,.35),(1.9,.45),(2.15,.12),(3,.3),(6.4,.8),(6.75,.05),(7,.3),(10,.16),(16.2,.12)],p=.7,lp=1900)
    # Samen: einzelne Glastöne sinken mit ihm herab
    for t,n in ((.25,19),(.62,16),(1.0,14),(1.32,12),(1.6,9),(1.84,7),(2.02,4)): tone(m,I,t,n-12 if n>12 else n,.26,np.sin(t*4)*.4,1.2)
    m.to('block/amethyst/shimmer',S,.35,1.3)
    m.hit('block/moss/break1',S,.95,.55,wet=.6); m.hit('item/mace/smash_ground1',S,.7,.6,wet=.8); m.hit('block/amethyst/resonate1',S+.01,.75,.6,wet=1.2); tone(m,B,S,0,.4,0,1.3); tone(m,H,S,-12,.55,0,1)
    for i in range(5): m.c('block/hanging_roots/step%d'%(i%6+1),2.45+i*.12,.3+.05*i,.9+.05*i,(-1)**i*.3,.4)
    # Wachsen: Holz streckt sich, Wurzeln greifen, immer schneller
    m.c(TR%2,3.0,.85,.62,(-.5,.4),.4); m.c(TR%3,4.35,.9,.75,(.5,-.4),.4); m.c(TR%4,5.4,1.0,.9,(-.3,.5),.4); m.c('block/creaking_heart/idle/creaking_heart_idle4',3.1,.6,.55,.3,.5)
    t=3.0; i=0
    while t<6.62:
        u=(t-3)/3.62; m.c((HR if i%3 else MR)%(i%4+1),t,.36+.3*u,.62+.5*u,r.uniform(-.8,.8),.3); m.c('dig/wood%d'%(i%4+1),t+.03,.2+.25*u,.55+.4*u,r.uniform(-.6,.6),.3); t+=.27-.17*u; i+=1
    sc=[0,2,4,7,9]
    for i,t in enumerate(3.0+3.6*np.linspace(0,1,34)**.8): q=i%5+5*(i//5); tone(m,(H,U,F,I)[min(3,int((t-3)/.95))],t,min(12,-12+[0,2,4,7,9][i%5]+12*(i//5)-7*(i//5)),.26+.007*i,np.sin(i*.9)*.7,.7)
    # vier Jahreszeiten im Vorbeiflug
    for k in range(4): m.c(CH%(k+1),3.1+k*.13,.4,1.1,(-.6,.6)[k%2],.4)
    m.c('mob/parrot/idle1',3.55,.3,1.2,.5,.6); m.c('mob/bee/loop1',4.15,.32,1,(-.9,.7),.2); m.c(DB+'crickets',4.1,.5,1.1,.3,.2,ln=1.0,fo=.3)
    m.c(DB+'leaves',5.05,.8,1.1,(-.8,.8),.3,ln=1.1,fo=.3); m.c(GW%1,5.0,.7,1.1,(.8,-.6),.3)
    m.c('entity/wind_charge/wind_burst1',5.92,.5,.7,(-.7,.7),.5); 
    for k,n in enumerate((12,9,7,4)): tone(m,I,5.98+k*.1,n,.34,(-1)**k*.5,1.2)
    m.to('mob/breeze/wind_burst1',K-.12,.75,.8); m.to('block/amethyst/shimmer',K-.12,.7,1.1); m.to('block/beacon/activate',K-.12,.5,1.2)
    # Die Krone springt auf
    m.hit('item/mace/smash_air1',K,1.25,.62,wet=.5); m.hit('mob/breeze/wind_burst1',K,1.05,.6,(-.5,.5),.4); m.hit('fireworks/largeblast1',K,.85,.6,wet=.7); m.hit('item/mace/smash_ground_heavy',K,.8,.8,wet=.4)
    for k in range(16): m.c((AZ if k%2 else CH)%(k%5+1),K+.015+k*.045,.8-.03*k,.65+.05*(k%7),r.uniform(-1,1),.4)
    m.c(DB+'leaves',K+.1,1.0,.9,(-.6,.6),.4,ln=2.4,fo=1.4)
    for k,n in enumerate((-12,-5,0,4,7,12)): tone(m,H,K+k*.02,n,.6,(-1)**k*.12*k,1); tone(m,B,K+k*.02,n,.32,-(-1)**k*.12*k,1.1)
    m.put(sus(F,-12,2.6,.05,1.6,.004),K,.5,0,.9); m.put(sus(F,-5,2.6,.08,1.6,.004),K,.4,.3,.9)
    # Blätter setzen den Namen von links nach rechts
    for i in range(18):
        t=7.42+i*.062; p=-.8+1.6*i/17; m.c('block/azalea_leaves/step%d'%(i%5+1),t,.42,1+.03*(i%5),p,.35); 
        if i%2==0: tone(m,(H,U,F,I)[min(3,i//5)],t+.3,[0,2,4,7,9,12,9,12,12][i//2]-(0 if i<14 else 0),.34,p,.8)
    T=8.92; m.hit('block/cherry_wood/break2',T,.7,.7,wet=.5); m.hit('item/mace/smash_ground1',T,.5,.8,wet=.5)
    for k,n in enumerate((-12,-5,0,4,7,12)): tone(m,H,T+k*.035,n,.45,(-1)**k*.15*k,1); tone(m,I,T+k*.035,n,.28,-(-1)**k*.15*k,1.2)
    # Ankommen: Hirschruf, Motiv auf der Flöte
    horn(m,9.75,.55,.8); m.bed('liquid/water',[(0,0),(8,0),(10,.16),(16.2,.14)],p=.9,pan=-.6); m.bed(DB+'crickets',[(0,0),(9.6,0),(11.5,.2),(16.2,.2)],p=1,pan=.4,wet=.2)
    for i,n in enumerate(MO): tone(m,F,10.9+i*.36+(.18 if i%2 else 0),n if n<=12 else 12,.36,.25,1)
    for t,n in ((10.9,-12),(12.34,-7),(13.78,-5)): tone(m,U,t,n,.4,-.3,.7)
    m.c('mob/parrot/idle2',12.2,.2,1.25,.7,.7); m.out('weltenbaum-intro',3.0,cut=((K,.07,.12),))

def loop():
    m=Mix(24,True)
    m.bed(DB+'crickets',.3,pan=.4,wet=.2); m.bed('liquid/water',.2,p=.9,pan=-.6); m.bed('ambient/nether/soulsand_valley/wind2',.28,p=.7,lp=1500); m.bed(DB+'leaves',[(0,.1),(11,.12),(14,.42),(17,.32),(19,.1),(24,.1)],p=.9,pan=.2)
    # acht Takte, alle zwei Takte eine Jahreszeit mit eigenem Instrument
    BA=[0,-7,-5,-3,-3,-8,-7,-5]; C=[[0,4,7],[5,9,12],[2,7,11],[4,9,12],[0,4,9],[-1,4,7],[0,5,9],[2,7,11]]; IN=[H,H,U,U,F,F,I,I]
    ME=[[(0,7),(1.5,9),(2.25,12)],[(0,9),(1.5,5)],[(0,7),(.75,9),(1.5,11),(2.25,7)],[(0,12),(1.5,9)],[(0,9),(1.5,7),(2.25,4)],[(0,4),(1.5,-1)],[(0,5),(1.5,9),(2.25,12)],[(0,11),(1.5,7)]]
    for b in range(8):
        t=b*3; q=BA[b]; tone(m,U,t,q-5 if q>-7 else q,.55,-.2,.7); tone(m,'note/bass',t,q+12 if q<-3 else q,.28,0,.3)
        for i in range(4): tone(m,H if IN[b]!=H else U,t+.375+i*.75,C[b][[0,2,1,2][i]]-(12 if C[b][[0,2,1,2][i]]>7 else 0),.23,(-1)**i*.45,.8)
        for d,n in ME[b]: tone(m,IN[b],t+d,n,.42 if IN[b]!=I else .36,.15,1.1)
    for t,k,p in ((2.3,1,.6),(5.1,3,-.5),(8.2,2,.8)): m.c('mob/parrot/idle%d'%k,t,.26,1.2,p,.8)
    m.c('mob/bee/loop1',7.0,.2,1,(-.9,.6),.2); 
    for t in (6.4,9.7,10.9): m.c(FB%(int(t)%11+1),t,.14,1,r.uniform(-.7,.7),.4)
    for t in (12.6,15.4): m.c(GW%(int(t)%8+1),t,.55,1,(-.8,.8),.3)
    for t in (18.4,20.9,23.1): m.c('block/powder_snow/step%d'%(int(t)%9+1),t,.3,.8,r.uniform(-.6,.6),.4)
    m.c('block/creaking_heart/idle/creaking_heart_idle1',4.2,.3,.6,-.3,.7); m.c('block/creaking_heart/idle/creaking_heart_idle3',16.6,.18,.6,.4,.7); m.c(HN%1,21.4,.2,.7,-.5,1.6,lp=1800)
    for t in (1.1,1.6,13.1,13.6): m.c('block/chain/step%d'%(int(t)%6+1),t,.16,.9,.6,.5)
    m.out('weltenbaum-loop',2.8,rms=.1)

def jahre():
    m=Mix(13.5)
    horn(m,.05,.75,.85); m.to('block/amethyst/shimmer',.93,.45,1.2)
    # Aufstampfen und Frühling: Blüten heilen
    stamp(m,.95)
    for k in range(9): m.c(CH%(k%5+1),1.0+k*.11,.55-.03*k,1+.04*(k%4),r.uniform(-.8,.8),.4)
    for i,n in enumerate((0,4,7,9,12)): tone(m,H,1.1+i*.12,n,.42,-.5+i*.25,.9)
    for i,t in enumerate((1.95,2.3,2.7,3.05)): m.c('random/orb',t,.26,.9+.12*i,(-1)**i*.4,.6); tone(m,B,t,[4,7,9,12][i],.3,(-1)**i*.4,1)
    m.c('mob/parrot/idle1',2.5,.28,1.2,.6,.6)
    # Sommer: alle rennen
    stamp(m,3.5,.85); m.bed(DB+'crickets',[(0,0),(3.5,0),(3.9,.7),(5.8,.7),(6.1,0),(13.5,0)],p=1.15); m.c('mob/bee/loop2',3.8,.35,1.05,(-.9,.9),.2)
    for i in range(15): tone(m,U,3.62+i*.155,[0,7,4,9,7,12,9,4][i%8],.36+.01*i,np.sin(i)*.5,.5); m.c('step/grass%d'%(i%6+1),3.7+i*.155,.5,1.15,np.sin(i*.8)*.8,.15); m.c('step/wood%d'%(i%6+1),3.77+i*.155,.32,1.2,np.sin(i*.8+2)*.8,.15)
    m.c('entity/wind_charge/wind_burst2',3.75,.45,1.3,(-.6,.6),.3)
    # Herbst: Böen aus Laub schieben
    stamp(m,6.0,.95); m.bed(DB+'howlingwind1',[(0,0),(6,0),(6.9,1.0),(8.1,1.0),(8.5,0),(13.5,0)],p=1.05,wet=.2)
    m.c(DB+'leaves',6.05,1.0,1,(-.8,.8),.3,ln=2.5,fo=.5); m.hit('mob/breeze/wind_burst1',6.8,1.0,.75,(-1,1),.3); m.hit('mob/breeze/wind_burst2',7.45,.8,.8,(-1,1),.3); m.c(GW%2,6.5,.8,1,(-.8,.8),.3)
    for t in (6.85,7.05,7.3,7.5,7.8): m.c('step/gravel%d'%(int(t*10)%4+1),t,.45,.8,(-.4,.6),.2)
    for i,n in enumerate((9,7,4,0,-3)): tone(m,F,6.15+i*.42,n,.4,.3,1)
    # Winter: alles friert zu, Ausrutschen
    stamp(m,8.5,.9); m.hit('random/glass2',8.52,.55,.6,wet=.6); 
    for i in range(9): m.c('random/glass%d'%(i%3+1),8.65+i*.085,.22,1.5+.06*i,r.uniform(-.8,.8),.6)
    for i,n in enumerate((12,7,4,0)): tone(m,I,8.62+i*.2,n,.42,(-1)**i*.5,1.3)
    m.bed('ambient/nether/soulsand_valley/wind3',[(0,0),(8.5,0),(9,.5),(10.6,.5),(11.4,0),(13.5,0)],p=1,lp=2600)
    m.hit('dig/snow2',9.2,.7,.8,.2); m.hit('entity/player/hurt/fall/fallsmall' if 'minecraft/sounds/entity/player/hurt/fall/fallsmall.ogg' in O else 'damage/fallsmall',9.22,.55,1,.2,.3); m.c('block/honeyblock/slide1',9.15,.5,1.5,(-.4,.4),.3,hp=900); m.hit('dig/snow3',9.32,.6,.9,-.4)
    # alle vier wieder vereint
    stamp(m,10.9,.7)
    for i,(k,n) in enumerate(((H,-12),(U,-5),(F,0),(H,4),(U,7),(I,12))): tone(m,k,10.92+i*.09,n,.5,(-1)**i*.13*i,1.1)
    m.out('weltenbaum-jahreszeiten',2.6)

def wurzeln():
    m=Mix(12.5); K=2.0
    m.bed('minecart/inside',[(0,0),(.25,.35),(1.7,1.1),(1.9,.12),(2.1,.9),(3.6,.2),(5,0),(8.5,0),(8.9,.6),(10,.4),(10.8,0),(12.5,0)],p=.42,lp=900,wet=.15)
    for i,t in enumerate((.3,.62,.9,1.14,1.35,1.53,1.68,1.8)): m.c('block/dripstone/break%d'%(i%5+1),t,.4+.06*i,.6,r.uniform(-.7,.7),.4); m.c('dig/gravel%d'%(i%4+1),t+.03,.35+.05*i,.7,r.uniform(-.7,.7),.3)
    m.c(TR%5,.5,.7,.6,-.4,.4); m.to(TR%2,K-.08,.7,.8); m.to('mob/breeze/wind_burst1',K-.08,.5,.7)
    # Durchbruch: vier Wurzeln kurz nacheinander
    for i,p in enumerate((-.6,.5,-.8,.8)):
        t=K+i*.13; m.hit('item/mace/smash_ground%d'%(i+1),t,1.15 if not i else .7,.62+.04*i,p,.35); m.hit(MR%(i+1),t,1.0,.5+.05*i,p,.3); m.hit(HR%(i+1),t+.05,.9,.55,p,.3); m.c('dig/wood%d'%(i+1),t+.09,.9,.5,p,.3); m.c(TR%[2,3,4,1][i],t+.05,.85,.8+.08*i,(p,p*.3),.35,ln=1.9,fo=.7)
    m.hit('mob/zombie/woodbreak',K,.55,.6,wet=.5); m.hit('random/explode4',K,.5,.6,wet=.4)
    for k,(n,v) in enumerate(((-12,.6),(-9,.5),(0,.5),(3,.45))): tone(m,'note/didgeridoo',K+k*.03,n,v,0,.6); tone(m,U,K+k*.03,n,v,.2,.8)
    # zwei Kämpfer fliegen hoch und landen oben auf dem Bogen
    m.c('entity/wind_charge/wind_burst1',K+.12,.7,1.0,(-.6,-.1),.3); m.c('entity/wind_charge/wind_burst2',K+.24,.6,1.1,(.6,.2),.3)
    for i in range(9): m.c('dig/grass%d'%(i%4+1),2.7+i*.13+r.uniform(0,.05),.5-.03*i,.7,r.uniform(-.8,.8),.3)
    for t,p in ((3.87,-.2),(3.97,.25)): m.hit('step/wood%d'%(1 if p<0 else 3),t,.9,.8,p,.4); m.c('block/cherry_wood/break1',t,.5,.8,p,.4)
    # die neue Arena steht: Motiv in Holz und Tiefe
    for i,n in enumerate((-12,-5,-3,2,0,-5)): tone(m,'note/xylobone' if i%2 else U,4.5+i*.42,n,.45,(-1)**i*.35,.9); 
    for t,n in ((4.5,-12),(5.76,-3),(7.0,-5)): m.put(sus(F,n,1.3,.15,.6,.004),t,.32,.1,.9)
    m.c('block/creaking_heart/idle/creaking_heart_idle2',4.9,.55,.7,(-.4,.4),.6)
    # Rückzug
    m.c(TR%7,8.65,.9,.8,-.5,.4); m.c(TR%6,8.85,.9,.75,.5,.4); m.to(TR%3,10.45,.8,.9)
    for i in range(10): m.c((HR if i%2 else MR)%(i%4+1),8.7+i*.17,.55-.03*i,.8-.02*i,r.uniform(-.8,.8),.3)
    for t in (9.32,9.38): m.hit('step/wood2',t,.7,.8,.2 if t<9.35 else -.2,.3)
    m.hit('block/moss/break1',10.5,.8,.5,wet=.5); m.hit('item/mace/smash_ground1',10.5,.35,.6,wet=.5); tone(m,H,10.55,-12,.5,0,1); tone(m,H,10.62,-5,.4,.2,1); tone(m,H,10.69,0,.4,-.2,1)
    m.out('weltenbaum-wurzeln',2.4,cut=((K,.12,.09),))

if __name__=='__main__':
    for n in sys.argv[1:] or ('intro','loop','jahre','wurzeln'): globals()[n]()
