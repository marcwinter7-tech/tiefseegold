from lib import *
import sys
from scipy.signal import butter,sosfilt,fftconvolve
st=lambda n:2**(n/12)
rnd=np.random.RandomState(5)
def norm(x):
    w=int(.05*R); e=np.sqrt(np.convolve(x*x,np.ones(w)/w,'same')); return x/(e.max() or 1)*.22
def clip(rel,p=1,rev=False,off=0,ln=None,lp=None,hp=None,fi=.004,fo=.03):
    x=norm(raw(rel))
    if rev:x=x[::-1]
    if isinstance(p,(tuple,list)):      # Tonhöhe gleitet: (von, bis)
        n=int(len(x)/((p[0]+p[1])/2)); pos=np.cumsum(np.linspace(p[0],p[1],n)); pos=pos[pos<len(x)-1]
    else: pos=np.arange(0,len(x)-1,p)
    x=np.interp(pos,np.arange(len(x)),x)
    x=x[int(off*R):]
    if ln:x=x[:int(ln*R)]
    if lp:x=sosfilt(butter(2,lp,fs=R,output='sos'),x)
    if hp:x=sosfilt(butter(2,hp,'high',fs=R,output='sos'),x)
    return env(x,fi,fo)
def env(x,fi,fo):
    x=x.copy(); a=min(len(x),max(1,int(fi*R))); b=min(len(x),max(1,int(fo*R))); x[:a]*=np.linspace(0,1,a); x[-b:]*=np.linspace(1,0,b); return x
def sus(rel,semi,d,fi=.05,fo=.2,vib=0):
    """hält den Ton eines Notenblocks lange aus (Orgel, Pfeife): gleichmäßiges Stück endlos überblendet"""
    x=raw(rel); w=int(.02*R); e=np.sqrt(np.convolve(x*x,np.ones(w)/w,'same'))+1e-4*np.abs(x).max(); a=int(.06*R); y=(x/e)[a:min(len(x)-int(.02*R),a+int(.34*R))]
    X=int(len(y)*.17); best=max(range(int(len(y)*.47),int(len(y)*.8)),key=lambda L:float(np.dot(y[:X],y[L:L+X]))); L=best
    g=y[:L].copy(); k=np.linspace(0,1,X); g[:X]=y[:X]*k+y[L:L+X]*(1-k)
    n=int(d*R); t=np.arange(n)/R; pos=(np.cumsum(st(semi)*(1+vib*np.sin(2*np.pi*5.1*t))))%L
    return env(np.interp(pos,np.arange(L+1),np.append(g,g[0]))*.16,fi,fo)
