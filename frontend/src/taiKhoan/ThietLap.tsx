import { useEffect, useState, type MouseEvent } from 'react'
import { fetchToaNha } from '../api'
import DanhMucPhong from '../DanhMucPhong'
import { FormToaNha } from '../DanhMucToaNha'
import { Button } from '../design/core/Button'

const BUOC = ['Tạo toà nhà đầu tiên', 'Thêm phòng', 'Mời thành viên']

/** Onboarding sau "Tạo tổ chức" (chủ, tổ chức chưa có toà): toà → phòng (màn hàng loạt có sẵn) → mời thành viên. Bỏ qua được. */
export function ManThietLap({ token, mobile, dieuHuong, onClick }: { token: string; mobile: boolean; dieuHuong: (duongDan: string) => void; onClick: (e: MouseEvent<HTMLElement>) => void }) {
  useEffect(() => { document.title = 'Thiết lập tổ chức — Lumor' }, [])
  const [buoc, setBuoc] = useState<0 | 1 | 2 | null>(null)
  useEffect(() => { void fetchToaNha(token).then((ds) => setBuoc(ds.length ? 1 : 0), () => setBuoc(0)) }, [token])
  const vaoApp = () => dieuHuong('/hom-nay')
  return (
    <div onClick={onClick} style={{ maxWidth: 1040, margin: '0 auto', padding: mobile ? '16px' : '32px 24px', fontFamily: 'var(--ma-font-ui)', color: 'var(--ma-text-primary)' }}>
      <a href="/" aria-label="Lumor, về trang chủ"><img src="/brand/lumor-logo-nho.svg" alt="" width={115} height={26} /></a>
      <h1 style={{ margin: '24px 0 8px' }}>Thiết lập tổ chức của bạn</h1>
      <ol aria-label="Các bước" style={{ display: 'flex', flexWrap: 'wrap', gap: 8, listStyle: 'none', padding: 0, margin: '0 0 24px' }}>
        {BUOC.map((ten, i) => (
          <li key={ten} aria-current={buoc === i ? 'step' : undefined} style={{ padding: '6px 12px', borderRadius: 8, border: '1px solid var(--ma-border-input, #868f99)', fontWeight: buoc === i ? 600 : 400, background: buoc === i ? '#14181D' : 'transparent', color: buoc === i ? '#fff' : 'inherit' }}>
            {i + 1}. {ten}
          </li>
        ))}
      </ol>
      {buoc === 0 ? (
        <section aria-label={BUOC[0]}>
          <p>Khai báo toà nhà đầu tiên để bắt đầu thêm phòng và hợp đồng.</p>
          <FormToaNha token={token} toa={null} mobile={mobile} onHuy={vaoApp} onXong={() => setBuoc(1)} />
          <p style={{ marginTop: 16 }}><Button variant="text" onClick={vaoApp}>Bỏ qua, vào ứng dụng</Button></p>
        </section>
      ) : null}
      {buoc === 1 ? (
        <section aria-label={BUOC[1]}>
          <DanhMucPhong token={token} mobile={mobile} />
          <p style={{ marginTop: 16, display: 'flex', gap: 12 }}><Button onClick={() => setBuoc(2)}>Tiếp tục: mời thành viên</Button><Button variant="text" onClick={vaoApp}>Bỏ qua, vào ứng dụng</Button></p>
        </section>
      ) : null}
      {buoc === 2 ? (
        <section aria-label={BUOC[2]}>
          <p>Mời quản lý, thợ hoặc người thuê vào tổ chức bằng email hoặc mã tham gia. Làm được cả sau này.</p>
          <p style={{ display: 'flex', gap: 12 }}><Button onClick={() => dieuHuong('/thanh-vien')}>Mời thành viên</Button><Button variant="text" onClick={vaoApp}>Bỏ qua, vào ứng dụng</Button></p>
        </section>
      ) : null}
    </div>
  )
}
