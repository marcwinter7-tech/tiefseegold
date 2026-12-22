// Mythisch, Verflucht und Secret nach demselben Prinzip wie Göttlich/Glitch/Evolution.
Object.assign(SP,{
meteor:[`........rr.|......rroo.|.....roooy.|...rrooyy..|..rooyyo...|.rkkkyo....|rkkddko....|rkdddkr....|rkkddkr....|.rkkkr.....|..rrr......`,{r:'#ff3b2a',o:'#ff8a1a',y:'#ffe07a',k:'#3a1a16',d:'#6b2f22'}],
skull:[`..ggggggg..|.ggwwwwwgg.|ggwwwwwwwgg|gwwkkwkkwwg|gwwkkwkkwwg|ggwwwkwwwgg|.ggwwwwwgg.|..gwkwkwg..|..gwkwkwg..|...ggggg...`,{g:'#4c9a1e',w:'#d6ffb0',k:'#0b1206'}],
cosmos:[`.....w.....|.....w.....|....cwc....|...cwwwc...|.m.cwwwc.y.|wwwwwwwwwww|.y.cwwwc.m.|...cwwwc...|....cwc....|.....w.....|.....w.....`,{w:'#ffffff',c:'#4dfff3',m:'#ff6bd5',y:'#ffe14d'}]});
Object.assign(K,{myth:{n:'Mythisch',c:'#ff5a7a',cards:[]},curse:{n:'Verflucht',c:'#8bff3a',cards:[]},secret:{n:'Secret',c:'#4dfff3',cards:[]}});
window.setCards=o=>{for(const k in o)K[k].cards=o[k].map(([n,id,a])=>[n,a,'',['blank']])};
const PRISM=['#ff6bd5','#ffe14d','#7cff8a','#4dfff3','#8b7bff'];
const alpha=(g,a,f)=>{if(a<=0)return;const o=g.globalAlpha;g.globalAlpha=o*Math.min(1,a);f();g.globalAlpha=o};
const disc=(g,c,x,y,r)=>{if(r<=0)return;g.fillStyle=c;g.beginPath();g.arc(x,y,r,0,TAU);g.fill()};
const glow=(g,x,y,r,rgb,a)=>{if(a<=0||r<=0)return;const q=g.createRadialGradient(x,y,0,x,y,r);q.addColorStop(0,`rgba(${rgb},${a})`);q.addColorStop(.45,`rgba(${rgb},${a*.42})`);q.addColorStop(1,`rgba(${rgb},0)`);g.fillStyle=q;g.fillRect(x-r,y-r,r*2,r*2)};
const wedge=(g,c,x,y,a,w,L)=>{g.fillStyle=c;g.beginPath();g.moveTo(x,y);g.lineTo(x+Math.cos(a-w)*L,y+Math.sin(a-w)*L);g.lineTo(x+Math.cos(a+w)*L,y+Math.sin(a+w)*L);g.fill()};
const arc=(g,c,x,y,rx,ry,w,a0=0,a1=TAU,rot=0)=>{g.strokeStyle=c;g.lineWidth=w;g.beginPath();g.ellipse(x,y,Math.max(.1,rx),Math.max(.1,ry),rot,a0,a1);g.stroke()};
const shaker=(imp,t)=>[(h(Math.floor(t*40))-.5)*imp,(h(Math.floor(t*40)+9)-.5)*imp];
// Karte einfarbig überstrahlen (glühend geschmiedet, Lichtgestalt …)
const tint=(k,cx,cy,c,a)=>{if(a<=0)return;D.globalAlpha=Math.min(1,a);D.fillStyle=c;D.fillRect(cx-28*k,cy-50*k,56*k,100*k);D.globalAlpha=1};
// Karte zerspringt in Kacheln
const burst=(kind,cx,cy,k,t,u,sp,col)=>{wipe(T1);card(T1,kind,cx,cy,k,t,null);const Q=20,w=56*k,q=100*k;for(let i=0;i<w/Q;i++)for(let j=0;j<q/Q;j++){const s=i*17+j*31,x=cx-w/2+i*Q,y=cy-q/2+j*Q,a=Math.atan2(y+Q/2-cy,x+Q/2-cx)+(h(s)-.5)*.7,v=sp*(.5+h(s+1));D.globalAlpha=cl(1.15-u*1.3);const dx=x+Math.cos(a)*v*u,dy=y+Math.sin(a)*v*u+u*u*160;cut(D,T1.canvas,x,y,Q,Q,dx,dy);if(col){D.globalAlpha*=cl(1-u*1.5);D.fillStyle=col;D.fillRect(dx,dy,Q,Q)}}D.globalAlpha=1};
const flames=(g,t,H,cols,seed)=>{for(let x=-16;x<496;x+=3){const n=.5+.28*Math.sin(x*.071+t*3.1+seed)+.22*Math.sin(x*.19-t*5.3+seed*2)+.2*Math.sin(x*.043+t*1.7+seed*3)+(h(x*3+Math.floor(t*10)+seed)-.5)*.16,e=.55+.45*Math.abs(x-240)/250;cols.forEach((c,i)=>{const q=H*n*e*(1-i*.25);if(q>1)P(g,c,x,266-q,3,q)})}};

