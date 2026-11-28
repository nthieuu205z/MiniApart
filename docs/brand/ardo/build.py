#!/usr/bin/env python3
"""Sinh toàn bộ SVG/PNG logo Ardo từ hình học (không dùng font nào).

  python3 build.py          # svg/ + png/
  python3 build.py shots    # thêm screens/ (chụp board.html 1440)

Chữ "ardo" dựng từ MỘT vòng tròn + MỘT nét thẳng, nên không phụ thuộc giấy phép font.
"""
import math, pathlib, subprocess, sys

HERE = pathlib.Path(__file__).resolve().parent
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

MUC, DONG, GIAY, TRANG = "#14181D", "#B98D4F", "#FAF8F4", "#FFFFFF"

# ---- lưới chữ: x-height 100, ascender 150, vượt tuyến (overshoot) 1.5 ----
OV = 1.5
ASC, XH, BASE, CY, R = OV, 50 + OV, 150 + OV, 100 + OV, 50 + OV
H = 150 + 2 * OV
W_NET = 15  # độ dày nét


def n(v):
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def circle(cx, cy, r):
    return f"M{n(cx-r)} {n(cy)}a{n(r)} {n(r)} 0 1 0 {n(2*r)} 0a{n(r)} {n(r)} 0 1 0 {n(-2*r)} 0z"


def bowl_stem(x0, w, top, g=0):
    """a (top=XH) và d (top=ASC): vòng tròn + nét thẳng bên phải. g>0: tách nét kiểu bản lề."""
    cx, r = x0 + R, R - w
    s1, s2 = cx + r, cx + R
    if not g:
        dy = math.sqrt(R * R - r * r)
        return (f"M{n(s1)} {n(top)}H{n(s2)}V{n(BASE)}H{n(s1)}V{n(CY+dy)}"
                f"A{n(R)} {n(R)} 0 1 1 {n(s1)} {n(CY-dy)}z" + circle(cx, CY, r)), 2 * R
    c = s1 - g
    k = c - cx
    do, di = math.sqrt(R * R - k * k), math.sqrt(r * r - k * k)
    return (f"M{n(c)} {n(CY-do)}A{n(R)} {n(R)} 0 1 0 {n(c)} {n(CY+do)}V{n(CY+di)}"
            f"A{n(r)} {n(r)} 0 1 1 {n(c)} {n(CY-di)}z"
            f"M{n(s1)} {n(top)}H{n(s2)}V{n(BASE)}H{n(s1)}z"), 2 * R


def letter_r(x0, w, g=0, e=14):
    cx, r = x0 + R, R - w
    xe = cx + e
    yo, yi = CY - math.sqrt(R * R - e * e), CY - math.sqrt(r * r - e * e)
    if not g:
        dy = math.sqrt(R * R - r * r)
        return (f"M{n(x0)} {n(XH)}H{n(x0+w)}V{n(CY-dy)}A{n(R)} {n(R)} 0 0 1 {n(xe)} {n(yo)}V{n(yi)}"
                f"A{n(r)} {n(r)} 0 0 0 {n(x0+w)} {n(CY)}V{n(BASE)}H{n(x0)}z"), R + e
    xl = x0 + w + g
    k = xl - cx
    yol, yil = CY - math.sqrt(R * R - k * k), CY - math.sqrt(r * r - k * k)
    return (f"M{n(x0)} {n(XH)}H{n(x0+w)}V{n(BASE)}H{n(x0)}z"
            f"M{n(xl)} {n(yol)}A{n(R)} {n(R)} 0 0 1 {n(xe)} {n(yo)}V{n(yi)}"
            f"A{n(r)} {n(r)} 0 0 0 {n(xl)} {n(yil)}z"), R + e


def wordmark(x=0.0, w=W_NET, g=0, track=0, o=True, a=True):
    """Trả (path d, x cuối, x tâm chữ o). o=False / a=False: bỏ chữ để vẽ riêng (logo chính thay a bằng A-cửa-vòm)."""
    parts = []
    for kind, gap in ((("a", 30),) if a else ()) + (("r", 9), ("d", 25)):
        d, wd = letter_r(x, w, g) if kind == "r" else bowl_stem(x, w, XH if kind == "a" else ASC, g)
        parts.append(d)
        x += wd + gap + track
    if o:
        parts.append(circle(x + R, CY, R) + circle(x + R, CY, R - w))
    return "".join(parts), x + 2 * R, x + R


