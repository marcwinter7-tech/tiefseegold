from mixlib import *
# Neonfall: cis-phrygisch. Das Motiv FÄLLT (Quinte, Terz, kleine Sekunde, Grundton), der Bass läuft in Sechzehnteln gegen den Schlag.
N='neonfall'; K=-5
BI='note/bit'; Z='note/iron_xylophone'; BA='note/bass'; DI='note/didgeridoo'; TR='note/trumpet_oxidized'
E='entity/player/attack/'; TG='block/copper_bulb/toggle'; WB='entity/wind_charge/wind_burst'; TS='block/trial_spawner/'; AN='block/respawn_anchor/'
CH=dict(i=(0,3,7,14),N=(1,5,8,12),v=(-2,3,7,10),iv=(5,8,12,15)); GR=dict(i=0,N=1,v=-2,iv=5)
BASS=[(0,0,1),(3,0,.7),(4,12,.5),(6,0,.8),(9,0,.65),(10,7,.6),(12,-2,.8),(14,0,.6),(15,12,.35)]     # (Sechzehntel, Ton, Stärke)
MOT=[(0,7,1),(3,3,.8),(6,1,.75),(8,0,1)]; ANT=[(0,8,.9),(3,7,.8),(6,3,.75),(10,1,.9)]
rng=np.random.RandomState(2077)
def lpf(x,f): return sosfilt(butter(2,f,fs=R,output='sos'),x)
def hpf(x,f): return sosfilt(butter(2,f,'high',fs=R,output='sos'),x)
def ip(pts,t): return np.interp(t,[q[0] for q in pts],[q[1] for q in pts])
def peak(x): e=np.convolve(np.abs(x),np.ones(400)/400,'same'); return e.argmax()/R
def at(m,rel,t,v=1,p=1,pan=0,wet=.3,**k):      # lauteste Stelle des Clips liegt genau auf t
    x=clip(rel,p,**k); d=peak(x)
    if d>t: x=x[int((d-t)*R):]; d=t
    m.put(x,t-d,v,pan,wet)
def ton(m,rel,t,n,v=.3,pan=0,wet=.6,**k):
    s=n+K
    while s>13: s-=12
    while s<-13: s+=12
    m.c(rel,t,v,st(s),pan,wet,**k)
def flaeche(m,t,d,noten,v=.2,lp=1100,pump=0,fi=.4,fo=.6,wet=.6,drop=None):
    # kühler Akkord: zwei leicht verstimmte, gehaltene Notenblöcke je Ton, gefiltert; pump = Atmen im Takt; drop = Zeit, zu der je Ton der Strom wegsackt
    for i,n in enumerate(noten):
        L=d if drop is None else drop[i]-t; pan=-.55+1.1*i/max(1,len(noten)-1)
        s=n+K
        for det,pp in ((-.07,-.2),(.08,.2)):
            x=sus(BI if i%2==0 else G,s+det,L+.5,fi,fo if drop is None else .02,.002); q=np.arange(len(x))/R
            if drop is not None:
                r=np.where(q<L,1,np.maximum(.2,1-(q-L)*1.7)); pos=np.cumsum(r); x=np.interp(pos,np.arange(len(x)),x); x*=np.interp(q,[0,L,L+.45],[1,1,0])
            else: x=x[:int(L*R)]; x=env(x,.001,fo)
            x=lpf(x,lp); q=q[:len(x)]
            if pump: x*=.35+.65*np.clip(((q%pump)/pump)*1.6,0,1)
            m.put(x,t,v,np.clip(pan+pp,-1,1),wet)
def zieh(rel,kurve,d,fi=.1,fo=.2):             # gehaltener Notenblock, dessen Tonhöhe einer Kurve folgt (Sirene, Schwertsummen)
    q=np.arange(int(d*R))/R; r=st(np.array([kurve(a) for a in q[::64]])); r=np.interp(q,q[::64],r); pos=np.cumsum(r)
    x=sus(rel,0,pos[-1]/R+.1,.001,.001); return env(np.interp(pos,np.arange(len(x)),x),fi,fo)
def vorbei(m,T,rel,v=1,p=1,pan=(-1,1),w=.25,vor=1.5,nach=1.5,dop=.22,wet=.3,lp=None,hp=None):
    # Vorbeiflug: laut nur im Moment T, Tonhöhe kippt nach unten, wandert durchs Bild
    vor=min(vor,T) if not m.loop else vor; q=np.arange(int((vor+nach)*R))/R-vor; x=norm(raw(rel)); f=int(.12*len(x)); k=np.linspace(0,1,f); y=x[:-f].copy(); y[:f]=y[:f]*k+x[-f:]*(1-k)
    pos=np.cumsum(p*(1-dop*np.tanh(q/w)))%(len(y)-1); x=np.interp(pos,np.arange(len(y)),y); g=1/(1+(q/w)**2)
    x=x*g+0; x=lpf(x,lp) if lp else x; x=hpf(x,hp) if hp else x; x=env(x,min(.3,vor*.4+.01),.4)
    P=(np.tanh(q/w)+1)/2*(pan[1]-pan[0])+pan[0]; a=(P+1)*np.pi/4; y=np.stack([np.cos(a)*x,np.sin(a)*x])*v*1.2; i=int((T-vor)*R)
    idx=(np.arange(len(x))+i)%m.n if m.loop else np.arange(i,min(m.n,i+len(x)))
    for b,gg in ((m.dry,1),(m.wet,wet)):
        for c in (0,1): np.add.at(b[c],idx,y[c][:len(idx)]*gg)
