/* Filmdateien kleiner speichern: node spalten.js <ordner>. Je Durchlauf stehen die Werte spaltenweise als Differenzen (Lage auf 1/1024 Block,
   Größe auf 1/4096, Drehung unverändert), Bytes nach Wertigkeit sortiert – gzip schafft damit gut die Hälfte. Kennung im Kopf: "spalten": 1. */
const fs = require('fs'), z = require('zlib'), dir = process.argv[2] + '/';
for (const f of fs.readdirSync(dir).filter(f => f.endsWith('.film'))) {
  const raw = fs.readFileSync(dir + f), b = z.gunzipSync(raw), hl = b.readInt32BE(0), h = JSON.parse(b.subarray(4, 4 + hl)); if (h.spalten) continue;
  let p = 4 + hl; h.spalten = 1; const H = Buffer.from(JSON.stringify(h)), l = Buffer.alloc(4); l.writeInt32BE(H.length); const out = [l, H];
  for (const a of h.abschnitte) for (let i = 0; i < h.teile.length; i++) {
    const s = p, n = b.readUInt16BE(p); p += 2; if (n === 65535) { out.push(b.subarray(s, p)); continue; } const nl = b.readUInt16BE(p); p += 2; out.push(b.subarray(s, p));
    for (let r = 0; r < n; r++) {
      const c = b.readUInt16BE(p + 10), A = Array.from({ length: 10 }, () => []); out.push(b.subarray(p, p + 12)); p += 12;
      for (let j = 0; j < c; j++) for (let k = 0; k < 10; k++) if (k > 2 && k < 7) { A[k].push(b.readInt16BE(p)); p += 2; } else { A[k].push(Math.round(b.readFloatBE(p) * (k < 3 ? 1024 : 4096))); p += 4; }
      const d = Buffer.alloc(c * 40), F = A.flatMap(q => q.map((v, j) => { v -= j ? q[j - 1] : 0; return (v << 1) ^ (v >> 31); })); for (let y = 0; y < 4; y++) for (let e = 0; e < F.length; e++) d[y * F.length + e] = F[e] >>> 24 - 8 * y; out.push(d);
    }
    out.push(b.subarray(p, p + nl * 5)); p += nl * 5;
  }
  if (p !== b.length) throw new Error(f + ': Länge passt nicht'); const o = z.gzipSync(Buffer.concat(out), { level: 9 }); fs.writeFileSync(dir + f, o); console.log(f, raw.length >> 10, 'KB →', o.length >> 10, 'KB');
}