def arch(x, y, W, Hh, s, bar, inset=0):
    """Chữ A = ô cửa vòm: khung (có lỗ) + ô sáng. bar = mép trên thanh ngang."""
    Ra, x1, b = W / 2, x + W, y + Hh
    ri, cy = Ra - s, y + Ra
    frame = (f"M{n(x)} {n(b)}V{n(cy)}A{n(Ra)} {n(Ra)} 0 0 1 {n(x1)} {n(cy)}V{n(b)}H{n(x1-s)}V{n(bar+s)}"
             f"H{n(x+s)}V{n(b)}z"
             f"M{n(x+s)} {n(bar)}V{n(cy)}A{n(ri)} {n(ri)} 0 0 1 {n(x1-s)} {n(cy)}V{n(bar)}z")
    i = inset
    light = (f"M{n(x+s+i)} {n(bar-i)}V{n(cy)}A{n(ri-i)} {n(ri-i)} 0 0 1 {n(x1-s-i)} {n(cy)}V{n(bar-i)}z")
    return frame, light


def svg(w, h, body, title):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {n(w)} {n(h)}" role="img" '
            f'aria-label="{title}"><title>{title}</title>{body}</svg>\n')


def p(d, fill, extra=""):
    return f'<path fill="{fill}" fill-rule="evenodd" d="{d}"{extra}/>'


def write(rel, text):
    f = HERE / rel
    f.parent.mkdir(parents=True, exist_ok=True)
    f.write_text(text, encoding="utf-8")


# ---------------------------------------------------------------- logo chính
SYM_W, SYM_GAP, BAR = 96, 30, 100 + OV


def lockup(ink, light=None):
    """Chữ A-cửa-vòm vừa là biểu tượng vừa là chữ cái đầu: A + rdo (tránh đọc thành "A ardo")."""
    frame, lit = arch(0, 0, SYM_W, BASE, W_NET, BAR, inset=6)  # ô sáng lùi vào khung 6: tạo chiều sâu
    word, x_end, _ = wordmark(SYM_W + SYM_GAP, a=False)
    body = p(frame + word, ink) + (p(lit, light) if light else "")
    return svg(x_end, H, body, "Ardo")


def icon(size=512, favicon=False, square=False):
    """favicon=True: bản nét đậm bám lưới 16px (mỗi px = 4 đơn vị trên lưới 64)."""
    if favicon:  # ô sáng liền khung: khe 6 sẽ nhoè ở 16–32px
        size, (x, y, W, Hh, s, bar, ins) = 64, (12, 8, 40, 48, 8, 36, 0)
    else:
        x, y, W, Hh, s, bar, ins = 152, 96, 208, 324, 34, 300, 13
    frame, lit = arch(x, y, W, Hh, s, bar, ins)
    rx = 0 if square else size * 0.22
    body = (f'<rect width="{size}" height="{size}" rx="{n(rx)}" fill="{MUC}"/>'
            + p(frame, GIAY) + p(lit, DONG))
    return svg(size, size, body, "Ardo")


# ---------------------------------------------------------------- hướng khám phá
def tile(inner, size=H):
    return f'<rect width="{n(size)}" height="{n(size)}" rx="{n(size*0.22)}" fill="{MUC}"/>' + inner


