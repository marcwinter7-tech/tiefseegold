import sys,json,numpy as np
sys.path.insert(0,'/home/user/tiefseegold/mutations-arena/tools/pack-src')
from mcfont import McFont
F=McFont('/tmp/claude-0/s/882507340786/scratchpad/packcache/26.3/assets/minecraft')
o={}
for k,t in {'neonfall':'NEONFALL','label':'SPECIAL-ARENA'}.items():
    w=F.text_width(t,bold=True) if 'bold' in F.text_width.__code__.co_varnames else F.text_width(t)+len(t)
    a=np.zeros((13,w+4,4)); F.draw(a,1,4,t,(1,1,1,1),bold=(k!='label'))
    m=a[...,3]>.5; c=np.nonzero(m.any(0))[0]; r=np.nonzero(m.any(1))[0]; m=m[r[0]:r[-1]+1,c[0]:c[-1]+1]
    o[k]=[''.join('#' if v else '.' for v in row) for row in m]
open('../site/titles.js','w').write('// Schriftzüge aus der Minecraft-Schrift, ein Zeichen je Pixel\nconst TITLES='+json.dumps(o,indent=1)+';\n')
print(chr(10).join(o['neonfall']))
