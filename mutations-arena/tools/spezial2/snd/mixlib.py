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

