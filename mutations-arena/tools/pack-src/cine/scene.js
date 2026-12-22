// Szenen der sechs Sonder-Seltenheiten, als Einzelbilder für das Ressourcenpaket.
// Einheiten: A/B in GUI-Pixeln, D in halben GUI-Pixeln; gezeichnet wird direkt in Z Texturpixeln je GUI-Pixel (scharf, ohne Herunterrechnen).
const $=i=>document.getElementById(i);
const BG=new Image();BG.src='bg.jpg';
const h=i=>{const x=Math.sin(i*127.1+311.7)*43758.5453;return x-Math.floor(x)},cl=(x,a=0,b=1)=>Math.max(a,Math.min(b,x)),pr=(t,a,b)=>cl((t-a)/(b-a)),mix=(a,b,u)=>a+(b-a)*u,eo=u=>1-(1-u)**3,ei=u=>u*u*u,back=u=>1+2.7*((u-1)**3)+1.7*((u-1)**2),TAU=Math.PI*2;
const mk=(w,h)=>{const c=document.createElement('canvas');c.width=w;c.height=h;const x=c.getContext('2d');x.imageSmoothingEnabled=false;return x};
// ---------- Pixel-Symbole
const SP={
bolt:[`.....wwww..|....wyyy...|...wyyy....|..wyyyyww..|.wyyyyyyw..|...wyyyw...|...wyyw....|..wyyw.....|..wyw......|.wyw.......|.ww........`,{w:'#fff',y:'#ffe07a'}],
aegis:[`gggggwggggg|gbbbbwbbbbg|gbbbwwwbbbg|gbbwwywwbbg|gbwwyyywwbg|gbbwwywwbbg|gbbbwwwbbbg|.gbbbwbbbg.|.gbbbwbbbg.|..gbbwbbg..|...ggwgg...|.....g.....`,{g:'#ffd76a',w:'#fff',b:'#8fc8ff',y:'#ffb93b'}],
scales:[`......w......|.wwwwwgwwwww.|.w....g....w.|w.w...g...w.w|w.w...g...w.w|bbb...g..yyyy|.b....g...yy.|......g......|......g......|.....ggg.....|...wwwwwww...`,{w:'#fff',g:'#ffd76a',b:'#8fc8ff',y:'#ffb93b'}],
sun:[`......w......|..w...y...w..|...y.....y...|.....www.....|....wyyyw....|...wyyyyyw...|wy.wyywyyw.yw|...wyyyyyw...|....wyyyw....|.....www.....|...y.....y...|..w...y...w..|......w......`,{w:'#fff',y:'#ffe07a'}],
err:[`ccccccccccc|c.........c|c.m.m.m.m.c|c..m...m..c|c.m.m.m.m.c|c.........c|c..wwwww..c|c.w.....w.c|c.........c|ccccccccccc|....mmm....|..mmmmmmm..`,{c:'#35f2ff',m:'#ff3ec8',w:'#fff'}],
lag:[`wwwwwwwww|.c.....c.|.cmmmmmc.|..cmmmc..|...cmc...|...cmc...|..c.m.c..|.c..m..c.|.c.mmm.c.|wwwwwwwww`,{w:'#fff',c:'#35f2ff',m:'#ff3ec8'}],
copy:[`cccccccc....|c......c....|c.cccc.mmmmm|c......m....|c.cccc.m.www|c......m....|c.ccc..m.www|cccccccm....|....m..m.www|....mmmmmmmm`,{c:'#35f2ff',m:'#ff3ec8',w:'#fff'}],
blue:[`wwwwwwwwwwwww|wbbbbbbbbbbbw|wbwbbwbbwbbbw|wbbbbbbwbbbbw|wbbbbbbwbbbbw|wbwbbwbbwbbbw|wbbbbbbbbbbbw|wwwwwwwwwwwww|.....www.....|...mmmmmmm...`,{w:'#fff',b:'#2a5bff',m:'#ff3ec8'}],
egg:[`....pppp....|...pvvppp...|..pvvppppp..|.pvvppggppp.|.pvpppgpppp.|ppppppppppdp|pppggppppdpp|ppgpppppppdp|ppppppggpppp|.ppppgpppdp.|.pdppppppdp.|..pddpppdp..|...pddddp...`,{p:'#2fbf8f',v:'#b8ffe0',g:'#ffd76a',d:'#1b6b5a'}],
baby:[`...gg..gg....|..pppppp.....|..pwkppk.....|..pppppp...d.|...prrp...dd.|.d.pppp..dp..|dpdyyyppdp...|.dpyyyppp....|..pyyyppp....|..pp..pp.....`,{p:'#35d69b',g:'#ffd76a',w:'#fff',k:'#10241d',r:'#ff7a5c',y:'#eaffc9',d:'#1f8c6c'}],
dragon:[`d.....gg..gg.....d|dd....pppppp....dd|ddd...pkppkp...ddd|dddd..pppppp..dddd|ddddd..prrp..ddddd|dddddd.pppp.dddddd|d.ddddppyyppdddd.d|...dddpyyyypddd...|....ddpyyyypdd....|......pyyyyp......|......ppyypp...p..|......pp..pp..pp..|.....gg....ggpp...`,{p:'#2fe08f',g:'#ffd76a',k:'#ff5a2a',r:'#ff9e2c',y:'#eaffc9',d:'#157a5c'}],
sword:[`..........aa|.........abb|........abb.|.......abb..|......abb...|.....abb....|.c..abb.....|.ccabb......|..ccb.......|..dcc.......|.d..cc......|d...........`,{a:'#c98a5a',b:'#8a4a2a',c:'#5a4636',d:'#3a2a1e'}],
cocoon:[`......n......|......n......|.....www.....|....wwtww....|...wtwwwtw...|...wwwtwww...|...twwwwwt...|...wwtwwww...|...wwwwtww...|....twwww....|.....wtw.....|......w......`,{n:'#8a6a45',w:'#e9f2d8',t:'#a9c99a'}],
moth:[`bb...n.n...bb|bggb..n..bggb|bgygb.n.bgygb|bggggbnbggggb|.bggggnggggb.|..bbbbnbbbb..|..bgggngggb..|.bgyggnggygb.|.bggb.n.bggb.|..bb..n..bb..`,{b:'#1b7a63',g:'#4fe0ae',y:'#ffe07a',n:'#e9f2d8'}],
seed:[`.....g...|....gg...|...bbbb..|..bllbbb.|.bllbbbbb|.blbbbbbb|.bbbbbbdb|..bbbbdb.|...bddb..`,{b:'#a8713f',l:'#e0b27a',d:'#6b4423',g:'#4fe0ae'}],
sprout:[`.gg.....gg.|gllg...gllg|glllg.gllgg|.gllgsgllg.|..gggsggg..|.....s.....|.....s.....|....ss.....|...bbbbb...|..bbbbbbb..`,{g:'#23a06f',l:'#7ff0bd',s:'#5fae5a',b:'#6b4423'}],
tree:[`.....gggggg.....|...ggllgglggg...|..gllgygggllgg..|.gllggggglggygg.|gglggygglllggggg|gggglllggggyglgg|.ggggggnnggggg..|...gg.nnnn.gg...|......nnn.......|......nnn.......|.....nnnnn......|...nnn.nn.nnn...`,{g:'#1f9a68',l:'#6ff0b4',y:'#ffe07a',n:'#7a5230'}]};
SP.blank=['.',{}];
// LAYER: 'base' = Szene mit neutraler Karte, 'card' = nur kartenabhängige Teile (Evolution)
let LAYER='base',STG=null;
const BLANK=['','','',['blank']],BLANK3=['','','',['blank','blank','blank']];
const PALS={sword2:{a:'#fff',b:'#a9b8cc',c:'#ffd76a',d:'#7a5230'},sword3:{a:'#fff6c9',b:'#ff8a2a',c:'#ffd76a',d:'#b0351a'}};
const cache={};
const spr=(n,mono)=>{const key=n+(mono||'');if(cache[key])return cache[key];const p=PALS[n],[rows,pal]=SP[p?'sword':n],r=rows.split('|'),x=mk(Math.max(...r.map(a=>a.length)),r.length);r.forEach((l,j)=>[...l].forEach((ch,i)=>{if(ch!='.'){x.fillStyle=mono||(p||pal)[ch];x.fillRect(i,j,1,1)}}));return cache[key]=x.canvas};
const put=(g,n,x,y,k,mono)=>{const s=spr(n,mono);g.drawImage(s,Math.round(x-s.width*k/2),Math.round(y-s.height*k/2),s.width*k,s.height*k)};
// ---------- Karten
const K={
god:{n:'Göttlich',c:'#ffe9a8',ch:'1 %',dur:9,rule:'<b>Jede göttliche Karte gibt es nur einmal pro Match.</b> Hat sie einer gezogen, bekommt sie kein anderer mehr. Alle sehen, dass jemand göttlich gezogen hat, aber nicht welche Karte.',odd:'ab der 2. Ziehung, seltener als Verflucht',cards:[
 ['Zorn des Himmels','Passiv','Jeder 5. volle Treffer ruft einen Blitz: 4 wahrer Schaden an allen Gegnern im Umkreis von 3 Blöcken.',['bolt']],
 ['Aegis','Passiv','Alle 8 s fängt ein goldener Schild den nächsten Treffer komplett ab und wirft ihn auf den Angreifer zurück.',['aegis']],
 ['Waage der Götter','Passiv','Hast du weniger Leben als dein Gegner, machst du 25 % mehr Schaden. Hast du mehr, nimmst du 25 % weniger.',['scales']],
 ['Jüngster Tag','Aktiv, 1× pro Runde','6 s lang wird es taghell: Alle Gegner leuchten durch Wände und können sich nicht heilen. Du bist 20 % schneller.',['sun']]]},
glitch:{n:'Glitch',c:'#ff62d4',ch:'3 %',dur:9,rule:'<b>Die Karte hält sich nicht an die Regeln.</b> Sie wirkt jede Runde oder jeden Treffer ein bisschen anders. Stark, aber du kannst dich nie ganz darauf verlassen.',odd:'ab der 1. Ziehung, etwa so selten wie Verflucht',cards:[
 ['Fehler 404','Passiv','Du bekommst jede Runde eine andere zufällige epische Mutation. Welche, steht erst beim Rundenstart da.',['err']],
 ['Lag','Passiv','30 % des Schadens gegen dich kommen erst 3 s später an. Besiegst du vorher jemanden, wird dieser Schaden gelöscht.',['lag']],
 ['Copy & Paste','Passiv','Zu jedem Rundenstart kopierst du eine zufällige Mutation deines Gegners, nur für diese Runde.',['copy']],
 ['Bluescreen','Aktiv, 35 s','Der anvisierte Gegner sieht 2 s lang nur Bildfehler, und seine Hotbar wird durcheinandergewürfelt.',['blue']]]},
evo:{n:'Evolution',c:'#4fe0ae',ch:'5 %',dur:9,rule:'<b>Die Karte startet schwach und wächst in 3 Stufen.</b> Jede hat ihre eigene Aufgabe. Schaffst du sie, entwickelt sich die Karte mitten im Match weiter, mit einer kurzen Animation.',odd:'nur in den ersten 3 Ziehungen, damit sie Zeit zum Wachsen hat',cards:[
 ['Drachenei','Passiv',['Ei: +2 Leben','3 Kills: Babydrache, beißt alle 3 s für 1 Schaden','6 Kills: Feuerdrache, speit alle 4 s Feuer für 3 Schaden'],['egg','baby','dragon']],
 ['Rostige Klinge','Passiv',['Rostig: +3 % Schaden','2 Rundensiege: geschärft, +10 % Schaden','5 Rundensiege: lodernd, +18 % Schaden, setzt in Brand'],['sword','sword2','sword3']],
 ['Kokon','Passiv',['Kokon: 8 % weniger Schaden, 5 % langsamer','4 Runden: Falter, 10 % schneller','8 Runden: Königsfalter, dazu ein Doppelsprung'],['cocoon','moth','moth']],
 ['Saatkorn','Passiv',['Samen: heilt 1 Leben alle 8 s','30 Leben geheilt: Spross, alle 5 s','90 Leben geheilt: Weltenbaum, alle 3 s, auch deinen Partner'],['seed','sprout','tree']]]}};
