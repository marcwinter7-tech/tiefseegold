"""Fertige Mischungen (<id>-intro|loop|<ereignis>.npy) -> ogg (stereo) + Einträge in sounds.json.
Aufruf: python export.py <ordner mit npy> <resourcepack>
Die Schleife (24 s) bekommt 1 s Überblendung an beiden Enden; das Plugin startet sie alle 24 s neu."""
import json,os,subprocess,sys
import numpy as np
R=44100
def ogg(x,dst):
    os.makedirs(os.path.dirname(dst),exist_ok=True)
    pcm=(np.clip(x,-1,1)*32767).astype('<i2').T.tobytes()
    subprocess.run(['ffmpeg','-loglevel','error','-y','-f','s16le','-ar',str(R),'-ac','2','-i','-','-c:a','libvorbis','-q:a','4','-map_metadata','-1','-fflags','+bitexact','-flags:a','+bitexact',dst],input=pcm,check=True)
E={'krakensturm':('griff','monsterwelle'),'phoenixhorst':('sturzflug','wiedergeburt'),'kippstadt':('kippen','strassenbahn'),'albtraum-jahrmarkt':('glueckrad','geisterbahn'),'weltenbaum':('jahreszeiten','wurzeln')}
src,pack=sys.argv[1:3]; base=os.path.join(pack,'assets/mutationsarena'); sj=os.path.join(base,'sounds.json'); J=json.load(open(sj,encoding='utf-8'))
for i,ev in E.items():
    k=i.replace('-','_')
    for q in ('intro',)+ev: ogg(np.load(os.path.join(src,'%s-%s.npy'%(i,q))),base+'/sounds/spezial/%s_%s.ogg'%(k,q))
    l=np.load(os.path.join(src,i+'-loop.npy')); p=int(.15*R); n=24*R; c=l[:,p:p+n]; assert c.shape[1]==n
    y=np.concatenate([c,c[:,:R]],1).copy(); f=np.linspace(0,1,R); y[:,:R]*=f; y[:,-R:]*=f[::-1]; ogg(y,base+'/sounds/spezial/%s_loop.ogg'%k)
    for q in ('intro','loop')+ev: J['spezial.%s.%s'%(k,q)]={'sounds':[{'name':'mutationsarena:spezial/%s_%s'%(k,q),'stream':True}]}
json.dump(J,open(sj,'w',encoding='utf-8'),indent=2,ensure_ascii=False)
