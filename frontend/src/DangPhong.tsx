import { useEffect, useId, useState, type DragEvent, type FormEvent } from 'react'
import { Button } from './design/core/Button'
import { Card } from './design/layout/Card'
import { managementRequest } from './managementApi'

const TOI_DA_ANH = 8
type ThongTin = { moTa: string; tienIch: string[]; anhIds: number[] }
const loiTu = (e: unknown, macDinh: string) => (e instanceof Error && e.message ? e.message : macDinh)

/** Công tắc ở hồ sơ toà: bật thì phòng trống của toà hiện trên /tim-phong của Lumor. */
export function CongTacDangToa({ token, toaId }: { token: string; toaId: number }) {
  const [bat, setBat] = useState<boolean | null>(null)
  const [loi, setLoi] = useState<string | null>(null)
  const [dang, setDang] = useState(false)
  useEffect(() => {
    let con = true
    managementRequest<{ dangCongKhai: boolean }>(token, `/api/toa-nha/${toaId}/dang-cong-khai`)
      .then((r) => { if (con) setBat(r.dangCongKhai) })
      .catch((e) => { if (con) setLoi(loiTu(e, 'Chưa tải được trạng thái đăng phòng.')) })
    return () => { con = false }
  }, [token, toaId])
  async function doi(moi: boolean) {
    setDang(true); setLoi(null)
    try { setBat((await managementRequest<{ dangCongKhai: boolean }>(token, `/api/toa-nha/${toaId}/dang-cong-khai`, 'PUT', { dangCongKhai: moi })).dangCongKhai) }
    catch (e) { setLoi(loiTu(e, 'Chưa đổi được. Bạn thử lại sau.')) }
    finally { setDang(false) }
  }
  return (
    <Card title="Đăng phòng trống lên Lumor">
      <label className="dp-cong-tac">
        <input type="checkbox" role="switch" checked={!!bat} disabled={bat === null || dang} onChange={(e) => void doi(e.target.checked)} />
        <span>{bat ? 'Đang đăng: khách tìm phòng thấy phòng trống của toà này' : 'Chưa đăng: khách tìm phòng chưa thấy toà này'}</span>
      </label>
      <p className="t-sm t-2">Phòng đang có người thuê không hiện là phòng trống. Mô tả và ảnh nhập ở hồ sơ từng phòng.</p>
      {loi ? <p className="t-sm t-danger" role="alert">{loi}</p> : null}
    </Card>
  )
}

function Anh({ token, phongId, anhId }: { token: string; phongId: number; anhId: number }) {
  const [src, setSrc] = useState<string | null>(null)
  useEffect(() => {
    let con = true, url: string | null = null
    fetch(`/api/phong/${phongId}/anh/${anhId}`, { headers: { Authorization: `Bearer ${token}` } })
      .then((r) => (r.ok ? r.blob() : Promise.reject()))
      .then((b) => { if (con && typeof URL.createObjectURL === 'function') { url = URL.createObjectURL(b); setSrc(url) } })
      .catch(() => {})
    return () => { con = false; if (url) URL.revokeObjectURL(url) }
  }, [token, phongId, anhId])
  return src ? <img src={src} alt="" /> : <span className="dp-cho" aria-hidden="true" />
}

