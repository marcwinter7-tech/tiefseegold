from mixlib import *
N='albtraum-jahrmarkt'; K=-2                                  # Grundton e; alles in Halbtönen darüber
X='note/xylobone'; Z='note/iron_xylophone'; BA='note/bass'; BJ='note/banjo'; TR='note/trumpet_weathered'
E='entity/player/attack/'; SW='mob/breeze/wind_burst'
# Eigener Walzer: wackelt chromatisch um Quinte und Septime, Takt 11 rutscht einen Halbton zu hoch
MEL=[[(0,7,1),(1,6,1),(2,7,1)],[(0,12,2),(2,7,1)],[(0,8,1),(1,7,1),(2,8,1)],[(0,11,2),(2,5,1)],[(0,5,1),(1,4,1),(2,5,1)],[(0,8,2),(2,2,1)],[(0,3,1),(1,2,1),(2,3,1)],[(0,7,2.6)],
     [(0,8,1),(1,7,1),(2,8,1)],[(0,12,2),(2,7,1)],[(0,13,2),(2,8,1)],[(0,11,1),(1,8,1),(2,5,1)],[(0,3,.9),(1,7,.9),(2,12,.9)],[(0,11,.9),(1,8,.9),(2,2,.9)],[(0,0,2.4)],[]]
CH=['i','i','V','V','V','V','i','i','iv','i','N','V','i','V','i','i']; TRI=dict(i=(0,3,7),V=(-1,5,8),iv=(0,5,8),N=(1,5,8)); BS=dict(i=0,V=-5,iv=5,N=1)
def orgel(m,t,s,d,v=.3,pan=0,wet=.4):
    # Drehorgel: zwei leicht verstimmte Pfeifen und ein Anblasgeräusch
    s=s+K; m.put(sus(F,s,d,.025,.06,.004),t,v,pan-.12,wet); m.put(sus(F,s+.13,d,.03,.06,.006),t+.008,v*.55,pan+.2,wet); m.c(F,t,v*.35,st(s),pan,wet,ln=.12)
def walzer(m,t0,bars,beat,v=1,mel=True,voll=lambda b:1.):
    for j,b in enumerate(bars):
        T=t0+j*3*beat; c=CH[b]; g=v*voll(b)
        m.c(BA,T,.5*g,st(BS[c]+K+(12 if BS[c]<-4 else 0)),-.1,.25); m.c('note/bd',T,.25*g,.9,0,.2)
        for q in (1,2):
            for i,n in enumerate(TRI[c]): m.c(BJ if i==1 else H,T+q*beat+i*.006,.2*g,st(n+K),.35-.25*i,.35)
            m.c('note/hat',T+q*beat,.1*g,.8,.4,.3)
        if mel:
            for q,n,d in MEL[b]: orgel(m,T+q*beat,n,d*beat*.86,.32*g,-.1); m.c(Z,T+q*beat,.2*g,st(n+K),.35,.5)
def lache(m,t,v=1,n=7,p0=.62,pan=0,gap=.17):
    # Der Clown lacht: Illager-Jubel, tief gestimmt, in kurzen Stößen
    for i in range(n): m.c('mob/pillager/celebrate%d'%(i%4+1),t+i*gap,v*(1-.055*i),p0*(1.12-.035*i),pan+.12*(-1)**i,.7,ln=.2,fo=.07)
    m.c('mob/evocation_illager/celebrate',t+.02,v*.7,p0*.85,pan,.8)