SC.myth=(t,cd)=>{
 const hit=4.55,beats=[1.45,1.9,2.25,2.55,2.8,3.0,3.17,3.32],bt=beats.reduce((a,q)=>a+(t>q?Math.exp(-(t-q)*8):0),0),imp=t>hit?Math.exp(-(t-hit)*3.6):0,[sx,sy]=shaker(imp*26+bt*3+(t>3.85&&t<hit?pr(t,3.85,hit)*7:0),t);
 const heat=pr(t,1.1,3.2),ecl=eo(pr(t,2.75,3.75)),X=240,Y=mix(330,122,eo(pr(t,1.25,2.75))),R=78+bt*2,post=pr(t,hit,hit+.9);
 base(mix(.35,.88,pr(t,1.1,2)));
 {const g=A.createLinearGradient(0,270,0,20);g.addColorStop(0,`rgba(190,44,16,${.6*heat*(1-ecl*.45)+imp*.3})`);g.addColorStop(.5,`rgba(96,14,26,${.45*heat})`);g.addColorStop(1,'rgba(40,6,20,0)');A.fillStyle=g;A.fillRect(-16,0,512,270)}
 // Strahlen und Korona
 const sun=pr(t,1.3,2.4);
 if(sun>0){for(let i=0;i<24;i++){const a=i*TAU/24+t*.12,L=(120+60*h(i)+(i%2?0:60)*ecl+imp*160)*sun*(1+Math.sin(t*3+i*2)*.06);alpha(A,(i%2?.1:.17)*sun+.12*imp,()=>wedge(A,i%2?'#ffd13b':'#ff5a2a',X,Y,a,i%2?.03:.055,L))}
  glow(A,X,Y,R*2.1,'255,96,32',.55*sun);
  for(let i=0;i<150;i++){const a=i/150*TAU,n=.5+.5*Math.sin(i*1.7+t*5)*Math.sin(i*.63-t*3.4),L=(5+n*17)*(1+ecl*.5+imp);A.strokeStyle=n>.55?'#ffe07a':'#ff8a1a';A.lineWidth=2.4;A.beginPath();A.moveTo(X+Math.cos(a)*(R-3),Y+Math.sin(a)*(R-3));A.lineTo(X+Math.cos(a+.05)*(R+L),Y+Math.sin(a+.05)*(R+L));A.stroke()}
  [['#e0401a',1],['#ff7a1a',.93],['#ffa32e',.8],['#ffd13b',.62],['#fff1b0',.4]].forEach(([c,m])=>disc(A,c,X,Y,R*m));
  for(let i=0;i<26;i++){const a=h(i)*TAU+t*.15,r=Math.sqrt(h(i+50))*R*.9;alpha(A,.35,()=>disc(A,'#c8320f',X+Math.cos(a)*r,Y+Math.sin(a)*r,2+h(i+9)*5))}
  // der Mond schiebt sich davor
  if(t>2.7){const mx=X+(1-ecl)*230,my=Y-(1-ecl)*96;disc(A,'#0a0508',mx,my,R*.95);A.save();A.beginPath();A.arc(mx,my,R*.95,0,TAU);A.clip();for(let i=0;i<16;i++)disc(A,i%2?'#170b10':'#12080c',mx+(h(i)-.5)*R*1.7,my+(h(i+30)-.5)*R*1.7,3+h(i+7)*11);A.restore();
   alpha(A,ecl,()=>{arc(A,'#ffd76a',X,Y,R*.965,R*.965,2.2);arc(A,'#fff6d8',X,Y,R*.95,R*.95,1)});
   const dia=pr(t,3.55,3.72)*(1-pr(t,3.95,4.4));if(dia>0){const dx=X+R*.68,dy=Y-R*.67;glow(A,dx,dy,60*dia,'255,240,200',1);for(let i=0;i<8;i++)wedge(A,'#fffbe8',dx,dy,i*TAU/8+.2,.035,(i%2?26:58)*dia)}}}
 flames(A,t,(18+heat*52+bt*10)*(1-ecl*.35)+imp*70+post*16,['#5a1010','#a82410','#e8501a'],3);
 blit(A,sx,sy);
 // Rückseite bebt im Takt der Trommeln, die Ränder glühen auf
 if(t<hit){const k=mix(2,2.7,go(t))*(1+bt*.05),cy=mix(170,280,go(t)),jx=(h(Math.floor(t*30))-.5)*5*pr(t,2.4,4.4);card(D,'back',480+sx+jx,cy+sy,k,t,null);const q=heat*.35+bt*.25;D.strokeStyle='#ff7a2a';for(let i=0;i<3;i++){D.globalAlpha=q*(1-i*.28);D.lineWidth=5;D.strokeRect(480+sx+jx-28*k-i*5-2,cy+sy-50*k-i*5-2,56*k+i*10+4,100*k+i*10+4)}D.globalAlpha=1;tint(k,480+sx+jx,cy+sy,'#ff5a1a',pr(t,3.5,hit)*.5)}
 // der Meteor
 if(t>3.75&&t<hit){const u=pr(t,3.75,hit),v=u*u*.55+u*.45,mx=mix(520,240,v),my=mix(-70,136,v),r=mix(8,36,v);for(let i=26;i>=0;i--){const f=i/26,q=r*(1-f*.8),c=f>.7?'#8a1a0c':f>.45?'#e8501a':f>.2?'#ff9a2a':'#ffe07a';alpha(B,(1-f)*.75+.1,()=>disc(B,c,mx+f*r*5.2+(h(i+Math.floor(t*20))-.5)*9*f,my-f*r*3.9+(h(i+3+Math.floor(t*20))-.5)*9*f,q))}
  glow(B,mx,my,r*2.6,'255,170,60',.8);disc(B,'#ffb03a',mx,my,r);disc(B,'#4a1d14',mx+r*.1,my-r*.08,r*.86);for(let i=0;i<9;i++)disc(B,i%3?'#6b2f22':'#ff7a2a',mx+(h(i)-.5)*r*1.15,my+(h(i+12)-.5)*r*1.15,r*(.08+h(i+4)*.13))}
 // Einschlag
 if(t>=hit){const u=t-hit;for(let i=0;i<4;i++){const v=pr(u,i*.13,i*.13+.95);if(v>0&&v<1)alpha(B,1-v,()=>arc(B,['#fff6d8','#ffd13b','#ff7a1a','#e0401a'][i],240,140,eo(v)*300,eo(v)*(i%2?62:210),(1-v)*9+1))}
  if(u<1.7)for(let i=0;i<70;i++){const a=-Math.PI*(.02+h(i)*.96),v=120+h(i+20)*330,x=240+Math.cos(a)*v*u,y=150+Math.sin(a)*v*u+u*u*300,s=2+h(i+5)*6;P(B,'#ff7a1a',x-1,y-1,s+2);P(B,i%3?'#3a1a16':'#6b2f22',x,y,s)}}
 for(let i=0;i<70*heat;i++){const u=(t*(.16+h(i)*.24)+h(i+40))%1;P(B,['#ffe07a','#ff9a2a','#ff5a2a'][i%3],-16+h(i+9)*512+Math.sin(t*2+i)*9,268-u*262,h(i+2)>.75?3:2)}
 blit(B,sx,sy);
 if(t>=hit&&t<hit+.95)burst('back',480+sx,280+sy,2.7,t,pr(t,hit,hit+.95),620,'#ff7a1a');
 // Karte steigt weißglühend aus der Glut und kühlt ab
 if(t>hit+.3){const u=pr(t,hit+.3,hit+1.15),k=3.35*mix(.55,1,back(u)),cy=mix(420,238,back(u));D.globalAlpha=pr(t,hit+.3,hit+.42);card(D,'myth',480+sx,cy+sy,k,t,cd);D.globalAlpha=1;tint(k,480+sx,cy+sy,'#ff6a1a',1-pr(t,hit+.95,hit+1.75));tint(k,480+sx,cy+sy,'#fff3c4',1-pr(t,hit+.55,hit+1.2))}
 if(t>hit){wipe(B);flames(B,t+7,(34*(1-post*.35))*pr(t,hit,hit+.3),['#a82410','#ff7a1a','#ffd13b'],11);blit(B,sx,sy)}
 if(t>=hit&&t<hit+.4){D.globalAlpha=.95*(1-pr(t,hit+.04,hit+.4));D.fillStyle='#fff4d8';D.fillRect(-32,0,1024,540);D.globalAlpha=1}
 title('MYTHISCH','#ffb13b',470,pr(t,hit+1.1,hit+2),'Vom Himmel gefallen')};

