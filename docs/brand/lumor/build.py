#!/usr/bin/env python3
"""Sinh toàn bộ SVG/PNG logo Lumor từ hình học (không dùng font nào).

  python3 build.py          # svg/ + png/ + favicon.ico
  python3 build.py shots    # thêm screens/ (chụp board.html 1440)

Chữ LUMOR dựng từ hình chữ nhật, cung tròn và nét xiên tính bằng tay, nên không phụ thuộc giấy phép font.
"""
import math, pathlib, subprocess, sys

HERE = pathlib.Path(__file__).resolve().parent
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

MUC, DONG, GIAY, TRANG = "#14181D", "#B98D4F", "#FAF8F4", "#FFFFFF"

# ---- lưới chữ hoa: cao 100, vượt tuyến (overshoot) cho nét tròn 1.5 ----
OV = 1.5
CH = 100
T, B = OV, OV + CH          # đỉnh và chân chữ
H = CH + 2 * OV
W = 11                      # độ dày nét đứng: mảnh vừa, cho vẻ sang
WD = 10.2                   # nét xiên mảnh hơn một chút để trông đều mắt
LG, LQ = 6, 42              # chữ L: khe và cạnh ô sáng


def n(v):
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def poly(*pts):
    return "M" + "L".join(f"{n(x)} {n(y)}" for x, y in pts) + "z"


def rect(x, y, w, h):
    return poly((x, y), (x + w, y), (x + w, y + h), (x, y + h))


def ring(cx, cy, r, w):
    def c(rr):
        return f"M{n(cx-rr)} {n(cy)}a{n(rr)} {n(rr)} 0 1 0 {n(2*rr)} 0a{n(rr)} {n(rr)} 0 1 0 {n(-2*rr)} 0z"
    return c(r) + c(r - w)


def slant(width, run_h, wd):
    """Độ dày ngang h của nét xiên dày wd chạy ngang `width` (đã trừ h) trên chiều cao run_h."""
    h = wd
    for _ in range(8):
        h = wd / math.cos(math.atan((width - h) / run_h))
    return h


# ---------------------------------------------------------------- chữ cái (trả d, rộng[, d ô sáng])
def L_(x, y=T, hh=CH, w=W, g=LG, q=LQ):
    """Chữ L = góc phòng (tường + sàn); ô sáng nằm trong góc, tách một khe."""
    b = y + hh
    fl = w + g + q
    d = poly((x, y), (x + w, y), (x + w, b - w), (x + fl, b - w), (x + fl, b), (x, b))
    light = rect(x + w + g, b - w - g - q, q, q)
    return d, fl, light


def U_(x, uw=70):
    ro, ri = uw / 2, uw / 2 - W
    cy = B + OV - ro
    return (f"M{n(x)} {n(T)}V{n(cy)}A{n(ro)} {n(ro)} 0 0 0 {n(x+uw)} {n(cy)}V{n(T)}H{n(x+uw-W)}V{n(cy)}"
            f"A{n(ri)} {n(ri)} 0 0 1 {n(x+W)} {n(cy)}V{n(T)}z"), uw


def M_(x, mw=86):
    """Một đường bao duy nhất: hai thân đứng, hai nét xiên gặp nhau ở chân."""
    xm, half = x + mw / 2, mw / 2
    h = slant(half, CH, WD)
    y1 = T + CH * W / (half - h / 2)                 # nét xiên cắt mép trong của thân
    yv = T + CH * (half - h) / (half - h / 2)        # đỉnh trong chữ V
    d = poly((x, B), (x, T), (x + h, T), (xm, yv), (x + mw - h, T), (x + mw, T), (x + mw, B),
             (x + mw - W, B), (x + mw - W, y1), (xm + h / 2, B), (xm - h / 2, B), (x + W, y1), (x + W, B))
    return d, mw


def O_(x):
    r = H / 2
    return ring(x + r, H / 2, r, W + 0.6), 2 * r  # nét tròn dày hơn chút để cân với nét đứng