class Mix:
    def __init__(s,d,loop=False): s.n=int(d*R); s.d=d; s.loop=loop; s.dry=np.zeros((2,s.n)); s.wet=np.zeros((2,s.n))
    def put(s,x,t,v=1,pan=0,wet=.25):
        i=int(t*R)
        if not s.loop: x=x[:max(0,s.n-i)]
        if not len(x):return
        p=np.linspace(pan[0],pan[1],len(x)) if isinstance(pan,(tuple,list)) else np.full(len(x),float(pan)); a=(p+1)*np.pi/4; y=np.stack([np.cos(a)*x,np.sin(a)*x])*v*1.2
        idx=(np.arange(len(x))+i)%s.n if s.loop else slice(i,i+len(x))
        for b,g in ((s.dry,1),(s.wet,wet)):
            if s.loop:
                for c in (0,1): np.add.at(b[c],idx,y[c]*g)
            else: b[:,idx]+=y*g
    def c(s,rel,t,v=1,p=1,pan=0,wet=.25,**k): s.put(clip(rel,p,**k),t,v,pan,wet)
    def hit(s,rel,t,v=1,p=1,pan=0,wet=.25,**k): s.c(rel,t,v,p,pan,wet,**k)
    def to(s,rel,t,v=1,p=1,pan=0,wet=.25,**k): x=clip(rel,p,rev=True,fi=.05,fo=.01,**k); s.put(x[-int(t*R):],max(0,t-len(x)/R),v,pan,wet)  # rückwärts, endet genau bei t
    def bed(s,rel,pts,p=1,pan=0,wet=.1,lp=None,hp=None,off=0):
        """Klangteppich: Clip mit Überblendung wiederholt, Lautstärke nach Stützpunkten"""
        x=clip(rel,p,lp=lp,hp=hp,off=off,fi=.001,fo=.001); m=int(min(12,s.d/2)*R); x=x[:m]; f=int(len(x)*.3); h=len(x)-f
        if s.loop: k=max(2,int(np.ceil(s.n/h))); h=s.n/k; f=int(len(x)-h) if len(x)>h else f
        w=np.ones(len(x)); r=np.sin(np.linspace(0,np.pi/2,f)); w[:f]*=r; w[-f:]*=r[::-1]; x=x*w
        o=np.zeros(s.n+(0 if s.loop else 2*len(x)))
        if s.loop:
            for j in range(k): np.add.at(o,(np.arange(len(x))+int(j*h))%s.n,x)
        else:
            j=0
            while j<s.n: o[j:j+len(x)]+=x; j+=h
            o[:f]+=0
        o=o[:s.n]
        if not s.loop or isinstance(pts,(list,tuple)): o=o*np.interp(np.arange(s.n)/R,[q[0] for q in pts],[q[1] for q in pts])
        else:o=o*pts
        keep=s.loop; s.loop=True; s.put(o,0,1,pan,wet); s.loop=keep
    def out(s,name,room=2.6,peak=.86,drive=1.5,rms=None,cut=()):
        n=int(room*R); r=np.random.RandomState(3); ir=r.randn(2,n)*np.exp(-np.arange(n)/R*6.2/room); ir=sosfilt(butter(1,[180,5200],'band',fs=R,output='sos'),ir); ir[:,:int(.012*R)]=0; ir/=np.sqrt((ir**2).sum(1,keepdims=True))
        w=np.stack([np.fft.irfft(np.fft.rfft(s.wet[c],s.n)*np.fft.rfft(np.pad(ir[c],(0,max(0,s.n-n)))[:s.n]),s.n) if s.loop else fftconvolve(s.wet[c],ir[c])[:s.n] for c in (0,1)])
        y=s.dry+w
        lo=np.stack([np.fft.irfft(np.fft.rfft(y[c])/(1+(np.fft.rfftfreq(s.n,1/R)/230)**2),s.n) for c in (0,1)]); y=y-.58*lo   # weniger Bass, damit es auch am Handy klingt
        if cut:   # (Zeit, Rest-Lautstärke davor, Pegel der Steigerung): kurze Stille, dann der Knall
            g=np.ones(s.n); tt=np.arange(s.n)/R
            for T,q,ln in cut: a=(tt>T-ln-.12)&(tt<T); g[a]=np.minimum(g[a],np.interp(tt[a],[T-ln-.12,T-ln,T-.012,T],[1,q,q,1]))
            if cut[0][0]>2: a=tt<cut[0][0]-.012; g[a]*=.62
            y=y*g
        y=y if s.loop else sosfilt(butter(2,28,'high',fs=R,output='sos'),y)
        if rms: y=y/np.sqrt((y**2).mean())*rms
        else: y=y/np.percentile(np.abs(y),99.7)*drive*.62
        y=np.tanh(y)*peak/ (1 if rms else np.tanh(np.abs(y).max()))
        if s.loop: a=int(.15*R); y=np.concatenate([y[:,-a:],y,y[:,:a]],1)
        else: f=int(2.2*R); y[:,-f:]*=np.linspace(1,0,f)**1.5
        np.save(name+'.npy',y.astype(np.float32))
        subprocess.run(['ffmpeg','-loglevel','error','-y','-f','f32le','-ar',str(R),'-ac','2','-i','-','-c:a','libmp3lame','-b:a','112k' if s.loop else '160k','-map_metadata','-1','../site/%s.mp3'%name],input=y.T.astype('<f4').tobytes(),check=True)
B='note/bell';H='note/harp';G='note/pling';I='note/icechime';F='note/flute'
def tone(m,rel,t,semi,v=.5,pan=0,wet=.6): 
    # Notenblöcke reichen 2 Oktaven, alles darüber klingt dünn
    m.c(rel,t,v,st(semi),pan,wet)

