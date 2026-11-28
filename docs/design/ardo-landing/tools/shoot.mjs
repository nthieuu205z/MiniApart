// Chụp và đo bản xem trước Ardo landing bằng Chrome headless. Chạy từ thư mục ardo-landing/:
//   node tools/shoot.mjs [lọc-tên]
// Ra: screens/*.jpg và screens/qa.json. Dùng lại cdp.mjs của skill taste và qa-probe.js của vòng landing trước.
import { pathToFileURL, fileURLToPath } from 'node:url';
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { homedir } from 'node:os';

const GOC = join(dirname(fileURLToPath(import.meta.url)), '..');
const CDP = process.env.TASTE_CDP || join(homedir(), '.hermes/profiles/bot-nthieuu/skills/taste/taste-skill/scripts/lib/cdp.mjs');
const { Browser } = await import(pathToFileURL(CDP).href);
// Probe cũ bỏ qua chữ trong ".hero" vì hero cũ là ảnh; hero Ardo là nền phẳng nên phải đo.
const PROBE = readFileSync(join(GOC, '../ui-redesign/landing/tools/qa-probe.js'), 'utf8').replace(/^\/\*[\s\S]*?\*\/\s*/, '').replace("'.hero, .dn-phai, .dau.trong'", "'.khong-co'");
const RA = join(GOC, 'screens');
mkdirSync(RA, { recursive: true });

const TOI = (sel) => `document.querySelector('${sel}').scrollIntoView({ block: 'start' }); scrollBy(0, -76)`;
// full: cả trang · qa: đo · do: JS chạy trước khi chụp · chi: chỉ các bề ngang này
const VIEC = [
  { ten: '01-landing', trang: 'index.html', full: true, qa: true },
  { ten: '01-landing-man-dau', trang: 'index.html', chi: [1440, 390] },
  { ten: '01-landing-vai-quan-ly', trang: 'index.html?vai=quan-ly', do: [TOI('#tinh-nang')], chi: [1440] },
  { ten: '01-landing-vai-tho', trang: 'index.html?vai=tho', do: [TOI('#tinh-nang')], chi: [1440, 390], qa: true },
  { ten: '01-landing-vai-nguoi-thue', trang: 'index.html?vai=nguoi-thue', do: [TOI('#tinh-nang')], chi: [1440] },
  { ten: '01-landing-ghi-so-sai', trang: 'index.html', do: [`(() => { const o = document.querySelector('#so-dien'); o.value = 250; o.dispatchEvent(new Event('input', { bubbles: true })); })()`, TOI('#cach-hoat-dong .b')], chi: [390], qa: true },
  { ten: '01-landing-tat-dang-phong', trang: 'index.html', do: [`document.querySelector('.cong-tac input').click()`, TOI('.dang')], chi: [1440] },
  { ten: '05-menu', trang: 'index.html?menu', chi: [390], qa: true },
  { ten: '02-dang-ky', trang: 'dang-ky.html', full: true, qa: true },
  { ten: '02-dang-ky-kiem-tra-email', trang: 'dang-ky.html?toChuc=&email=an%40example.com', full: true, chi: [1440, 390], qa: true },
  { ten: '02-dang-ky-dat-mat-khau', trang: 'dang-ky.html?xac-thuc', full: true, chi: [1440, 390], qa: true },
  { ten: '03-dang-nhap', trang: 'dang-nhap.html', full: true, qa: true },
  { ten: '04-bat-dau', trang: 'bat-dau.html', full: true, qa: true },
  { ten: '04-bat-dau-ma-hop-le', trang: 'bat-dau.html?ma=7K2MQ-9XA4T', full: true, chi: [1440, 390], qa: true },
  { ten: '04-bat-dau-loi-moi', trang: 'bat-dau.html?loi-moi', full: true, chi: [1440, 390], qa: true },
  { ten: '04-bat-dau-ma-sai', trang: 'bat-dau.html?ma=abc', full: true, chi: [390], qa: true },
];
const KHUNG = [[1440, 900], [1024, 768], [390, 844]];
const loc = process.argv[2];
const b = await Browser.launch({ width: 1440, height: 900 });
const qa = [];
try {
  for (const v of VIEC) {
    if (loc && !v.ten.includes(loc)) continue;
    for (const [w, h] of KHUNG) {
      if (v.chi ? !v.chi.includes(w) : w === 1024 && !v.full) continue;
      const p = await b.newPage({ width: w, height: h, mobile: w < 600, dsf: 1, reducedMotion: true });
      await p.goto(pathToFileURL(join(GOC, 'prototype')).href + '/' + v.trang, { settleMs: 400 });
      await p.eval('document.fonts.ready.then(() => 1)');
      // ảnh loading=lazy: cuộn hết trang một lượt để tải đủ trước khi chụp cả trang
      await p.eval(`(async () => { for (let y = 0; y < document.body.scrollHeight; y += 600) { scrollTo(0, y); await new Promise((r) => setTimeout(r, 40)); } scrollTo(0, 0); await new Promise((r) => setTimeout(r, 400)); return 1; })()`);
      for (const js of v.do || []) { await p.eval(js); await new Promise((r) => setTimeout(r, 300)); }
      const r = { man: v.ten, khung: w, loiConsole: p.consoleErrors };
      if (v.qa) Object.assign(r, await p.eval(`(${PROBE})(${w})`), { conAnDoChuyenDong: await p.eval(`document.querySelectorAll('.cho').length`) });
      await p.screenshot({ path: join(RA, `${v.ten}-${w}.jpg`), format: 'jpeg', quality: 78, fullPage: !!v.full });
      qa.push(r);
      console.log(`${v.ten}-${w}`, r.loiConsole.length ? `LỖI JS: ${r.loiConsole.join(' | ')}` : 'ok');
      await p.close();
    }
  }
} finally {
  await b.close();
}
if (!loc) writeFileSync(join(RA, 'qa.json'), JSON.stringify(qa, null, 1));
// Tóm tắt: chỉ in tiêu chí hỏng của từng lượt.
const hong = (r) => Object.entries({ loiConsole: r.loiConsole.length && r.loiConsole, cuonNgang: r.cuonNgang, tran: r.tran?.length && r.tran, vungChamNho: r.vungChamNho?.length && r.vungChamNho, tuongPhan: r.tuongPhan?.duoi45.length && r.tuongPhan.duoi45, h1: r.h1 !== undefined && r.h1 !== 1 && r.h1, lhMin: r.lhMin < 1.05 && r.lhMin, tieuDe3Dong: r.tieuDeNhieuDong?.length && r.tieuDeNhieuDong, anhHong: r.anhHong?.length && r.anhHong, anhThieuAlt: r.anhThieuAlt, conAn: r.conAnDoChuyenDong, chuDuoi16: r.khung === 390 && r.chuDuoi16?.length && r.chuDuoi16 }).filter(([, v]) => v);
const xau = qa.map((r) => [`${r.man}-${r.khung}`, hong(r)]).filter(([, h]) => h.length);
console.log(xau.length ? xau.map(([t, h]) => `${t}: ${JSON.stringify(Object.fromEntries(h))}`).join('\n') : `QA sạch trên ${qa.filter((r) => r.h1 !== undefined).length} lượt đo`);