const OLD={epic:['#b067ff','EPISCH'],leg:['#ffb13b','LEGENDÄR'],myth:['#ff3b6b','MYTHISCH'],curse:['#8bff3a','VERFLUCHT'],secret:['#4dfff3','SECRET']};
const FR={};for(const k of['myth','curse','secret'])FR[k]=[0,1,2,3].map(i=>{const m=new Image();m.src=`frame_${k}_${i}.png`;return m});
const fc=mk(56,100);
function frame(kind,t,stage){const g=fc;g.clearRect(0,0,56,100);if(FR[kind]){g.drawImage(FR[kind][((Math.floor(t*6.67)%4)+4)%4],0,0);return}const R=(c,x,y,w,q)=>{g.fillStyle=c;g.fillRect(x,y,w,q)};
 if(kind=='back'){R('#3a3548',0,0,56,100);R('#1a1622',2,2,52,96);R('#2d2839',5,5,46,90);R('#1a1622',6,6,44,88);for(let i=0;i<12;i++){R('#4a4360',28-i,38+i,1,1);R('#4a4360',28+i,38+i,1,1);R('#4a4360',28-i,62-i,1,1);R('#4a4360',28+i,62-i,1,1)}R('#4a4360',26,48,5,5);return}
 const per=(f)=>{for(let i=0;i<100;i++){for(const x of[0,1,2,3,4,51,52,53,54,55])R(f(x<5?i:200-i+56,x<5?x:55-x,x,i),x,i,1,1)}for(let x=5;x<51;x++)for(let q=0;q<5;q++){R(f(x+280,q,x,q),x,q,1,1);R(f(x+120,q,x,99-q),x,99-q,1,1)}};
 let a,b,ink;
 if(kind=='god'){a='#7fb8f0';b='#0d1a33';per((p,q,x,y)=>{if(q==0||q==4)return'#d9a93a';const v=h(Math.floor(x/2)*7+Math.floor(y/3)*13);const s=Math.sin(p*.09-t*2.4);return s>.93?'#ffffff':s>.8?'#fff3c4':v>.86?'#b9c6da':v>.7?'#dfe6f2':'#f4f7ff'})}
 else if(kind=='glitch'){a='#8a1f8f';b='#0a0714';per((p,q,x,y)=>{const n=Math.floor(t*7),bl=h(Math.floor(p/7)*3+n*.37%5);if(q==0)return'#05040a';if(bl>.82)return h(p+q*9+n)>.5?'#fff':'#05040a';return bl>.5?'#ff3ec8':bl>.18?'#35f2ff':'#1b1230'})}
 else if(kind=='evo'){a='#1f8f6c';b='#07160f';per((p,q,x,y)=>{if(q==0||q==4)return'#3a2413';const v=(Math.sin(p*.5+q*2)+Math.sin(p*.17))*.5;return v>.45?'#a8713f':v>-.2?'#7a4f2a':'#5a3819'});const m=stage==null?1:(stage+1)/3;for(let i=0;i<26;i++){if(h(i+3)>m)continue;const s=h(i+60),L=i%2;const x=L?52:1,y=6+s*86;const w=Math.round(Math.sin(t*2+i));R('#23a06f',x+(L?-1:0),y,3,2);R('#7ff0bd',x+(L?w*.5:1),y-1,2,2)}}
 else{const c=OLD[kind][0];a=c;b='#120a16';per((p,q)=>q==0?'#00000088':Math.sin(p*.08-t*2)>.6?'#ffffffcc':c)}
 R(b,5,5,46,90);R(a,8,17,40,35);
 const n=7;for(let y=0;y<33;y++)for(let x=0;x<38;x++){const d=Math.hypot(x-18.5,(y-16)*1.1)/22,k=cl(1-Math.floor(d*n)/n);g.globalAlpha=1-k*.85;R(b,9+x,18+y,1,1)}g.globalAlpha=1;
 if(kind=='god'){for(let i=0;i<8;i++){const q=i*TAU/8+t*.35;for(let r=8;r<24;r+=1){const x=28+Math.cos(q)*r,y=34+Math.sin(q)*r;if(x>9&&x<47&&y>18&&y<51){g.globalAlpha=.5*(1-r/24);R('#fff3c4',x,y,1,1)}}}g.globalAlpha=1}
 if(kind=='glitch')for(let i=0;i<7;i++){const s=Math.floor(t*6)+i*9;R(i%2?'#35f2ff':'#ff3ec8',9+h(s)*30,18+h(s+4)*32,2+h(s+2)*8,1)}
 if(kind=='evo')for(let i=0;i<9;i++){const q=(h(i)+t*.12)%1;R('#7ff0bd',10+h(i+20)*36+Math.sin(t+i)*1.5,51-q*32,1,1)}
 R(K[kind]?K[kind].c:a,7,82,42,12);}