def ereignis():
    m=Mix(14); T=3.05
    m.bed('block/beacon/ambient',[(0,.25),(2.9,1.0),(3.05,.3),(4,.55),(10,.4),(14,.3)],p=.45,wet=.3)
    m.bed('ambient/nether/basalt_deltas/ambience',[(0,.5),(3,.8),(14,.5)],p=.6,lp=900)
    for i,t in enumerate((.35,1.2,1.95,2.5)): m.c('mob/warden/heartbeat_1',t,.7+.1*i,.8,wet=.4)
    m.c('ambient/cave/cave13',.1,.45,.7,(-.7,.5),.6)
    m.to('mob/warden/sonic_boom2',T,.9,.95); m.to('portal/trigger',T,.55,1.5); m.c('mob/warden/sonic_charge1',T-1.6,.8,1,(-.4,.4)); m.to('block/amethyst/shimmer',T,.6,1.5)
    m.hit('mob/warden/sonic_boom1',T,1.5,.75,wet=.5); m.hit('item/trident/thunder1',T,1.1,.7,wet=.4); m.hit('random/explode4',T,1.2,.5); m.hit('random/explode1',T,1,.75); m.hit('item/mace/smash_ground_heavy',T,1.2,.8); m.c('block/end_portal/endportal',T+.05,.8,.9,wet=.5); m.c('block/bell/resonate',T,.9,.5,wet=.6)
    for k,(n,p) in enumerate(((-12,0),(-5,-.4),(0,.4),(3,-.6),(7,.6))): tone(m,I,T+.08+k*.05,n,.45,p,1)
    # Trümmer ziehen vorbei
    for t,a,b in ((3.7,-1,.6),(6.4,.9,-.7),(8.2,-.8,.8)): m.c('entity/wind_charge/wind_burst1',t,.6,(1.2,.7),(a,b),.4)
    # Buchstaben wirbeln herein: schnelle Töne kreisen, landen bei 5.9
    m.c('item/trident/riptide3',4.3,.7,(.7,1.15),(-1,1),.35); m.c('item/trident/riptide2',4.75,.6,(.8,1.2),(1,-1),.35)
    sc=[0,3,7,10,12,15,19,22]; ts=4.3+1.5*np.linspace(0,1,20)**.8
    for i,t in enumerate(ts): tone(m,G if i%2 else B,t,sc[i%8]-(12 if i%2==0 else 5)+(0 if i<12 else 0),.2+.012*i,np.sin(i*1.1)*.9,.7)
    t=5.9; m.hit('item/mace/smash_ground1',t,1,.7); m.hit('random/anvil_land',t,.25,.6,wet=.7); m.c('block/beacon/activate',t,.9,.75,wet=.5); m.c('block/end_portal/eyeplace1',t,.6,.7,wet=.6)
    for k,n in enumerate((-12,-5,0,3,7,12)): tone(m,I,t+k*.03,n,.42,(-1)**k*.15*k,1); tone(m,H,t+k*.03,n,.35,-(-1)**k*.12*k,1)
    for t,n in ((7.2,10),(7.6,7),(8.0,3),(8.4,2),(9.2,0)): tone(m,I,t,n,.38,rnd.uniform(-.5,.5),1.1)
    m.out('ereignishorizont-intro',cut=((3.05,.06,.22),(5.9,.25,.08)),room=3.4)
    m=Mix(24,True); m.bed('block/beacon/ambient',.45,p=.45,wet=.3); m.bed('ambient/nether/basalt_deltas/ambience',.7,p=.6,lp=900); m.bed('portal/portal',.14,p=.4,lp=1200,wet=.4)
    for t,n in ((2,0),(2.5,7),(3,10),(8,3),(8.5,7),(9,12),(14,-2),(14.5,3),(15,10),(20,-5),(20.5,0),(21,3)): tone(m,I,t,n,.42,rnd.uniform(-.7,.7),1.3)
    for t,a,b in ((5,-1,1),(12,1,-1),(18,-1,.8)): m.c('entity/wind_charge/wind_burst1',t,.45,(.8,.5),(a,b),.5)
    for t in (6.5,11,16.5,22.6): m.c('block/amethyst/resonate%d'%rnd.randint(1,5),t,.3,.7,rnd.uniform(-.8,.8),.9)
    for t in (0.5,12.5): m.c('mob/warden/sonic_boom3',t,.3,.5,wet=.7,lp=700)
    m.out('ereignishorizont-loop',3.4,rms=.1)

