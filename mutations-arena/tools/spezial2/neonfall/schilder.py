import sys,json,math,random
import numpy as np
from PIL import Image,ImageDraw,ImageFont,ImageFilter
sys.path.insert(0,'/home/user/tiefseegold/mutations-arena/tools/pack-src')
from mcfont import McFont
A='/tmp/claude-0/s/882507340786/scratchpad/packcache/26.3/assets/minecraft'
F=McFont(A); U=ImageFont.truetype('/usr/share/fonts/opentype/unifont/unifont_jp.otf',16)
C=dict(c=(60,240,255),m=(255,50,170),y=(255,220,40),r=(255,45,50),g=(90,255,120),o=(255,140,40),v=(160,90,255),w=(235,245,255),b=(60,120,255))
def mc(t,col,s=1):
    a=np.zeros((13,F.text_width(t)+3,4));F.draw(a,1,3,t,(1,1,1,1));m=a[...,3]>.5
    r=np.nonzero(m.any(1))[0];c=np.nonzero(m.any(0))[0];m=m[r[0]:r[-1]+1,c[0]:c[-1]+1]
    im=np.zeros((*m.shape,4),np.uint8);im[m]=(*col,255);im=Image.fromarray(im);return im.resize((im.width*s,im.height*s),0)
def jp(ch,col,s=1,bold=1):
    im=Image.new('L',(18,18));d=ImageDraw.Draw(im);d.text((0,0),ch,font=U,fill=255)
    if bold:d.text((1,0),ch,font=U,fill=255)
    m=np.array(im)>110;r=np.nonzero(m.any(1))[0];c=np.nonzero(m.any(0))[0];m=m[r[0]:r[-1]+1,c[0]:c[-1]+1]
    o=np.zeros((*m.shape,4),np.uint8);o[m]=(*col,255);o=Image.fromarray(o);return o.resize((o.width*s,o.height*s),0)
def item(n,s): return Image.open(f'{A}/textures/item/{n}.png').convert('RGBA').crop((0,0,16,16)).resize((16*s,16*s),0)
def base(w,h,bg,edge=None):
    im=Image.new('RGBA',(w,h),(*bg,255));d=ImageDraw.Draw(im)
    if edge:d.rectangle((0,0,w-1,h-1),outline=(14,14,20,255));d.rectangle((1,1,w-2,h-2),outline=(*edge,255))
    return im
def glow(im,k=.55,r=2.2):  # weicher Schein der hellen Pixel in die dunkle Fläche
    a=np.array(im).astype(float)[...,:3];l=a.max(-1,keepdims=True);h=np.where(l>150,a,0).astype(np.uint8)
    b=np.array(Image.fromarray(h).filter(ImageFilter.GaussianBlur(r))).astype(float);o=np.clip(np.where(l>150,a,a+b*k),0,255).astype(np.uint8)
    return Image.fromarray(np.dstack([o,np.full(o.shape[:2],255,np.uint8)]))