def regen(m,pts,v=1,p=1,lp=None,wet=.12):       # die vier Regenaufnahmen in wechselnder Folge, nie dieselbe zweimal nacheinander
    for pan in (-.7,.7):
        t=-.0 if m.loop else -.4; last=0; h=1.25
        if m.loop: h=m.d/round(m.d/h)
        while t<m.d-(.01 if m.loop else 0):
            j=rng.choice([a for a in (1,2,3,4) if a!=last]); last=j; x=clip('ambient/weather/rain%d'%j,p*(1+rng.uniform(-.05,.05)),lp=lp,fi=.55,fo=.55)[:int(1.85*R)]; x=env(x,.001,.55)
            a=t+rng.uniform(0,.08) if m.loop else t
            q=a+np.arange(len(x))/R; x=x*(ip(pts,q) if not m.loop else 1)*v
            if a<0: x=x[int(-a*R):]; a=0
            m.put(x,a,1,pan,wet); t+=h
def tropfen(m,a,b,n,v=.1):
    for t in rng.uniform(a,b,n): m.c('ambient/underwater/additions/driplets%d'%rng.randint(1,3),t,v*rng.uniform(.5,1),rng.uniform(1.1,1.7),rng.uniform(-.8,.8),.5)
def kick(m,t,v=1): m.c('note/bd',t,.75*v,.82,0,.05); m.c('block/heavy_core/break%d'%rng.randint(1,5),t,.4*v,.62,0,.08,lp=900,ln=.25)
def snare(m,t,v=1): m.c('note/snare',t,.5*v,.88,.05,.45); m.c('block/copper/break%d'%rng.randint(1,5),t,.3*v,.72,-.1,.6,ln=.3)
def hat(m,t,v=1,p=1.2): m.c('note/hat',t,.2*v,p*rng.uniform(.96,1.04),.3,.1)
def bass(m,t0,b,c,v=1,steps=16):
    for q,n,g in BASS:
        if q<steps: t=t0+q*b/4; s=GR[c]+n; ton(m,BA,t,s,.62*v*g,0,.08); m.c(DI,t,.34*v*g,st(np.clip(GR[c]+K+(0 if n!=12 else 12),-12,12)),0,.08,ln=.22)
def lead(m,t0,b,mot,v=.3,rel=Z,pan=-.2,echo=3):   # Motiv mit punktierten Achteln als Echo
    for q,n,g in mot:
        t=t0+q*b/4
        for e in range(echo+1): ton(m,rel if e%2==0 else G,t+e*.75*b,n+12,v*g*.5**e,pan*(-1)**e*(1+.6*e),.5+.3*e)
def beat(m,t0,b,takte,v=1,hats=1,voll=True):
    for j,c in enumerate(takte):
        T=t0+j*4*b
        for q in ((0,4,8,12) if voll else (0,7,8)): kick(m,T+q*b/4,v*(1 if q%8==0 else .8))
        for q in ((4,12) if voll else (8,) if False else (4,12)): snare(m,T+q*b/4,v*(1 if voll else .6))
        for q in range(16):
            if q%2==0 or q in (7,13): hat(m,T+q*b/4,hats*v*(1 if q%4==2 else .55),1.2 if q%4!=2 else 1.0)
        bass(m,T,b,c,v)
def sirene(a,b,per):                            # zwei Töne, weich gezogen
    return lambda q:(a+b)/2+(b-a)/2*np.tanh(3.2*np.sin(2*np.pi*q/per))
def licht(m,t,v,p,pan): m.hit(TG,t,v,p,pan,.6); m.c('block/iron_door/close%d'%rng.randint(1,5),t,v*.5,.6,pan,.7,ln=.35); m.c('tile/piston/in',t-.02,v*.35,.7,pan,.5)