def R_(x, bh=55, bw=58, leg_x=18, rw=62):
    """Một đường bao duy nhất (không ghép mép nên không lộ vệt nối khi khử răng cưa)."""
    rb = bh / 2
    yb = T + bh
    xa = x + bw - rb             # điểm bắt đầu cung của bụng chữ
    xl, xr = x + leg_x, x + rw
    h = slant(xr - xl, B - yb, WD)
    assert xl + h <= xa, "chân R phải mọc ra từ đoạn thẳng của bụng"
    d = (f"M{n(x)} {n(B)}V{n(T)}H{n(xa)}A{n(rb)} {n(rb)} 0 0 1 {n(xa)} {n(yb)}"
         f"H{n(xl+h)}L{n(xr)} {n(B)}H{n(xr-h)}L{n(xl)} {n(yb)}H{n(x+W)}V{n(B)}z"
         f"M{n(x+W)} {n(T+W)}H{n(xa)}A{n(rb-W)} {n(rb-W)} 0 0 1 {n(xa)} {n(yb-W)}H{n(x+W)}z")
    return d, rw


GAPS = {"LU": 16, "UM": 19, "MO": 16, "OR": 19}  # khoảng chữ chỉnh bằng mắt
TRACK = 10


def wordmark(x=0.0, light_L=True, o=None):
    """Trả (d mực, d ô sáng, x cuối, x tâm O). o: hàm vẽ chữ O thay thế (hướng khám phá)."""
    ink, lit = [], ""
    d, wd, lt = L_(x)
    if not light_L:
        d = poly((x, T), (x + W, T), (x + W, B - W), (x + 50, B - W), (x + 50, B), (x, B))
        wd, lt = 50, ""
    ink.append(d); lit += lt; x += wd + GAPS["LU"] + TRACK
    d, wd = U_(x); ink.append(d); x += wd + GAPS["UM"] + TRACK
    d, wd = M_(x); ink.append(d); x += wd + GAPS["MO"] + TRACK
    ox = x + H / 2
    if o:
        d, wd, lt2 = o(x); lit += lt2
    else:
        d, wd = O_(x)
    ink.append(d); x += wd + GAPS["OR"] + TRACK
    d, wd = R_(x); ink.append(d); x += wd
    return "".join(ink), lit, x, ox


# ---------------------------------------------------------------- xuất
def svg(w, h, body, title="Lumor"):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {n(w)} {n(h)}" role="img" '
            f'aria-label="{title}"><title>{title}</title>{body}</svg>\n')


def p(d, fill):
    return f'<path fill="{fill}" fill-rule="evenodd" d="{d}"/>' if d else ""


def write(rel, text):
    f = HERE / rel
    f.parent.mkdir(parents=True, exist_ok=True)
    f.write_text(text, encoding="utf-8")


def lockup(ink, light):
    word, lit, x_end, _ = wordmark()
    return svg(x_end, H, p(word, ink) + p(lit, light))


# ---------------------------------------------------------------- hướng khám phá
def with_symbol(sym, gap=40):
    word, lit, x_end, _ = wordmark(H + gap, light_L=False)
    return svg(x_end, H, sym + p(word, MUC) + p(lit, DONG))


def tile(inner, rx=0.2):
    return f'<rect width="{n(H)}" height="{n(H)}" rx="{n(H*rx)}" fill="{MUC}"/>' + inner


