// Ardo — bản xem trước landing: menu điện thoại, chọn vai, tính thử hoá đơn, trạng thái form. Không phụ thuộc.
const $ = (s, g = document) => g.querySelector(s);
const $$ = (s) => [...document.querySelectorAll(s)];
const q = new URLSearchParams(location.search);
const tien = (n) => n.toLocaleString('vi-VN');

// Menu điện thoại: <dialog> tự lo Esc và giữ tiêu điểm.
const td = $('#thuc-don');
if (td) {
  const mo = $('#mo-menu');
  mo.addEventListener('click', () => { td.showModal(); mo.setAttribute('aria-expanded', 'true'); });
  td.addEventListener('close', () => mo.setAttribute('aria-expanded', 'false'));
  td.addEventListener('click', (e) => { if (e.target.closest('a')) td.close(); });
  if (q.has('menu')) mo.click(); // để chụp ảnh trạng thái menu
}

// Chọn vai: tab theo WAI-ARIA, mũi tên để đổi. ?vai=tho mở sẵn một vai.
const tabs = $$('[role=tab]');
const chonVai = (t) => tabs.forEach((x) => {
  const chon = x === t;
  x.setAttribute('aria-selected', chon);
  x.tabIndex = chon ? 0 : -1;
  $('#' + x.getAttribute('aria-controls')).hidden = !chon;
});
tabs.forEach((t, i) => {
  t.addEventListener('click', () => chonVai(t));
  t.addEventListener('keydown', (e) => {
    const d = { ArrowDown: 1, ArrowRight: 1, ArrowUp: -1, ArrowLeft: -1 }[e.key];
    if (!d) return;
    e.preventDefault();
    const n = tabs[(i + d + tabs.length) % tabs.length];
    chonVai(n); n.focus();
  });
});
if (tabs.length) chonVai(tabs.find((t) => t.id === 'tab-' + q.get('vai')) || tabs[0]);

// Tính thử hoá đơn phòng 101. Bậc giá điện là đơn giá MẪU: [số kWh của bậc, đ/kWh].
const BAC = [[50, 3000], [50, 3500], [Infinity, 4000]];
const tinhDien = (kwh) => {
  const dong = [];
  for (const [rong, gia] of BAC) {
    const n = Math.min(kwh, rong);
    if (n <= 0) break;
    dong.push([n, gia]);
    kwh -= n;
  }
  return dong;
};
const cong = (dong) => dong.reduce((s, [n, g]) => s + n * g, 0);
console.assert(cong(tinhDien(96)) === 311000 && tinhDien(0).length === 0 && tinhDien(120)[2][0] === 20 && cong(tinhDien(50)) === 150000, 'tinhDien sai');

const ghi = $('#ghi-so');
if (ghi) {
  const CU = { dien: 288, nuoc: 15 }, GIA_NUOC = 25000, PHONG = 3200000, VE_SINH = 100000;
  const ve = () => {
    const so = { dien: ghi.dien.valueAsNumber, nuoc: ghi.nuoc.valueAsNumber };
    const sai = ['dien', 'nuoc'].filter((k) => !Number.isInteger(so[k]) || so[k] < CU[k]);
    for (const k of ['dien', 'nuoc']) ghi[k].setAttribute('aria-invalid', sai.includes(k));
    const loi = $('#loi-ghi');
    loi.hidden = !sai.length;
    loi.textContent = sai.length ? `Chỉ số ${sai[0] === 'dien' ? 'điện' : 'nước'} mới phải là số nguyên từ ${CU[sai[0]]} trở lên. Số nhỏ hơn tháng trước không lưu được.` : '';
    for (const k of sai) $('#dung-' + k).textContent = 'Dùng —';
    if (sai.length) return; // hoá đơn giữ lần tính hợp lệ gần nhất
    const kwh = so.dien - CU.dien, m3 = so.nuoc - CU.nuoc, bac = tinhDien(kwh);
    const tDien = cong(bac), tNuoc = m3 * GIA_NUOC;
    $('#dung-dien').innerHTML = `Dùng <b>${kwh}</b>`;
    $('#dung-nuoc').innerHTML = `Dùng <b>${m3}</b>`;
    $('#hd-dien').textContent = `${tien(tDien)} ₫`;
    $('#hd-dien-ct').innerHTML = `<span>${CU.dien} → ${so.dien} · ${kwh} kWh</span>` + bac.map(([n, g], i) => `<span>${n} kWh ${i ? 'tiếp' : 'đầu'} × ${tien(g)} ₫ = ${tien(n * g)} ₫</span>`).join('');
    $('#hd-nuoc').textContent = `${tien(tNuoc)} ₫`;
    $('#hd-nuoc-ct').textContent = `${CU.nuoc} → ${so.nuoc} · ${m3} m³ × ${tien(GIA_NUOC)} ₫`;
    $('#hd-tong').textContent = `${tien(PHONG + tDien + tNuoc + VE_SINH)} ₫`;
  };
  ghi.addEventListener('input', ve);
  ghi.addEventListener('submit', (e) => e.preventDefault());
  ve();
}

// Mang giá trị từ URL sang trang kế (tên tổ chức gõ ở lời mời cuối, email vừa đăng ký).
$$('[data-tu]').forEach((o) => { const v = q.get(o.dataset.tu); if (v) o[o.matches('input') ? 'value' : 'textContent'] = v; });
// Hai trạng thái của một màn (form / đã gửi): gỡ hẳn cái không dùng để trang chỉ còn một h1.
$$('[data-khi]').forEach((e) => { if (q.has(e.dataset.khi)) e.hidden = false; else e.remove(); });
$$('[data-an]').forEach((e) => { if (e.dataset.an.split(' ').some((k) => q.has(k))) e.remove(); });
$$('[data-tiep]').forEach((a) => { if (q.get('toChuc')) a.href += '&toChuc=' + encodeURIComponent(q.get('toChuc')); });

// Bắt đầu: mã tham gia hợp lệ thì hiện "bạn sắp vào đâu" trước khi xác nhận (dữ liệu mẫu).
const nhapMa = $('#nhap-ma');
if (nhapMa) {
  const xem = (e) => {
    e?.preventDefault();
    const ok = /^[0-9A-HJKMNP-TV-Z]{5}-?[0-9A-HJKMNP-TV-Z]{5}$/i.test(nhapMa.ma.value.trim()); // 10 ký tự Crockford base32, như spec
    nhapMa.ma.setAttribute('aria-invalid', !ok);
    $('#loi-ma').hidden = ok;
    $('#xac-nhan-ma').hidden = !ok;
    nhapMa.querySelector('button').textContent = ok ? 'Xác nhận tham gia' : 'Tham gia';
  };
  nhapMa.addEventListener('submit', xem);
  if (q.has('ma')) { nhapMa.ma.value = q.get('ma'); xem(); }
}
$('#tao-to-chuc')?.addEventListener('submit', (e) => { e.preventDefault(); $('#da-tao').hidden = false; });

// Hiện dần khi cuộn tới. Không JS hoặc giảm chuyển động: mọi thứ hiện sẵn.
if (matchMedia('(prefers-reduced-motion: no-preference)').matches && 'IntersectionObserver' in window) {
  const io = new IntersectionObserver((ds) => ds.forEach((d) => { if (d.isIntersecting) { d.target.classList.add('hien'); io.unobserve(d.target); } }), { rootMargin: '0px 0px -8% 0px' });
  $$('[data-hien]').forEach((e) => { e.classList.add('cho'); io.observe(e); });
}
