#!/usr/bin/env python3
"""Sinh toàn bộ SVG/PNG logo Lumor (vòng 2) từ hình học, không dùng font nào.

  python3 build.py          # svg/ + png/ + favicon.ico
  python3 build.py shots    # thêm screens/ (board 1440 + hero.png)

Bộ chữ LUMOR là chữ hoa tương phản không chân: nét đứng dày, nét ngang mảnh, đầu nét loe nhẹ.
Mọi toạ độ tính bằng tay trên lưới cao 100, nên không phụ thuộc giấy phép font.
"""
import math, pathlib, subprocess, sys

HERE = pathlib.Path(__file__).resolve().parent
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

MUC, DONG, GIAY, TRANG = "#14181D", "#B98D4F", "#FAF8F4", "#FFFFFF"

CH, OV = 100, 1.6            # chiều cao chữ hoa; vượt tuyến của nét tròn
T, B = OV, OV + CH           # đỉnh và chân chữ
H = CH + 2 * OV


class Cut:
    """Một 'bản cắt' quang học: K nét dày, k nét mảnh, fl độ loe đầu nét."""
    def __init__(self, K, k, fl):
        self.K, self.k, self.fl = K, k, fl


DISPLAY = Cut(12.6, 4.2, 0.9)   # cỡ lớn: tương phản 3:1
SMALL = Cut(13.2, 6.8, 0.5)     # dưới 28px: nét mảnh dày lên để không vỡ


def n(v):
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def P(*pts):
    return "M" + "L".join(f"{n(x)} {n(y)}" for x, y in pts) + "z"


def bar(xt, wt, xb=None, wb=None, y0=T, y1=B, ft=0.9, fb=0.9):
    """Nét giữa hai đường ngang (đứng hoặc xiên). Hai mép lõm nhẹ nên đầu nét loe ra ft/fb mỗi bên."""
    xb = xt if xb is None else xb
    wb = wt if wb is None else wb
    ym, f = (y0 + y1) / 2, (ft + fb) / 2
    return (f"M{n(xt-ft)} {n(y0)}H{n(xt+wt+ft)}Q{n((xt+wt+xb+wb)/2-f)} {n(ym)} {n(xb+wb+fb)} {n(y1)}"
            f"H{n(xb-fb)}Q{n((xt+xb)/2+f)} {n(ym)} {n(xt-ft)} {n(y0)}z")


def cross(p1, p2, p3, p4):
    """Giao điểm hai đường thẳng p1p2 và p3p4."""
    (x1, y1), (x2, y2), (x3, y3), (x4, y4) = p1, p2, p3, p4
    d = (x1 - x2) * (y3 - y4) - (y1 - y2) * (x3 - x4)
    a, b = x1 * y2 - y1 * x2, x3 * y4 - y3 * x4
    return ((a * (x3 - x4) - (x1 - x2) * b) / d, (a * (y3 - y4) - (y1 - y2) * b) / d)


def ell(cx, cy, rx, ry, cw=True, rot=0):
    s = 1 if cw else 0
    dx, dy = rx * math.cos(math.radians(rot)), rx * math.sin(math.radians(rot))
    return (f"M{n(cx-dx)} {n(cy-dy)}A{n(rx)} {n(ry)} {n(rot)} 1 {s} {n(cx+dx)} {n(cy+dy)}"
            f"A{n(rx)} {n(ry)} {n(rot)} 1 {s} {n(cx-dx)} {n(cy-dy)}z")


# ---------------------------------------------------------------- chữ cái: trả (d, bề rộng)
# Mỗi chữ là các đường bao cùng chiều kim đồng hồ chồng lên nhau (fill-rule nonzero), lỗ thì ngược chiều.
def L_(x, c, w=55, beak=15):
    K, k = c.K, c.k
    xr = x + w
    arm = (f"M{n(x+K-1)} {n(B-k)}H{n(x+K+(w-K)*.3)}C{n(xr-11)} {n(B-k)} {n(xr-.4)} {n(B-beak*.55)} {n(xr+1.2)} {n(B-beak)}"
           f"L{n(xr)} {n(B)}H{n(x+K-1)}z")
    return bar(x, K, ft=c.fl, fb=c.fl) + arm, w


