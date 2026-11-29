import type { DangChon, DangNhapResponse } from '../api'
import { managementRequest as goi } from '../managementApi'

export type ThanhVienCuaToi = { nguoiDungId: number; toChucId: number | null; tenToChuc: string | null; vaiTro: string; trangThai: string; toChucBiKhoa: boolean; nguoiMoi: string | null }
export type XemTruocMa = { tenToChuc: string; vaiTro: string; tenToa: string | null; phong: string | null; hoTenChe: string | null; canDuyet: boolean }
export type KetQuaThamGia = { trangThai: string; token: string | null; dangChon: DangChon | null }

export const dangKy = (b: { hoTen: string; email: string; soDienThoai?: string }) => goi<{ thongBao: string }>(null, '/api/auth/dang-ky', 'POST', b)
export const xemMaXacThuc = (ma: string) => goi<{ emailChe: string }>(null, '/api/auth/xac-thuc-email/xem', 'POST', { ma })
export const xacThucEmail = (ma: string, matKhau: string) => goi<DangNhapResponse>(null, '/api/auth/xac-thuc-email', 'POST', { ma, matKhau })
export const quenMatKhau = (email: string) => goi<{ thongBao: string }>(null, '/api/auth/quen-mat-khau', 'POST', { email })
export const datLaiMatKhau = (ma: string, matKhau: string) => goi<void>(null, '/api/auth/dat-lai-mat-khau', 'POST', { ma, matKhau })

export const layToChucCuaToi = (token: string) => goi<ThanhVienCuaToi[]>(token, '/api/tai-khoan/to-chuc')
export const chuyenToChuc = (token: string, nguoiDungId: number) => goi<DangNhapResponse>(token, '/api/auth/chuyen-to-chuc', 'POST', { nguoiDungId })
export const taoToChuc = (token: string, ten: string) => goi<DangNhapResponse>(token, '/api/to-chuc', 'POST', { ten })
export const xemMaThamGia = (token: string, ma: string) => goi<XemTruocMa>(token, '/api/tham-gia/xem', 'POST', { ma })
export const thamGia = (token: string, ma: string) => goi<KetQuaThamGia>(token, '/api/tham-gia', 'POST', { ma })
export const nhanLoiMoi = (token: string, nguoiDungId: number) => goi<DangNhapResponse>(token, `/api/tai-khoan/loi-moi/${nguoiDungId}/nhan`, 'POST')
export const tuChoiLoiMoi = (token: string, nguoiDungId: number) => goi<void>(token, `/api/tai-khoan/loi-moi/${nguoiDungId}/tu-choi`, 'POST')