def intro():
    m=Mix(17.6); T=10.7; W=3.7
    m.bed('block/deadbush/sandblock_version/howlingwind1',[(0,.35),(2.9,.5),(3.25,.12),(5.6,.25),(6.1,.7),(7.5,1),(9,.8),(10.4,1),(10.7,.15),(13,.12),(17.6,.1)],p=.9,lp=2400)
    m.bed('ambient/nether/soulsand_valley/ambience',[(0,.45),(3.0,.4),(3.3,.12),(4.4,.2),(5.6,0),(17.6,0)],p=.7,lp=700)
    # Kettenzug: Klick, Klick, Klick ... wird langsamer
    t=.18; i=0
    while t<3.12:
        g=.235+.055*sstep(1.6,3.4,t); m.c('random/wood_click',t,.8,.72 if i%2 else .8,(-1)**i*.12,.3); m.c('block/chain/step%d'%(i%6+1),t+.012,.42,.8,(-1)**i*.2,.3,ln=.25); m.c('block/iron_trapdoor/close%d'%(i%4+1),t+.004,.22,1.35,0,.25,ln=.12); t+=g; i+=1
    m.bed('minecart/base',[(0,.13),(3,.1),(3.4,0),(5.7,0),(6.2,.5),(7.4,.9),(9.1,.8),(10.5,1),(10.69,0),(17.6,0)],p=1.0,wet=.15)
    m.c('block/wooden_trapdoor/open2',3.16,.2,.6,wet=.6); m.c('ambient/cave/cave13',.9,.3,.75,.6,.8)
    # eine Glühbirne
    m.hit('block/copper_bulb/toggle',W,.7,1.1,.1,.6); m.c(B,W+.01,.35,st(K+7),.1,1.1); m.c('block/froglight/step2',W,.3,1.4,.1,.6)
    # Wellen: Hauptschalter knallen, je Welle ein Akkord mehr, die Orgel holt Luft
    for j,(t,p) in enumerate(((4.3,-.5),(4.7,.4),(5.1,-.2),(5.5,.3))):
        m.hit('block/copper_bulb/toggle',t,.8,.7+.05*j,p,.5); m.c('block/iron_trapdoor/open%d'%(j+1),t,.7,.6,p,.5); m.c('tile/piston/out',t,.4,.6,p,.4)
        for q,n in enumerate((0,3,7)[:j+1] if j<3 else (0,3,7,12)): m.c(G,t+.04+q*.03,.28,st(n+K),p+.2*q,.8)
        for q in range(5): m.c('block/copper_bulb/toggle',t+.05+q*.045,.22,1.3+.1*q,-p+.25*q*np.sign(p),.5)
    for n,v in ((0,.36),(3,.28),(7,.3)):      # Orgel leiert an: Tonhöhe zieht hoch
        x=sus(F,n+K,1.7,.25,.1,.004); L=len(x); r=np.linspace(.45,1.0,L)**.8; pos=np.cumsum(r); x=np.interp(pos[pos<L-1],np.arange(L),x); m.put(env(x,.3,.08),4.35,v,.25*(n-3)/4,.6)
    # Sturz, Looping
    m.c('item/elytra/elytra_loop',5.95,.8,(.7,1.5),0,.2,ln=4.7,fi=.8,fo=.15); m.hit('item/trident/riptide2',6.15,.75,(.8,1.15),(-.4,.4),.35)
    m.c('mob/ghast/affectionate_scream',6.25,.32,1.35,-.5,.8); m.c('mob/ghast/affectionate_scream',6.55,.25,1.6,.6,.8)
    m.c(SW+'1',7.5,.8,(.8,1.15),(-.9,.9),.35); m.c(SW+'2',8.3,.75,(1.15,.75),(.9,-.9),.35); m.c('item/trident/riptide1',8.75,.5,1.0,(-.3,.5),.3)
    for i in range(12): m.c('block/chain/step%d'%(i%6+1),6.3+i*.36,.25,1.2,(-1)**i*.4,.2,ln=.2)
    sc=[0,3,7,11,12,15,18,19]
    for i in range(26): m.c(X,7.5+i*.121,.22+.006*i,st(K-7+sc[i%8]*.7+i*.35),np.sin(i*.9)*.7,.5)
    # Mund geht auf, Lachen, Knall
    m.c('block/iron_door/open1',9.15,.7,.5,0,.6); m.c('mob/ravager/roar1',9.2,.55,(.55,.8),0,.6); m.c('block/wooden_trapdoor/open1',9.3,.6,.5,0,.5); lache(m,9.35,.75,7,.55,0,.17)
    m.to(SW+'1',T,.8,.8); m.to('item/trident/riptide3',T,.6,.9)
    m.hit('item/mace/smash_ground_heavy',T,1.35,.8,wet=.5); m.hit('random/explode4',T,.75,.7); m.hit('block/iron_door/close1',T,1,.5,wet=.6); m.hit('fireworks/largeblast1',T,.9,.85,wet=.5); m.hit(E+'crit1',T,.5,.7)
    m.c('fireworks/twinkle1',T+.25,.6,1,(-.6,.6),.6); m.c('block/bell/bell_use01',T,.8,.75,wet=.7)
    for q,n in enumerate((-12,0,7,8,12)): m.c(G,T+.02+q*.012,.4,st(np.clip(n+K,-12,12)),(-1)**q*.15*q,.9)
    # Namenszug rollt an wie ein Zug, Orgel spielt los
    for i in range(16): t=10.95+i*.082; m.c('random/wood_click',t,.3,.9+.03*i,.9-i*.115,.3); m.c(X,t,.3,st(K+[0,3,7,12][i%4]-(5 if i<8 else 0)),.9-i*.115,.5)
    m.hit('block/copper_bulb/toggle',12.35,.6,.9,wet=.5); m.hit(B,12.35,.5,st(K+12),0,1); m.hit(B,12.35,.4,st(K+7),.3,1)
    walzer(m,11.3,[0,1,10,11],.46,.95); lache(m,11.55,.42,6,.6,.1,.19)
    for q,n in enumerate((0,3,7,12)): orgel(m,11.3+12*.46,n,.7,.2,.2*q-.3)
    m.out(N+'-intro',2.2,cut=((T,.08,.12),))