def explore():
    out = {}
    gap = 46
    # 1. Ô cửa sáng đèn (đề xuất) — dùng lại logo chính
    out[1] = lockup(MUC, DONG)
    # 2. Bản lề — wordmark thuần, nét thẳng tách khỏi vòng tròn như cánh cửa trên bản vẽ
    word, x_end, _ = wordmark(0, w=17, g=6, track=6)
    out[2] = svg(x_end, H, p(word, MUC), "ardo")
    # 3. Mặt bằng — ô vuông mặt bằng phòng + cung mở cửa
    s = H / 64
    plan = (f'<g transform="scale({n(s)})" fill="none" stroke-linecap="butt">'
            f'<path stroke="{MUC}" stroke-width="6" d="M12 55H9V9H55V55H36M41 9V27"/>'
            f'<path stroke="{MUC}" stroke-width="3.5" d="M36 58V31"/>'
            f'<path stroke="{DONG}" stroke-width="3.5" d="M36 31A24 24 0 0 0 12 55"/></g>')
    word, x_end, _ = wordmark(H + gap)
    out[3] = svg(x_end, H, plan + p(word, MUC), "ardo")
    # 4. Cửa tròn — chữ o là ô cửa tròn hé mở, nửa trong sáng đèn
    word, x_end, ox = wordmark(0, track=4, o=False)
    ri = R - W_NET
    o = circle(ox, CY, R) + circle(ox, CY, ri)
    half = f"M{n(ox)} {n(CY-ri+7)}A{n(ri-7)} {n(ri-7)} 0 0 1 {n(ox)} {n(CY+ri-7)}z"
    out[4] = svg(x_end, H, p(word + o, MUC) + p(half, DONG), "ardo")
    # 5. Ấn triện — con dấu vuông đóng trên hợp đồng, chữ A nét thẳng
    SON = "#9B2C1F"
    seal = (f'<g transform="scale({n(s)})" fill="none" stroke="{SON}">'
            f'<rect x="5" y="5" width="54" height="54" rx="7" stroke-width="5"/>'
            f'<path stroke-width="6" stroke-linejoin="miter" stroke-miterlimit="8" d="M17.5 49L32 16L46.5 49M23 38H41"/></g>')
    word, x_end, _ = wordmark(H + gap)
    out[5] = svg(x_end, H, seal + p(word, MUC), "ardo")
    # 6. Tầng — các sàn xếp chồng thành dáng chữ A, một tầng sáng đèn
    bars = "".join(
        f'<rect x="{n(32-wd/2)}" y="{y}" width="{wd}" height="8" rx="1" fill="{DONG if i == 2 else MUC}"/>'
        for i, (wd, y) in enumerate(((16, 5), (32, 19), (48, 33), (64, 47))))
    word, x_end, _ = wordmark(H + gap)
    out[6] = svg(x_end, H, f'<g transform="scale({n(s)})">{bars}</g>' + p(word, MUC), "ardo")
    return out


# ---------------------------------------------------------------- kiểm tra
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
    write("svg/ardo-logo-ngang.svg", lockup(MUC, DONG))
    write("svg/ardo-mono-den.svg", lockup("#000000"))
    write("svg/ardo-trang.svg", lockup(TRANG, DONG))
    write("svg/ardo-mono-trang.svg", lockup(TRANG))
    write("svg/ardo-bieu-tuong.svg", icon())
    write("svg/ardo-bieu-tuong-vuong.svg", icon(square=True))  # nền kín góc cho apple-touch
    write("svg/favicon.svg", icon(favicon=True))
    for i, s in explore().items():
        write(f"svg/kham-pha/huong-{i}.svg", s)
    # phương án B của logo ngang (để so): ô biểu tượng + chữ thường "ardo"
    fr, lit = arch(*(v * H / 512 for v in (152, 96, 208, 324, 34, 300, 13)))
    word, x_end, _ = wordmark(H + 46)
    write("svg/kham-pha/ngang-phuong-an-b.svg",
          svg(x_end, H, tile(p(fr, GIAY) + p(lit, DONG)) + p(word, MUC), "ardo"))

    # tự kiểm: file logo không có text/raster; màu đạt tương phản
    for f in (HERE / "svg").rglob("*.svg"):
        t = f.read_text()
        assert "<text" not in t and "<image" not in t and "font-family" not in t, f
    assert contrast(MUC, TRANG) >= 4.5 and contrast(DONG, MUC) >= 4.5
    print(f"Mực/trắng {contrast(MUC, TRANG):.2f} · Đồng/mực {contrast(DONG, MUC):.2f} · "
          f"Đồng/trắng {contrast(DONG, TRANG):.2f} · Mực/giấy {contrast(MUC, GIAY):.2f}")

    png("svg/ardo-bieu-tuong.svg", "png/ardo-icon-512.png", 512)
    png("svg/ardo-bieu-tuong.svg", "png/ardo-icon-192.png", 192)
    png("svg/ardo-bieu-tuong-vuong.svg", "png/apple-touch-icon-180.png", 180, bg=MUC)
    png("svg/favicon.svg", "png/favicon-32.png", 32)
    png("svg/favicon.svg", "png/favicon-16.png", 16)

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