def mid(im,t,y,x=None): im.alpha_composite(t,((im.width-t.width)//2 if x is None else x,y))
def ln(a,b,t): return tuple(int(a[i]+(b[i]-a[i])*t) for i in range(3))
S={}
def add(n,*fr,fps=0,mode=0): S[n]=dict(f=[glow(f) for f in fr],fps=fps,mode=mode)
# senkrechte Neonschilder
def vert(n,txt,col,edge,bg,s=1):
    g=[jp(c,col,s) for c in txt];h=sum(q.height+3*s for q in g)+7*s;im=base(16*s+10,h+4,bg,edge);y=5*s
    for q in g: mid(im,q,y);y+=q.height+3*s
    add(n,im)
vert('v_ramen','ラーメン',C['y'],C['r'],(38,4,8));vert('v_neon','ネオン',C['m'],C['c'],(10,6,30));vert('v_hotel','ホテル',C['c'],C['m'],(6,12,34))
vert('v_drache','龍電脳',C['r'],C['y'],(26,3,4));vert('v_nacht','夜市場',C['o'],C['o'],(28,10,2));vert('v_schwert','剣道場',C['w'],C['r'],(30,4,6));vert('v_bar','酒バー',C['g'],C['v'],(4,20,14));vert('v_stadt','未来都市',C['v'],C['c'],(12,5,32))
# Latein, waagerecht
def horiz(n,t,col,edge,bg,s=1,pad=4):
    q=mc(t,col,s);im=base(q.width+pad*2+2,q.height+pad*2,bg,edge);mid(im,q,pad);add(n,im)
horiz('h_nudeln','NUDELBAR',C['y'],C['r'],(36,6,4),2,6);horiz('h_neonfall','NEONFALL',C['c'],C['m'],(8,8,28),2,6);horiz('h_open','OFFEN',C['g'],C['g'],(3,22,10));horiz('h_chrom','CHROM & CO',C['w'],C['b'],(8,10,24));horiz('h_club','CLUB ENDE',C['m'],C['v'],(24,4,26),2,6)
horiz('h_24','24/7',C['c'],C['y'],(5,14,26),2,5);horiz('h_waffen','KLINGEN',C['r'],C['o'],(30,5,4));horiz('h_arzt','CHIPDOC',C['g'],C['c'],(4,20,20));horiz('h_sektor','SEKTOR 9',C['y'],C['y'],(24,18,3))
# Laufschrift
t=mc('+++ REGEN BIS MORGEN +++ KOPFGELD: 5000 GOLD +++ SEKTOR 9 GESPERRT +++ TITAN-WARTUNG ABGESAGT ',C['o']);im=base(t.width,12,(16,6,2));im.alpha_composite(t,(0,2));add('ticker',im,mode=2)
t=mc('KAMPF LIVE  ///  WETTEN OFFEN  ///  KEINE GNADE  ///  ',C['c']);im=base(t.width,12,(2,8,20));im.alpha_composite(t,(0,2));add('ticker2',im,mode=2)
# Werbetafeln
def grad(w,h,a,b):
    y=np.linspace(0,1,h)[:,None,None];g=(np.array(a)*(1-y)+np.array(b)*y).repeat(w,1).astype(np.uint8);return Image.fromarray(np.dstack([g,np.full((h,w),255,np.uint8)]),'RGBA')
fr=[]
for f in range(4):
    im=grad(96,64,(28,4,60),(120,10,90));d=ImageDraw.Draw(im);im.alpha_composite(item('ender_eye',3),(8,8+[0,1,2,1][f]));R=random.Random(4)
    for i in range(16): x,y=R.randrange(4,92),(R.randrange(64)-f*4*(1+i%2))%64;d.point((x,y),fill=(220,160,255,255));d.point((x+1,y),fill=(160,80,255,255))
    im.alpha_composite(mc('ENDER',C['c'],1),(60,14));im.alpha_composite(mc('COLA',C['w'],1),(63,25));im.alpha_composite(mc('ZISCHT!',C['y']),(54,48));fr.append(im)
add('w_cola',*fr,fps=4)
fr=[]
for f in range(2):
    im=grad(64,96,(3,40,16),(4,14,10));d=ImageDraw.Draw(im);k=(120,255,110) if f==0 else (170,255,140)
    d.rectangle((12,10,51,49),fill=(*ln((20,90,30),k,.62),255))
    R=random.Random(2)
    for i in range(8):
        for j in range(8): d.rectangle((12+i*5,10+j*5,16+i*5,14+j*5),fill=(*ln((30,120,40),k,R.random()),255))
    for a,b,c,e in [(1,2,2,3),(5,2,6,3),(3,4,4,6),(2,5,2,7),(5,5,5,7)]: d.rectangle((12+a*5,10+b*5,16+c*5,14+e*5),fill=(4,14,6,255))
    mid(im,mc('CREEPER',C['w']),60);mid(im,mc('BOOM',C['y'],2),72);fr.append(im)
add('w_creeper',*fr,fps=.8)
fr=[]
for f in range(4):
    im=grad(96,64,(70,8,6),(20,3,10));d=ImageDraw.Draw(im);im.alpha_composite(item('mushroom_stew',3),(6,14))
    for i in range(3):
        for y in range(12):
            x=18+i*10+round(2*math.sin((y+f*3)*.9+i));d.rectangle((x,14-y//1,x+1,14-y),fill=(255,220,190,255-y*18))
    im.alpha_composite(mc('NETHER',C['r']),(56,14));im.alpha_composite(mc('NUDELN',C['y']),(56,25));im.alpha_composite(jp('辛',C['o']),(66,40));fr.append(im)
add('w_nudeln',*fr,fps=4)
fr=[]
for f in range(6):
    im=grad(128,72,(18,4,60),(255,70,130));d=ImageDraw.Draw(im)
    for y in range(-22,23):
        if y>2 and (y+f//3)%6<2: continue
        w=int(math.sqrt(22*22-y*y));d.line((64-w,34+y,64+w,34+y),fill=(*ln((255,230,80),(255,60,120),(y+22)/44),255))
    d.rectangle((0,48,127,71),fill=(10,4,36,255))
    for x in range(-12,13): d.line((64+x*5,48,64+x*22,71),fill=(60,220,255,255))
    for i in range(5):
        q=((i+f/6)/5)**2;y=48+int(q*23);d.line((0,y,127,y),fill=(60,220,255,255))
    q=mc('PARADIES',C['w'],1);mid(im,q,5);fr.append(im)
add('w_sonne',*fr,fps=6)
fr=[]
for f in range(8):
    im=grad(128,64,(4,20,40),(3,6,20));d=ImageDraw.Draw(im);op=[1,1,1,1,1,.45,.05,.5][f];cx=64+[0,0,8,8,8,8,0,0][f];H=int(20*op)+1
    for x in range(128):
        u=(x-64)/54
        if abs(u)<1:
            h=H*(1-u*u)
            for y in range(64):
                v=y-26
                if abs(v)<h:
                    r=math.hypot(x-cx,v);d.point((x,y),fill=(*((6,8,16) if r<7 else (255,255,255) if math.hypot(x-cx+5,v+5)<3 else ln((40,255,255),(10,90,200),(r-7)/13) if r<20 and int(math.degrees(math.atan2(v,x-cx)))%18>4 else (20,140,200) if r<21 else (190,225,240)),255))
                elif abs(v)<h+2: d.point((x,y),fill=(255,50,170,255))
    im.alpha_composite(mc('WIR SEHEN DICH',C['m']),(26,54));fr.append(im)
add('w_auge',*fr,fps=2.5)
fr=[]
for f in range(4):
    im=grad(64,96,(40,4,4),(10,2,4));im.alpha_composite(item('redstone',3),(8,8));d=ImageDraw.Draw(im);pts=[(x,66+int((1 if (x//6+f*2)%8 in(3,) else -1 if (x//6+f*2)%8==4 else 0)*8)) for x in range(3,61)];d.line(pts,fill=(255,60,50,255));mid(im,mc('REDSTONE',C['w']),77);mid(im,mc('TECHNIK',C['r']),86);fr.append(im)
add('w_redstone',*fr,fps=4)
fr=[]
for f in range(2):
    im=grad(64,96,(70,40,2),(20,8,2));im.alpha_composite(item('golden_apple',3),(8,10-f));mid(im,mc('GOLD',C['y'],2),62);mid(im,mc('EWIG JUNG',C['w']),82);fr.append(im)
add('w_apfel',*fr,fps=1.2)
im=grad(96,64,(30,2,8),(6,2,8));im.alpha_composite(item('netherite_sword',3),(4,8));im.alpha_composite(mc('KLINGE',C['r']),(54,16));im.alpha_composite(mc('ONI-9',C['w']),(56,28));im.alpha_composite(jp('鬼',C['y']),(64,42));add('w_klinge',im)
im=grad(96,64,(2,40,44),(3,10,26));im.alpha_composite(item('axolotl_bucket',3),(5,8));im.alpha_composite(mc('AXO',C['m'],1),(62,14));im.alpha_composite(mc('TIERE',C['w']),(57,26));im.alpha_composite(mc('SYNTH.',C['c']),(55,44));add('w_axo',im)
# Konzernzeichen am Hauptturm
im=base(64,64,(10,2,4));d=ImageDraw.Draw(im)
for r in (30,29,28): d.ellipse((32-r,32-r,31+r,31+r),outline=(*C['r'],255))
q=jp('鬼',C['r'],3);mid(im,q,(64-q.height)//2);add('logo',im)
# Packen
W=1024;x=y=h=0;im=Image.new('RGB',(W,1024));o={}
for n,s in sorted(S.items(),key=lambda q:-q[1]['f'][0].height):
    w,H=s['f'][0].size;N=len(s['f'])
    if s['mode']==2: pass
    if x+w*N>W: x=0;y+=h;h=0
    for i,f in enumerate(s['f']): im.paste(f.convert('RGB'),(x+i*w,y))
    o[n]=[x,y,w,H,N,s['fps'],s['mode']];x+=w*N;h=max(h,H)
HH=y+h;P=2**math.ceil(math.log2(HH));im=im.crop((0,0,W,P));im.quantize(255).save('../site/schilder.png',optimize=True);open('../site/schilder.js','w').write('// Lage je Schild im Bild: x, y, Breite, Höhe, Bilder, Bilder je Sekunde, Art (2 = Laufschrift)\nconst SCHILD='+json.dumps(o)+',SCHILD_G=[%d,%d];\n'%(W,P));print(HH,P,len(o));im.resize((1400,int(1400*P/W)),0).save('atlas.png')