def loop():
    m=Mix(24,True); m.bed('ambient/nether/soulsand_valley/ambience',.22,p=.8,lp=900); m.bed('block/deadbush/sandblock_version/howlingwind1',.13,p=.85,lp=1800)
    walzer(m,0,range(16),.5,.8,voll=lambda b:1. if b<8 else .78)
    for j in (8,9,10,11):                                     # Spieluhr obenauf
        for q in range(6): m.c(Z,j*1.5+q*.25,.13,st(min(12,TRI[CH[j]][[0,1,2,1,2,1][q]]+12+K)),.6*np.sin(q+j),.7)
    for q in range(5): m.c(X,22.6+q*.12,.26,st(K+[12,8,7,3,0][q]),-.5+.2*q,.5)
    m.c('note/cow_bell',22.5,.2,.9,.3,.5); m.c('note/cow_bell',23.25,.2,.8,-.3,.5)
    # Der Zug fährt vorbei, jemand lacht weit weg, der Lukas klingelt
    m.c('minecart/base',5.2,.3,(1.0,1.3),(-1,.2),.4,fi=.7,fo=.6); m.c('item/elytra/elytra_loop',5.6,.28,(.9,1.2),(-.8,.9),.4,ln=2.6,fi=.9,fo=.9); m.c('minecart/base',16.4,.24,(1.2,.95),(.9,-.7),.4,fi=.7,fo=.6); m.c('mob/ghast/affectionate_scream',6.6,.1,1.5,.5,1.2)
    lache(m,13.4,.13,5,.72,-.6,.18); m.c('block/bell/bell_use01',9.7,.2,1.5,-.6,.8); m.c('block/bell/bell_use01',20.2,.16,1.5,-.6,.8); m.c('block/copper_bulb/toggle',11.2,.25,.8,.7,.6); m.c('mob/bat/idle2',18.3,.08,1,.8,.9); m.c('mob/bat/takeoff',2.3,.08,1.1,-.8,.9)
    m.out(N+'-loop',2.2,rms=.1)

