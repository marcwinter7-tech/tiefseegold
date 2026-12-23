// node shot.js <szene> <t1,t2,..> [w h] – t ist die Intro-Sekunde (99 = fertige Arena, Drehansicht), oder event@sekunde, z. B. griff@3.5
const {chromium}=require('playwright'),fs=require('fs'),http=require('http'),path=require('path');
(async()=>{const S=__dirname+'/../site/',[,,id,ts,w=1280,h=720,out='s']=process.argv;
const srv=http.createServer((q,r)=>{const f=S+q.url.split('?')[0].replace(/^\/$/,'/index.html');if(!fs.existsSync(f)){r.writeHead(404);return r.end()}r.writeHead(200,{'content-type':{'.html':'text/html','.js':'text/javascript','.png':'image/png','.jpg':'image/jpeg'}[path.extname(f)]||''});let B=fs.readFileSync(f);if(/index.html$/.test(f))B=B.toString().replace(/<script src="arena-([\w-]+)\.js"><\/script>/g,(m,n)=>n===id?m:'');r.end(B)}).listen(0);
const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist']});const p=await b.newPage({viewport:{width:+w,height:+h}});
p.on('console',m=>/error|warn/.test(m.type())&&!/404|Driver Message|ERR_/.test(m.text())&&console.log(m.text().slice(0,900)));p.on('pageerror',e=>console.log('ERR',e.message,(e.stack||'').split('\n')[1]));
await p.route('**/three.min.js',r=>r.fulfill({path:__dirname+'/three.min.js',contentType:'text/javascript'}));await p.route('**/fonts.googleapis.com/**',r=>r.abort());
await p.addInitScript(()=>{window.requestAnimationFrame=()=>0});
await p.goto('http://127.0.0.1:'+srv.address().port+'/#'+id);await p.waitForFunction(()=>U.uTex.value,{timeout:20000});await p.waitForTimeout(150);
await p.addStyleTag({content:'header,.ctl,.bar{display:none!important}#stage{height:100vh!important;max-height:none!important}'});await p.evaluate(()=>dispatchEvent(new Event('resize')));await p.waitForTimeout(300);
for(const t of ts.split(',')){const t0=Date.now();const [a,b]=t.split('@');const n=await p.evaluate(([i,a,b])=>{b===undefined?dev.freeze(i,+a,20+ +a):dev.freeze(i,99,60+ +b,a,+b);return Math.round(dev.tris())},[id,a,b]);await p.screenshot({path:`${__dirname}/${out}_${id}_${t.replace('@','-')}.jpg`,type:'jpeg',quality:88,timeout:60000});console.log(id,t,Date.now()-t0,'ms',n,'Dreiecke')}
await b.close();srv.close();process.exit(0)})().catch(e=>{console.log(e);process.exit(1)});
