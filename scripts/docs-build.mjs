// Tạo <dir>/index.html từ các file .md (không cần cài gói nào): node docs-build.mjs [dir=docs/he-thong]
// - Gom README.md + 01..06 theo thứ tự; file nào chưa có thì hiện khung "đang viết".
// - Khối ```mermaid có dòng đầu `%% svg: <tên>` → chèn docs/he-thong/diagrams/<tên>.svg (SVG vẽ tay, nguồn Mermaid giữ trong .md). Thiếu .svg → hiện mã Mermaid + cảnh báo.
// shortcut: trình render Markdown chỉ hỗ trợ phần tài liệu này dùng (tiêu đề, đoạn, danh sách lồng, bảng, trích dẫn, code, **đậm**, *nghiêng*, `code`, [link]); thêm cú pháp khác thì mở rộng ở đây.
import { readFileSync, writeFileSync, existsSync } from 'node:fs'
import { join, resolve } from 'node:path'

const root = process.cwd() // chạy từ gốc repo
const dir = resolve(root, process.argv[2] || 'docs/he-thong')
// Cấu hình ở <thư mục tài liệu>/docs.json: { "title", "brand", "sub", "fontsDir"?, "docs": [[file, tên ngắn, mô tả 1 dòng], ...] }
const cfg = JSON.parse(readFileSync(join(dir, 'docs.json'), 'utf8'))
const DOCS = cfg.docs.map(([f, t, b], i) => [f, `doc-${i}`, String(i), t, b])
const idOf = Object.fromEntries(DOCS.map((d) => [d[0], d[1]]))
const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
const slug = (s) => s.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/gi, 'd').toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '')

