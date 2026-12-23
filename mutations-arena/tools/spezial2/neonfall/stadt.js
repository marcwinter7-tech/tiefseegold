'use strict';
/* Baukasten für die Megacity: Hochhäuser aus Quadern mit Blocktexturen, Leuchtreklamen, Hologramme, Regen. */
const NEO = { c: [.02, .9, 1.25], m: [1.3, .06, .55], y: [1.3, .75, .06], r: [1.35, .05, .04], g: [.12, 1.1, .3], o: [1.35, .36, .04], v: [.42, .12, 1.3], w: [.9, 1, 1.15], b: [.05, .28, 1.3] };
/* Leuchtblöcke: Betontextur, die von selbst leuchtet */
for (const [k, t, g] of [['nc', 'cyan_concrete', [1, 13, 15, 1]], ['nm', 'magenta_concrete', [15, 1, 9, 1]], ['nr', 'red_concrete', [15, 1, 1, 1]], ['ny', 'yellow_concrete', [15, 11, 1, 1]], ['ng', 'lime_concrete', [4, 15, 4, 1]], ['no', 'orange_concrete', [15, 7, 1, 1]], ['nv', 'purple_concrete', [8, 2, 15, 1]], ['nw', 'white_concrete', [13, 14, 15, 1]], ['nb', 'blue_concrete', [2, 5, 15, 1]]]) { TOPS[k] = [t, t, t]; GLOW[k] = g; }
Object.assign(SHAPE, { panel: [[0, 0, 0, 16, 2, 16]], half: [[0, 0, 0, 16, 10, 16]], tube: [[5, 5, 0, 11, 11, 16]], tubex: [[0, 5, 5, 16, 11, 11]], pole: [[7, 0, 7, 9, 16, 9]], stool: [[6, 0, 6, 10, 9, 10], [3, 9, 3, 13, 12, 13]], ac: [[1, 0, 2, 15, 12, 14]], edge: [[0, 13, 0, 16, 16, 16]], neonx: [[0, 6, 7, 16, 9, 9]], neonz: [[7, 6, 0, 9, 9, 16]], rail: [[0, 0, 7, 16, 2, 9], [0, 13, 7, 16, 15, 9], [7, 2, 7, 9, 13, 9]], railq: [[7, 0, 0, 9, 2, 16], [7, 13, 0, 9, 15, 16], [7, 2, 7, 9, 13, 9]] });

