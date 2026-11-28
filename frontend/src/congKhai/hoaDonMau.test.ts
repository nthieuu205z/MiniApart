import { describe, expect, it } from 'vitest'
import { tinhHoaDon } from './hoaDonMau'

describe('hoá đơn mẫu trên landing', () => {
  it('384/20 ra đúng số của prototype', () => {
    const h = tinhHoaDon(384, 20)!
    expect([h.tDien, h.tNuoc, h.tong]).toEqual([311000, 125000, 3736000])
    expect(h.bac).toEqual([[50, 3000], [46, 3500]])
  })
  it('chặn số lùi hoặc không nguyên', () => {
    expect(tinhHoaDon(287, 20)).toBeNull()
    expect(tinhHoaDon(300.5, 20)).toBeNull()
    expect(tinhHoaDon(Number.NaN, 20)).toBeNull()
  })
  it('qua bậc ba', () => expect(tinhHoaDon(288 + 120, 15)!.bac[2]).toEqual([20, 4000]))
})