def wal():
    m=Mix(15); W='ambient/underwater/additions/bass_whale'
    m.bed('block/deadbush/sandblock_version/howlingwind1',[(0,.5),(2.3,.6),(2.6,.9),(5,.55),(15,.4)],p=.8,lp=2600); m.bed('ambient/underwater/underwater_ambience',[(0,.25),(2.2,.7),(2.7,.1),(4,0),(15,0)],p=.8,lp=700)
    for i,n in enumerate((-9,-4,0,3,8,3,0,-4)): tone(m,H,.15+i*.28,n,.3,np.sin(i)*.6,1)
    m.c(W+'1',.3,.45,1.25,.5,1.2)
    m.bed('ambient/underwater/underwater_ambience',[(0,0),(1.4,.1),(2.5,.9),(2.7,0),(15,0)],p=.5,lp=260); m.to('liquid/heavy_splash',2.5,.7,.8); m.to('mob/breeze/wind_burst1',2.5,.6,.8)
    T=2.45; m.hit('liquid/heavy_splash',T,1.2,.65,wet=.4); m.hit('liquid/splash2',T+.05,.9,.7,(-.6,.6),.4); m.hit('item/mace/smash_air1',T,1.1,.6); m.hit('mob/breeze/wind_burst1',T,1.0,.55,(.5,-.5)); m.hit('random/explode4',T,.6,.4,lp=400); m.c('ambient/underwater/exit1',T+.1,.7,.8)
    for i in range(14): m.c('liquid/swim%d'%rnd.randint(5,18),T+.4+i*.16,.22*(1-i/18),rnd.uniform(.9,1.4),rnd.uniform(-1,1),.4,hp=500)
    m.c(W+'2',3.05,1.5,.72,(.5,-.4),.9); m.c(W+'2',3.05,.6,.72*st(7),(.5,-.4),1.1)
    for t in (3.3,4.9,6.6,8.4,10.2): m.c('mob/enderdragon/wings%d'%rnd.randint(1,7),t,.55,.5,(-.5,.5),.3,lp=1800)
    m.c('mob/dolphin/blowhole1',4.75,.8,.55,.1,.5); m.c('random/fizz',4.8,.35,.8,.1,.5,hp=900)
    # Schriftzug steigt aus den Wolken: Harfe läuft hinauf (D-Dur)
    for i,n in enumerate((-16,-14,-9,-4,-2,0,3,8)): tone(m,H,5.4+i*.12,n,.5,-.8+i*.22,.9); tone(m,B,5.46+i*.12,n-(0 if n<0 else 0),.22,-.8+i*.22,1)
    for k,n in enumerate((-16,-9,-4,0,3,8)): tone(m,I,6.45,n,.42,(-1)**k*.14*k,1.1); tone(m,H,6.45,n,.35,-(-1)**k*.14*k,1)
    m.hit('mob/breeze/wind_burst2',5.4,.5,.6,(-1,1)); m.c('block/amethyst/shimmer',6.4,.5,1.2,wet=.7)
    for k,(d,n) in enumerate(((0,-16),(0,-9),(0,0),(1.5,-19),(1.5,-7),(1.5,-4),(3.0,-23),(3.0,-11),(3.0,-7),(4.5,-16),(4.5,-9),(4.5,0))): m.put(sus(F,n,1.75,.35,.5,.003),6.5+d,.42,(-1)**k*.4,.9)
    for t,n in ((7.0,8),(7.4,5),(7.8,3),(8.5,5),(8.9,3),(9.3,0),(10.0,1),(11.1,3)): tone(m,H,t,n,.42,rnd.uniform(-.4,.4),1)
    m.c(W+'1',8.6,.55,1.7,-.8,1.3); m.c(W+'1',9.7,.45,2.0,.8,1.3)
    m.out('himmelswal-intro',cut=((2.45,.12,.14),),room=3.2)
    m=Mix(24,True); m.bed('block/deadbush/sandblock_version/howlingwind1',.5,p=.8,lp=2400)
    ch=((-16,-9,0,3),(-19,-7,-4,0),(-23,-11,-7,1),(-21,-9,-5,3))
    for c,ns in enumerate(ch):
        for k,n in enumerate(ns[:3]): m.put(sus(F,n,6.6,1.6,1.8,.003),c*6,.3,(k-1)*.5,.9)
        for i,j in enumerate((0,1,2,3,2,1,2,3)): tone(m,H,c*6+i*.6,ns[j],.34,np.sin(i*1.3)*.6,1)
    m.c(W+'2',3.5,.8,.72,(.5,-.5),1); m.c(W+'1',14.5,.6,.9,(-.6,.4),1.1); m.c(W+'1',9.8,.3,1.8,.8,1.4); m.c(W+'1',20.8,.3,2,-.8,1.4)
    for t in np.arange(1,24,4): m.c('mob/enderdragon/wings%d'%rnd.randint(1,7),t,.4,.5,(-.5,.5),.3,lp=1600)
    m.out('himmelswal-loop',3.2,rms=.1)