def explore():
    out = {}
    out[1] = lockup(MUC, DONG)  # Góc sáng (đề xuất)

    def lamp(x):  # 2. Đèn treo: chữ O là căn phòng, giữa treo một ngọn đèn
        r = H / 2
        inner_top = W + 0.6
        cx, cy, rd = x + r, r + 6, 13
        cord = rect(cx - 1.5, inner_top, 3, cy - rd - inner_top + 1)
        disc = f"M{n(cx-rd)} {n(cy)}a{n(rd)} {n(rd)} 0 1 0 {n(2*rd)} 0a{n(rd)} {n(rd)} 0 1 0 {n(-2*rd)} 0z"
        return ring(cx, r, r, W + 0.6) + cord, 2 * r, disc
    word, lit, x_end, _ = wordmark(light_L=False, o=lamp)
    out[2] = svg(x_end, H, p(word, MUC) + p(lit, DONG))

    # 3. Mặt tiền đêm: ô cửa sổ của một toà, phần lớn đã sáng đèn
    c, s, pat = H / 2, 18, "110111011"
    wins = "".join(
        f'<rect x="{n(c - 33 + 24 * (i % 3))}" y="{n(c - 33 + 24 * (i // 3))}" width="{s}" height="{s}" rx="1.5" '
        f'fill="{DONG if pat[i] == "1" else "#2C333B"}"/>' for i in range(9))
    out[3] = with_symbol(tile(wins, 0.14))

    # 4. Khe cửa: ô tối, một vạch đèn hắt dưới khe cửa (trong nhà có người)
    out[4] = with_symbol(tile(p(rect(H * .24, H * .70, H * .52, H * .065), DONG)))

    # 5. Bảng phòng: lưới phòng của một toà, phòng có người sáng màu đồng
    cells, pat = "", "110111101"
    for i in range(9):
        x0, y0 = 6 + 50 * (i % 3), 6 + 50 * (i // 3)
        cells += (f'<rect x="{x0}" y="{y0}" width="40" height="40" rx="5" fill="{DONG}"/>' if pat[i] == "1" else
                  f'<rect x="{x0 + 4}" y="{y0 + 4}" width="32" height="32" rx="3" fill="none" stroke="{MUC}" stroke-width="8"/>')
    out[5] = with_symbol(f'<g transform="scale({n(H / 152)})">{cells}</g>')

    def window(x):  # 6. Ô cửa: chữ O là khung cửa sổ đứng, ô kính sáng
        ww, rr, gi = 84, 26, 5
        outer = (f"M{n(x+rr)} 0H{n(x+ww-rr)}A{rr} {rr} 0 0 1 {n(x+ww)} {rr}V{n(H-rr)}A{rr} {rr} 0 0 1 {n(x+ww-rr)} {n(H)}"
                 f"H{n(x+rr)}A{rr} {rr} 0 0 1 {n(x)} {n(H-rr)}V{rr}A{rr} {rr} 0 0 1 {n(x+rr)} 0z")
        k, ri = W + 0.6, rr - W - 0.6
        def rrect(o, r):
            x0, y0, x1, y1 = x + o, o, x + ww - o, H - o
            return (f"M{n(x0+r)} {n(y0)}H{n(x1-r)}A{n(r)} {n(r)} 0 0 1 {n(x1)} {n(y0+r)}V{n(y1-r)}"
                    f"A{n(r)} {n(r)} 0 0 1 {n(x1-r)} {n(y1)}H{n(x0+r)}A{n(r)} {n(r)} 0 0 1 {n(x0)} {n(y1-r)}"
                    f"V{n(y0+r)}A{n(r)} {n(r)} 0 0 1 {n(x0+r)} {n(y0)}z")
        return outer + rrect(k, ri), ww, rrect(k + gi, ri - gi)
    word, lit, x_end, _ = wordmark(light_L=False, o=window)
    out[6] = svg(x_end, H, p(word, MUC) + p(lit, DONG))
    return out


def icon(size=512, favicon=False, square=False):
    """favicon=True: bám lưới 16px (mỗi px = 4 đơn vị trên lưới 64)."""
    if favicon:  # thân 2px, khe 1px, ô sáng 5px, chữ L cao 10px
        size, (x, y, hh, w, g, q) = 64, (16, 12, 40, 8, 4, 20)
    else:  # biểu tượng vẽ riêng: ô sáng to hơn trong chữ để đọc rõ ở cỡ icon
        hh, w, g, q = 240, 36, 16, 130
        x, y = (512 - (w + g + q)) / 2 + 6, (512 - hh) / 2  # lệch phải 6: thân L nặng bên trái
    d, _, lt = L_(x, y, hh, w, g, q)
    rx = 0 if square else size * 0.22
    body = f'<rect width="{size}" height="{size}" rx="{n(rx)}" fill="{MUC}"/>' + p(d, GIAY) + p(lt, DONG)
    return svg(size, size, body)


# ---------------------------------------------------------------- kiểm tra + xuất ảnh
def lum(hexc):
    c = [int(hexc[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    c = [v / 12.92 if v <= 0.03928 else ((v + 0.055) / 1.055) ** 2.4 for v in c]
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]


def contrast(a, b):
    la, lb = sorted((lum(a), lum(b)), reverse=True)
    return (la + 0.05) / (lb + 0.05)


def shot(url, out, w, h, transparent=True):
    args = [CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", f"--screenshot={out}",
            f"--window-size={w},{h}", "--force-device-scale-factor=1"]
    if transparent:
        args.append("--default-background-color=00000000")
    subprocess.run(args + [url], check=True, capture_output=True)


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
    write("svg/lumor-logo-ngang.svg", lockup(MUC, DONG))
    write("svg/lumor-mono-den.svg", lockup("#000000", "#000000"))
    write("svg/lumor-trang.svg", lockup(TRANG, DONG))
    write("svg/lumor-mono-trang.svg", lockup(TRANG, TRANG))
    write("svg/lumor-bieu-tuong.svg", icon())
    write("svg/lumor-bieu-tuong-vuong.svg", icon(square=True))  # nền kín góc cho apple-touch
    write("svg/favicon.svg", icon(favicon=True))
    for i, s in explore().items():
        write(f"svg/kham-pha/huong-{i}.svg", s)
    word, _, x_end, _ = wordmark(light_L=False)  # để so: chữ L trơn, thấy rõ khoảng trống ô sáng lấp vào
    write("svg/kham-pha/so-sanh-l-tron.svg", svg(x_end, H, p(word, MUC)))

    # tự kiểm: file logo không có text/raster/font; màu đạt tương phản
    for f in (HERE / "svg").rglob("*.svg"):
        t = f.read_text()
        assert "<text" not in t and "<image" not in t and "font-family" not in t, f
    assert contrast(MUC, TRANG) >= 4.5 and contrast(DONG, MUC) >= 4.5 and contrast(DONG, TRANG) >= 3  # 3:1 = ngưỡng hình đồ hoạ
    print(f"Mực/trắng {contrast(MUC, TRANG):.2f} · Đồng/mực {contrast(DONG, MUC):.2f} · "
          f"Đồng/trắng {contrast(DONG, TRANG):.2f} · Mực/giấy {contrast(MUC, GIAY):.2f}")

    png("svg/lumor-bieu-tuong.svg", "png/lumor-icon-512.png", 512)
    png("svg/lumor-bieu-tuong.svg", "png/lumor-icon-192.png", 192)
    png("svg/lumor-bieu-tuong-vuong.svg", "png/apple-touch-icon-180.png", 180, bg=MUC)
    png("svg/favicon.svg", "png/favicon-32.png", 32)
    png("svg/favicon.svg", "png/favicon-16.png", 16)
    png("svg/favicon.svg", "png/favicon-48.png", 48)
    subprocess.run(["magick", *(str(HERE / f"png/favicon-{s}.png") for s in (16, 32, 48)),
                    str(HERE / "png/favicon.ico")], check=True)

    if "shots" in sys.argv:
        scr = HERE / "screens"
        scr.mkdir(exist_ok=True)
        for old in scr.glob("board-*.png"):
            old.unlink()
        full = scr / "_full.png"
        shot((HERE / "board.html").as_uri(), full, 1440, 12000, transparent=False)
        subprocess.run(["magick", str(full), "-define", "trim:edges=south", "-trim", "+repage",  # bỏ khoảng trống đuôi
                        "-crop", "1440x1500", "+repage", str(scr / "board-%02d.png")], check=True)
        full.unlink()
        print("screens:", [f.name for f in sorted(scr.glob("board-*.png"))])


if __name__ == "__main__":
    main()