def U_(x, c, w=77):
    K, k, fl = c.K, c.k + 1.0, c.fl          # nét phải mảnh, nhỉnh hơn nét ngang một chút
    kb = c.k + 2.2                            # đáy chữ
    ry = w / 2 * 0.97
    yc = B + OV - ry
    rxi = (w - K - k) / 2
    yci = yc - 3
    ryi = (B + OV - kb) - yci
    return (f"M{n(x-fl)} {n(T)}H{n(x+K+fl)}Q{n(x+K)} {n(T+32)} {n(x+K)} {n(yci)}"
            f"A{n(rxi)} {n(ryi)} 0 0 0 {n(x+w-k)} {n(yci)}Q{n(x+w-k)} {n(T+32)} {n(x+w-k-fl*.7)} {n(T)}"
            f"H{n(x+w+fl*.7)}Q{n(x+w)} {n(T+32)} {n(x+w)} {n(yc)}"
            f"A{n(w/2)} {n(ry)} 0 0 1 {n(x)} {n(yc)}Q{n(x)} {n(T+32)} {n(x-fl)} {n(T)}z"), w


def M_(x, c, w=108, sl=4.5, sr=4.5, flat=7.5):
    """sl/sr: độ choãi của thân trái/phải. sl=0 khi thân trái dùng chung với chữ U."""
    K, k, fl = c.K, c.k + 1.0, c.fl
    KD = K + 0.4                               # nét xiên dày hơn nét đứng một chút: đứng cạnh nét mảnh nó trông gầy đi
    Bv = B + 1.0                               # đỉnh chữ V nhọn nên vượt tuyến
    xa, xtr = x + sl, x + w - sr
    vL = x + w / 2 - flat / 2 + (sr - sl) / 4
    hT = KD / math.cos(math.atan((vL - xa) / (Bv - T)))
    ht = k / math.cos(math.atan((xtr - K - vL - flat) / (Bv - T)))
    p = cross((xa + hT, T), (vL + hT, Bv), (xtr - K + ht, T), (vL + flat, Bv))
    thick = P((xa, T), (xa + hT, T), p, (vL + flat, Bv), (vL, Bv))
    thin = P((xtr - K, T), (xtr - K + ht, T), (vL + flat, Bv), (vL + flat - ht, Bv))  # mép trái chạm đúng góc thân phải
    return (bar(xa, k, x, k, ft=0, fb=fl * .7) + thick + thin
            + bar(xtr - K, K, x + w - K, K, ft=0, fb=fl)), w


def O_(x, c, mode="doc"):
    """mode: 'doc' trục đứng cổ điển · 'nghieng' trục nghiêng · 'vanh' lòng chữ lệch tâm (vành sáng)."""
    r = H / 2
    KO, k = c.K + 0.9, c.k - 0.2               # nét tròn dày hơn nét đứng một chút để trông bằng nhau
    cx = x + r
    if mode == "vanh":
        ri, off = r - (KO + k) / 2, (KO - k) / 2
        a = math.radians(-52)                  # chỗ mảnh nhất nằm ở hướng 1 giờ rưỡi
        inner = ell(cx + off * math.cos(a), r + off * math.sin(a), ri, ri, cw=False)
    else:
        inner = ell(cx, r, r - KO, r - k, cw=False, rot=-14 if mode == "nghieng" else 0)
    return ell(cx, r, r, r) + inner, 2 * r


def r_leg(x, c, bh=54, w=71):
    """Chân chữ R: (x mép trái ở chỗ mọc ra khỏi bụng, bề ngang của nét xiên)."""
    xj, KD = x + c.K + 5, c.K + 0.3
    return xj, KD / math.cos(math.atan((x + w - xj - KD * 1.25) / (B - T - bh + c.k)))