function card(g,kind,cx,cy,k,t,cd,sx=1,al=1){const stg=cd&&cd[3].length>1?(STG!=null?STG:Math.floor(t/.6)%3):0;frame(kind,t,kind=='evo'?stg:null);g.save();g.globalAlpha=al;g.translate(cx,cy);g.scale(sx,1);g.imageSmoothingEnabled=false;g.drawImage(fc.canvas,-28*k,-50*k,56*k,100*k);
 if(kind!='back'){const c=K[kind]?K[kind].c:OLD[kind][0];g.textAlign='center';g.textBaseline='middle';
  if(cd){const s=spr(cd[3][stg]),f=Math.min(2,Math.floor(34/s.width*2)/2,Math.floor(30/s.height*2)/2),jx=kind=='glitch'&&h(Math.floor(t*5))>.75?2:0;if(jx){put(g,cd[3][stg],-2*k,-16*k,f*k,'#35f2ff');put(g,cd[3][stg],2*k,-16*k,f*k,'#ff3ec8')}put(g,cd[3][stg],0,-16*k+Math.round(Math.sin(t*2)*k),f*k)}
  g.fillStyle=c;g.font=`${6.91*k}px "Jersey 10",sans-serif`;g.fillText(K[kind]?K[kind].n.toUpperCase():OLD[kind][1],0,-(FR[kind]?36.4:38.6)*k);
  if(cd){g.fillStyle='#fff';const w=cd[0].split(' ');let L=[''];g.font=`${7.94*k}px "Jersey 10",sans-serif`;for(const q of w){const n=(L[L.length-1]+' '+q).trim();if(g.measureText(n).width>44*k&&L[0])L.push(q);else L[L.length-1]=n}L.forEach((l,i)=>g.fillText(l,0,(12+(i-(L.length-1)/2)*7.5)*k));
   if(kind=='evo'){for(let i=0;i<3;i++){g.fillStyle=i<=stg?'#7ff0bd':'#2a4a3c';g.fillRect((-10+i*8)*k,23.5*k,5*k,3*k)}}else{g.fillStyle=c;g.font=`${5.89*k}px "Jersey 10",sans-serif`;g.fillText(cd[1].split(',')[0],0,25*k)}}
  if(!FR[kind]){g.fillStyle='#120f1c';g.font=`${9.47*k}px "Jersey 10",sans-serif`;g.fillText('WÄHLEN',0,38.6*k)}}
 g.restore()}