def chuff(m,t,v,pan=0,p=1,lp=5000,acc=0):
    m.c('random/fizz',t,v*(.62+.2*acc),.62*p,pan,.15,lp=lp,off=.02,ln=.15,fo=.09); m.c('tile/piston/out',t,v*.4,.7*p,pan,.1,lp=lp,ln=.18,fo=.08); m.c('note/bd',t,v*(.35+.25*acc),.7*p,pan,.05)
def clack(m,t,v,pan=0,p=1):
    for d,g in ((0,1),(.085,.75)): m.c('mob/irongolem/walk%d'%rnd.randint(1,5),t+d,v*g,1.25*p,pan,.15); m.c('block/chain/step1',t+d,v*g*.4,.8*p,pan,.15)
def pfeife(m,t,d,v,pan=0,wet=.8,fall=None):
    for k,n in enumerate((-9,-5,-2,1)):  # Dampfpfeife: Vierklang aus Flöten-Tönen plus Dampf
        x=sus(F,n+4,d,.06,.18,.004)
        if fall: q=len(x)/R; pos=np.cumsum(np.interp(np.arange(len(x))/R,[0,fall-.12,fall+.16,q],[1.05,1.03,.86,.85])); x=np.interp(pos[pos<len(x)-1],np.arange(len(x)),x); x=env(x,.06,.18)
        m.put(x,t,v*.8,pan,wet)
    m.c('random/fizz',t,v*.45,1.2,pan,wet,hp=1200)