// ---------- Verflucht
const VEIN=[...Array(18)].map((_,v)=>{const s=v%4,e=[[-16,h(v)*270],[496,h(v)*270],[h(v)*480,0],[h(v)*480,270]][s];let[x,y]=e,a=Math.atan2(132-y,240-x);const p=[];for(let i=0;i<64;i++){a+=(h(v*70+i)-.5)*.95;a+=(Math.atan2(132-y,240-x)-a)*.16;x+=Math.cos(a)*3.6;y+=Math.sin(a)*3.6;if(Math.hypot(x-240,(y-132)*1.05)<64)break;p.push([x,y])}return p});
const RUNE=['101/111/010/010','110/011/110/100','111/101/001/011','010/111/101/101','100/110/011/001','011/010/111/010'];
const rune=(g,c,i,x,y,s)=>RUNE[i%6].split('/').forEach((l,j)=>[...l].forEach((q,k)=>{if(q=='1')P(g,c,x+(k-1.5)*s,y+(j-2)*s,s)}));
const eye=(g,x,y,w,q,o,lx,ly,t)=>{if(o<=.02)return;const H=q*o,lid=(s)=>{g.moveTo(x-w,y);g.quadraticCurveTo(x,y-H*2*s,x+w,y)};g.save();g.beginPath();lid(1);g.quadraticCurveTo(x,y+H*2,x-w,y);g.fillStyle='#0c1407';g.fill();g.save();g.clip();
 glow(g,x+lx,y+ly,w*.8,'110,230,40',.55);for(let i=0;i<22;i++){const a=i/22*TAU+h(i)*.2;g.strokeStyle='#5a1a2a';g.lineWidth=1.3;g.beginPath();g.moveTo(x+Math.cos(a)*w,y+Math.sin(a)*q*1.1);g.lineTo(x+lx+Math.cos(a+.2)*q*.95,y+ly+Math.sin(a+.2)*q*.95);g.stroke()}
 const r=q*.86;disc(g,'#1f4a0c',x+lx,y+ly,r);disc(g,'#4fae1a',x+lx,y+ly,r*.9);for(let i=0;i<40;i++)wedge(g,i%2?'#8bff3a':'#2f7a12',x+lx,y+ly,i*TAU/40+t*.1,.045,r*(.72+h(i)*.16));disc(g,'#d6ff8a',x+lx,y+ly,r*.42);g.fillStyle='#030502';g.beginPath();g.ellipse(x+lx,y+ly,r*.17+Math.sin(t*5)*.8,r*.8,0,0,TAU);g.fill();disc(g,'#f4ffe0',x+lx-r*.32,y+ly-r*.4,r*.11);g.restore();
 g.strokeStyle='#8bff3a';g.lineWidth=2.2;g.beginPath();lid(1);g.quadraticCurveTo(x,y+H*2,x-w,y);g.stroke();g.restore()};