def R_(x, c, bw=62, bh=54, w=71):
    K, k, fl = c.K, c.k, c.fl
    yb = T + bh
    ro = bh / 2
    xa = x + bw - ro * 1.08                     # bụng hơi bè ngang
    rxo, rxi, ryi = x + bw - xa, x + bw - xa - (K + 0.5), ro - k
    bowl = (f"M{n(x+K-1)} {n(T)}H{n(xa)}A{n(rxo)} {n(ro)} 0 0 1 {n(xa)} {n(yb)}H{n(x+K-1)}z"
            f"M{n(x+K)} {n(T+k)}V{n(yb-k)}H{n(xa)}A{n(rxi)} {n(ryi)} 0 0 0 {n(xa)} {n(T+k)}z")
    xj, hw = r_leg(x, c, bh, w)
    leg = bar(xj, hw, x + w - hw, hw, y0=yb - k, y1=B, ft=0, fb=fl)
    return bar(x, K, ft=fl, fb=fl) + bowl + leg, w


# khoảng chữ chỉnh bằng mắt, không đều số. Bản liền nét đặt chữ sát hơn để chỗ nối trông là chủ ý.
LIEN = {"LU": 13, "MO": 13.5, "OR": 16.5}
TACH = {"LU": 14.5, "UM": 24, "MO": 16.5, "OR": 19.5}


def letters(c=DISPLAY, x=0.0, o="doc", lig=True):
    """Trả [(chữ, x, rộng, d)]. lig: U và M dùng chung một nét mảnh (nét phải của U là nét trái của M)."""
    out, g = [], LIEN if lig else TACH
    d, w = L_(x, c); out.append(("L", x, w, d)); x += w + g["LU"]
    d, w = U_(x, c); out.append(("U", x, w, d))
    if lig:
        x += w - (c.k + 1.0)
        d, w = M_(x, c, w=110, sl=0, sr=0)
    else:
        x += w + g["UM"]
        d, w = M_(x, c)
    out.append(("M", x, w, d)); x += w + g["MO"]
    d, w = O_(x, c, o); out.append(("O", x, w, d)); x += w + g["OR"]
    d, w = R_(x, c); out.append(("R", x, w, d))
    return out


def wordmark(c=DISPLAY, **kw):
    ls = letters(c, **kw)
    return "".join(l[3] for l in ls), ls[-1][1] + ls[-1][2] + 1.2   # +1.2: chân chữ R loe ra ngoài bề rộng danh nghĩa


# ---------------------------------------------------------------- xuất
def svg(w, h, body, title="Lumor", vb=None):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{vb or f"0 0 {n(w)} {n(h)}"}" role="img" '
            f'aria-label="{title}"><title>{title}</title>{body}</svg>\n')


def p(d, fill, extra=""):
    return f'<path fill="{fill}" d="{d}"{extra}/>' if d else ""


def write(rel, text):
    f = HERE / rel
    f.parent.mkdir(parents=True, exist_ok=True)
    f.write_text(text, encoding="utf-8")


def lockup(ink, c=DISPLAY, **kw):
    d, x_end = wordmark(c, **kw)
    return svg(x_end + 1, H, p(d, ink), vb=f"-1 0 {n(x_end + 1)} {n(H)}")   # -1: đầu nét L loe ra bên trái


# ---------------------------------------------------------------- biểu tượng: chữ L của bộ chữ, vẽ lại cho cỡ icon
ICON = Cut(15.5, 6.6, 1.3)   # nét mảnh dày hơn bản chữ để còn thấy ở 48px


def icon(square=False, fg=GIAY, bg=MUC, line=None):
    """line: thay nền đặc bằng viền mảnh màu đó (dùng trên nền tối)."""
    d, w = L_(0, ICON, w=60, beak=19)
    s = 2.7                                                   # chữ L cao 279 trên ô 512
    tx, ty = (512 - w * s) / 2 + 9, (512 - H * s) / 2 - 2     # lệch phải 9: chữ L nặng bên trái
    tile = (f'<rect x="5" y="5" width="502" height="502" rx="109" fill="none" stroke="{line}" stroke-width="10"/>' if line
            else f'<rect width="512" height="512" rx="{0 if square else 114}" fill="{bg}"/>')
    return svg(512, 512, tile + p(d, fg, f' transform="translate({n(tx)} {n(ty)}) scale({s})"'))


def favicon():
    """Bám lưới 16px: thân 3px, tay 2px, mỏ 1px. Mọi cạnh rơi đúng điểm ảnh."""
    d = P((4, 3), (7, 3), (7, 11), (11, 11), (11, 9), (12, 9), (12, 13), (4, 13))
    return svg(16, 16, f'<rect width="16" height="16" rx="3.5" fill="{MUC}"/>' + p(d, GIAY))