def intro():
    m=Mix(20); b=.5625; S=11.8; W=12.1
    # Gasse: Regen, Nudelbar, Summen, weit weg eine Sirene
    regen(m,[(0,.62),(2.4,.5),(2.85,.14),(7.4,.14),(8.2,.2),(9.2,.2),(9.7,.2),(11.5,.2),(11.8,.12),(12.6,.22),(17,.34),(20,.2)])
    tropfen(m,0,2.6,9,.3); m.bed('fire/fire',[(0,.26),(2.3,.24),(2.9,0),(20,0)],p=1.5,hp=1200,pan=-.5)
    for t,v in ((.3,.3),(1.45,.22)): m.c('random/fizz',t,v,.7,-.5,.3,hp=700)
    for t in (.7,.92,1.9): m.c('liquid/lavapop',t,.3,.8+.2*(t%1),-.45,.3)
    m.bed('block/beacon/ambient',[(0,.3),(2.5,.3),(3,0),(20,0)],p=.75,pan=.5,wet=.2)
    for t in (.52,.6,1.62): m.c(TG,t,.16,1.6,.55,.4)                    # defekte Reklame klickt
    m.put(lpf(zieh(TR,sirene(-3,2,1.5),2.7,.7,.6),1300),.2,.2,(.7,.3),1.3)
    vorbei(m,2.5,'item/elytra/elytra_loop',1.7,1.35,(-1,1),.12,1.0,.45); vorbei(m,2.5,'mob/bee/loop1',1.1,.62,(-1,1),.13,1.0,.5); vorbei(m,2.5,'minecart/base',.8,1.5,(-1,1),.14,.8,.8)
    # Flug: zwei Takte Vollgas
    m.to('mob/breeze/wind_burst1',2.9,.6,.9); m.hit(WB+'1',2.9,.6,.7,0,.4); at(m,'block/beacon/activate',3.0,.5,1.3,0,.5)
    beat(m,2.9,b,['i','N'],1.45,1.2); flaeche(m,2.9,2.25,[n+(12 if n<5 else 0) for n in CH['i']],.36,1500,b,.02,.15); flaeche(m,5.15,2.35,[n+(12 if n<5 else 0) for n in CH['N']],.36,1900,b,.02,.2)
    lead(m,2.9,b,MOT,.5,Z,-.3,2); lead(m,5.15,b,ANT,.5,Z,.3,2)
    m.bed('item/elytra/elytra_loop',[(0,0),(2.8,0),(3.2,.16),(6.8,.32),(7.5,.08),(8.2,0),(20,0)],p=1.2,wet=.15,hp=300)
    vorbei(m,3.6,'minecart/inside',3.2,.6,(.9,-.9),.13,.9,.9); vorbei(m,3.6,'mob/ravager/roar1',.6,.45,(.9,-.9),.2,.6,.9,lp=900)      # Laster
    vorbei(m,4.6,'minecart/base',2.0,1.0,(-1,1),.24,1.0,.9); vorbei(m,4.6,'block/beacon/ambient',1.4,2.0,(-1,1),.25,.9,.9)              # Magnetbahn
    for i in range(6): m.c('block/copper/step%d'%(1+i),4.36+i*.085,.35,.8,-.6+.24*i,.3)
    at(m,'mob/enderdragon/growl2',5.65,.75,.8,(-.3,.3),1.5,lp=2200); at(m,'block/amethyst/shimmer',5.6,1.1,1.2,0,.9)                     # Hologramm-Drache
    for i in range(8): m.c('block/amethyst_cluster/place%d'%(1+i%4),5.5+i*.035,.3,1.0+.09*i,(-1)**i*.7,.6)
    vorbei(m,6.6,'item/elytra/elytra_loop',2.4,1.1,(1,-1),.1,.7,.7); vorbei(m,6.6,'block/conduit/ambient',1.5,1.8,(1,-1),.16,.7,.7); m.c(TG,6.58,.6,.9,.2,.4)
    # über der Plattform: der Akkord hängt in der Luft, dann stirbt Block für Block ein Ton
    m.hit(WB+'2',7.4,.55,.75,0,.6); kick(m,7.4,1.1); ton(m,Z,7.4,12,.4,0,1.4); off=(8.3,8.5,8.7,8.9)
    flaeche(m,7.4,2,[14,10,7,0],.42,1500,0,.03,.1,.6,off)
    for i,t in enumerate(off):
        pn=(-.75,.6,-.35,.1)[i]; g=.75+.12*i; p=.95-.12*i
        m.hit(TG,t,g,p*.8,pn,.7); m.c('block/iron_door/close%d'%(1+i),t-.02,g*.9,p*.65,pn,.8); m.c('block/heavy_core/break%d'%(1+i),t,g*.8,p*.7,pn,.6); m.c('block/beacon/deactivate',t-.08,.3+.06*i,p*1.1,pn,.4,ln=.5,fo=.35)
    tropfen(m,9.05,9.65,3,.25)
    # er wacht auf
    D=9.7; m.hit('mob/warden/heartbeat_1',D-.03,1.5,.6,0,.5); m.hit('item/mace/smash_ground1',D-.08,.7,.45,0,.8,lp=700); m.hit('note/bd',D,1.0,.5,0,.6); m.hit(DI,D,.9,st(K-7),0,.9); m.hit(TG,D,.6,.55,0,.8); m.c('block/conduit/activate',D,.8,.55,0,.7,off=1.2,fi=.02)
    m.bed('mob/warden/ambient_3',[(0,0),(9.7,0),(10.1,.5),(11.7,.7),(11.79,0),(20,0)],p=.45,lp=600,wet=.3)
    for i in range(12):                              # Leuchtlinien: klettern, werden dichter
        t=10.1+.9*(i/12)**.85; ton(m,BI,t,[0,3,7,8][i%4]-12+12*(i//4),.2+.015*i,(-1)**i*(.7-.04*i),.6); m.c(TG,t,.32,.7+.05*i,(-1)**i*(.7-.04*i),.5)
    for i,t in enumerate((10.12,10.34,10.56,10.76,10.9)): m.c('tile/piston/out',t,.7,.5+.05*i,(-1)**i*.5,.5); m.c('block/chain/break%d'%(1+i%4),t+.05,.45,.55,(-1)**i*.4,.5); m.c('block/heavy_core/break%d'%(1+i%4),t,.4,.6,(-1)**i*.5,.5)
    m.c('block/grindstone/grindstone2',10.2,.3,(.4,.65),(-.5,.5),.6,ln=.8)
    # Schwert zündet, summt hoch
    m.hit('fire/ignite',11.0,.9,.7,.3,.6); m.hit('mob/blaze/shoot' if 'minecraft/sounds/mob/blaze/shoot.ogg' in O else 'mob/ghast/fireball4',11.0,.8,.8,.3,.5); m.hit('item/trident/throw1',11.0,.7,.6,.3,.5); m.c('mob/guardian/attack_loop',11.0,.8,(.8,1.6),(.4,-.1),.3,ln=.78,fi=.02)
    m.put(lpf(zieh(BI,lambda q:K+12*(q/.8)**2,.79,.01,.02),2600),11.0,.55,(.4,-.3),.4)
    # DER Knall
    m.to(WB+'3',S,.8,.8); m.to(E+'sweep3',S,.7,.5)
    at(m,'item/mace/smash_ground_heavy',S+.04,1.5,.62,0,.5); m.hit('random/explode4',S,.9,.5,0,.5,lp=1100); m.hit('block/heavy_core/break1',S,1.2,.5,0,.6); m.hit('random/anvil_land',S,.4,.42,.2,1.0); m.hit(E+'crit1',S,.6,.6,0,.4); m.hit(E+'sweep4',S-.03,1.2,.5,(-.9,.9),.5); m.hit('item/trident/thunder1',S-.15,.6,.8,0,.6,off=.9); m.hit('note/bd',S,1.2,.55,0,.3)
    for i in range(6): m.c('random/glass%d'%(1+i%3),S+.03+i*.04,.35,.7+.1*i,-.8+.3*i,.6)
    # Schriftzug rastet ein
    for i in range(6): t=11.9+i*.034; m.hit(TG,t,.5,.8+.08*i,-.5+.2*i,.6)
    for i,n in enumerate((0,7,12,15)): ton(m,G,11.9+.012*i,n,.42,-.5+.33*i,1.1)
    # die Stadt springt an, der Beat ist da
    for i,p in enumerate((-.7,.6,-.3,.2)): licht(m,W+i*.05,.7,.9+.06*i,p)
    m.c('block/beacon/activate',W,.7,1.1,0,.6,off=.7,fi=.05)
    beat(m,W,b,['i'],1.0,1.1); bass(m,W+4*b,b,'N',1,8); 
    for q in (0,4): kick(m,W+(16+q)*b/4,1-.05*q)
    snare(m,W+5*b,1)
    for q in range(0,12): hat(m,W+(16+q)*b/4,(1-.07*q)*(1 if q%4==2 else .5))
    kick(m,W+6*b,.9); ton(m,BA,W+6*b,0,.7,0,.5); m.c(DI,W+6*b,.4,st(K),0,.5)
    flaeche(m,W,4*b,[12,15,7,14],.36,2000,b,.02,.15); flaeche(m,W+4*b,2*b,[13,17,8,12],.33,1700,b,.02,.15); flaeche(m,W+6*b,4.2,[12,15,7,14],.3,1000,0,.05,3.4,.8)
    lead(m,W,b,MOT,.52,Z,-.25,3); lead(m,W+4*b,b,[(0,8,.9),(3,7,.8),(6,3,.7)],.45,Z,.25,2); ton(m,Z,W+6*b,12,.4,0,1.4); lead(m,16.6,b,[(0,7,.7),(3,3,.5),(6,0,.6)],.32,Z,.2,2)
    vorbei(m,14.6,'item/elytra/elytra_loop',.8,1.1,(1,-1),.35,1.2,1.3,wet=.6); vorbei(m,17.0,'minecart/base',.3,.8,(-1,.8),.5,1.4,1.6,lp=1800,wet=.7)
    m.out(N+'-intro',2.8,cut=((S,.12,.05),))

def schleife():
    m=Mix(24,True); b=.6; T=2.4
    regen(m,None,.34); tropfen(m,0,24,14,.1)
    G1=['i','i','N','v','i','iv','N','v','i','N']
    for j,c in enumerate(G1):
        t=j*T; ruhe=j>=8; v=.62 if not ruhe else .3
        flaeche(m,t,T+.35,[n+(12 if n<3 else 0) for n in CH[c]],.17 if not ruhe else .2,850+130*(j%4),b if not ruhe else 0,.25,.5,.8)
        if not ruhe:
            bass(m,t,b,c,v); kick(m,t,.62); kick(m,t+7*b/4,.4); kick(m,t+2*b,.55)
            for q in (1,3): m.c('note/snare',t+q*b,.17,.85,.08,.6); m.c('block/copper/break%d'%(1+(j+q)%4),t+q*b,.1,.75,-.1,.7,ln=.25)
            for q in range(16):
                if q%2==0 or (q+j)%7==3: hat(m,t+q*b/4,.42 if q%4==2 else .24)
        else: m.c(DI,t,.32,st(np.clip(GR[c]+K,-12,12)),0,.5); ton(m,BA,t,GR[c],.4,0,.4); ton(m,BA,t+3*b/2,GR[c],.24,0,.4); kick(m,t,.35)
    lead(m,2*T,b,MOT,.17,Z,-.3,3); lead(m,4*T,b,MOT,.24,Z,-.3,3); lead(m,5*T,b,ANT,.22,Z,.3,3); lead(m,6*T,b,[(0,8,.9),(3,5,.8),(6,1,.8)],.22,Z,-.3,3); lead(m,8*T,b,[(0,7,1),(6,3,.8),(12,1,.8)],.2,I,.2,2); lead(m,9*T,b,[(4,0,.9)],.2,I,-.2,2)
    # Verkehr: weit weg, jeder anders
    vorbei(m,3.4,'item/elytra/elytra_loop',.55,1.2,(-1,1),.45,1.6,1.8,wet=.7); vorbei(m,8.9,'minecart/base',.42,.95,(1,-1),.6,1.8,1.8,lp=2600,wet=.7); vorbei(m,8.9,'block/beacon/ambient',.3,1.7,(1,-1),.6,1.6,1.6,wet=.7)
    vorbei(m,15.1,'mob/bee/loop2',.32,.6,(-.9,.6),.4,1.5,1.6,wet=.7); vorbei(m,15.1,'item/elytra/elytra_loop',.4,1.5,(-.9,.6),.35,1.4,1.4,wet=.6); vorbei(m,20.9,'minecart/inside',.55,.6,(.9,-.9),.7,1.8,2.0,lp=1600,wet=.7)
    # die Maschine atmet weit unten; ein Block schaltet; Donner
    for t,k,p in ((6.3,'mob/warden/ambient_5',.42),(18.9,'mob/warden/ambient_3',.4)): at(m,k,t,.34,p,.2,1.2,lp=700,fi=.8,fo=1.2)
    m.c('ambient/weather/thunder2',11.6,.2,.75,(-.5,.2),1,lp=900,fi=.4,fo=2); m.put(lpf(zieh(TR,sirene(-3,2,1.7),3.4,1.2,1.3),1100),18.2,.055,(.8,.4),1.4)
    for t,p in ((10.8,-.7),(20.4,.6)): m.c(TG,t,.14,.9,p,.8)
    m.out(N+'-loop',2.8,rms=.1)

def klinge():
    m=Mix(14); S=2.45
    # drei ruhige Signale, je tiefer in die Linie
    for i,t in enumerate((.5,1.1,1.7)):
        for n,v in ((7,.45),(8,.22),(-5,.35)): ton(m,BI if n!=-5 else G,t,n,v*(1+.12*i),(-.4,0,.4)[i],.6)
        m.hit(TG,t,.5,.75,(-.4,0,.4)[i],.6); m.c(TS+'ominous_activate' if False else AN+'charge1',t,.25,.7,0,.6,ln=.4,fo=.3)
    m.bed('mob/guardian/attack_loop',[(0,0),(.4,0),(.6,.16),(2.2,.4),(2.3,0),(14,0)],p=.6,wet=.3)
    # Schwert hebt sich: Gelenke, Summen steigt
    m.put(lpf(zieh(BI,lambda q:K-12+14*(q/1.65)**1.6,1.7,.4,.04),1500),.6,.5,(.6,0),.5); m.c('item/elytra/elytra_loop',.6,.6,(.5,1.0),(.6,0),.3,ln=1.62,fi=.7,fo=.05)
    for i,t in enumerate((.65,.95,1.3,1.6,1.95,2.15)): m.c('tile/piston/out',t,.45,.5+.04*i,.5-.08*i,.5); m.c('block/chain/break%d'%(1+i%4),t+.04,.3,.6,.4,.5)
    # Einschlag
    m.to('mob/breeze/wind_burst2',S,.6,.9); m.hit(E+'sweep2',S-.12,1.0,.45,(.6,-.2),.4)
    at(m,'item/mace/smash_ground_heavy',S+.04,1.5,.6,0,.5); m.hit('random/explode4',S,1.0,.48,0,.6,lp=1000); m.hit('random/anvil_land',S,.6,.4,0,.9); m.hit('block/heavy_core/break2',S,1.3,.5,0,.5); m.hit('item/trident/thunder1',S-.15,.5,.8,0,.6,off=.9); m.hit('note/bd',S,1.2,.5,0,.4); m.hit('fire/ignite',S,.8,.6,0,.5); m.hit(E+'crit2',S,.6,.6,0,.4)
    # Metall reißt: beide Hälften wandern auseinander
    for s in (-1,1):
        m.c('block/grindstone/grindstone%d'%(2 if s<0 else 1),2.62,.85,(.75,.38),(.1*s,.9*s),.5,ln=1.05,fo=.35); m.c('mob/irongolem/death',2.65,.7,(.7,.45),(.1*s,.8*s),.6,fo=.4)
        for i,t in enumerate((2.6,2.74,2.93,3.08,3.3,3.52)): m.hit(('block/iron_door/open%d','block/copper/break%d','mob/irongolem/hit%d')[(i+(s>0))%3]%(1+i%4),t+.03*(s>0),.95-.09*i,.55+.05*(i%3),s*(.15+.13*i),.5)
    m.c('mob/zombie/metal1',2.7,.5,.5,-.3,.7); m.c('mob/zombie/metal2',3.05,.45,.45,.4,.7); m.hit('block/heavy_core/break3',3.6,.8,.55,-.7,.6); m.hit('block/heavy_core/break4',3.64,.8,.5,.7,.6)
    m.c('mob/warden/ambient_3',2.7,.5,.42,0,.6,lp=600,ln=3,fi=.3,fo=1.5)
    # Glut und Funken an der Kante, darunter das Motiv ganz langsam
    m.bed('fire/fire',[(0,0),(2.5,0),(3.3,1.0),(6,.85),(8.5,.5),(9.2,0),(14,0)],p=.85,wet=.2); m.bed('liquid/lava',[(0,0),(2.6,0),(3.8,.9),(8,.7),(9,0),(14,0)],p=.8,wet=.2,lp=1800)
    for i in range(20):
        t=3.7+4.7*(i/20)+rng.uniform(-.09,.09); p=rng.uniform(-.75,.75); k=i%4
        m.c(('liquid/lavapop','random/fizz','block/candle/extinguish1','fireworks/twinkle1')[k],t,(.7,.32,.65,.3)[k]*(1-.02*i),rng.uniform(.9,1.6),p,.45,ln=.6,fo=.3)
    for t,n in ((4.0,7),(5.0,3),(6.0,1),(7.0,0)): ton(m,Z,t,n+12,.42,.2,1.2); ton(m,BA,t,n-12 if n>3 else n,.55,0,.5); ton(m,I,t+.45,n+12,.1,-.4,1.3)
    for t,p in ((4.6,-.5),(5.5,.5),(6.5,-.3),(7.6,.4)): m.c(E+'sweep%d'%rng.randint(1,8),t,.28,1.0,p,.4); m.c(WB+'%d'%rng.randint(1,4),t+.18,.16,1.3,p,.5)       # Sprünge über den Spalt
    # zusammenfahren, einrasten
    m.bed('minecart/inside',[(0,0),(8.7,0),(9,.5),(10.3,.95),(10.38,0),(14,0)],p=.5,wet=.3)
    for i in range(8): t=8.8+i*.195; m.c('tile/piston/%s'%('in' if i%2 else 'out'),t,.5,.55+.04*i,(-1)**i*(.8-.09*i),.4); m.c('block/chain/step%d'%(1+i%6),t+.08,.4,.7,(-1)**i*(.8-.09*i),.4)
    m.to('block/beacon/deactivate',10.4,.35,1.3)
    m.hit('block/iron_door/close1',10.38,1.2,.5,-.2,.6); m.hit('block/iron_door/close3',10.41,1.1,.55,.2,.6); m.hit('block/heavy_core/break1',10.4,1.2,.55,0,.6); m.hit('item/mace/smash_ground2',10.33,.8,.6,0,.5); m.hit('note/bd',10.4,.9,.6,0,.3); m.c('random/fizz',10.5,.35,.6,0,.5)
    for n in (0,7,12): ton(m,G,10.45,n,.3,.03*n-.2,1.2)
    for i,p in enumerate((-.6,.5,-.2)): m.c(TG,10.75+i*.16,.4,.9+.1*i,p,.6)
    m.out(N+'-klinge',2.8,peak=.78,cut=((S,.1,.05),))

def hack():
    m=Mix(14); Q=10.0
    regen(m,[(0,.4),(1.2,.4),(2.6,0),(9.4,0),(10,.45),(12,.3),(14,.1)])
    # Störung: dieselben Klänge zerhackt
    for i,(t,l) in enumerate(((.4,.05),(.47,.03),(.52,.07),(.63,.025),(.68,.04),(.78,.09))):
        for k,(rel,p) in enumerate((('block/beacon/ambient',2.4),('mob/guardian/attack_loop',1.7),(BI,st(K+(-1)**i*7)))): m.c(rel,t,.8,p*(1+.15*(i%3)),(-1)**(i+k)*.7,.1,off=.0 if k==2 else .6+.21*i,ln=l,fi=.002,fo=.008)
    m.hit('block/crafter/fail',.4,.6,.7,0,.4); m.hit(TG,.4,.8,.7,0,.5)
    # Welle breitet sich aus: Ring aus Schaltern, von der Mitte nach außen
    m.hit('block/conduit/attack1',1.15,.55,.7,0,.6,ln=1.8,fo=.8); m.hit(AN+'set_spawn1',1.15,.7,.7,0,.6); at(m,'portal/trigger',2.8,.85,1.25,0,.5,lp=3000); m.hit('note/bd',1.2,.9,.6,0,.5)
    for i in range(18):
        f=i/17; t=1.2+1.55*f; ton(m,BI if i%3 else Z,t,[0,3,7,8,12,15][i%6]+(-12 if i<6 else 0),.3-.004*i,(-1)**i*f*.95,.4+.5*f,lp=5200-3900*f); m.c(TG,t+.02,.28,1.4-.6*f,-(-1)**i*f*.95,.4)
    # Cyberspace: Wasserdumpf, schwebend, Glitzer
    m.hit('ambient/underwater/enter1',2.6,.9,.7,0,.6); m.hit('mob/warden/heartbeat_2',2.8,.9,.6,0,.5)
    m.bed('ambient/underwater/underwater_ambience',[(0,0),(2.3,0),(3,.42),(8.5,.42),(9.8,.08),(10,0),(14,0)],p=.75,wet=.3,lp=900)
    flaeche(m,2.7,3.3,[12,15,7,14],.23,620,0,.7,.9,1.0); flaeche(m,5.6,3.6,[13,17,8,12],.23,620,0,.7,.8,1.0)
    for t in (4.4,6.0,7.6): m.hit('mob/warden/heartbeat_%d'%(1+int(t)%4),t,.45,.6,0,.5)
    for i in range(30):
        t=3.0+i*.185+rng.uniform(-.03,.03); p=.85*np.sin(i*1.9)
        if i%3==0: ton(m,I,t,[12,19,15,14,20,12,19,17,13,12][i//3],.2,p,1.4)
        else: m.c(('block/amethyst/place%d','block/amethyst_cluster/place%d')[i%2]%(1+i%4),t,.13,1.3+.12*(i%5),p,1.1)
    at(m,'block/amethyst/shimmer',4.6,.5,.7,(-.7,.7),1.2); at(m,'block/amethyst/shimmer',7.7,.45,.85,(.7,-.7),1.2)
    for i,(t,n) in enumerate(((3.1,7),(4.3,3),(5.6,1),(7.3,0))): ton(m,Z,t,n+12,.3,.3,1.6,lp=2200)
    # rote Felder zünden
    for i,(t,p) in enumerate(((3.6,-.55),(5.2,.55),(6.8,0))):
        m.to(AN+'charge%d'%(1+i),t,.35,1.0,p); m.hit('fire/ignite',t,.9,.6,p,.5); m.hit(WB+'%d'%(1+i),t,.95,.55,p,.6); m.hit('note/bd',t,1.0,.6,p*.5,.4); at(m,AN+'deplete1',t+.12,.75,.7,p,.7,lp=2600)
        for n in (1,7): ton(m,BI,t,n,.42,p,.7,lp=2400)
        m.c('fire/fire',t+.1,.4,.8,p,.4,lp=2200,ln=1.0,fo=.6)
    # Neustart: alles läuft rückwärts zusammen
    m.hit(TG,8.6,.7,.6,0,.7); m.hit('block/beacon/deactivate',8.55,.5,.7,0,.6,ln=1,fo=.6)
    for i in range(18): f=1-i/17; t=8.68+1.27*(1-f**1.25); ton(m,BI if i%3 else Z,t,[15,12,8,7,3,0][i%6],.18+.009*i,(-1)**i*f*.95,.6-.3*(1-f),lp=1200+4500*(1-f)); m.c(TG,t,.22,.8+.6*(1-f),-(-1)**i*f,.4)
    m.to('block/conduit/attack2',Q,.6,1.4); m.to('item/trident/riptide1',Q,.75,.9); m.c('ambient/underwater/exit1',9.55,.8,.9,0,.4)
    m.hit('item/mace/smash_ground1',Q-.09,.9,.7,0,.5); m.hit('block/heavy_core/break2',Q,1.1,.6,0,.5); m.hit('note/bd',Q,1.2,.6,0,.3); at(m,'block/beacon/activate',Q+.45,.7,1.2,0,.6)
    for i,p in enumerate((-.7,.6,-.3,.2)): licht(m,Q+i*.05,.8,.9+.07*i,p)
    for i,n in enumerate((0,7,12,15)): ton(m,G,Q+.012*i,n,.42,-.5+.33*i,1.0)
    ton(m,BA,Q,0,.8,0,.3); lead(m,10.6,.6,MOT,.34,Z,-.2,2); flaeche(m,Q,2.6,[12,15,7,14],.26,1600,0,.02,1.8,.7)
    m.out(N+'-hack',2.8,cut=((Q,.15,.05),))

def jagd():
    m=Mix(14); C=3.6
    regen(m,[(0,.3),(12,.25),(14,.05)])
    # zwei Wagen, zwei Sirenen, sie kommen näher und kippen beim Vorbeifahren ab
    for s,(per,a,T0,pan) in enumerate(((.62,0,3.15,(.95,-.8)),(.8,3,3.4,(1.0,-.9)))):
        x=zieh(TR if s else 'note/trumpet',lambda q:sirene(-4+a,3+a,per)(q)-1.3*(1+np.tanh((q-T0)/.25)),6.2,.6,1.6); q=np.arange(len(x))/R; g=np.where(q<T0,.09+.91*(q/T0)**2.2,1/(1+((q-T0)/.8)**2)); far=lpf(x,1200); w=np.clip(g*1.2,0,1); x=(x*w+far*(1-w))*g; m.put(lpf(x,3800),.2,.62-.12*s,pan,.55)
    vorbei(m,3.15,'minecart/base',1.0,1.4,(.9,-.9),.35,2.4,1.2); vorbei(m,3.4,'item/elytra/elytra_loop',1.0,1.3,(1,-1),.3,2.6,1.3)
    for t in (.6,1.2,1.8,2.4,3.0): ton(m,BA,t,0 if t<2.4 else 1,.45+.1*t/3,0,.3); ton(m,BA,t+.3,0,.3,0,.3); m.c('note/bd',t,.4+.1*t,.8,0,.2)
    # Laster schrammt über die Plattform
    m.c('mob/ravager/roar1' ,2.9,.5,(.6,.42),(.9,.2),.4,lp=1500,ln=1.2)
    m.to('minecart/inside',C,.6,.9,.5); m.hit('item/mace/smash_ground_heavy',C-.03,1.1,.75,.2,.5); m.hit('random/anvil_land',C,.5,.5,.2,.7); m.hit('block/iron_door/close2',C,1.1,.5,.2,.5); m.hit('block/heavy_core/break3',C,1.0,.55,.2,.5)
    m.c('block/grindstone/grindstone1',C+.03,1.0,(.9,.55),(.3,-.8),.4,ln=1.1,fo=.4); m.c('minecart/base',C,1.0,(1.0,.7),(.3,-.9),.3,ln=1.4,fo=.7); m.c('mob/irongolem/damage1',C+.25,.6,.6,-.1,.5)
    for i in range(7): m.c('random/fizz',C+.05+i*.11,.2,1.4+.1*(i%3),.3-.16*i,.3,ln=.2,fo=.1)
    for i,(t,p) in enumerate(((3.75,.3),(3.92,-.1),(4.08,.45),(4.3,-.35),(4.52,.1))): m.hit('dig/wood%d'%(1+i%4),t,1.0-.08*i,.6+.05*i,p,.4); m.hit(('block/barrel/close','damage/fallbig')[i%2],t,.6,.7+.05*i,p,.4); m.c('block/copper/break%d'%(1+i%4),t+.12,.35,.9,p,.4)
    # Kampfschrauber: Rotorschläge, Turbine, Suchscheinwerfer
    A=[(3.6,0),(4.4,.55),(5,.8),(9,.8),(9.6,.75),(10.6,.35),(12.4,0)]; t=3.7; i=0
    while t<12.4:
        g=ip(A,t); pp=.45*np.sin((t-4)*.9) if t<9.6 else .45*np.sin(5.04)-.0+(t-9.6)*.5; pp=float(np.clip(pp,-1,1)); r=.62*(1 if t<9.6 else 1-.05*(t-9.6)/2.8)
        m.c('mob/enderdragon/wings%d'%(1+i%6),t,.72*g,r*(1.0 if i%2 else 1.07),pp,.22,off=.05,ln=.17,fi=.01,fo=.08,lp=1700); m.c('mob/phantom/flap%d'%(1+i%6),t,.3*g,.8,pp,.2,off=.15,ln=.15,fi=.01,fo=.08); t+=.118; i+=1
    m.bed('minecart/inside',[(0,0)]+[(a,v*.45) for a,v in A]+[(14,0)],p=.95,wet=.2,hp=200); m.bed('block/beacon/ambient',[(0,0)]+[(a,v*.3) for a,v in A]+[(14,0)],p=1.9,wet=.2)
    m.hit(TG,4.45,1.0,.6,.2,.7); m.hit('block/iron_door/open1',4.25,.5,.7,.2,.6); at(m,'block/beacon/power1',4.6,.35,1.2,.2,.6)
    # Salven: neun Schüsse, Einschläge laufen übers Blech
    for s,(T,d) in enumerate(((5.2,1),(6.6,-1),(8.0,1))):
        ton(m,BI,T-.28,7,.3,.2*d,.5); ton(m,BI,T-.14,8,.3,.2*d,.5)
        for i in range(9):
            t=T+i*.075; p=d*(-.7+.17*i); m.hit('item/crossbow/shoot%d'%(1+i%3),t,1.15,.72+.03*(i%3),.2*d,.35,off=.03); m.hit('fireworks/blast1',t,.7,1.35+.06*(i%4),.2*d,.35,ln=.2,fo=.12); m.hit('note/bd',t,.45,.9,.1*d,.15)
            m.hit(('block/copper/break%d','block/deepslate/break%d')[i%2]%(1+i%4),t+.09,.85,.9+.07*(i%4),p,.4,ln=.3)
            if i%3==1: m.c('item/trident/ground_impact%d'%(1+i%4),t+.1,.25,1.5,p,.6)
        m.c(E+'sweep%d'%(1+s*2),T+.25,.45,1.1,-.4*d,.4); m.hit(WB+'%d'%(1+s),T+.42,.4,1.2,-.4*d,.4)
        for i in range(4): m.c('block/chain/step%d'%(1+i),T+.75+i*.08,.24,1.6,.3*d,.4,ln=.15)
    # dreht ab
    m.c('item/elytra/elytra_loop',9.4,.8,(1.4,.8),(.0,1),.4,ln=2.2,fi=.25,fo=1.6); m.hit(WB+'1',9.6,.6,.6,.1,.5); m.hit(TG,9.62,.7,.55,.3,.7)
    for t,n in ((10.2,7),(10.65,3),(11.1,1),(11.4,0)): ton(m,Z,t,n+12,.34,-.2,1.1)
    ton(m,BA,11.4,0,.6,0,.5); kick(m,11.4,.7)
    m.out(N+'-jagd',2.4)
ALLE=dict(intro=intro,loop=schleife,klinge=klinge,hack=hack,jagd=jagd)
for k in (sys.argv[1:] or ALLE): rng.seed(2077); ALLE[k](); print(k,flush=True)