/** Khối "Đăng phòng" ở hồ sơ phòng: mô tả, tiện ích dạng thẻ, ảnh (tải lên, xoá, kéo đổi thứ tự). */
export function KhoiDangPhong({ token, phongId }: { token: string; phongId: number }) {
  const [mo, setMo] = useState(false)
  const [tt, setTt] = useState<ThongTin | null>(null)
  const [moTa, setMoTa] = useState('')
  const [ti, setTi] = useState<string[]>([])
  const [them, setThem] = useState('')
  const [loi, setLoi] = useState<string | null>(null)
  const [ok, setOk] = useState(false)
  const [dang, setDang] = useState(false)
  const [keo, setKeo] = useState<number | null>(null)
  const id = useId()
  const base = `/api/phong/${phongId}`

  useEffect(() => {
    if (!mo) return
    let con = true
    managementRequest<ThongTin>(token, `${base}/thong-tin-cong-khai`)
      .then((r) => { if (con) { setTt(r); setMoTa(r.moTa); setTi(r.tienIch) } })
      .catch((e) => { if (con) setLoi(loiTu(e, 'Chưa tải được thông tin đăng phòng.')) })
    return () => { con = false }
  }, [mo, token, base])

  const themThe = () => {
    const v = them.trim().replace(/,/g, ' ').trim()
    if (v && !ti.includes(v)) setTi([...ti, v])
    setThem('')
  }
  async function luu(e: FormEvent) {
    e.preventDefault()
    setDang(true); setLoi(null); setOk(false)
    try {
      const cuoi = them.trim() && !ti.includes(them.trim()) ? [...ti, them.trim()] : ti
      const r = await managementRequest<ThongTin>(token, `${base}/thong-tin-cong-khai`, 'PUT', { moTa, tienIch: cuoi })
      setTt(r); setTi(r.tienIch); setThem(''); setOk(true)
    } catch (err) { setLoi(loiTu(err, 'Chưa lưu được. Bạn thử lại sau.')) } finally { setDang(false) }
  }
  async function taiLen(files: FileList | null) {
    const f = files?.[0]
    if (!f) return
    setLoi(null)
    const form = new FormData(); form.append('tep', f)
    try {
      const { id: moi } = await managementRequest<{ id: number }>(token, `${base}/anh`, 'POST', form)
      setTt((c) => c && { ...c, anhIds: [...c.anhIds, moi] })
    } catch (err) { setLoi(loiTu(err, 'Chưa tải được ảnh.')) }
  }
  async function xoa(anhId: number) {
    setLoi(null)
    try { await managementRequest<void>(token, `${base}/anh/${anhId}`, 'DELETE'); setTt((c) => c && { ...c, anhIds: c.anhIds.filter((x) => x !== anhId) }) }
    catch (err) { setLoi(loiTu(err, 'Chưa xoá được ảnh.')) }
  }
  async function doiViTri(tu: number, den: number) {
    if (!tt || tu === den || den < 0 || den >= tt.anhIds.length) return
    const moi = [...tt.anhIds]; moi.splice(den, 0, moi.splice(tu, 1)[0])
    const cu = tt.anhIds
    setTt({ ...tt, anhIds: moi }); setLoi(null)
    try { await managementRequest<void>(token, `${base}/anh/thu-tu`, 'PUT', { anhIds: moi }) }
    catch (err) { setTt((c) => c && { ...c, anhIds: cu }); setLoi(loiTu(err, 'Chưa đổi được thứ tự ảnh.')) }
  }
  const tha = (den: number) => (e: DragEvent) => { e.preventDefault(); if (keo !== null) void doiViTri(keo, den); setKeo(null) }

  return (
    <section className="card" aria-labelledby={`${id}-t`}>
      <div className="blk-h"><h2 id={`${id}-t`}>Đăng phòng</h2>{mo ? null : <button type="button" className="btn btn-secondary push" onClick={() => setMo(true)}>Sửa mô tả và ảnh đăng phòng</button>}</div>
      {!mo ? <p className="t-sm t-2">Mô tả, tiện ích và ảnh khách thấy ở trang tìm phòng của Lumor (khi toà bật đăng).</p> : !tt ? <p className="t-sm t-2" role={loi ? 'alert' : 'status'}>{loi ?? 'Đang tải…'}</p> : (
        <form className="dp-form" onSubmit={luu}>
          <label className="field"><span className="label">Mô tả phòng ({moTa.length}/2000)</span>
            <textarea className="input" rows={4} style={{ minHeight: 96 }} maxLength={2000} value={moTa} onChange={(e) => setMoTa(e.target.value)} /></label>
          <div className="field">
            <span className="label" id={`${id}-ti`}>Tiện ích</span>
            <ul className="dp-the" aria-labelledby={`${id}-ti`}>
              {ti.map((t) => <li key={t}>{t}<button type="button" aria-label={`Bỏ tiện ích ${t}`} onClick={() => setTi(ti.filter((x) => x !== t))}>×</button></li>)}
            </ul>
            <div className="dp-them">
              <input className="input" aria-labelledby={`${id}-ti`} maxLength={40} placeholder="Ví dụ: Điều hoà" value={them} onChange={(e) => setThem(e.target.value)}
                onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); themThe() } }} />
              <button type="button" className="btn btn-secondary" onClick={themThe}>Thêm tiện ích</button>
            </div>
          </div>
          <div className="field">
            <span className="label">Ảnh ({tt.anhIds.length}/{TOI_DA_ANH}). Ảnh đầu tiên là ảnh đại diện; kéo thả để đổi thứ tự.</span>
            <ul className="dp-anh">
              {tt.anhIds.map((a, i) => (
                <li key={a} draggable onDragStart={() => setKeo(i)} onDragOver={(e) => e.preventDefault()} onDrop={tha(i)} data-testid={`anh-${a}`}>
                  <Anh token={token} phongId={phongId} anhId={a} />
                  <span className="dp-nut">
                    <button type="button" aria-label={`Đưa ảnh ${i + 1} lên trước`} disabled={i === 0} onClick={() => void doiViTri(i, i - 1)}>◀</button>
                    <button type="button" aria-label={`Đưa ảnh ${i + 1} ra sau`} disabled={i === tt.anhIds.length - 1} onClick={() => void doiViTri(i, i + 1)}>▶</button>
                    <button type="button" aria-label={`Xoá ảnh ${i + 1}`} onClick={() => void xoa(a)}>Xoá</button>
                  </span>
                </li>
              ))}
            </ul>
            {tt.anhIds.length < TOI_DA_ANH
              ? <label className="btn btn-secondary dp-tai">Tải ảnh lên<input type="file" accept="image/jpeg,image/png" hidden onChange={(e) => { void taiLen(e.target.files); e.target.value = '' }} /></label>
              : <p className="t-sm t-2">Đã đủ {TOI_DA_ANH} ảnh. Xoá bớt để tải ảnh khác.</p>}
          </div>
          {loi ? <p className="t-sm t-danger" role="alert">{loi}</p> : null}
          {ok ? <p className="t-sm" role="status">Đã lưu thông tin đăng phòng.</p> : null}
          <Button type="submit" variant="primary" blocked={dang} blockedReason="Đang lưu, chờ một chút.">{dang ? 'Đang lưu…' : 'Lưu thông tin đăng phòng'}</Button>
        </form>
      )}
      <style>{`.dp-cong-tac{display:flex;gap:12px;align-items:center;min-height:44px}.dp-cong-tac input{width:20px;height:20px}
.dp-form{display:grid;gap:16px}.dp-the{list-style:none;padding:0;margin:0 0 8px;display:flex;flex-wrap:wrap;gap:8px}
.dp-the li{display:inline-flex;align-items:center;gap:6px;padding:4px 6px 4px 12px;border:1px solid var(--ma-border,#d8dbe0);border-radius:999px}
.dp-the button{border:0;background:none;min-width:28px;min-height:28px;cursor:pointer;font-size:16px}
.dp-them{display:flex;gap:8px}.dp-anh{list-style:none;padding:0;margin:0 0 8px;display:grid;grid-template-columns:repeat(auto-fill,minmax(140px,1fr));gap:12px}
.dp-anh li{position:relative;border-radius:8px;overflow:hidden;background:#eee;cursor:grab}.dp-anh img,.dp-cho{display:block;width:100%;aspect-ratio:4/3;object-fit:cover}
.dp-nut{display:flex;justify-content:space-between;gap:4px;padding:4px;background:#fff}.dp-nut button{min-height:32px;border:0;background:none;cursor:pointer}
.dp-nut button:disabled{opacity:.35;cursor:default}.dp-tai{cursor:pointer;justify-self:start}`}</style>
    </section>
  )
}