# ---------------------------------------------------------------- hướng khám phá
def masked(c, cuts, sw, **kw):
    """Bộ chữ bị 'cắt' bởi các đoạn thẳng/cung trong mask (khe sáng hoặc nét khắc)."""
    d, x_end = wordmark(c, **kw)
    m = (f'<mask id="m"><rect x="-5" y="-5" width="{n(x_end+10)}" height="{n(H+10)}" fill="#fff"/>'
         f'<path d="{cuts}" fill="none" stroke="#000" stroke-width="{sw}"/></mask>')
    return svg(x_end, H, m + p(d, MUC, ' mask="url(#m)"'))


def arc(cx, cy, rx, ry, a0, a1):
    pt = lambda a: (cx + rx * math.cos(math.radians(a)), cy + ry * math.sin(math.radians(a)))
    (x0, y0), (x1, y1) = pt(a0), pt(a1)
    return f"M{n(x0)} {n(y0)}A{n(rx)} {n(ry)} 0 0 1 {n(x1)} {n(y1)}"


def explore():
    out, c = {}, DISPLAY
    K, k, r = c.K, c.k, H / 2
    out[1] = lockup(MUC)                                   # 1. Liền nét (đề xuất)
    out[2] = lockup(MUC, lig=False, o="vanh")              # 2. Vành sáng: chữ O lệch tâm như vành nhật thực

    # 3. Khe sáng: chữ khuôn thủng (stencil), ánh sáng lọt qua chỗ nét dày gặp nét mảnh
    X = {ch: (x, w) for ch, x, w, _ in letters(c, lig=False)}
    v = lambda x, y0, y1: f"M{n(x)} {n(y0)}V{n(y1)}"
    (xl, _), (xu, wu), (xm, wm), (xo, _), (xr, _) = (X[ch] for ch in "LUMOR")
    cuts = (v(xl + K + 3.6, B - 24, B + 3) + v(xu + wu - k - 17, B - 30, B + 4)
            + v(xm + wm - 4.5 - K - 4.4, T - 3, T + 34)
            + v(xo + r, -3, 14) + v(xo + r, H - 14, H + 3) + v(xr + K + 3.6, T - 3, T + 60))
    out[3] = masked(c, cuts, 5, lig=False)

    # 4. Khắc: một đường sáng mảnh chạy giữa các nét dày, kiểu chữ khắc trên bảng đồng
    xa, vL = xm + 4.5, xm + wm / 2 - 3.75
    hT = (K + .4) / math.cos(math.atan((vL - xa) / CH))
    xj, hw = r_leg(xr, c)
    cuts = (v(xl + K / 2, T + 9, B - 13) + v(xu + K / 2, T + 9, B - 44)
            + f"M{n(xa + hT/2 + 4)} {n(T+9)}L{n(vL + hT/2 - 5)} {n(B-12)}"
            + f"M{n(xm + wm - 4.5 - K/2 + .4)} {n(T+9)}L{n(xm + wm - K/2 - .4)} {n(B-9)}"
            + arc(xo + r, r, r - (K + .9) / 2, r - 3, 146, 214) + arc(xo + r, r, r - (K + .9) / 2, r - 3, -34, 34)
            + v(xr + K / 2, T + 9, B - 9) + arc(xr + 62 - 27 * 1.08, T + 27, 27 * 1.08 - (K + .5) / 2, 24, -30, 30)
            + f"M{n(xj + hw/2 + 6)} {n(T + 62)}L{n(xr + 71 - hw/2 - 5.5)} {n(B - 9)}")
    out[4] = masked(c, cuts, 1.7, lig=False)

    # 5. Có chân: cùng bộ xương, thêm chân hairline phẳng kiểu Didot (tạp chí thời trang)
    cd = Cut(14.6, 2.6, 0)
    ls = letters(cd, lig=False)
    sf = lambda x0, x1, top: f"M{n(x0)} {n(T if top else B-2.6)}H{n(x1)}v2.6H{n(x0)}z"
    (xl, _), (xu, wu), (xm, wm), (xo, _), (xr, _) = ((l[1], l[2]) for l in ls)
    s, KK, kk = 7, cd.K, cd.k + 1
    serifs = (sf(xl - s, xl + KK + s, 1) + sf(xl - s, xl + KK, 0)
              + sf(xu - s, xu + KK + s, 1) + sf(xu + wu - kk - s, xu + wu + s, 1)
              + sf(xm + 4.5 - s, xm + 6, 1) + sf(xm + wm - 4.5 - KK, xm + wm - 4.5 + s, 1)
              + sf(xm - s, xm + kk + s, 0) + sf(xm + wm - KK - s, xm + wm + s, 0)
              + sf(xr - s, xr + KK, 1) + sf(xr - s, xr + KK + s, 0))
    x_end = ls[-1][1] + ls[-1][2] + 1.2
    out[5] = svg(x_end + s, H, p("".join(l[3] for l in ls) + serifs, MUC), vb=f"{-s} 0 {n(x_end + s)} {n(H)}")

    # 6. Chữ thường: nét đều, hiện đại kiểu công ty công nghệ; chữ o là một chấm sáng màu đồng
    st, yx = 11, B - 68
    x, g, rr, d = st / 2, 16, 19.5, ""
    cyb, cyt = B - st / 2 - rr, yx + st / 2 + rr - 1
    d += v(x, T, B); x += st + g
    d += f"M{n(x)} {n(yx)}V{n(cyb)}A{rr} {rr} 0 0 0 {n(x+2*rr)} {n(cyb)}" + v(x + 2 * rr, yx, B); x += 2 * rr + st + g
    d += v(x, yx, B) + "".join(f"M{n(x+i*2*rr)} {n(cyt)}A{rr} {rr} 0 0 1 {n(x+(i+1)*2*rr)} {n(cyt)}V{n(B)}" for i in (0, 1))
    x += 4 * rr + st / 2 + g
    ro_ = 35.5
    disc = ell(x + ro_, B - 34, ro_, ro_); x += 2 * ro_ + g + st / 2
    d += v(x, yx, B) + f"M{n(x)} {n(cyt)}A{rr} {rr} 0 0 1 {n(x+rr)} {n(cyt-rr)}h5"
    out[6] = svg(x + rr + 5, H, f'<path d="{d}" fill="none" stroke="{MUC}" stroke-width="{st}"/>' + p(disc, DONG))
    return out