/* ---- Quader: k.add(x0,y0,z0,x1,y1,z1, Textur, { m: Fensterart, c: Farbe, e: Leuchten }) Kanten in Blöcken */
class Kasten {
  constructor() { this.l = []; }
  add(x0, y0, z0, x1, y1, z1, tex, o = {}) { this.l.push([x0, y0, z0, x1, y1, z1, LAYER[tex] ?? (console.error('Textur fehlt', tex), 0), o.m || 0, o.s ?? hash(x0 | 0, y0 | 0, z0 | 0), o.e || 0, o.c || NEO.w]); }
  mesh() {
    const n = this.l.length, g = new THREE.BoxGeometry(1, 1, 1), M = new Float32Array(n * 4), C = new Float32Array(n * 3), m = new THREE.InstancedMesh(g, new THREE.ShaderMaterial({
      glslVersion: THREE.GLSL3, uniforms: { ...U, uOwn: { value: 0 } },
      vertexShader: `${GLSL_V}in vec4 iM;in vec3 iC;out vec3 vP,vW;flat out vec4 vM;out vec3 vN;flat out vec3 vC,vS;flat out int vF;void main(){vec3 s=vec3(length(instanceMatrix[0]),length(instanceMatrix[1]),length(instanceMatrix[2]));vP=(position+.5)*s;vS=s;vM=iM;vC=iC;vF=abs(normal.y)>.5?0:abs(normal.z)>.5?1:2;mat4 A=modelMatrix*instanceMatrix;vN=normalize(mat3(modelMatrix)*normal);vec4 w=A*vec4(position,1.);vW=w.xyz;gl_Position=projectionMatrix*viewMatrix*w;}`,
      fragmentShader: `${GLSL_COMMON}uniform sampler2DArray uTex;uniform vec4 uPL[6];uniform vec3 uPC[6];uniform float uOwn;in vec3 vP,vW,vN;flat in vec3 vC,vS;flat in vec4 vM;flat in int vF;out vec4 o;
void main(){vec2 p=vF==0?vP.xz:vF==1?vP.xy:vP.zy,S=vF==0?vS.xz:vF==1?vS.xy:vS.zy;if(vF>0)p.y=vP.y;vec2 b=floor(p),f=fract(p),uv=vec2(f.x,1.-f.y);vec4 t=textureGrad(uTex,vec3(uv,vM.x),dFdx(p),dFdy(p));vec3 c=pow(t.rgb,vec3(2.2)),e=vec3(0.);float pw=max(uOwn,strom(vW));float md=vM.y,sd=vM.z*97.;
float far=clamp(1.-max(fwidth(p.x),fwidth(p.y))*1.4,0.,1.);
if(md>5.5)e=vC*vM.w*(.05+2.2*t.r*t.r*t.r);else if(md>3.5&&md<4.5)e=vC*(.75+.25*t.g)*vM.w;
else if(vF>0&&md>.5){float win=0.,lit=0.;vec2 id=vec2(0.);vec3 wc=vC;vec2 r=mod(b,vec2(4.));
 if(md<1.5){win=step(.5,r.x)*step(.5,r.y)*step(r.y,2.5);id=floor(b/4.);lit=step(.46,hN(id+sd+(vF==1?0.:31.)));}
 else if(md<2.5){float q=mod(b.y,5.);win=step(1.5,q)*step(q,3.5);id=vec2(floor(b.x/7.),floor(b.y/5.));lit=step(.38,hN(id+sd));win*=step(.5,mod(b.x,7.));}
 else if(md<3.5){float q=mod(b.x,3.);win=step(.5,q)*step(q,1.5)*step(.5,r.y)*step(r.y,2.5);id=vec2(floor(b.x/3.),floor(b.y/4.));float h=hN(id+sd);lit=step(.52,h);float z=hN(id*1.7+sd+4.);wc=z<.45?vec3(1.15,.55,.2):z<.65?vec3(.15,.75,1.1):z<.8?vec3(1.1,.12,.55):vec3(1.,.85,.6);}
 float z=hN(id+sd+11.);vec2 px=floor(f*8.);float inn=.55+.45*hN(px+b*3.1+sd);float sil=step(.24,hN(vec2(px.x,b.x+sd)))+step(3.,px.y+4.*(r.y-1.));inn*=mix(1.,clamp(sil,.35,1.),far);float fr=mix(1.,step(.07,min(min(f.x,1.-f.x),min(f.y,1.-f.y))),far);
 if(win>.5){c=mix(vec3(.006,.010,.018),c*.15,1.-fr);e=wc*lit*fr*inn*(.34+.7*z*z)*vM.w;}}
float edge=vF>0?min(1.,.55+.45*smoothstep(0.,3.,min(p.x,S.x-p.x))):1.;
float ao=vF==0?(vN.y>0.?.9:.35):.7+.15*abs(vN.x);
vec3 l=uSkyCol*ao*1.1+uSunCol*max(dot(vN,normalize(uSunDir)),0.)*.8;l+=mix(vec3(.05),vec3(.40,.09,.26)*exp(-max(0.,vW.y+92.)*.030),1.)*(vF==0&&vN.y>0.?.4:1.)*mix(.12,1.,pw);l+=vec3(.03,.10,.16)*(.6+.4*vN.x)*mix(.3,1.,pw);
for(int i=0;i<6;i++){vec3 q=uPL[i].xyz-vW;float d=length(q),a=max(0.,1.-d/uPL[i].w);l+=uPC[i]*a*a*(.2+.8*max(0.,dot(vN,q/max(d,.01))));}
vec3 oc=fogc(c*l*edge+e*pw*1.55,vW,cameraPosition);vec3 nc=netz(oc,vW,f,0.,cameraPosition);if(uOwn>.4&&netk(vW).x>.5)nc=dot(nc,vec3(.34))*vec3(2.6,.22,.16);o=vec4(uOwn>1.5?oc:nc,1.);}` }), n), d = new THREE.Object3D();
    this.l.forEach((q, i) => { d.position.set((q[0] + q[3]) / 2, (q[1] + q[4]) / 2, (q[2] + q[5]) / 2); d.scale.set(Math.max(.01, q[3] - q[0]), Math.max(.01, q[4] - q[1]), Math.max(.01, q[5] - q[2])); d.updateMatrix(); m.setMatrixAt(i, d.matrix); M.set([q[6], q[7], q[8], q[9]], i * 4); C.set(q[10], i * 3); });
    g.setAttribute('iM', new THREE.InstancedBufferAttribute(M, 4)); g.setAttribute('iC', new THREE.InstancedBufferAttribute(C, 3)); m.frustumCulled = false; m.u = m.material.uniforms; m.material.raw = 1; return m;
  }
}
/* ---- Leuchtreklamen: { n: Name, p: Mitte, r: Drehung um y, s: Blöcke je Pixel, len: Breite in Pixeln (Laufschrift), k: Helligkeit } */
let SIGNTEX = null;
function signTex() { if (SIGNTEX) return SIGNTEX; const t = new THREE.Texture(SIGNIMG); t.magFilter = THREE.NearestFilter; t.minFilter = THREE.LinearMipmapLinearFilter; t.flipY = false; t.wrapS = t.wrapT = THREE.ClampToEdgeWrapping; t.anisotropy = 4; t.needsUpdate = true; return SIGNTEX = t; }
const SIGNIMG = new Image(); const SIGNREADY = new Promise(ok => { SIGNIMG.onload = ok; SIGNIMG.onerror = ok; }); SIGNIMG.src = 'schilder.png';
function tafeln(list, holo) {
  const P = [], T = [], R = [], M = [], K = [], I = []; let n = 0;
  for (const q of list) {
    const r = SCHILD[q.n]; if (!r) { console.error('Schild fehlt', q.n); continue; } const pw = q.len || r[2], w = pw * q.s / 2, h = r[3] * q.s / 2, c = Math.cos(q.r || 0), s = Math.sin(q.r || 0);
    for (const [a, b] of [[-1, -1], [1, -1], [1, 1], [-1, 1]]) { P.push(q.p[0] + a * w * c, q.p[1] + b * h, q.p[2] - a * w * s); T.push((a + 1) / 2 * pw, (1 - b) / 2 * r[3]); R.push(r[0], r[1], r[2], r[3]); M.push(r[4], r[5], r[6], hash(n, 3, 5) * 9); K.push(q.k ?? 1); }
    I.push(n, n + 1, n + 2, n, n + 2, n + 3); n += 4;
  }
  const g = new THREE.BufferGeometry(), at = (k, a, c) => g.setAttribute(k, new THREE.BufferAttribute(new Float32Array(a), c)); at('position', P, 3); at('aT', T, 2); at('aR', R, 4); at('aM', M, 4); at('aK', K, 1); g.setIndex(I);
  const m = new THREE.Mesh(g, new THREE.ShaderMaterial({ glslVersion: THREE.GLSL3, side: holo ? THREE.DoubleSide : THREE.FrontSide, transparent: !!holo, depthWrite: !holo, ...(holo ? { blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor } : {}), uniforms: { ...U, uS: { value: signTex() }, uK: { value: 1 }, uOwn: { value: 0 } },
    vertexShader: 'in vec2 aT;in vec4 aR,aM;in float aK;out vec2 vT;flat out vec4 vR,vM;out vec3 vW;out float vK;void main(){vT=aT;vR=aR;vM=aM;vK=aK;vec4 w=modelMatrix*vec4(position,1.);vW=w.xyz;gl_Position=projectionMatrix*viewMatrix*w;}',
    fragmentShader: `${GLSL_COMMON}uniform sampler2D uS;uniform float uK,uOwn;in vec2 vT;flat in vec4 vR,vM;in vec3 vW;in float vK;out vec4 o;void main(){vec2 q=vT;float f=vM.x>1.5?floor(mod(uTime*vM.y+vM.w,vM.x)):0.;if(vM.z>1.5)q.x=mod(q.x+floor(uTime*22.),vR.z);q.x=clamp(q.x,.02,vR.z-.02);q.y=clamp(q.y,.02,vR.w-.02);vec2 sz=vec2(${SCHILD_G[0]}.,${SCHILD_G[1]}.);vec3 c=pow(textureGrad(uS,(vR.xy+vec2(f*vR.z,0.)+q)/sz,dFdx(vT)/sz,dFdy(vT)/sz).rgb,vec3(2.2));float pw=max(uOwn,strom(vW));
${holo ? 'c*=(.72+.28*step(.5,fract(vW.y*2.-uTime*.7)))*.9;o=vec4((c*c*1.4+c*.5)*uK*vK*pw,0.);' : 'float ln=.86+.14*step(.35,fract(vT.y));vec3 e=(c*.62+c*c*.75)*ln*uK*vK*pw+c*.04;vec3 oc=fogc(e,vW,cameraPosition);o=vec4(netz(oc,vW,fract(vT*.25),0.,cameraPosition),1.);'}}` }));
  m.frustumCulled = false; m.u = m.material.uniforms; if (holo) m.renderOrder = 6; return m;
}
/* ---- Hologramm-Stoff für Voxelmodelle (n > 0: als Instanzen) */
function holo(v, col, n = 0) {
  const g = v instanceof Vox ? v.mesh() : v, mt = new THREE.ShaderMaterial({ glslVersion: THREE.GLSL3, transparent: true, depthWrite: false, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor, uniforms: { ...U, uK: { value: 1 }, uC: { value: new THREE.Vector3(...col) }, uD: { value: new THREE.Vector3(...col) }, uSc: { value: 1 } },
    vertexShader: `in vec3 aT;in vec4 aA,aL;out vec3 vT,vW,vN;out float vE;void main(){int f=int(aA.x*255.+.5);vec3 n=f==0?vec3(0,1,0):f==1?vec3(0,-1,0):f==2?vec3(0,0,1):f==3?vec3(0,0,-1):f==4?vec3(1,0,0):vec3(-1,0,0);mat4 M=modelMatrix${n ? '*instanceMatrix' : ''};vN=normalize(mat3(M)*n);vT=aT;vE=aA.w;vec4 w=M*vec4(position,1.);vW=w.xyz;gl_Position=projectionMatrix*viewMatrix*w;}`,
    fragmentShader: `${GLSL_COMMON}uniform sampler2DArray uTex;uniform float uK,uSc;uniform vec3 uC,uD;in vec3 vT,vW,vN;in float vE;out vec4 o;void main(){vec4 t=texture(uTex,vec3(vT.xy,floor(vT.z+.5)));vec3 V=normalize(cameraPosition-vW);float fr=pow(1.-abs(dot(vN,V)),2.),g=max(abs(vT.x-.5),abs(vT.y-.5)),fw=max(fwidth(vT.x),fwidth(vT.y));float l=smoothstep(.5-max(.07,fw),.5,g)*clamp(1.4-fw*2.5,.2,1.),sc=.62+.38*step(.5,fract(vW.y*1.5*uSc-uTime*.8));float band=smoothstep(.93,1.,sin(vW.y*.11-uTime*1.3));vec3 c=mix(uC,uD,clamp(vE+smoothstep(.3,1.,.5+.5*sin(vW.y*.05+vW.x*.04))*.18,0.,1.));float lum=dot(t.rgb,vec3(.33));o=vec4(c*(lum*.16+.04+fr*.16+l*.26+vE*.5)*sc*(1.+band*.9)*uK,0.);}` });
  const m = n ? new THREE.InstancedMesh(g, mt, n) : new THREE.Mesh(g, mt); m.frustumCulled = false; m.renderOrder = 5; m.u = mt.uniforms; return m;
}
/* ---- Regen: Streifen in einem Kasten um die Kamera; uH = Fallstrecke, uDig = 1 macht Ziffernregen daraus */
function regen(n, B = [90, 60, 90]) {
  const P = [], Q = [], I = []; for (let i = 0; i < n; i++) { const a = [hash(i, 1, 1) * B[0], hash(i, 2, 1) * B[1], hash(i, 3, 1) * B[2]], h = hash(i, 4, 1); for (const [x, y] of [[-1, 0], [1, 0], [1, 1], [-1, 1]]) { P.push(...a); Q.push(x, y, h); } I.push(i * 4, i * 4 + 1, i * 4 + 2, i * 4, i * 4 + 2, i * 4 + 3); }
  const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.BufferAttribute(new Float32Array(P), 3)); g.setAttribute('aQ', new THREE.BufferAttribute(new Float32Array(Q), 3)); g.setIndex(I);
  const m = new THREE.Mesh(g, new THREE.ShaderMaterial({ glslVersion: THREE.GLSL3, transparent: true, depthWrite: false, side: THREE.DoubleSide, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor, uniforms: { ...U, uH: { value: 0 }, uDig: { value: 0 }, uK: { value: 1 } },
    vertexShader: `uniform float uH,uDig;uniform vec4 uPL[6];uniform vec3 uPC[6];in vec3 aQ;out vec2 vQ;out vec3 vC;out float vD;void main(){vec3 B=vec3(${B.map(q => q.toFixed(1)).join()});vec3 W=vec3(.10,-1.,.04);vec3 p=mod(position+W*uH*(.85+.3*aQ.z)-cameraPosition,B)-B*.5+cameraPosition;float len=mix(1.5+aQ.z,.45,uDig);vec3 dir=normalize(W);vec3 s=normalize(cross(dir,cameraPosition-p));float d=length(p-cameraPosition);p+=-dir*aQ.y*len+s*aQ.x*mix(.018,.16,uDig)*(1.+d*.012);vC=vec3(.075,.095,.14);for(int i=0;i<6;i++){float a=max(0.,1.-length(uPL[i].xyz-p)/uPL[i].w);vC+=uPC[i]*a*a*.10;}vC*=smoothstep(1.5,6.,d)*smoothstep(46.,20.,d);vQ=vec2(aQ.x*.5+.5,aQ.y);vD=aQ.z;gl_Position=projectionMatrix*viewMatrix*vec4(p,1.);}`,
    fragmentShader: `${GLSL_COMMON}uniform float uDig,uK;in vec2 vQ;in vec3 vC;in float vD;out vec4 o;void main(){vec3 a=vC*(1.-vQ.y)*.75;if(uDig>.5){vec2 g=floor(vQ*vec2(3.,5.));float b=step(.45,hN(g+floor(vD*50.+uTime*2.)));a=mix(vec3(0.,.9,.8),vec3(1.,.1,.6),step(.8,vD))*b*.8*clamp(length(vC)*4.,0.,1.);}o=vec4(a*uK,0.);}` }));
  m.frustumCulled = false; m.renderOrder = 7; m.u = m.material.uniforms; return m;
}
