import { laVaiTro, TRANG_DAU } from '../dinhTuyen'
import type { DangChon } from '../api'

const KHOA_MA = 'ardo.maThamGia'

/** Đọc `ma` trong `#ma=…` rồi xoá hash khỏi URL ngay (mã một lần không nằm lại trong lịch sử/thanh địa chỉ). */
export function docMaTuHash(): string | null {
  const { hash, pathname, search } = window.location
  if (!hash) return null
  window.history.replaceState(window.history.state, '', pathname + search)
  return new URLSearchParams(hash.slice(1)).get('ma')
}

/** Gõ thường, thiếu gạch, thừa khoảng trắng đều được: về dạng XXXXX-XXXXX. */
export function chuanHoaMa(v: string): string {
  const r = v.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 10)
  return r.length > 5 ? `${r.slice(0, 5)}-${r.slice(5)}` : r
}

export const catMaThamGia = (ma: string) => sessionStorage.setItem(KHOA_MA, ma)
export const layMaDaCat = () => sessionStorage.getItem(KHOA_MA)
export const xoaMaDaCat = () => sessionStorage.removeItem(KHOA_MA)

/** Đi đâu sau khi có token: có mã đang chờ → /tham-gia; chưa chọn tổ chức → /bat-dau; còn lại trang đầu theo vai. */
export function diemDenSauDangNhap(dangChon: DangChon | null): string {
  if (layMaDaCat()) return '/tham-gia'
  if (!dangChon) return '/bat-dau'
  return laVaiTro(dangChon.vaiTro) ? TRANG_DAU[dangChon.vaiTro] : '/'
}