SC.curse=(t,cd)=>{
 const brk=4.3,beats=[1.45,1.66,2.1,2.3,2.68,2.86,3.15,3.31,3.54,3.68,3.86,3.98,4.1,4.2],bt=beats.reduce((a,q,i)=>a+(t>q?Math.exp(-(t-q)*10)*(i%2?.6:1):0),0),imp=t>brk?Math.exp(-(t-brk)*3.4):0,tug=pr(t,3.5,brk),[sx,sy]=shaker(imp*22+bt*3+(t<brk?tug*8:0),t),dark=t>=brk+.14&&t<brk+.42,open=eo(pr(t,4.75,5.05))*(t>7.05&&t<7.25?Math.abs(t-7.15)/.1:1),aw=pr(t,5.45,6.3);
 base(mix(.35,.93,pr(t,1.1,2)));
 for(let i=0;i<9;i++){const x=240+Math.sin(t*.35+i*2.1)*230,y=150+Math.cos(t*.28+i*1.4)*95;glow(A,x,y,110,i%2?'58,130,20':'60,22,84',.2*pr(t,1.1,2.3))}
 // Adern kriechen vom Rand herein und pulsieren im Herzschlag
 const vp=pr(t,1.25,3.6),pu=(t*1.6)%1;VEIN.forEach((p,v)=>{const n=Math.floor(p.length*cl(vp*1.35-h(v)*.3));if(n<2)return;A.lineCap='round';for(const pass of[0,1])for(let i=1;i<n;i++){const f=i/p.length,w=4.2*(1-f*.72),wave=Math.exp(-(((f-pu)*7)**2))+bt*.35;A.strokeStyle=pass?(wave>.6?'#c8ff7a':wave>.25?'#6fd42a':'#35701a'):'#0d1a08';A.lineWidth=pass?w*(1+wave*.25):w+2.4;A.beginPath();A.moveTo(p[i-1][0],p[i-1][1]);A.lineTo(p[i][0],p[i][1]);A.stroke();if(i%11==5){const a=Math.atan2(p[i][1]-p[i-1][1],p[i][0]-p[i-1][0])+(v+i)%2*2-1,L=5+h(i+v)*9;A.lineWidth=pass?w*.5:w*.5+1.6;A.beginPath();A.moveTo(p[i][0],p[i][1]);A.lineTo(p[i][0]+Math.cos(a)*L,p[i][1]+Math.sin(a)*L);A.stroke()}}A.lineCap='butt'});
 // Runenkreis
 const rc=pr(t,1.8,3.3),fl=.55+bt*.4+imp;if(rc>0){alpha(A,cl(fl+aw*.2),()=>{arc(A,'#6fd42a',240,132,112,112,1.6,-Math.PI/2,-Math.PI/2+TAU*rc);arc(A,'#35701a',240,132,92,92,1.3,Math.PI/2-TAU*rc,Math.PI/2);arc(A,'#8bff3a',240,132,117,117,.8,-Math.PI/2+t*.2,-Math.PI/2+t*.2+TAU*rc);
   for(let i=0;i<18*rc;i++){const a=i*TAU/18+t*.16;rune(A,(i+Math.floor(t*4))%5?'#8bff3a':'#eaffc8',i,240+Math.cos(a)*102,132+Math.sin(a)*102,2.2)}
   A.strokeStyle='#35701a';A.lineWidth=1.4;A.beginPath();for(let i=0;i<=7*rc;i++){const a=i*3*TAU/7-t*.12-Math.PI/2;A[i?'lineTo':'moveTo'](240+Math.cos(a)*92,132+Math.sin(a)*92)}A.stroke()});glow(A,240,132,130,'120,240,40',.16*rc+.2*bt*rc+imp*.4)}
 // das Auge öffnet sich hinter der Karte
 if(t>4.7){const L=t<5.5?[0,0]:[Math.sin(Math.floor(t*1.4)*2.3)*20*pr((t*1.4)%1,0,.12)+Math.sin((Math.floor(t*1.4)-1)*2.3)*20*(1-pr((t*1.4)%1,0,.12)),Math.sin(Math.floor(t*1.4)*4.1)*4];glow(A,240,128,190,'110,230,40',.3*open);eye(A,240,128,176,62,open,L[0]*aw,L[1]*aw,t)}
 if(dark){A.fillStyle='#030204';A.fillRect(-16,0,512,270)}
 blit(A,sx,sy);
 // Karte in Ketten
 const cy=mix(170,264,go(t)),k0=mix(2,2.7,go(t))*(1+bt*.045);
 if(t<brk){const jx=(h(Math.floor(t*32))-.5)*12*tug;card(D,'back',480+sx+jx,cy+sy,k0,t,null);tint(k0,480+sx+jx,cy+sy,'#2f6b12',.12+bt*.16+tug*.15);
  const cr=pr(t,3.3,brk);if(cr>0){D.strokeStyle='#c8ff7a';D.lineWidth=3;for(let i=0;i<9;i++){let a=i*TAU/9+h(i),x=480+sx+jx,y=cy+sy;D.beginPath();D.moveTo(x,y);for(let j=0;j<7*cr;j++){a+=(h(i*9+j)-.5)*1.3;x+=Math.cos(a)*18;y+=Math.sin(a)*24;x=Math.max(480-28*k0,Math.min(480+28*k0,x));y=Math.max(cy-50*k0,Math.min(cy+50*k0,y));D.lineTo(x,y)}D.stroke()}}}
 const CH=[[-30,10,-1,-42],[510,20,1,-30],[-30,250,-1,34],[510,262,1,44],[-34,128,-1,2],[514,140,1,8]];
 CH.forEach(([x0,y0,s,off],i)=>{const t0=[2.1,2.68,3.15,3.54,3.86,3.98][i],u=eo(pr(t,t0-.14,t0)),x1=240+s*(28*k0/2-3),y1=cy/2+off,L=Math.hypot(x1-x0,y1-y0),a=Math.atan2(y1-y0,x1-x0);if(t<t0-.14||dark)return;const fly=t>brk?t-brk:0;if(fly>1.1)return;const n=Math.floor(L/7.5);
  for(let j=0;j<n*u;j++){const f=j/n,vib=Math.sin(f*Math.PI)*Math.sin(t*46+j)*(1.2+tug*3)*Math.exp(-Math.max(0,t-t0)*(t<3.5?5:.2));let x=mix(x0,x1,f)-Math.sin(a)*vib,y=mix(y0,y1,f)+Math.cos(a)*vib,r=a;if(fly){x+=(x0-240)*fly*(.6+h(j+i*30)*1.2);y+=(h(j+i*11)-.6)*220*fly+fly*fly*260;r+=fly*(h(j)*20-10)}
   B.save();B.translate(x,y);B.rotate(r);if(j%2){B.fillStyle='#0b0d10';B.fillRect(-5.5,-2,11,4);B.fillStyle='#8f9aa6';B.fillRect(-4.5,-1,9,2)}else{B.fillStyle='#0b0d10';B.fillRect(-6,-4.5,12,9);B.fillStyle='#6f7a86';B.fillRect(-5,-3.5,10,7);B.fillStyle='#b9c4ce';B.fillRect(-5,-3.5,10,1.4);B.fillStyle='#0b0d10';B.fillRect(-3,-1.5,6,3)}B.restore()}
  if(t<brk&&t>t0){const q=Math.exp(-(t-t0)*7);glow(B,x1,y1,26*q+4,'200,255,120',.9*q)}
  // Kette liegt quer über der Karte
  if(t<brk&&t>t0&&i%2==1){const w=28*k0/2;for(let j=0;j<w*2/7;j++){const x=240-w+4+j*7,y=mix(cy/2+CH[i-1][3],y1,j*7/(w*2));B.fillStyle='#0b0d10';B.fillRect(x-4.5,y-(j%2?2:4),9.5,j%2?4:8);B.fillStyle=j%2?'#8f9aa6':'#7b8793';B.fillRect(x-3.7,y-(j%2?1:3),7.6,j%2?2:6);if(!(j%2)){B.fillStyle='#0b0d10';B.fillRect(x-2,y-1.2,4.4,2.4)}}}});
 blit(B,sx,sy);
 if(t>=brk&&t<brk+.14)burst('back',480,264,2.7,t,pr(t,brk,brk+.7),900,'#c8ff7a');
 // im Dunkeln: zwei Augen
 if(t>brk+.42&&t<4.76||dark&&t>brk+.2){D.fillStyle='#030204';D.fillRect(-32,0,1024,540);D.fillStyle='#c8ff7a';const v=pr(t,brk+.2,4.76);D.fillRect(480-130*v,254,260*v,4)}
 // Seelen strömen heraus
 wipe(B);if(t>5)for(let i=0;i<13;i++){const u=((t-5)*(.2+h(i)*.13)+h(i+20)*.75)-h(i+20)*.75;const v=((t-5)*(.2+h(i)*.13)+(t>6?h(i+20):h(i+20)*.4))%1;if(u<=0)continue;const a=h(i+5)*TAU+v*1.4,r=26+eo(v)*225,x=240+Math.cos(a)*r,y=132+Math.sin(a)*r*.6-v*22;alpha(B,Math.sin(v*Math.PI)*.85,()=>{for(let q=1;q<7;q++){const b=a-q*.045,rr=r-q*6;alpha(B,.55-q*.07,()=>disc(B,'#4fae1a',240+Math.cos(b)*rr,132+Math.sin(b)*rr*.6-v*22,5-q*.6))}put(B,'skull',x,y,1.5+h(i)*.8)})}
 blit(B,sx,sy);
 // die Karte kommt aus der Pupille
 if(t>5.15){const u=pr(t,5.15,5.85),k=Math.max(.05,3.35*back(u)),y=238;card(D,'curse',480+sx,y+sy,k,t,cd);tint(k,480+sx,y+sy,'#c8ff7a',1-pr(t,5.45,6.1));
  // Schleim tropft
  const sl=pr(t,6,7.4);if(sl>0)for(let i=0;i<15;i++){const w=8+h(i)*8,x=480-28*k+i*(56*k-w)/14,L=(i<2||i>12?26+h(i+4)*70:9+h(i+4)*9)*sl*(1+Math.sin(t*2+i)*.05);D.fillStyle='#35701a';D.fillRect(x-1.5,y-50*k-5,w+3,L+3);D.fillStyle='#6fd42a';D.fillRect(x,y-50*k-6,w,L);D.fillStyle='#c8ff7a';D.fillRect(x+2,y-50*k-4,2.7,L*.6);const d=((t*.8+h(i+8))%1.6);if(i%4==1&&d<1){D.fillStyle='#8bff3a';D.fillRect(x+w/2-3,y-50*k+L+d*d*330,6,9)}}}
 for(const[q,c]of[[brk,'#eaffc8'],[5.15,'#c8ff7a']])if(t>=q&&t<q+.3&&!dark){D.globalAlpha=(q==brk?.95:.6)*(1-pr(t,q+.03,q+.3));D.fillStyle=c;D.fillRect(-32,0,1024,540);D.globalAlpha=1}
 title('VERFLUCHT','#8bff3a',470,pr(t,6.1,7.05),'Macht hat ihren Preis',0)};