// ---------- Bühne
const D=$('stage').getContext('2d',{willReadFrequently:true}),A=mk(8,8),B=mk(8,8),T1=mk(8,8),T2=mk(8,8);
// Bühne: 512x256 GUI-Pixel, Ausschnitt (-16, 8) der alten 480x270-Bühne
let Z=2;const size=z=>{Z=z;for(const g of[D,A,B,T1,T2]){g.canvas.width=512*z;g.canvas.height=256*z}
 for(const g of[D,T1])g.setTransform(z/2,0,0,z/2,16*z,-8*z);for(const g of[A,B])g.setTransform(z,0,0,z,16*z,-8*z);for(const g of[D,A,B,T1,T2])g.imageSmoothingEnabled=false};
const raw=(g,c,ox=0,oy=0)=>{g.save();g.setTransform(1,0,0,1,0,0);g.imageSmoothingEnabled=false;g.drawImage(c,Math.round(ox*Z/2),Math.round(oy*Z/2));g.restore()};
const cut=(g,c,x,y,w,q,dx,dy)=>{const f=Z/2,R=Math.round;g.save();g.setTransform(1,0,0,1,0,0);g.imageSmoothingEnabled=false;const X=R((x+32)*f),Y=R((y-16)*f),W=R((x+w+32)*f)-X,Q=R((y+q-16)*f)-Y;g.drawImage(c,X,Y,W,Q,X+R((dx-x)*f),Y+R((dy-y)*f),W,Q);g.restore()};
const wipe=g=>{g.save();g.setTransform(1,0,0,1,0,0);g.clearRect(0,0,1024,512);g.restore()};
let TITLE=null;
const vignette=()=>{const e=(x0,y0,x1,y1,x,y,w,q)=>{const r=D.createLinearGradient(x0,y0,x1,y1);r.addColorStop(0,'rgba(8,6,16,1)');r.addColorStop(.35,'rgba(8,6,16,.62)');r.addColorStop(1,'rgba(8,6,16,0)');D.fillStyle=r;D.fillRect(x,y,w,q)};
 e(-32,0,60,0,-32,0,92,540);e(992,0,900,0,900,0,92,540);e(0,16,0,54,-32,16,1024,38);e(0,528,0,490,-32,490,1024,38)};
