import { useState } from 'react'
import { moiThanhVien, taoMaThamGia, type MaVuaTao } from '../api'
import { Button } from '../design/core/Button'
import { FormField, ScreenNotice } from '../design/layout/Screen'
import { HopMa } from './HopMa'

/** "Mời vào Lumor" cho một hồ sơ người thuê: gửi tới email, hoặc tạo mã dùng 1 lần (NGUOI_THUE). */
export function MoiVaoArdo({ token, nguoiThueId, ten, onDong, onXong }: { token: string; nguoiThueId: number; ten: string; onDong: () => void; onXong?: (tin: string) => void }) {
  const [buoc, setBuoc] = useState<'chon' | 'email'>('chon')
  const [email, setEmail] = useState('')
  const [loi, setLoi] = useState<string | null>(null)
  const [ma, setMa] = useState<MaVuaTao | null>(null)
  const chay = async (viec: () => Promise<void>) => { setLoi(null); try { await viec() } catch (e) { setLoi(e instanceof Error ? e.message : 'Không thực hiện được.') } }

  if (ma) return <HopMa ma={ma} soLan={1} onDong={onDong} />
  return (
    <div className="scrim" onKeyDown={(e) => { if (e.key === 'Escape') onDong() }}>
      <div className="modal" role="dialog" aria-modal="true" aria-label={`Mời ${ten} vào Lumor`} style={{ display: 'grid', gap: 14 }}>
        <h2 className="h2">Mời {ten} vào Lumor</h2>
        {loi ? <div role="alert"><ScreenNotice tone="urgent">{loi}</ScreenNotice></div> : null}
        {buoc === 'chon' ? (
          <div style={{ display: 'grid', gap: 8 }}>
            <Button variant="secondary" onClick={() => setBuoc('email')}>Gửi tới email</Button>
            <Button variant="secondary" onClick={() => void chay(async () => setMa(await taoMaThamGia(token, { vaiTro: 'NGUOI_THUE', nguoiThueId })))}>Tạo mã cho người này</Button>
          </div>
        ) : (
          <form style={{ display: 'grid', gap: 12 }} onSubmit={(e) => { e.preventDefault(); void chay(async () => { await moiThanhVien(token, { email: email.trim(), vaiTro: 'NGUOI_THUE', nguoiThueId }); onXong?.(`Đã gửi lời mời tới ${email.trim()}.`); onDong() }) }}>
            <FormField label="Email"><input className="input" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} /></FormField>
            <Button type="submit">Gửi lời mời</Button>
          </form>
        )}
        <div className="modal-acts"><Button variant="text" onClick={onDong}>Để sau</Button></div>
      </div>
    </div>
  )
}