def zug():
    m=Mix(14); T=2.62; b=.2142   # 280 Schläge je Minute
    m.bed('ambient/nether/soulsand_valley/wind1',[(0,.45),(2.4,.3),(3.4,.6),(14,.45)],p=1.1,lp=3000)
    m.bed('minecart/inside',[(0,0),(1,.08),(2.4,.8),(2.65,1.3),(3.3,.8),(5,.6),(14,.5)],p=.75,lp=2600); m.bed('minecart/base',[(0,0),(1.5,.1),(2.55,1),(3.1,.5),(5,.35),(14,.3)],p=.6)
    m.c('block/bell/bell_use01',.35,.28,1.5,-.2,1); m.c('block/bell/bell_use01',.85,.34,1.5,-.2,1)
    pfeife(m,.75,.35,.35,-.1,1.3); pfeife(m,1.3,2.0,1.0,(-.3,.7),.6,fall=T-1.3)
    t=.1;i=0
    while t<11.5:
        d=abs(t-T); near=1/(1+(d*1.5)**1.4) if t<T else max(.5 if t<9 else .5,1/(1+d*1.2)); chuff(m,t,(.12 if t<.8 else 0)+near*1.05,-.25 if t<T else .1,1.04 if t<T else .93,600+4400*min(1,near*1.6),1 if i%4==0 else 0)
        if i%4==2: clack(m,t,.12+near*.6,.25 if t<T else -.25)
        t+=b;i+=1
    for rel,v,p in (('mob/breeze/wind_burst1',1.2,(1,.5)),('item/mace/smash_air2',1.1,(.9,.5)),('entity/wind_charge/wind_burst1',.9,(.8,.45))): m.c(rel,T-.1,v,p,(-.9,.9),.2)
    m.hit('random/explode4',T,.9,.45,lp=500); m.hit('mob/warden/sonic_boom1',T,.5,.7); m.hit('mob/ravager/step1',3.4,.9,.7); m.hit('random/anvil_land',3.4,.2,.8)
    # Schriftzug rast herein
    m.c('item/trident/riptide2',4.45,.9,(1.3,.8),(1,-.6),.3); m.hit('tile/piston/in',5.5,.9,.6); m.hit('random/anvil_land',5.5,.35,.9,wet=.5); m.hit('block/bell/bell_use01',5.5,.8,1,wet=.7); m.c('random/fizz',5.55,.6,.7,(-.7,.7),.4); m.hit('note/bd',5.5,1,.6)
    k0=5.52; mel=((0,-3),(2,0),(3,4),(4,7),(6,4),(8,2),(10,-1),(11,2),(12,4),(16,-3),(18,0),(19,4),(20,9),(22,7),(24,4))
    for s,n in mel: tone(m,'note/banjo',k0+s*b,n,.55,.25,.35); tone(m,'note/iron_xylophone',k0+s*b,n,.3,-.3,.6)
    for s in range(0,26,2): tone(m,'note/bass',k0+s*b,(-3,4)[s//2%2] if s//8%2==0 else (-5,2)[s//2%2],.6,0,.1); m.c('note/snare',k0+(s+1)*b,.25,1.2,.1,.15)
    pfeife(m,9.6,.3,.4,.2,1); pfeife(m,10.0,.9,.45,.2,1)
    m.out('mitternachtsexpress-intro',cut=((2.52,.45,.06),(5.5,.3,.08)),room=1.9,drive=1.6)
    b=.25; m=Mix(24,True); m.bed('ambient/nether/soulsand_valley/wind1',.5,p=1.1,lp=2600); m.bed('minecart/inside',.55,p=.75,lp=2200); m.bed('minecart/base',.3,p=.6)
    for i in range(96):
        chuff(m,i*b,.5,.1,.93,3600,1 if i%4==0 else 0)
        if i%4==2: clack(m,i*b,.3,-.3)
    for s,n in ((8,-3),(10,0),(11,4),(12,7),(14,4),(16,2),(18,-1),(20,-3),(40,-3),(42,0),(43,4),(44,9),(46,7),(48,4),(50,2),(52,-3)): tone(m,'note/banjo',s*b,n,.45,.3,.45)
    m.c('random/fizz',7,.4,.6,-.5,.5); m.c('random/fizz',19,.4,.6,.5,.5); pfeife(m,16.5,.4,.28,.3,1.3); pfeife(m,17.1,1.1,.32,.3,1.3); m.c('ambient/weather/thunder1',20.5,.12,.6,wet=.6,lp=500)
    m.out('mitternachtsexpress-loop',1.9,rms=.1)

def orgel(m,t,d,ns,v,wet=.8,fi=.06,fo=.35):
    for k,n in enumerate(ns):
        for o,g in ((0,1),(12,.42),(24,.16)): m.put(sus(F,n+o,d,fi,fo),t,v*g,(-1)**k*.18*k,wet)
def kath():
    m=Mix(15); T=3.35
    m.bed('ambient/nether/soulsand_valley/ambience',[(0,.6),(3.3,.5),(5,.35),(15,.4)],p=.7,lp=1200)
    orgel(m,0,3.3,(-28,),.35,fi=1.4,fo=.1); m.c('ambient/cave/cave13',.2,.35,.8,-.4,.9)
    rows=np.linspace(.35,2.95,9)
    for i,t in enumerate(rows):  # Kerzen, Reihe für Reihe nach hinten
        for s in (-1,1): m.c('fire/ignite',t+(s>0)*.05,.75-.035*i,rnd.uniform(.75,.95),s*.8*(1-i/14),.3+.07*i); m.c('block/campfire/crackle%d'%rnd.randint(1,7),t+.05,.3,1,s*.7,.3,ln=1.6,fo=.8)
        tone(m,B,t,(-16,-13,-9,-4,-1,-4,-1,3,8)[i],.12+.02*i,(-1)**i*.5,1.2)
    m.bed('block/campfire/crackle1',[(0,0),(1,.2),(3,.55),(15,.4)],wet=.3)
    m.to('block/bell/resonate',T,.8,.8); m.to('mob/wither/idle1',T,.45,.7); m.to('ambient/weather/thunder1',T,.7,1.6)
    m.hit('block/bell/bell_use01',T,1.5,.388,wet=.8); m.hit('block/bell/resonate',T,1.2,.42,wet=.8); m.hit('ambient/weather/thunder2',T,1,.8,wet=.4); m.hit('random/explode4',T,.9,.45); m.hit('mob/evocation_illager/prepare_summon',T,.35,.7,wet=.8)
    # Orgel: d-Moll, B-Dur, g-Moll, A-Dur, d-Moll
    for t,d,ns,v in ((T,1.9,(-28,-16,-9,-4,-1),.75),(5.25,1.45,(-20,-8,-4,-1,4),.62),(6.7,1.45,(-23,-11,-8,-4,1),.62),(8.15,1.35,(-21,-9,-5,-2,3),.66),(9.5,3.4,(-28,-16,-9,-4,-1,8),.72)): orgel(m,t,d+.12,ns,v)
    for i in range(34): t=3.5+abs(rnd.normal(0,1.5)); s=rnd.uniform(-1,1); m.c('mob/bat/idle%d'%rnd.randint(1,5),t,rnd.uniform(.1,.32),rnd.uniform(.85,1.2),s,.6)
    for i in range(6): m.c('mob/bat/loop',3.45+i*.28,.6-.06*i,rnd.uniform(.7,1.1),(rnd.choice([-1,1])*.2,rnd.choice([-1,1])*1.),.3)
    m.c('mob/bat/takeoff',3.45,.8,.8,wet=.4)
    # Schriftzug brennt sich ein
    m.c('fire/ignite',5.2,1,.6,wet=.5); m.c('mob/ghast/fireball4',5.25,.6,.55,(-.6,.6),.4); m.bed('fire/fire',[(0,0),(5.2,0),(5.5,.85),(6.6,.5),(8,0),(15,0)],p=.9)
    for t in (5.25,8.15): m.hit('block/bell/bell_use01',t,.95,.388,wet=.8)
    m.hit('block/bell/bell_use01',9.5,1.1,.388,wet=.9); m.hit('note/bd',9.5,1,.5)
    m.out('blutmond-kathedrale-intro',cut=((3.35,.05,.25),),room=4.2)
    m=Mix(24,True); m.bed('ambient/nether/soulsand_valley/ambience',.5,p=.7,lp=1200); m.bed('block/campfire/crackle1',.4,wet=.3); m.bed('block/campfire/crackle3',.25,pan=.6,p=.9)
    for c,ns in enumerate(((-28,-9,-4),(-20,-8,-4),(-23,-11,-8),(-21,-9,-2))): orgel(m,c*6,6.5,ns,.3,.9,1.2,1.2)
    for t,n in ((1,-4),(2,-1),(3,1),(4,-1),(7,-4),(8,-1),(9,4),(13,-4),(14,1),(15,4),(16,1),(19,-2),(20,-5),(21,-9)): tone(m,B,t,n-12,.24,rnd.uniform(-.5,.5),1.4)
    for t in (0,12): m.c('block/bell/bell_use01',t,.65,.388,wet=1)
    for t0 in (5,10.4,17.5,22): 
        for i in range(5): m.c('mob/bat/idle%d'%rnd.randint(1,5),t0+rnd.uniform(0,.8),.16,rnd.uniform(.85,1.2),rnd.uniform(-1,1),.8)
        m.c('mob/bat/loop',t0,.2,.9,(-1,1),.4)
    m.out('blutmond-kathedrale-loop',4.2,rms=.1)

def titan():
    m=Mix(16)
    m.bed('block/deadbush/sandblock_version/howlingwind1',[(0,.8),(4,.5),(16,.3)],p=.65,lp=1800); m.bed('liquid/water',[(0,0),(3.4,0),(5,.5),(16,.4)],p=.75,pan=-.3,lp=4500); m.bed('liquid/water',[(0,0),(3.4,0),(5,.4),(16,.35)],p=.62,pan=.5)
    m.c('mob/warden/ambient_1',.35,.5,.5,wet=1); m.bed('random/explode4',[(0,0),(.9,.1),(2.4,1),(4.6,1.4),(4.95,0),(16,0)],p=.3,lp=300,off=.6); m.bed('minecart/inside',[(0,0),(1,.1),(3,.7),(4.8,.9),(5,0),(16,0)],p=.42,lp=700)
    m.c('mob/warden/emerge',.95,.9,1.75,wet=.4)
    for i in range(26): t=1.4+i*.135+rnd.uniform(0,.08); m.c(('block/deepslate/break%d'%rnd.randint(1,5),'block/dripstone/break%d'%rnd.randint(1,6),'block/deepslate/place%d'%rnd.randint(1,7))[i%3],t,rnd.uniform(.35,.8),rnd.uniform(.45,.8),rnd.uniform(-1,1),.35)
    for i,t in enumerate((1.6,2.4,3.2,4.0)): m.hit('mob/ravager/step1',t,.6+.15*i,.55,(-1)**i*.4,.4); m.hit('note/bd',t,.5+.1*i,.5,wet=.4)
    m.hit('item/mace/smash_ground_heavy',4.88,1.5,.6,wet=.5); m.hit('random/explode4',4.88,1.1,.42); m.hit('mob/ravager/roar2',3.0,.55,.55,(-.3,.3),.6)
    # Augen gehen auf
    m.to('block/conduit/activate',5.42,.7,1.4); m.c('block/deepslate/break1',5.3,.6,.4); m.hit('block/beacon/activate',5.4,1.2,.65,wet=.6); m.hit('block/conduit/activate',5.42,.9,.7,wet=.6); m.hit('item/trident/thunder2',5.45,.45,.7,wet=.3,ln=1,fo=.6); m.c('mob/warden/roar_1',5.5,.55,.5,wet=.6,ln=1.2,fo=.5)
    for i,t in enumerate((6.54,6.82,7.10)):  # drei Einschläge, genau wie der Schriftzug fällt
        m.hit('item/mace/smash_ground%d'%(i+1),t,1.2+.15*i,.65,(i-1)*.5,.45); m.hit('random/anvil_land',t,.28,.55,(i-1)*.5,.6); m.hit('note/bd',t,1.1,.5); m.hit('block/deepslate/break%d'%(i+1),t,1.1,.7,(i-1)*.5); m.hit('random/explode1',t,.6,.8); m.hit('mob/irongolem/death',t,.5,.6,ln=.5)
    for r,p in (('event/raid/raidhorn_02',st(1.35)),('event/raid/raidhorn_02',st(-10.65))): m.c(r,7.15,.4 if p>.6 else .9,p,.1,.8)
    for t0,ns in ((7.1,(-18,-11,-6,-3)),(8.7,(-22,-10,-6,-3)),(10.3,(-20,-8,-4,-1)),(11.9,(-18,-11,-6,1))):
        for k,n in enumerate(ns): m.put(sus('note/trumpet',n-12,1.75,.12,.5,.002),t0,.34,(-1)**k*.2*k,.9); tone(m,H,t0+k*.06,n,.35,-(-1)**k*.2*k,1)
        m.hit('note/bd',t0,1,.5,wet=.4); m.hit('note/bd',t0+1.2,.6,.5,wet=.4); m.hit('note/bd',t0+1.4,.7,.5,wet=.4)
    m.out('haende-des-titanen-intro',cut=((4.88,.2,.1),(5.42,.25,.1),(6.54,.12,.2),(6.82,.3,.05),(7.10,.3,.05)),room=3.4,drive=1.6)
    m=Mix(24,True); m.bed('liquid/water',.5,p=.75,pan=-.4,lp=4500); m.bed('liquid/water',.4,p=.62,pan=.5); m.bed('block/deadbush/sandblock_version/howlingwind1',.35,p=.65,lp=1800)
    for c,ns in enumerate(((-18,-11,-6,1),(-22,-10,-6,-3),(-15,-8,-3,1),(-20,-8,-4,-1))):
        for k,n in enumerate(ns[:3]): m.put(sus(F,n,6.6,1.6,1.8,.002),c*6,.26,(k-1)*.5,.9)
        for i,j in enumerate((0,2,3,1)): tone(m,H,c*6+i*1.2,ns[j],.38,np.sin(i*2)*.6,1.1)
        m.c('note/bd',c*6,.8,.5,wet=.5); m.c('note/bd',c*6+.3,.5,.5,wet=.5)
    m.c('mob/warden/ambient_2',10,.5,.45,wet=1); m.c('mob/warden/ambient_3',21,.4,.45,wet=1)
    for i in range(9): m.c('mob/parrot/idle%d'%rnd.randint(1,7),rnd.uniform(0,24),.12,rnd.uniform(1.1,1.5),rnd.uniform(-1,1),1.2)
    for t in (4.4,15,18.2): m.c('block/dripstone/break%d'%rnd.randint(1,6),t,.35,.6,rnd.uniform(-.8,.8),.6)
    m.out('haende-des-titanen-loop',3.4,rms=.1)
if __name__=='__main__': {'e':ereignis,'h':wal,'m':zug,'b':kath,'t':titan}[sys.argv[1]]()