const P=(g,c,x,y,s=1,q=s)=>{g.fillStyle=c;const r=v=>Math.round(v*Z)/Z,m=1/Z;g.fillRect(r(x),r(y),Math.max(m,r(s)),Math.max(m,r(q)))};
const ring=(g,c,cx,cy,rx,ry,n,s=2,o=0)=>{for(let i=0;i<n;i++)P(g,c,cx+Math.cos(i/n*TAU+o)*rx,cy+Math.sin(i/n*TAU+o)*ry,s)};
const title=(...a)=>{TITLE=a};
const drawTitle=(s,c,y,u,sub,gl)=>{y-=16;if(u<=0)return;D.textAlign='center';D.textBaseline='middle';D.font='90px "Jersey 10",sans-serif';const L=[...s],W=L.map(q=>D.measureText(q).width+6),tot=W.reduce((a,b)=>a+b);let x=480-tot/2;L.forEach((q,i)=>{const v=cl(u*(L.length+4)-i,0,1);if(v>0){const yy=y-(1-back(v))*70;D.globalAlpha=cl(v*2);const X=x+W[i]/2;D.fillStyle='#0008';D.fillText(q,X+5,yy+6);if(gl){D.fillStyle='#35f2ff';D.fillText(q,X-gl,yy);D.fillStyle='#ff3ec8';D.fillText(q,X+gl,yy+1);D.fillStyle='#fff'}else D.fillStyle=Array.isArray(c)?c[i%c.length]:c;D.fillText(q,X,yy)}x+=W[i]});if(sub){D.globalAlpha=pr(u,.7,1);D.font='34px "Jersey 10",sans-serif';D.fillStyle='#000a';D.fillText(sub,482,y+50);D.fillStyle='#fff';D.fillText(sub,480,y+48)}D.globalAlpha=1};
function base(dim){A.globalAlpha=1;A.fillStyle='#14111f';A.fillRect(-16,0,512,270);if(BG.complete&&BG.naturalWidth){A.imageSmoothingEnabled=true;A.imageSmoothingQuality='high';A.drawImage(BG,-16,0,512,270);A.imageSmoothingEnabled=false}A.fillStyle=`rgba(8,6,16,${dim})`;A.fillRect(-16,0,512,270);wipe(B)}
const blit=(g,x=0,y=0)=>raw(D,g.canvas,x,y);
const sides=()=>{};
// Start an der Kartenposition des Menüs (Mitte 480/170, Größe 2.0)
const go=t=>eo(pr(t,1.1,1.75));
const feather=(g,x,y,a,L,w,c1,c2)=>{for(let i=0;i<L;i++){const q=Math.sin(Math.min(1,(i+2)/L)*Math.PI*.9+.15)*w,cx=x+Math.cos(a)*i,cy=y+Math.sin(a)*i;for(let j=-q;j<=q;j++)P(g,Math.abs(j)<.6?'#e6d6a0':i>L*.72?c2:c1,cx-Math.sin(a)*j,cy+Math.cos(a)*j)}};
const EASE0=278;
const SC={
god(t,cd){const hit=pr(t,3,3.12),imp=t>3.05?Math.exp(-(t-3.05)*4):0,sh=imp*14,sx=(h(Math.floor(t*40))-.5)*sh,sy=(h(Math.floor(t*40)+9)-.5)*sh,open=pr(t,1.5,3),glow=pr(t,3.05,3.6);
 base(mix(.35,.8,pr(t,1.1,2))-glow*.25);
 // Himmel reißt auf
 const cu=eo(pr(t,1.1,2.3));if(cu>0){const w=ei(open)*34+glow*26;for(let y=0;y<96;y++){const e=(w*(1-y/96)+(h(Math.floor(y/5))-.5)*8*cl(open*3)),q=Math.max(0,e);if(open>.05){P(A,'#ffe9a8',240-q-2,y,q*2+4,1);P(A,'#fff',240-q,y,q*2,1)}}
  for(let r=0;r<3;r++)for(let i=0;i<26;i++){const s=i<13?-1:1,base0=(i%13)*22+h(i+r*40)*18,x=240+s*(base0+mix(300,10+w*1.25,cu)+Math.sin(t*.5+i)*3),y=6+r*15+h(i*3+r)*14,R=15+h(i+r*9)*13,near=cl(1-Math.abs(x-240)/150)*cl(open*1.4+glow);const cc=['#10142a','#1c2344','#2b3560'][r],bl=(c,ox,oy)=>{A.fillStyle=c;for(const[dx,dy,m]of[[0,0,1],[-R*.75,R*.22,.62],[R*.75,R*.22,.62]]){A.beginPath();A.arc(x+dx+ox,y+dy+oy,R*m,0,TAU);A.fill()}};if(near>.05){A.globalAlpha=near;bl('#ffe2a0',-s*3,3);A.globalAlpha=1}bl(cc,0,0)}}
 // Strahlen hinter der Karte
 if(glow>0){for(let i=0;i<16;i++){const a=i*TAU/16+t*.16,L=glow*300,wd=i%2?.045:.08;A.globalAlpha=(i%2?.16:.26)*glow;A.fillStyle=i%2?'#fff':'#ffd76a';A.beginPath();A.moveTo(240,140);A.lineTo(240+Math.cos(a-wd)*L,140+Math.sin(a-wd)*L);A.lineTo(240+Math.cos(a+wd)*L,140+Math.sin(a+wd)*L);A.fill()}A.globalAlpha=1}
 // Lichtsäule
 if(hit>0){const w=(26+Math.sin(t*9)*2)*(t<3.5?mix(2.6,1,pr(t,3,3.5)):1),yb=225*eo(hit);[['#ffd76a',1.5,.25],['#fff3c4',1.1,.45],['#fff',.6,.8]].forEach(([c,m,al])=>{A.globalAlpha=al*(t>6.3?mix(1,.45,pr(t,6.3,7)):1);A.fillStyle=c;A.fillRect(Math.round(240-w*m),0,Math.round(w*m*2),yb)});A.globalAlpha=1;for(let i=0;i<5;i++){const u=(t-3.05-i*.22)/.9;if(u>0&&u<1){A.globalAlpha=1-u;ring(A,'#ffe9a8',240,226,eo(u)*190,eo(u)*34,120,2);A.globalAlpha=1}}
  for(let i=0;i<60;i++){const u=((t-3.05)*(.35+h(i)*.5)+h(i+70))%1;P(A,i%3?'#ffe07a':'#fff',240+(h(i+9)-.5)*150,232-u*210,h(i+4)>.7?3:2)}}
 // Flügel
 const wg=back(pr(t,3.7,4.7));if(t>3.7){for(const s of[-1,1])for(let L=0;L<3;L++)for(let i=0;i<10-L;i++){const f=i/(9-L),a0=-1.5+f*(1.75-.12*L)+Math.sin(t*1.7)*.05*(1-f),a=mix(1.35,a0,wg),len=(96-L*24)*(1-.35*f)*cl(wg+.05),ang=s>0?a:Math.PI-a;feather(A,240+s*(22+i*1.2),126+i*2.4,ang,len,4.2-L*.4,['#cfe2ff','#eef5ff','#ffffff'][L],['#8fb9ee','#ffe9b0','#ffd76a'][L])}}
 blit(A,sx,sy);sides(t,mix(1,.22,pr(t,1.3,2)));
 const lift=eo(pr(t,3.1,3.8))*24,sp=pr(t,3.15,4.35),ang=eo(sp)*Math.PI*5,f=t<3.15?1:Math.cos(ang),k=t<3.1?mix(2,2.7,go(t)):mix(2.7,3.35,eo(pr(t,3.1,4.2)));
 card(D,f>=0&&t<4.35||t<3.15?(Math.floor((ang+Math.PI/2)/Math.PI)%2?'god':'back'):(Math.floor((ang+Math.PI/2)/Math.PI)%2?'god':'back'),480+sx,mix(170,EASE0,go(t))-lift+sy,k,t,Math.floor((ang+Math.PI/2)/Math.PI)%2?cd:null,Math.max(.04,Math.abs(f)));
 // Heiligenschein, Federn
 const ha=pr(t,4.3,4.8);if(ha>0){for(let i=0;i<60;i++){const a=i/60*TAU+t*.8,z=Math.sin(a);P(B,i%5==0?'#fff':'#ffd76a',240+Math.cos(a)*44*back(ha),40-lift*.2+z*8+Math.sin(t*1.8)*2,z>0?3:2)}}
 if(t>3.9)for(let i=0;i<22;i++){const u=((t-3.9)*(.13+h(i)*.08)+h(i+33)*.9);const v=u%1.15;if(u<h(i+33)*.9+.0)continue;feather(B,h(i+5)*480+Math.sin(t*1.4+i)*14,-14+v*290,Math.sin(t*1.4+i)*.8+.4,9+h(i)*6,1.7,'#fff',i%2?'#ffd76a':'#cfe2ff')}
 blit(B,sx,sy);if(hit>0&&t<3.5){D.globalAlpha=.85*(1-pr(t,3.08,3.5));D.fillStyle='#fffdf0';D.fillRect(-32,0,1024,540);D.globalAlpha=1}
 title('GÖTTLICH','#ffe9a8',470,pr(t,4.9,5.9),'Nur einmal pro Match')},
glitch(t,cd){const n=Math.floor(t*12),j=pr(t,1.3,2.4)*(t<4.35?1:0),fin=t>=5.7;base(mix(.35,.7,pr(t,1.1,2)));
 if(t<4.35||fin){if(fin)for(let i=0;i<40;i++){const q=Math.floor(t*4+i*.13),y=h(i+q)*270;A.globalAlpha=.5;P(A,i%2?'#ff3ec8':'#35f2ff',h(i*3+q)*480,y,8+h(i)*50,h(i+2)>.6?3:1);A.globalAlpha=1}
  if(j>0)for(let i=0;i<60*j;i++)P(A,['#ff3ec8','#35f2ff','#fff','#05040a'][i%4],h(i+n)*480,h(i*2+n)*270,4+h(i+n*2)*26,2+h(i)*4)}
 if(fin){for(let i=0;i<9;i++){const u=((t*.35+i/9)%1);A.globalAlpha=(1-u)*.8;A.strokeStyle=i%2?'#ff3ec8':'#35f2ff';A.lineWidth=2;const w=60+u*300,q=100+u*190;A.strokeRect(Math.round(240-w/2),Math.round(140-q/2),Math.round(w),Math.round(q));A.globalAlpha=1}}
 blit(A);
 if(t<4.35){sides(t,mix(1,.35,pr(t,1.4,2)));const jx=j?(h(n)-.5)*26*j:0,jy=j?(h(n+5)-.5)*12*j:0;
  if(t<3.15){if(j>.3){card(D,'back',480+jx-14*j,290+jy,2.7,t,null,1,.45);card(D,'back',480+jx+14*j,290-jy,2.7,t,null,1,.45)}card(D,'back',480+jx,mix(170,290,go(t))+jy,mix(2,2.7,go(t)),t,null)}
  else{const seq=['epic','leg','myth','epic','curse','leg','secret'],u=pr(t,3.15,3.95),i=Math.min(6,Math.floor(eo(u)*7)),fr=eo(u)*7%1;card(D,seq[i],480,290-(i<6?(1-fr)*26:0),3,t,null);if(t>3.95){D.textAlign='center';D.font='65px "Jersey 10",sans-serif';D.fillStyle='#4dfff3';D.fillText('SECRET?!',480,490)}}
  // Fehlerfenster
  for(let i=0;i<9;i++){const t0=2+i*.13;if(t<t0||t>3.2+i*.03)continue;const x=130+h(i+3)*520,y=50+h(i+8)*330,u=back(pr(t,t0,t0+.12));D.save();D.translate(x+110,y+45);D.scale(u,u);D.fillStyle='#0008';D.fillRect(-104,-39,220,90);D.fillStyle='#d9d4e8';D.fillRect(-110,-45,220,90);D.fillStyle=i%2?'#ff3ec8':'#1b1230';D.fillRect(-107,-42,214,20);D.fillStyle='#fff';D.font='18px "Jersey 10",sans-serif';D.textAlign='left';D.textBaseline='middle';D.fillText('karte.exe',-100,-32);D.fillStyle='#120f1c';D.font='19px "Jersey 10",sans-serif';D.fillText(['Karte reagiert nicht','Seltenheit nicht gefunden','Zu viele Mutationen','Bitte nicht wählen'][i%4],-98,-3);D.fillStyle='#120f1c';D.fillRect(38,14,60,22);D.fillStyle='#fff';D.fillText('OK',58,26);D.restore()}}
 else if(!fin){const u=t-4.35;D.fillStyle='#8a0f73';D.fillRect(-32,0,1024,540);D.textAlign='left';D.textBaseline='alphabetic';D.fillStyle='#fff';D.font='126px "Jersey 10",sans-serif';D.fillText(':(',90,170);const tx=['SYSTEMFEHLER IM KARTENDECK','Die Karte SECRET.dat ist beschädigt.','Neue Seltenheit wird installiert …'];D.font='38px "Jersey 10",sans-serif';let left=Math.floor(u*95);tx.forEach((s,i)=>{D.fillText(s.slice(0,Math.max(0,left)),92,240+i*44);left-=s.length});const p=pr(u,.55,1.15);D.fillRect(92,384,520,26);D.fillStyle='#8a0f73';D.fillRect(96,388,512,18);D.fillStyle='#35f2ff';D.fillRect(96,388,Math.floor(512*p/16)*16,18);if(u>1.2){D.fillStyle='#05040a';const v=pr(u,1.2,1.35);D.fillRect(-32,0,1024,270*eo(v));D.fillRect(-32,540-270*eo(v),1024,270)}}
 else{sides(9,.22);const u=pr(t,5.7,6.7),bob=0;wipe(T1);card(T1,'glitch',480,238+bob,3.35,t,cd);const Q=24;if(u<1)for(let i=0;i<8;i++)for(let k=0;k<15;k++){const s=i*31+k*7,v=eo(cl(u*1.9-h(s)*.9));if(v<=0)continue;const x=384+i*Q,y=58+k*Q,ox=(h(s+1)-.5)*1100*(1-v),oy=(h(s+2)-.5)*700*(1-v);cut(D,T1.canvas,x,y,Q,Q,x+ox,y+oy)}
  else{const g=h(Math.floor(t*5))>.7?12:4;D.globalAlpha=.5;D.globalCompositeOperation='lighter';for(const[o,c]of[[-g,'#35f2ff'],[g,'#ff3ec8']]){T2.globalCompositeOperation='copy';raw(T2,T1.canvas);T2.globalCompositeOperation='source-in';T2.fillStyle=c;T2.fillRect(0,0,1024,512);raw(D,T2.canvas,o)}D.globalCompositeOperation='source-over';D.globalAlpha=1;raw(D,T1.canvas)}}
 // Bildrisse
 const te=t<4.35?j:fin&&t<6.7?.45:0;if(te>0){T2.globalCompositeOperation='copy';raw(T2,D.canvas);for(let i=0;i<8*te+1;i++){const y=Math.floor(h(i*5+n)*500),q=6+Math.floor(h(i+n)*34);cut(D,T2.canvas,-32,y,1024,q,-32+(h(i*7+n)-.5)*120*te,y)}}
 if(t>1.4&&(t<4.35||fin)){D.fillStyle='#0003';for(let y=0;y<540;y+=8)D.fillRect(-32,y,1024,4)}
 title('GLITCH','#fff',470,pr(t,6.6,7.3),'Jede Runde anders',h(Math.floor(t*6))>.65?9:4)},
evo(t,cd){const S=cd[3],only=LAYER=='card',br=t>4?Math.exp(-(t-4)*5):0,br2=t>5.7?Math.exp(-(t-5.7)*5):0,sh=(br+br2)*12,sx=(h(Math.floor(t*40))-.5)*sh,sy=(h(Math.floor(t*40)+4)-.5)*sh,gr=pr(t,1.2,2.6);if(!only){base(mix(.35,.76,pr(t,1.1,2)));
 const lum=Math.max(pr(t,2.6,4)*.5,pr(t,5.6,6));A.globalAlpha=lum*.55;for(let r=9;r>0;r--){A.globalAlpha=lum*.075;A.fillStyle='#4fe0ae';A.beginPath();A.arc(240,138,r*17,0,TAU);A.fill()}A.globalAlpha=1;
 if(t>5.7)for(let i=0;i<14;i++){const a=i*TAU/14-t*.2,L=eo(pr(t,5.7,6.3))*290;A.globalAlpha=.2;A.fillStyle=i%2?'#7ff0bd':'#ffe07a';A.beginPath();A.moveTo(240,138);A.lineTo(240+Math.cos(a-.07)*L,138+Math.sin(a-.07)*L);A.lineTo(240+Math.cos(a+.07)*L,138+Math.sin(a+.07)*L);A.fill()}A.globalAlpha=1;
 // Ranken wachsen
 for(let v=0;v<12;v++){const s=v%2?1:-1,x0=240+s*(70+v*17),n=Math.floor(eo(cl(gr*1.5-v*.04))*120);let x=x0,y=272;for(let i=0;i<n;i++){const u=i/120;x=x0+(240+s*(46+v*3)-x0)*u*u+Math.sin(u*9+v)*(12*(1-u))+Math.sin(t*1.3+v+u*4)*2*u;y=272-u*(150+h(v)*90);P(A,i%7<4?'#6b4423':'#8a5a30',x,y,u<.4?4:u<.75?3:2);if(i%9==4&&u>.12){const q=i%2?1:-1,bl=t>6.6&&h(i+v)>.55;P(A,'#23a06f',x+q*3,y-1,4,3);P(A,'#7ff0bd',x+q*4,y-2,3,2);if(bl){const z=eo(pr(t,6.6+h(i)*.5,7.2+h(i)*.5));if(z>.2){P(A,'#ffb3e0',x-2,y-3,Math.round(6*z),Math.round(6*z));P(A,'#ffe07a',x,y-1,2)}}}}}
 blit(A,sx,sy);sides(t,mix(1,.25,pr(t,1.3,2)));}else wipe(B);const m=pr(t,2.2,2.7);
 if(!only&&t<2.7)card(D,'back',480+(t>1.6?Math.sin(t*50)*2.5*gr:0),mix(170,290,go(t)),mix(2,2.7,go(t))*(1-m*.75),t,null,1,1-ei(m));
 const big=s=>{const q=spr(s);return Math.max(6,Math.floor(210/Math.max(q.width,q.height)))};
 if(t>2.4&&t<4){if(only){const u=back(pr(t,2.4,2.8)),wob=[2.95,3.35,3.7].reduce((a,q)=>a+(t>q?Math.sin((t-q)*42)*Math.exp(-(t-q)*8):0),0)*.24;D.save();D.translate(480,400);D.rotate(wob);D.scale(u,u);const k=Math.round(big(S[0])*.86),q=spr(S[0]),H=q.height*k;put(D,S[0],0,-H/2,k);D.globalCompositeOperation='source-over';
  [2.95,3.35,3.7].forEach((q0,c)=>{if(t<q0)return;let x=(c-1)*k*2,y=-H*.94+c*k;for(let i=0;i<5+c*2;i++){const g=(i+c)%2?1:-1;D.fillStyle='#fffbe0';D.fillRect(Math.round(x),Math.round(y),k,k);x+=g*k;y+=k*(i%2?1:.0)+k*.5}});D.restore()}
  else   for(let i=0;i<8*pr(t,3.3,3.9);i++){const a=-Math.PI/2+(h(i)-.5)*2.6;D.globalAlpha=.35;D.fillStyle='#d6ffe9';D.beginPath();D.moveTo(480,290);D.lineTo(480+Math.cos(a-.05)*420,290+Math.sin(a-.05)*420);D.lineTo(480+Math.cos(a+.05)*420,290+Math.sin(a+.05)*420);D.fill();D.globalAlpha=1}}
 if(!only&&t>=4){for(let i=0;i<34;i++){const u=t-4,a=-Math.PI*h(i),v=150+h(i+8)*240;if(u<1.6)P(B,i%4==0?'#ffe07a':i%2?'#2fbf8f':'#b8ffe0',240+Math.cos(a)*v*u,150+Math.sin(a)*v*u+u*u*230,3+h(i)*5)}}
 if(only&&t>=4&&t<4.95){const u=back(pr(t,4,4.3)),hop=Math.abs(Math.sin((t-4.25)*8))*(t>4.25?26:0),k=Math.round(big(S[1])*.72);D.save();D.translate(480+sx,300-hop+sy);D.scale(u,u*(1+Math.sin(t*16)*.04));put(D,S[1],0,0,k);D.restore()}
 // Verwandlung: weiße Silhouetten wechseln immer schneller
 if(t>=4.95&&t<5.7){const u=pr(t,4.95,5.7),alt=Math.sin(u*u*26)>0,s=alt&&u>.15?S[2]:S[1],k=Math.round(big(s)*(s==S[2]?1:.72));if(only)put(D,s,480,290,k,'#eafff4');else for(let i=0;i<4;i++){const v=(u*2.2+i/4)%1;B.globalAlpha=v;ring(B,i%2?'#7ff0bd':'#fff',240,145,(1-v)*170,(1-v)*130,80,3,t);B.globalAlpha=1}}
 // letzte Stufe, dann in die Karte
 const inn=ei(pr(t,6.75,7.1));if(only&&t>=5.7&&t<7.1){const u=back(pr(t,5.7,6)),k=Math.round(big(S[2])*1.35),fl=Math.sin(t*9)*.07;D.save();D.translate(480+sx,mix(250,250,inn)+Math.sin(t*4)*8+sy);D.scale(u*(1-inn)*(1+fl),u*(1-inn)*(1-fl));if(S[2]=='moth'){D.shadowColor='#ffe07a';D.shadowBlur=30}put(D,S[2],0,0,k);D.restore()}
 if(only&&t>6&&t<6.8){const drg=S[2]=='dragon',hot=drg||S[2]=='sword3';for(let i=0;i<90;i++){const u=((t-6)*2.2+h(i))%1,a=drg?Math.PI/2+(h(i+4)-.5)*1.5:h(i+4)*TAU,r=u*(drg?150:210),c=hot?['#fff6c9','#ffd13b','#ff7a1a','#b0351a'][Math.min(3,Math.floor(u*4))]:['#fff','#d6ffe9','#7ff0bd','#ffe07a'][i%4];P(B,c,240+Math.cos(a)*r,(drg?126:138)+Math.sin(a)*r,Math.round(3+u*(hot?8:3)))}}
 blit(B,sx,sy);
 if(only){D.globalCompositeOperation='source-atop'}
 else if(t>7){const u=back(pr(t,7,7.45));card(D,'evo',480,238,3.35*u,t-7,BLANK3);wipe(B);for(let i=0;i<26;i++){const u=((t-7)*(.12+h(i)*.1)+h(i+3))%1;P(B,i%3?'#7ff0bd':'#ffb3e0',h(i+6)*480+Math.sin(t*1.5+i)*16,-6+u*285,4,3)}blit(B)}
 for(const q of[4,5.7])if(t>q&&t<q+.3){D.globalAlpha=.75*(1-(t-q)/.3);D.fillStyle='#eafff4';D.fillRect(-32,0,1024,540);D.globalAlpha=1}
 D.globalCompositeOperation='source-over';if(!only)title('EVOLUTION','#7ff0bd',470,pr(t,7.3,8.2),'Wächst mit dir in 3 Stufen')}};