// ---------- Secret: das kosmische Schloss setzt sich Ring für Ring zusammen, stürzt ein – und ein neues Universum entsteht
const RT=[2.0,2.5,2.93,3.28,3.56],RR=[30,50,71,93,116],RC=['#4dfff3','#8b7bff','#ff6bd5','#ffe14d','#7cff8a'];
const gring=(g,i,x,y,r,tilt,rot,al,t,f)=>{const c=RC[i],n=[8,12,10,16,24][i];g.save();g.globalAlpha=al;g.translate(x,y);g.rotate(rot);g.scale(1,tilt);const w=[5,6,6.5,7,6][i];g.lineWidth=w+2.4;g.strokeStyle='#07060f';g.beginPath();g.arc(0,0,r,0,TAU);g.stroke();g.lineWidth=w;g.strokeStyle='#241c4a';g.beginPath();g.arc(0,0,r,0,TAU);g.stroke();g.lineWidth=1.3;g.strokeStyle=c;for(const q of[-w/2,w/2]){g.beginPath();g.arc(0,0,r+q,0,TAU);g.stroke()}
 for(let j=0;j<n;j++){const a=j*TAU/n;g.save();g.rotate(a);g.translate(r,0);if(j%(n/4)<1&&j%Math.round(n/4)==0){g.rotate(Math.PI/4);g.fillStyle='#07060f';g.fillRect(-5.4,-5.4,10.8,10.8);g.fillStyle=c;g.fillRect(-4,-4,8,8);g.fillStyle='#fff';g.fillRect(-2,-2,3,3)}else if(i%2){g.fillStyle=c;g.fillRect(-w/2+1,-1,w-2,2)}else{g.fillStyle=(j+Math.floor(t*6))%3?c:'#fff';g.fillRect(-1.4,-1.4,2.8,2.8)}g.restore()}
 if(f>0){g.lineWidth=w+8*f;g.globalAlpha=al*f*.7;g.strokeStyle='#fff';g.beginPath();g.arc(0,0,r,0,TAU);g.stroke()}g.restore()};
