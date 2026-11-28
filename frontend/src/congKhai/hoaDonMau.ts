// Hoá đơn mẫu phòng 101 trên landing. Bậc giá điện là đơn giá MẪU: [số kWh của bậc, đ/kWh]; mỗi toà thật tự đặt bảng giá.
export const CU = { dien: 288, nuoc: 15 }
const BAC: [number, number][] = [[50, 3000], [50, 3500], [Infinity, 4000]]
const GIA_NUOC = 25000, TIEN_PHONG = 3200000, VE_SINH = 100000

export function tinhDien(kwh: number): [number, number][] {
  const dong: [number, number][] = []
  for (const [rong, gia] of BAC) {
    const n = Math.min(kwh, rong)
    if (n <= 0) break
    dong.push([n, gia])
    kwh -= n
  }
  return dong
}

/** null khi chỉ số không phải số nguyên hoặc nhỏ hơn tháng trước (bị chặn như app thật). */
export function tinhHoaDon(dien: number, nuoc: number) {
  if (!Number.isInteger(dien) || dien < CU.dien || !Number.isInteger(nuoc) || nuoc < CU.nuoc) return null
  const kwh = dien - CU.dien, m3 = nuoc - CU.nuoc, bac = tinhDien(kwh)
  const tDien = bac.reduce((s, [n, g]) => s + n * g, 0), tNuoc = m3 * GIA_NUOC
  return { kwh, m3, bac, tDien, tNuoc, giaNuoc: GIA_NUOC, tong: TIEN_PHONG + tDien + tNuoc + VE_SINH }
}