// ---------- Ausgabe
const reset=z=>{size(z);TITLE=null;D.globalAlpha=1;D.globalCompositeOperation='source-over'};
const BASE={evo:()=>K.evo.cards[0],myth:()=>['','','',['meteor']],curse:()=>['','','',['skull']],secret:()=>['','','',['cosmos']]};
window.scene=(k,t,z)=>{reset(z);LAYER='base';SC[k](t,BASE[k]?BASE[k]():BLANK);D.globalAlpha=1;D.globalCompositeOperation='source-over';vignette();if(TITLE)drawTitle(...TITLE);return D.canvas.toDataURL()};
window.evoCard=(i,t,z)=>{reset(z);LAYER='card';SC.evo(t,K.evo.cards[i]);return D.canvas.toDataURL()};
/** Kartenaufschrift ohne Rahmen: ganze Karte minus neutrale Karte wird durch direktes Zeichnen vermieden. */
const CY={god:254,secret:234};
window.label=(k,i,v)=>{reset(2);const cd=K[k].cards[i],kk=3.35,cy=CY[k]||238,di=D.drawImage;
 STG=k=='evo'?v:0;const keep=D.drawImage;let first=true;D.drawImage=function(...a){if(a[0]===fc.canvas)return;keep.apply(D,a)};
 const ft=D.fillText,fr=D.fillRect;const on=s=>s!=K[k].n.toUpperCase()&&s!='WÄHLEN';
 const gl=k=='glitch'&&v==1;
 D.fillRect=function(){};
 D.fillText=function(s,x,y){if(!on(s))return;const c=D.fillStyle;D.fillStyle='#000c';ft.call(D,s,x+2,y+2);if(gl){D.fillStyle='#35f2ff';ft.call(D,s,x-6,y);D.fillStyle='#ff3ec8';ft.call(D,s,x+6,y)}D.fillStyle=c;ft.call(D,s,x,y)};
 if(gl){const f=(()=>{const s=spr(cd[3][0]);return Math.min(2,Math.floor(34/s.width*2)/2,Math.floor(30/s.height*2)/2)})();put(D,cd[3][0],480-7,cy-16*kk,f*kk,'#35f2ff');put(D,cd[3][0],480+7,cy-16*kk,f*kk,'#ff3ec8')}
 card(D,k,480,cy,kk,0.01,cd);
 delete D.drawImage;delete D.fillText;delete D.fillRect;STG=null;
 const o=mk(172,244);o.drawImage(D.canvas,394+32,cy-122-16,172,244,0,0,172,244);return o.canvas.toDataURL()};
/** Kartenrahmen für das Menü (56x100), 4 Bilder. */
window.menuFrame=(k,f)=>{const per={god:2*Math.PI/2.4,glitch:4/7,evo:Math.PI}[k];frame(k,1+per*f/4,k=='evo'?2:null);return fc.canvas.toDataURL()};
window.icon=(n,mono)=>{const s=spr(n,mono),o=mk(s.width,s.height);o.drawImage(s,0,0);return o.canvas.toDataURL()};
window.cards=k=>K[k].cards.map(c=>[c[0],c[3]]);