# ---------------------------------------------------------------- kiểm tra + xuất ảnh
def lum(hexc):
    c = [int(hexc[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    c = [v / 12.92 if v <= 0.03928 else ((v + 0.055) / 1.055) ** 2.4 for v in c]
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]


def contrast(a, b):
    la, lb = sorted((lum(a), lum(b)), reverse=True)
    return (la + 0.05) / (lb + 0.05)


def shot(url, out, w, h, transparent=True, scale=1):
    args = [CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", f"--screenshot={out}",
            f"--window-size={w},{h}", f"--force-device-scale-factor={scale}"]
    if transparent:
        args.append("--default-background-color=00000000")
    for lan in (1, 2, 3):  # Chrome headless thỉnh thoảng treo hoặc thoát mã 2: thử lại thay vì chờ vô hạn
        try:
            subprocess.run(args + [url], check=True, capture_output=True, timeout=45)
            return
        except (subprocess.TimeoutExpired, subprocess.CalledProcessError) as e:
            print(f"chrome lỗi lần {lan}: {type(e).__name__}", flush=True)
    raise SystemExit(f"Chrome không chụp được {url}")


def png(svg_rel, out_rel, size, bg=None):
    """Chrome vẽ SVG đúng cỡ trong cửa sổ 600px rồi magick cắt góc trên-trái (cắt không làm mờ)."""
    out = HERE / out_rel
    out.parent.mkdir(exist_ok=True)
    html = HERE / "png" / "_export.html"
    html.write_text(f'<body style="margin:0;background:{bg or "transparent"}">'
                    f'<img src="../{svg_rel}" width="{size}" height="{size}" style="display:block">')
    shot(html.as_uri(), out, 600, 600, transparent=not bg)
    subprocess.run(["magick", str(out), "-crop", f"{size}x{size}+0+0", "+repage", str(out)], check=True)
    html.unlink()


def main():
    write("svg/lumor-logo-ngang.svg", lockup(MUC))
    write("svg/lumor-mono-den.svg", lockup("#000000"))
    write("svg/lumor-trang.svg", lockup(GIAY))             # trên nền Mực: màu Giấy, ấm hơn trắng tinh
    write("svg/lumor-mono-trang.svg", lockup(TRANG))
    write("svg/lumor-logo-nho.svg", lockup(MUC, SMALL))    # bản cắt cho cỡ nhỏ (chữ cao dưới 28px)
    write("svg/lumor-logo-nho-trang.svg", lockup(GIAY, SMALL))
    write("svg/lumor-bieu-tuong.svg", icon())
    write("svg/lumor-bieu-tuong-vuong.svg", icon(square=True))  # nền kín góc cho apple-touch
    write("svg/lumor-bieu-tuong-dong.svg", icon(fg=DONG))       # phương án chờ chốt: chữ L màu Đồng
    write("svg/lumor-bieu-tuong-vien.svg", icon(line=DONG))     # trên nền Mực: viền mảnh thay cho ô đặc
    write("svg/favicon.svg", favicon())
    for i, s in explore().items():
        write(f"svg/kham-pha/huong-{i}.svg", s)
    write("svg/kham-pha/so-sanh-khong-noi.svg", lockup(MUC, lig=False))

    # tự kiểm: nét chung của U và M trùng khít; file logo không có text/raster/font; màu đạt tương phản
    for c in (DISPLAY, SMALL):
        (_, xu, wu, _), (_, xm, _, _) = letters(c)[1:3]
        assert abs(xu + wu - (c.k + 1.0) - xm) < 1e-9, "nét phải của U phải trùng nét trái của M"
    for f in (HERE / "svg").rglob("*.svg"):
        t = f.read_text()
        assert "<text" not in t and "<image" not in t and "font-family" not in t and "NaN" not in t, f
    assert contrast(MUC, TRANG) >= 4.5 and contrast(GIAY, MUC) >= 4.5 and contrast(DONG, MUC) >= 4.5
    assert contrast(DONG, TRANG) >= 3                       # 3:1 = ngưỡng hình đồ hoạ, không dùng cho chữ
    print(f"Mực/trắng {contrast(MUC, TRANG):.2f} · Mực/giấy {contrast(MUC, GIAY):.2f} · "
          f"Đồng/mực {contrast(DONG, MUC):.2f} · Đồng/trắng {contrast(DONG, TRANG):.2f}")
    if "svg" in sys.argv:
        return

    png("svg/lumor-bieu-tuong.svg", "png/lumor-icon-512.png", 512)
    png("svg/lumor-bieu-tuong.svg", "png/lumor-icon-192.png", 192)
    png("svg/lumor-bieu-tuong-vuong.svg", "png/apple-touch-icon-180.png", 180, bg=MUC)
    for s in (16, 32, 48):
        png("svg/favicon.svg", f"png/favicon-{s}.png", s)
    subprocess.run(["magick", *(str(HERE / f"png/favicon-{s}.png") for s in (16, 32, 48)),
                    str(HERE / "png/favicon.ico")], check=True)

    if "shots" in sys.argv:
        scr = HERE / "screens"
        scr.mkdir(exist_ok=True)
        for old in scr.glob("board-*.png"):
            old.unlink()
        shot((HERE / "hero.html").as_uri(), scr / "hero.png", 1600, 900, transparent=False, scale=2)
        full = scr / "_full.png"
        shot((HERE / "board.html").as_uri(), full, 1440, 14000, transparent=False)
        subprocess.run(["magick", str(full), "-define", "trim:edges=south", "-trim", "+repage", str(full)], check=True)
        h = int(subprocess.run(["magick", "identify", "-format", "%h", str(full)], check=True,
                               capture_output=True, text=True).stdout)
        ch = math.ceil(h / math.ceil(h / 1500))               # chia đều để ảnh cuối không chỉ còn một dải mỏng
        subprocess.run(["magick", str(full), "-crop", f"1440x{ch}", "+repage", str(scr / "board-%02d.png")], check=True)
        full.unlink()
        print("screens:", [f.name for f in sorted(scr.glob("*.png"))])


if __name__ == "__main__":
    main()