const star4=(g,x,y,r,c='#fff',rot=0)=>{for(let i=0;i<4;i++)wedge(g,c,x,y,i*TAU/4+rot,.07,r);disc(g,c,x,y,r*.12)};
SC.secret=(t,cd)=>{
 const X=240,Y=126,col=4.75,void0=5.12,bang=5.5,imp=t>bang?Math.exp(-(t-bang)*2.6):0,lk=RT.reduce((a,q)=>a+(t>q?Math.exp(-(t-q)*9):0),0),sp=pr(t,3.8,col),cr=ei(pr(t,col,void0)),post=t>=bang,[sx,sy]=shaker(imp*28+lk*5+sp*(t<col?6:0)+cr*(t<void0?14:0),t);
 base(mix(.35,.985,pr(t,1.1,1.9)));
 if(t>=void0&&!post){A.fillStyle='#030208';A.fillRect(-16,0,512,270);const u=pr(t,void0,bang),q=1+Math.sin(u*34)*.35;star4(A,X,Y,mix(4,20,ei(u))*q);blit(A);return title('',0,0,0)}
 // Sternenfeld: funkelt, wird dann eingesogen
 const sf=pr(t,1.2,2);for(let i=0;i<190;i++){let x=-16+h(i)*512,y=h(i+300)*270;const tw=.5+.5*Math.sin(t*(2+h(i+9)*4)+i);if(cr>0&&!post){const f=cr*(.7+h(i+5)*.6),f2=Math.max(0,f-.14);if(f>=1)continue;A.strokeStyle='#cfe8ff';A.lineWidth=1.2;A.beginPath();A.moveTo(mix(x,X,f),mix(y,Y,f));A.lineTo(mix(x,X,f2),mix(y,Y,f2));A.stroke();continue}alpha(A,sf*(.25+tw*.75),()=>P(A,i%9==0?PRISM[i%5]:'#e8f0ff',x,y,h(i+7)>.86?2:1.35))}
 if(!post){
  // Nebel sammelt sich
  for(let i=0;i<5;i++)glow(A,X+Math.cos(t*.4+i*TAU/5)*mix(150,30,sp),Y+Math.sin(t*.4+i*TAU/5)*mix(80,20,sp),mix(120,150,sp),['255,107,213','139,123,255','77,255,243','124,255,138','255,225,77'][i],(.1+sp*.14)*pr(t,1.7,3.4)*(1-cr));
  // Karte schrumpft zu einem Lichtpunkt
  const pt=pr(t,1.72,1.95);if(pt>0){const e=1+lk*.8+sp*2.2;glow(A,X,Y,(24+sp*46)*e*(1-cr*.6),'110,190,255',.8);glow(A,X,Y,(12+sp*16)*e*(1-cr*.6),'240,252,255',.95);star4(A,X,Y,(15+RT.filter(q=>t>q).length*4+sp*40)*(1+lk*.3)*(1-cr*.7),'#fff',sp*3)}
  // Strahlen verbinden die eingerasteten Ringe
  for(let i=0;i<8;i++)alpha(A,(sp*.5+lk*.12)*(1-cr),()=>wedge(A,PRISM[i%5],X,Y,i*TAU/8+t*(.3+sp*2),.02+sp*.03,30+sp*280));
  // Ringe: Segmente fliegen herein und rasten ein, dann kippen sie zur Kugel und drehen immer schneller
  const seq=[4,3,2,1,0];for(const i of seq){const t0=RT[i],u=pr(t,t0-.42,t0);if(u<=0)continue;const al=1-pr(cr,.85,1),dir=i%2?-1:1,run=Math.max(0,t-t0),rot=dir*(run*.35+ei(sp)*6*(1-i*.1)+cr*6),tilt=mix(1,.28+.7*Math.abs(Math.cos(t*2.1+i*1.25)),eo(pr(t,3.75,4.2)))*(1),r=RR[i]*(1-cr);
   if(u<1){const e=ei(u);for(let j=0;j<4;j++){const a=j*TAU/4+Math.PI/4*i,d=(1-e)*(150+i*22);A.save();A.beginPath();A.moveTo(X+Math.cos(a)*d,Y+Math.sin(a)*d);A.arc(X+Math.cos(a)*d,Y+Math.sin(a)*d,330,a-TAU/8,a+TAU/8);A.clip();gring(A,i,X+Math.cos(a)*d,Y+Math.sin(a)*d,r,1,(1-e)*dir*.9,cl(u*2),t,0);A.restore()}}
   else gring(A,i,X,Y,Math.max(1,r),tilt,rot,al,t,Math.exp(-run*7));
   if(run>0&&run<.6)alpha(A,1-run/.6,()=>arc(A,RC[i],X,Y,r+eo(run/.6)*90,r+eo(run/.6)*90,3*(1-run/.6)+.6))}
  // Funken beim Einrasten
  RT.forEach((q,i)=>{const u=t-q;if(u>0&&u<.7)for(let j=0;j<26;j++){const a=h(i*40+j)*TAU,v=60+h(j+i)*150;alpha(A,1-u/.7,()=>P(A,j%2?'#fff':RC[i],X+Math.cos(a)*(RR[i]+v*u),Y+Math.sin(a)*(RR[i]+v*u),2))}});
  blit(A,sx,sy);
  if(t<1.95){const u=pr(t,1.3,1.95),k=mix(2,2.6,go(t))*(1-ei(u));if(k>.05)card(D,'back',480,mix(mix(170,280,go(t)),252,u),k,t,null,Math.max(.05,Math.abs(Math.cos(ei(u)*9))));if(k>.05)tint(k*Math.max(.05,1),480,mix(mix(170,280,go(t)),252,u),'#fff',0)}
  return title('',0,0,0)}
 // ---- Urknall
 const u=t-bang,gal=eo(pr(t,bang+.1,bang+1.7)),spin=t*.32+1.6*Math.exp(-u*1.3);
 for(let i=0;i<5;i++)glow(A,X+Math.cos(i*TAU/5+t*.1)*110*gal,Y+Math.sin(i*TAU/5+t*.1)*52*gal,150,['255,107,213','139,123,255','77,255,243','90,120,255','255,150,90'][i],.17+imp*.3);
 for(let i=0;i<20;i++)alpha(A,.07+imp*.3,()=>wedge(A,PRISM[i%5],X,Y,i*TAU/20+t*.09,.05,330*eo(pr(u,0,.6))));
 // Spiralgalaxie, leicht gekippt
 const G=[];for(let i=0;i<2300;i++){const arm=i%3,f=Math.sqrt(h(i+11)),r=(10+f*236)*gal,a=arm*TAU/3+f*4.4-spin*(1.5-f*.5)+(h(i+70)-.5)*(h(i+71))*(1.5-.7*f),z=(h(i+33)-.5)*12*(1-f);G.push([X+Math.cos(a)*r,Y+Math.sin(a)*r*.46+z,f,i])}
 for(let q=0;q<3;q++)for(let i=2;i<17;i++){const f=i/17,r=(10+f*236)*gal,a=q*TAU/3+f*4.4-spin*(1.5-f*.5);glow(A,X+Math.cos(a)*r,Y+Math.sin(a)*r*.46,20+f*22,f<.4?'255,190,230':f<.7?'190,120,255':'90,160,255',.3*(1-f*.5)*gal)}
 for(const[x,y,f,i]of G){const c=f<.22?'#fff6d8':f<.45?(i%3?'#ffd0f0':'#fff'):f<.7?(i%2?'#ff8ae0':'#a99cff'):(i%2?'#6ff0ff':'#8b7bff');alpha(A,(.72+.28*Math.sin(t*3+i))*(1-f*.3),()=>P(A,c,x,y,h(i+2)>.93?2.7:h(i+2)>.5?1.35:.7))}
 glow(A,X,Y,96*(1+imp),'255,246,216',.75);
 [0,1,2,3].forEach(i=>{const v=pr(u,i*.1,i*.1+1.1);if(v>0&&v<1)for(let j=0;j<5;j++)alpha(A,(1-v)*.9,()=>arc(A,PRISM[j],X,Y,eo(v)*(330-i*40)+j*3,eo(v)*(i%2?120:330-i*40)+j*3,2.6))});
 if(u<1.5)for(let i=0;i<160;i++){const a=h(i)*TAU,v=140+h(i+3)*420;alpha(A,1.2-u*.8,()=>P(A,i%3?PRISM[i%5]:'#fff',X+Math.cos(a)*v*eo(u/1.5),Y+Math.sin(a)*v*eo(u/1.5),2+h(i+6)*2))}
 // Ringe und Planeten kehren als Umlaufbahnen zurück: erst hintere Hälfte, dann Karte, dann vordere
 const orb=eo(pr(t,bang+1.0,bang+1.9)),ORB=[[128,30,-.28,.9],[156,42,.2,-.62],[192,30,-.08,.5]];
 const orbit=(g,front)=>{if(orb>0)ORB.forEach(([rx,ry,ro,w],i)=>{alpha(g,.75*orb,()=>{arc(g,RC[i*2],X,Y+4,rx*orb,ry*orb,1.7,front?0:Math.PI,front?Math.PI:TAU,ro);alpha(g,.35,()=>arc(g,'#fff',X,Y+4,rx*orb+3,ry*orb+2,.8,front?0:Math.PI,front?Math.PI:TAU,ro))});for(let q=0;q<2;q++){const a=t*w*1.7+i*2+q*Math.PI,s=Math.sin(a);if(s>0!=front)continue;const px=Math.cos(a)*rx*orb,py=s*ry*orb,x=X+px*Math.cos(ro)-py*Math.sin(ro),y=Y+4+px*Math.sin(ro)+py*Math.cos(ro),R=[8,10.5,7][i]*(1+s*.25)*orb*(q?.7:1),c=[['#2a6f8f','#4dfff3','#d6fffb'],['#8f2a6f','#ff6bd5','#ffd6f4'],['#8f6a1a','#ffc23b','#fff3c0']][(i+q)%3];glow(g,x,y,R*2.3,'255,255,255',.22);disc(g,c[0],x,y,R);disc(g,c[1],x-R*.14,y-R*.14,R*.8);disc(g,c[2],x-R*.36,y-R*.38,R*.3);if(i==1&&!q)arc(g,'#ffe14d',x,y,R*1.75,R*.5,1.8,0,Math.PI,-.3)}})};
 orbit(A,false);blit(A,sx,sy);
 // Karte verdichtet sich aus Sternenstaub
 if(t>bang+.55){const v=pr(t,bang+.55,bang+1.35),k=Math.max(.05,3.35*back(v)),y=234,f=Math.cos((1-eo(v))*Math.PI*3);card(D,f>0?'secret':'back',480+sx,y+sy,k,t,f>0?cd:null,Math.max(.05,Math.abs(f)));if(v<1||t<bang+2){D.save();D.translate(480+sx,0);D.scale(Math.max(.05,Math.abs(f)),1);D.translate(-480-sx,0);tint(k,480+sx,y+sy,'#f4ffff',1-pr(t,bang+1.1,bang+1.9));D.restore()}}
 wipe(B);orbit(B,true);if(t>bang+.4&&t<bang+1.4)for(let i=0;i<90;i++){const v=pr(t,bang+.4+h(i)*.4,bang+1+h(i)*.4);if(v>0&&v<1){const a=h(i+8)*TAU,r=(1-ei(v))*190;P(B,i%2?'#fff':PRISM[i%5],X+Math.cos(a+v)*r,Y+Math.sin(a+v)*r*.8,2.4)}}
 for(let i=0;i<16;i++){const v=(t*(.5+h(i)*.4)+h(i+4))%1;if(orb>0)alpha(B,Math.sin(v*Math.PI)*orb,()=>star4(B,30+h(i+13)*420,20+h(i+17)*175,3+h(i)*7,i%3?'#fff':PRISM[i%5]))}
 blit(B,sx,sy);
 if(u<.6){D.globalAlpha=1-pr(u,.08,.6);D.fillStyle='#fff';D.fillRect(-32,0,1024,540);D.globalAlpha=1}
 title('SECRET',['#ff8ae0','#ffe14d','#7cff8a','#4dfff3','#a99cff','#ff8ae0'],470,pr(t,bang+1.7,bang+2.5),'Ein neues Universum')};
