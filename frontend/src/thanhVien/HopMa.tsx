import { useState } from 'react'
import type { MaVuaTao } from '../api'
import { Button } from '../design/core/Button'

export const NHAN_VAI: Record<string, string> = { CHU: 'Chủ nhà', QUAN_LY: 'Quản lý toà', THO: 'Thợ', NGUOI_THUE: 'Người thuê', QTHT: 'Quản trị hệ thống' }
export const ngayVN = (iso: string) => new Date(iso).toLocaleDateString('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric' })

/** Hộp mã vừa tạo: mã chỉ nằm trong state của hộp này, đóng hộp là mất (backend chỉ lưu hash). */
export function HopMa({ ma, soLan, onDong }: { ma: MaVuaTao; soLan: number; onDong: () => void }) {
  const [daChep, setDaChep] = useState(false)
  const han = new Date(ma.hetHan)
  const dd = `${String(han.getDate()).padStart(2, '0')}/${String(han.getMonth() + 1).padStart(2, '0')}`
  const sao = async () => { try { await navigator.clipboard.writeText(ma.lienKet); setDaChep(true) } catch { setDaChep(false) } }
  const zalo = `https://sp.zalo.me/plugins/share?url=${encodeURIComponent(ma.lienKet)}`
  return (
    <div className="scrim" onKeyDown={(e) => { if (e.key === 'Escape') onDong() }}>
      <div className="modal" role="dialog" aria-modal="true" aria-labelledby="hop-ma-tieu-de" style={{ border: '2px solid var(--dong)' }}>
        <h2 className="h2" id="hop-ma-tieu-de">Mã tham gia vừa tạo</h2>
        <p data-testid="ma-moi" style={{ font: '700 32px/1.2 ui-monospace, Menlo, monospace', margin: '12px 0', userSelect: 'all' }}>{ma.ma}</p>
        <p style={{ overflowWrap: 'anywhere', margin: '0 0 8px' }}>{ma.lienKet}</p>
        <p style={{ margin: 0 }}>Dùng được đến {dd}, {soLan} lần. <strong>Mã chỉ hiện một lần</strong> — đóng hộp này là không xem lại được.</p>
        <div className="modal-acts" style={{ flexWrap: 'wrap' }}>
          <Button variant="secondary" onClick={() => void sao()}>{daChep ? 'Đã sao chép' : 'Sao chép link'}</Button>
          <a className="btn btn-secondary" href={zalo} target="_blank" rel="noopener noreferrer">Gửi qua Zalo</a>
          <Button autoFocus onClick={onDong}>Đã lưu, đóng</Button>
        </div>
      </div>
    </div>
  )
}
