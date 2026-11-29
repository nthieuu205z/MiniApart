import { useEffect, useState } from 'react'
import { layToChucCuaToi, chuyenToChuc, type ThanhVienCuaToi } from './apiTaiKhoan'
import { chuyenSangToChuc } from './BoChuyenToChuc'

/** Màn thay thế khi gặp 403 TO_CHUC_BI_KHOA: nói rõ lý do, cho chuyển sang tổ chức khác nếu có. */
export function ManToChucBiKhoa({ token, onLogout }: { token: string; onLogout: () => void }) {
  const [khac, setKhac] = useState<ThanhVienCuaToi[]>([])
  const [loi, setLoi] = useState<string | null>(null)
  useEffect(() => { void layToChucCuaToi(token).then((ds) => setKhac(ds.filter((t) => t.trangThai === 'HOAT_DONG' && !t.toChucBiKhoa)), () => undefined) }, [token])
  return (
    <main role="alert" style={{ maxWidth: 520, margin: '12vh auto', padding: 24, fontFamily: 'var(--ma-font-ui)' }}>
      <h1>Tổ chức đang tạm khoá</h1>
      <p>Tổ chức này đang bị tạm khoá nên chưa dùng được. Liên hệ chủ tổ chức hoặc đội hỗ trợ Lumor để mở lại.</p>
      {khac.length ? <>
        <h2>Chuyển sang tổ chức khác</h2>
        <ul style={{ listStyle: 'none', padding: 0, display: 'grid', gap: 8 }}>
          {khac.map((t) => <li key={t.nguoiDungId}><button type="button" className="btn" onClick={() => chuyenToChuc(token, t.nguoiDungId).then(chuyenSangToChuc, (e: Error) => setLoi(e.message))}>{t.tenToChuc ?? 'Quản trị nền tảng'}</button></li>)}
        </ul>
        {loi ? <p role="alert">{loi}</p> : null}
      </> : null}
      <p><button type="button" className="btn btn-ghost" onClick={onLogout}>Đăng xuất</button></p>
    </main>
  )
}
