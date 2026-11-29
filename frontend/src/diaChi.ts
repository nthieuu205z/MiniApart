/** Nạp lại trang ở địa chỉ mới (không giữ state). Tách riêng để test thay thế được: jsdom không cho giả `location.assign`. */
export const nap = (duongDan: string) => window.location.assign(duongDan)