KL=[2.864,2.934,2.982,3.022,3.058,3.09,3.12,3.15,3.18,3.212,3.242,3.272,3.304,3.336,3.368,3.402,3.434,3.468,3.502,3.538,3.572,3.608,3.646,3.682,3.72,3.76,3.798,3.838,3.88,3.922,3.964,4.008,4.052,4.098,4.144,4.192,4.242,4.292,4.344,4.398,4.454,4.512,4.57,4.632,4.696,4.764,4.834,4.908,4.986,5.068,5.156,5.25,5.352,5.464,5.588,5.728,5.896,6.102,6.392]
def rad():
    m=Mix(13.9); S=7.4
    # Klappe, Rad fährt hoch
    m.hit('block/copper_bulb/toggle',.12,.5,.6,wet=.5); m.hit('tile/piston/out',.28,.9,.6,-.2,.4); m.c('block/wooden_trapdoor/open3',.3,.8,.6,.2,.4); m.c('block/barrel/open1' if 'minecraft/sounds/block/barrel/open1.ogg' in O else 'block/chest/open',.5,.6,.6,0,.4)
    m.c('minecart/inside',.9,.7,(.5,.9),0,.25,ln=1.6,fi=.2,fo=.1)
    for i in range(9): m.c('block/chain/step%d'%(i%6+1),1.0+i*.16,.4,.75+.03*i,(-1)**i*.35,.3); m.c('tile/piston/in',1.0+i*.16,.22,.6+.05*i,0,.3)
    m.hit('block/iron_door/close2',2.45,.9,.6,wet=.5); m.hit('item/mace/smash_ground1',2.45,.5,.8,wet=.4); m.c('block/bell/bell_use01',2.5,.45,1.0,wet=.7)
    # Klackern genau wie die Stifte vorbeilaufen
    m.c(E+'sweep3',2.7,.7,.7,(-.5,.5),.3)
    for i,t in enumerate(KL):
        v=.42+.5*(i/len(KL))**2; m.c('random/wood_click',t,v,1.15-.25*i/len(KL),.12*(-1)**i,.3); m.c('note/hat',t,v*.5,.9,-.1,.3); 
        if i>44: m.c('block/bamboo_wood/break%d'%(i%5+1),t,.25,1.4,0,.3,ln=.1)
    # Trommelwirbel und Orgel ziehen die Spannung hoch
    for t in np.arange(3,7.28,.052): m.c('note/snare',t,.05+.2*((t-3)/4.3)**2,1+rnd.uniform(-.03,.03),rnd.uniform(-.2,.2),.35)
    for j,(t,ns) in enumerate(((3,(0,3)),(4,(1,5)),(5,(2,5,8)),(6,(2,5,8,11)))):
        for n in ns: orgel(m,t,n,.95 if j<3 else 1.3,.17+.02*j,.1*(n-4))
    # Treffer: Feder
    m.hit(B,S,.9,st(K+12),0,1); m.hit(B,S,.7,st(K+7),.3,1); m.hit('block/bell/bell_use01',S,.8,1.3,wet=.7); m.hit('fireworks/blast1',S,.8,1.1,wet=.5); m.c('fireworks/twinkle1',S+.2,.55,1.1,(-.5,.5),.6); m.c('random/levelup',S+.05,.35,1.05,wet=.6)
    for i,n in enumerate((0,4,7,12,7,12)): orgel(m,S+.06+i*.11,n,.14 if i<5 else .7,.3,-.4+.15*i); m.c(I,S+.06+i*.11,.3,st(n+K),.4-.15*i,.9)
    m.c('mob/enderdragon/wings2',S+.5,.5,1.4,(-.6,.6),.5); lache(m,7.95,.45,6,.62,-.3,.17)
    # Doppelsprünge: Absprung, Windstoß beim zweiten Sprung, Schwerter in der Luft, Landung
    for q in (0,1):
        for i in range(4):
            a=8.35+q*1.62+(i%2)*.12+(i>>1)*.3; p=(-.45,-.25,.35,.5)[i]; c=1+.08*i
            m.c('block/wood_click' if 0 else E+'weak1',a,.35,1.1*c,p,.3); m.hit('entity/wind_charge/wind_burst%d'%(i%3+1),a+.43,.65,1.15*c,p,.4); m.c(I,a+.43,.35,st(K+[0,4,7,12][i]),p,.9); m.c('random/wood_click',a+1.4,.35,.6,p,.3); m.c('block/bamboo_wood/break2',a+1.4,.2,.7,p,.3)
            if i%2: m.c(E+'sweep%d'%(i+q+1),a+.76,.7,1.05,p,.35); m.c(E+'crit%d'%(q+1),a+.84,.55,1,p,.35)
    # Rad versinkt
    m.c('minecart/inside',10.4,.55,(.9,.5),0,.25,ln=1.5,fi=.15,fo=.15)
    for i in range(7): m.c('block/chain/step%d'%(i%6+1),10.5+i*.19,.3,.95-.04*i,(-1)**i*.3,.3)
    m.hit('tile/piston/in',11.75,.6,.6,wet=.4); m.hit('block/wooden_trapdoor/close1',12.2,.8,.6,wet=.5); m.c('block/iron_trapdoor/close1',12.22,.4,.7,wet=.5)
    for n in (0,3,7): orgel(m,12.3,n,.5,.18,.1*(n-3))
    m.out(N+'-glueckrad',2.0)

