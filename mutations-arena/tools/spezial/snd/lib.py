import json,glob,subprocess,re,os,urllib.request,numpy as np
from concurrent.futures import ThreadPoolExecutor
A=os.environ.get('MC_ASSETS',os.path.expanduser('~/.minecraft/assets/'))   # Ordner mit indexes/ und objects/
O=json.load(open(A+'indexes/34.json'))['objects']
R=44100
C={}
def get(rel):
    h=O['minecraft/sounds/%s.ogg'%rel]['hash']; p=A+'objects/%s/%s'%(h[:2],h)
    if not os.path.exists(p):
        os.makedirs(os.path.dirname(p),exist_ok=True); d=urllib.request.urlopen('https://resources.download.minecraft.net/%s/%s'%(h[:2],h),timeout=30).read(); open(p,'wb').write(d)
    return p
def raw(rel):
    if rel not in C:
        p=get(rel)
        C[rel]=np.frombuffer(subprocess.run(['ffmpeg','-loglevel','error','-i',p,'-ac','1','-ar',str(R),'-f','f32le','-'],capture_output=True,check=True).stdout,dtype=np.float32).astype(float)
    return C[rel]