// ---- inline
function inline(t) {
  const codes = []
  t = t.replace(/`([^`]+)`/g, (_, c) => { codes.push(c); return `\u0000${codes.length - 1}\u0000` })
  t = esc(t)
  t = t.replace(/&lt;br\s*\/?&gt;/g, '<br>')
  t = t.replace(/\[([^\]]+)\]\(([^)]+)\)/g, (_, a, h) => {
    const [f, frag] = h.split('#')
    const href = idOf[f] ? '#' + idOf[f] : /^https?:/.test(h) ? h : h
    return `<a href="${href}"${/^https?:/.test(h) ? ' rel="noopener"' : ''}>${a}</a>`
  })
  t = t.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>').replace(/(^|[\s(])\*([^*\s][^*]*)\*(?=[\s).,;:]|$)/g, '$1<em>$2</em>')
  t = t.replace(/(cần xác nhận)/gi, '<mark class="cx">$1</mark>')
  return t.replace(/\u0000(\d+)\u0000/g, (_, i) => `<code>${esc(codes[+i])}</code>`)
}

// ---- blocks
let diagramWarn = []
function diagram(src, docId) {
  const m = /^\s*%%\s*svg:\s*([\w-]+)/.exec(src)
  if (m) {
    const f = join(dir, 'diagrams', m[1] + '.svg')
    if (existsSync(f)) return `<figure class="dg"><div class="dg-s">${readFileSync(f, 'utf8').replace(/<\?xml[^>]*>/, '')}</div></figure>`
    diagramWarn.push(`${docId}: thiếu diagrams/${m[1]}.svg`)
  }
  return `<figure class="dg miss"><figcaption>Chưa có hình SVG cho sơ đồ này — mã Mermaid (xem trên GitHub để thấy hình):</figcaption><pre><code>${esc(src)}</code></pre></figure>`
}
const isRow = (l) => /^\s*\|.*\|\s*$/.test(l)
const cells = (l) => l.trim().replace(/^\||\|$/g, '').split(/(?<!\\)\|/).map((c) => c.trim().replace(/\\\|/g, '|'))
const listRe = /^(\s*)([-*]|\d+\.)\s+(.*)$/

function blocks(lines, ctx) {
  const out = []
  let i = 0
  while (i < lines.length) {
    const l = lines[i]
    if (!l.trim()) { i++; continue }
    let m
    if ((m = /^```(\w*)\s*$/.exec(l.trim()))) {
      const body = []; i++
      while (i < lines.length && !/^```\s*$/.test(lines[i].trim())) body.push(lines[i++])
      i++
      const src = body.join('\n')
      out.push(m[1] === 'mermaid' ? diagram(src, ctx.id) : `<pre><code>${esc(src)}</code></pre>`)
      continue
    }
    if ((m = /^(#{1,4})\s+(.*)$/.exec(l))) {
      const n = m[1].length, text = m[2].replace(/`/g, '')
      const id = `${ctx.id}-${slug(text)}`
      if (n === 2 || n === 3) ctx.toc.push({ n, text, id })
      out.push(`<h${n} id="${id}">${inline(m[2])}</h${n}>`); i++; continue
    }
    if (/^>/.test(l)) {
      const q = []
      while (i < lines.length && /^>/.test(lines[i])) q.push(lines[i++].replace(/^>\s?/, ''))
      out.push(`<blockquote>${blocks(q, ctx)}</blockquote>`); continue
    }
    if (isRow(l) && i + 1 < lines.length && /^\s*\|[\s:|-]+\|\s*$/.test(lines[i + 1])) {
      const head = cells(l); i += 2
      const rows = []
      while (i < lines.length && isRow(lines[i])) rows.push(cells(lines[i++]))
      out.push(`<div class="tw"><table><thead><tr>${head.map((c) => `<th>${inline(c)}</th>`).join('')}</tr></thead><tbody>${rows.map((r) => `<tr>${r.map((c) => `<td>${inline(c)}</td>`).join('')}</tr>`).join('')}</tbody></table></div>`)
      continue
    }
    if ((m = listRe.exec(l))) {
      const ordered = /\d/.test(m[2]), base = m[1].length
      const items = []
      while (i < lines.length) {
        const mm = listRe.exec(lines[i])
        if (!mm || mm[1].length !== base) break
        const item = [mm[3]]; i++
        while (i < lines.length) {
          const x = lines[i]
          if (!x.trim()) { // dòng trống: tiếp tục nếu dòng sau còn thụt vào
            let j = i; while (j < lines.length && !lines[j].trim()) j++
            if (j < lines.length && /^\s{2,}\S/.test(lines[j]) && (lines[j].length - lines[j].trimStart().length) > base) { item.push(''); i++; continue }
            break
          }
          const ind = x.length - x.trimStart().length
          if (ind > base) { item.push(x.slice(Math.min(ind, base + (ordered ? 3 : 2)))); i++; continue }
          break
        }
        items.push(item)
      }
      const tag = ordered ? 'ol' : 'ul'
      out.push(`<${tag}>${items.map((it) => `<li>${it.length === 1 ? inline(it[0]) : blocks(it, ctx).replace(/^<p>([\s\S]*?)<\/p>/, '$1')}</li>`).join('')}</${tag}>`)
      continue
    }
    const p = []
    while (i < lines.length && lines[i].trim() && !/^(```|#{1,4}\s|>|\s*\|.*\|\s*$)/.test(lines[i]) && !listRe.test(lines[i])) p.push(lines[i++])
    if (!p.length) { p.push(lines[i++]) }
    out.push(`<p>${inline(p.join(' '))}</p>`)
  }
  return out.join('\n')
}

// ---- trang
const sections = [], nav = []
for (const [file, id, no, title, blurb] of DOCS) {
  const f = join(dir, file)
  if (!existsSync(f)) {
    sections.push(`<section class="doc pending" id="${id}"><p class="no">${no}</p><h1>${esc(title)}</h1><p class="stub">Tài liệu này đang được viết (<code>${file}</code> chưa có). Chạy lại <code>node docs-build.mjs</code> khi file xuất hiện.</p></section>`)
    nav.push({ id, no, title, sub: [], pending: true }); continue
  }
  const ctx = { id, toc: [] }
  let html = blocks(readFileSync(f, 'utf8').replace(/\r\n/g, '\n').split('\n'), ctx)
  html = html.replace(/^<h1 id="[^"]*">([\s\S]*?)<\/h1>/, `<p class="no">${no}</p><h1 id="${id}-top">$1</h1><p class="blurb">${esc(blurb)}</p>`)
  sections.push(`<section class="doc" id="${id}">${html}</section>`)
  nav.push({ id, no, title, sub: ctx.toc.filter((t) => t.n === 2) })
}

const font = (n) => `data:font/woff2;base64,${readFileSync(join(resolve(dir, cfg.fontsDir || 'fonts'), n)).toString('base64')}`
const fontCss = existsSync(join(resolve(dir, cfg.fontsDir || 'fonts'), 'inter-latin-opsz-normal.woff2'))
  ? `@font-face{font-family:"Inter";font-weight:100 900;font-display:swap;src:url(${font('inter-vietnamese-opsz-normal.woff2')}) format("woff2");unicode-range:U+0102-0103,U+0110-0111,U+0128-0129,U+0168-0169,U+01A0-01A1,U+01AF-01B0,U+0300-0301,U+0303-0304,U+0308-0309,U+0323,U+0329,U+1EA0-1EF9,U+20AB}
@font-face{font-family:"Inter";font-weight:100 900;font-display:swap;src:url(${font('inter-latin-opsz-normal.woff2')}) format("woff2");unicode-range:U+0000-00FF,U+0131,U+0152-0153,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+0304,U+0308,U+0329,U+2000-206F,U+20AC,U+2122,U+2191,U+2193,U+2212,U+2215,U+FEFF,U+FFFD}` : ''

const css = `
:root{--ink:#141414;--cream:#fffbf5;--card:#fff;--line:#ede6da;--mute:#6b6358;--accent:#ef8a1f;--accent-ink:#9a4f00;--code:#f6efe3;--mark:#ffe3b8;
--d-bg:#fffbf5;--d-ink:#141414;--d-mute:#7a7164;--d-line:#141414;--d-card:#fff;--d-web:#fdebd2;--d-web-s:#ef8a1f;--d-data:#efe9dd;--d-ok:#e3f1e2;--d-ok-s:#2f7d3b;--d-bad:#f9e0dc;--d-bad-s:#b3372b;--d-warn:#fff0c2;--d-warn-s:#a97a00}
@media(prefers-color-scheme:dark){:root{--ink:#f1ece3;--cream:#141414;--card:#1c1b19;--line:#33302a;--mute:#a59d90;--accent:#f5a04a;--accent-ink:#f5a04a;--code:#24211d;--mark:#4a3515;
--d-bg:#1c1b19;--d-ink:#f1ece3;--d-mute:#a59d90;--d-line:#cfc7b8;--d-card:#24211d;--d-web:#4a3515;--d-web-s:#f5a04a;--d-data:#2b2822;--d-ok:#1f3a24;--d-ok-s:#6fc07c;--d-bad:#4a1f1a;--d-bad-s:#f07a6c;--d-warn:#4a3d10;--d-warn-s:#e3b93a}}
*{box-sizing:border-box}html{scroll-behavior:smooth;scroll-padding-top:20px}
body{margin:0;background:var(--cream);color:var(--ink);font:16px/1.7 Inter,system-ui,-apple-system,"Segoe UI",Roboto,sans-serif;font-feature-settings:"cv11","ss03";-webkit-font-smoothing:antialiased}
a{color:var(--accent-ink);text-underline-offset:3px}a:hover{color:var(--ink)}
.shell{display:grid;grid-template-columns:288px minmax(0,1fr);max-width:1320px;margin:0 auto}
aside{position:sticky;top:0;align-self:start;height:100vh;overflow:auto;padding:28px 20px 28px 28px;border-right:1px solid var(--line)}
.brand{display:flex;align-items:baseline;gap:10px;margin:0 0 4px;font-weight:800;letter-spacing:-.01em;font-size:20px}
.brand i{font-style:normal;color:var(--accent)}
aside .sub{margin:0 0 22px;color:var(--mute);font-size:13px;line-height:1.5}
aside ol{list-style:none;margin:0;padding:0}
aside li{margin:0}
aside a.d{display:flex;gap:10px;padding:7px 8px;margin:0 -8px;border-radius:6px;color:var(--ink);text-decoration:none;font-weight:600;font-size:14px}
aside a.d b{color:var(--accent-ink);min-width:12px;font-variant-numeric:tabular-nums}
aside a.d:hover,aside a.d.on{background:var(--code)}
aside ul{list-style:none;margin:0 0 8px 30px;padding:0 0 0 10px;border-left:1px solid var(--line)}
aside ul a{display:block;padding:3px 6px;color:var(--mute);text-decoration:none;font-size:12.5px;line-height:1.4}
aside ul a:hover,aside ul a.on{color:var(--ink)}
aside .pend{color:var(--mute);font-weight:400;font-size:12px}
main{padding:44px 56px 120px;min-width:0}
.doc{max-width:860px;padding-bottom:56px;margin-bottom:56px;border-bottom:1px solid var(--line)}
.doc:last-child{border-bottom:0}
.no{margin:0 0 6px;font-size:12px;font-weight:700;letter-spacing:.14em;text-transform:uppercase;color:var(--accent-ink)}
.no:before{content:"Phần "}#doc-0 .no{display:none}
h1{font-size:40px;line-height:1.12;letter-spacing:-.025em;margin:0 0 8px;font-weight:800;text-wrap:balance}
.blurb{margin:0 0 28px;color:var(--mute);font-size:18px}
h2{font-size:25px;line-height:1.25;letter-spacing:-.015em;margin:2.4em 0 .6em;padding-top:1.1em;border-top:1px solid var(--line);font-weight:750}
h3{font-size:18px;margin:1.9em 0 .4em;font-weight:700}
h4{font-size:15px;margin:1.5em 0 .3em}
p{margin:0 0 1em}ul,ol{padding-left:1.4em;margin:0 0 1em}li{margin:.3em 0}li>p{margin:.3em 0}li>ul,li>ol{margin:.3em 0}
strong{font-weight:650}
code{font:13px/1.5 ui-monospace,SFMono-Regular,Menlo,Consolas,monospace;background:var(--code);padding:.12em .38em;border-radius:4px;overflow-wrap:anywhere}
pre{background:var(--code);border:1px solid var(--line);border-radius:8px;padding:14px 16px;overflow:auto;margin:0 0 1.2em;-webkit-text-size-adjust:none}
pre code{background:none;padding:0;overflow-wrap:normal;font-size:12.5px;line-height:1.6}
blockquote{margin:0 0 1.2em;padding:.6em 1.1em;border-left:3px solid var(--accent);background:var(--code);border-radius:0 8px 8px 0}
blockquote p:last-child{margin:0}
.tw{overflow-x:auto;margin:0 0 1.3em;border:1px solid var(--line);border-radius:8px;background:var(--card)}
table{border-collapse:collapse;width:100%;font-size:14px;line-height:1.5}
th{text-align:left;font-weight:650;background:var(--code);white-space:nowrap}
th,td{padding:8px 12px;border-bottom:1px solid var(--line);vertical-align:top}
tr:last-child td{border-bottom:0}
td code{font-size:12px}
mark.cx{background:var(--mark);color:inherit;padding:.05em .3em;border-radius:3px;font-weight:600}
.dg{margin:1.4em 0 1.8em;border:1px solid var(--line);border-radius:12px;background:var(--d-bg);overflow:hidden}
.dg-s{overflow-x:auto}.dg svg{display:block;width:100%;height:auto;min-width:640px}
.dg.miss{padding:12px 16px;background:var(--code)}.dg.miss pre{margin:8px 0 0}
.doc.pending .stub{padding:22px;border:1px dashed var(--mute);border-radius:10px;color:var(--mute)}
.mob{display:none}
.skip{position:absolute;left:-999px}.skip:focus{left:8px;top:8px;background:var(--ink);color:var(--cream);padding:8px 12px;z-index:9}
:focus-visible{outline:2px solid var(--accent);outline-offset:2px}
@media(max-width:900px){
 .shell{display:block}aside{display:none}
 .mob{display:block;position:sticky;top:0;z-index:5;background:var(--cream);border-bottom:1px solid var(--line);padding:10px 16px}
 .mob summary{font-weight:700;cursor:pointer;list-style:none;display:flex;justify-content:space-between}
 .mob summary:after{content:"Mục lục ▾";color:var(--accent-ink);font-size:14px}
 .mob ol{list-style:none;margin:10px 0 4px;padding:0}.mob a{display:block;padding:8px 0;color:var(--ink);text-decoration:none;font-weight:600;border-top:1px solid var(--line)}
 .tw table{min-width:620px}code{overflow-wrap:normal}main{padding:24px 18px 80px}h1{font-size:30px}h2{font-size:22px}.blurb{font-size:16px}
}
@media print{
 aside,.mob,.skip{display:none}.shell{display:block;max-width:none}main{padding:0}
 body{background:#fff;color:#000;font-size:11pt}.doc{max-width:none;break-before:page;border:0}.doc:first-child{break-before:auto}
 h2,h3{break-after:avoid}.dg,.tw,pre,tr{break-inside:avoid}a{color:#000}
 :root{--d-bg:#fff;--card:#fff;--cream:#fff}
}
@media(prefers-reduced-motion:reduce){html{scroll-behavior:auto}}
`

const toc = nav.map((n) => `<li><a class="d" href="#${n.id}" data-sec="${n.id}"><b>${n.no}</b><span>${esc(n.title)}${n.pending ? ' <span class="pend">(đang viết)</span>' : ''}</span></a>${n.sub.length ? `<ul>${n.sub.map((s) => `<li><a href="#${s.id}">${esc(s.text.replace(/^\d+(\.\d+)?\s*/, ''))}</a></li>`).join('')}</ul>` : ''}</li>`).join('\n')
const mob = nav.map((n) => `<li><a href="#${n.id}">${n.no}. ${esc(n.title)}</a></li>`).join('')
const built = new Date().toLocaleDateString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' })

const html = `<!doctype html>
<html lang="vi">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="color-scheme" content="light dark">
<meta name="robots" content="noindex">
<title>${esc(cfg.title)}</title>
<style>${fontCss}${css}</style>
</head>
<body>
<a class="skip" href="#doc-0">Vào nội dung</a>
<details class="mob"><summary>${esc(cfg.title)}</summary><ol>${mob}</ol></details>
<div class="shell">
<aside aria-label="Mục lục">
<p class="brand"><span>${esc(cfg.brand)}</span><i>/</i><span>Hệ thống</span></p>
<p class="sub">${esc(cfg.sub || '')}<br>Dựng ngày ${built}</p>
<nav><ol>${toc}</ol></nav>
</aside>
<main>
${sections.join('\n')}
</main>
</div>
<script>
// Đánh dấu mục đang đọc trong mục lục (không bắt buộc: bỏ script thì trang vẫn đọc được)
(function(){var l=[].slice.call(document.querySelectorAll('aside a[href^="#"]'));if(!('IntersectionObserver' in window))return;
var m={};l.forEach(function(a){m[a.getAttribute('href').slice(1)]=a});
var o=new IntersectionObserver(function(es){es.forEach(function(e){if(e.isIntersecting){l.forEach(function(a){a.classList.remove('on')});var a=m[e.target.id];if(a)a.classList.add('on')}})},{rootMargin:'0px 0px -75% 0px'});
document.querySelectorAll('main h2[id],main section.doc').forEach(function(h){if(m[h.id])o.observe(h)})})();
</script>
</body>
</html>
`
writeFileSync(join(dir, 'index.html'), html)
console.log(`index.html: ${(html.length / 1024).toFixed(0)} KB, ${DOCS.filter((d) => existsSync(join(dir, d[0]))).length}/${DOCS.length} tài liệu`)
for (const w of diagramWarn) console.warn('CẢNH BÁO sơ đồ:', w)