def bahn():
    m=Mix(13.1); D=2.55; Q=lambda q:-1+2*clampf((q-2.55)/2.2)
    # Zug kommt durch den Looping
    m.bed('minecart/base',[(0,.1),(1,.35),(2.4,1),(2.56,0),(13.1,0)],p=1.15,pan=-.6,wet=.25); m.c(SW+'1',1.0,.7,(.9,1.2),(-.9,-.3),.4); m.c('item/elytra/elytra_loop',.3,.6,(.8,1.4),-.5,.3,ln=2.2,fi=.7,fo=.08)
    for t in (.35,.8,1.25): m.hit('block/bell/bell_use01',t,.5,1.45,-.4,.5)      # Warnglocke
    m.c('mob/ghast/affectionate_scream',1.7,.3,1.4,-.5,.8)
    # raus aus der Schiene
    m.hit('random/anvil_break',D,.9,.8,-.6,.5); m.hit('block/iron_door/open2',D,.9,.6,-.6,.4); m.hit('item/mace/smash_ground2',D,.8,.9,-.6,.4); m.c(E+'sweep4',D+.1,.6,.6,(-.7,-.4),.4)
    m.hit('item/mace/smash_ground_heavy',3.2,1.1,.9,-.5,.4); m.hit('block/deepslate/break1',3.2,.6,.6,-.5,.3); m.c('random/anvil_land',3.22,.3,.6,-.5,.5)
    # Schleifen über die Bretter, wandert von links nach rechts und nach hinten
    m.c('minecart/base',3.2,1.1,(1.5,1.75),(-.6,.6),.2,ln=1.9,fi=.05,fo=.3); m.c('minecart/base',4.7,.9,(1.7,1.4),(.6,.1),.3,ln=1.6,fi=.3,fo=.25)
    for t,p,q in ((3.25,.8,-.5),(3.95,.95,0),(4.65,.85,.6),(5.35,.75,.3)): m.c('block/grindstone/grindstone%d'%(1+int(t)%3),t,.62,p,q,.3)
    m.bed('fire/fire',[(0,0),(3.1,0),(3.3,.5),(6.2,.4),(6.6,0),(13.1,0)],p=1.5,hp=900,wet=.2)
    # Kisten fliegen
    for t,q in ((3.45,-.5),(3.82,-.05),(5.05,.45)):
        for i in range(4): m.c('block/%s/break%d'%('bamboo_wood' if i%2 else 'cherry_wood',i%4+1),t+i*.05,.65,.75+.12*i,q+.15*(i-1.5),.35)
        m.hit(E+'knockback2',t,.7,.7,q,.3)
    # Kämpfer: ausweichen, aufspringen, abspringen
    for t,q in ((3.42,-.1),(3.7,.35),(3.95,.5),(4.3,.2)): m.c(E+'sweep%d'%(1+int(t*10)%7),t,.45,1.25,q,.3)
    m.c('random/wood_click',4.72,.6,.6,0,.3); m.c('mob/horse/leather' if 'minecraft/sounds/mob/horse/leather.ogg' in O else 'block/chest/close1',4.74,.5,1,.3,.3); m.c('mob/pillager/celebrate3',4.95,.35,1.5,.5,.5)
    # Rampe, Flug, Mund
    m.hit('block/iron_door/open1',6.0,.6,.55,0,.6); m.c('block/wooden_trapdoor/close3',6.2,.8,.6,.1,.4); m.c(SW+'2',6.35,.9,(.9,1.25),(.2,-.1),.4); m.c('entity/wind_charge/wind_burst1',5.85,.45,1.1,.5,.4)
    m.hit('random/anvil_land',6.9,.35,.75,-.05,.5); m.c('minecart/base',6.9,.8,(1.2,.7),0,.6,ln=.7,fo=.4)
    m.hit('item/mace/smash_ground_heavy',7.55,1.0,.7,wet=.5); m.hit('block/iron_door/close1',7.55,1.1,.55,wet=.6); m.hit('mob/evocation_illager/fangs',7.53,1.0,.65,wet=.5)   # Zähne schnappen zu
    m.hit('random/burp',8.12,1.0,.55,wet=.6); m.hit('fireworks/blast1',8.2,.6,1.0,wet=.5); m.c('fireworks/twinkle1',8.4,.5,1,(-.5,.5),.6)
    lache(m,8.4,.9,9,.56,0,.19)
    for i,n in enumerate((12,11,8,7,3,2,0)): m.c(X,8.75+i*.13,.35,st(n+K),-.5+.16*i,.5); 
    m.c('minecart/base',8.9,.35,(1.2,1.1),(.8,.2),.4,ln=1.8,fi=.6,fo=.7)
    for q,n in enumerate((0,3,7,12)): orgel(m,9.75,n,.6,.24,.2*q-.3)
    for i in range(8): m.c('block/bamboo_wood/break%d'%(i%4+1),9.7+i*.09,.22,1.1+.03*i,(-1)**i*.5,.3)
    m.c('random/wood_click',10.4,.5,.6,wet=.4)
    m.out(N+'-geisterbahn',2.0,cut=((7.55,.2,.07),))
def sstep(a,b,v): t=min(1,max(0,(v-a)/(b-a))); return t*t*(3-2*t)
def clampf(v): return min(1,max(0,v))
for f in (intro,loop,rad,bahn): f(); print(f.__name__)
