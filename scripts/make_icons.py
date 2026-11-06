"""生成「吃啥呢」的全部启动图标与启动页 logo。

输入：docs/art/icon-source.png —— 正方形源图，浅色边距里套一个带深色描边的圆角方框，主体居中。
输出：app/src/main/res/mipmap-*/ic_launcher*.png、drawable/ic_splash_logo.png、
     docs/art/icon-transparent.png（抠好的透明主体，便于检查）。

0.9.13 起图标换成粉色饭碗版本，为避免再出现「生成脚本躺在临时目录、换图时重写一遍」：
脚本入库，换图只要覆盖 icon-source.png 再跑一次。

用法（仓库根目录）：python scripts/make_icons.py
依赖：Pillow
"""

import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "docs", "art", "icon-source.png")
TRANSPARENT_OUT = os.path.join(ROOT, "docs", "art", "icon-transparent.png")
RES = os.path.join(ROOT, "app", "src", "main", "res")

# 自适应图标背景色：与源图方框内部同色，前景抠图后透出来的就是它（colors.xml 里同步）。
# 比源图的 #FDE5F1 压深一档：白米饭和粉色描边在浅底上对比度太低，装到桌面像蒙了一层灰。
BG = (249, 207, 226, 255)
LEGACY = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
ADAPTIVE = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
RESAMPLE = Image.Resampling.LANCZOS
# 与背景色的曼哈顿距离超过它才算主体：米饭 d≈42、碗身 d≈200 保留，柔光阴影 d≈13 丢掉。
BG_TOLERANCE = 24
# 源图里飘着一颗橙色爱心和两撇闪光，和饭碗并不相连：留着像贴纸，删掉才像图标。
# 想恢复原样把它改成 True 再跑一次即可。
KEEP_DECOR = False


def drop_detached(keep):
    """只保留面积最大的连通块（碗+米饭+筷子+投影是一整块）。

    爱心、闪光这类悬浮装饰天然是独立连通块，一步就被摘掉；
    投影与碗脚相连，不会误删。
    """
    pts = set(keep)
    seen = set()
    comps = []
    for p in keep:
        if p in seen:
            continue
        stack = [p]
        seen.add(p)
        comp = []
        while stack:
            cx, cy = stack.pop()
            comp.append((cx, cy))
            for nx, ny in ((cx + 1, cy), (cx - 1, cy), (cx, cy + 1), (cx, cy - 1)):
                if (nx, ny) in pts and (nx, ny) not in seen:
                    seen.add((nx, ny))
                    stack.append((nx, ny))
        comps.append(comp)
    comps.sort(key=len, reverse=True)
    return comps[0]


def is_dark(px, x, y):
    r, g, b = px[x, y][:3]
    return r + g + b < 320


SATURATION = 1.18  # 源图整体偏灰粉，提一档饱和度，小尺寸下才不显脏


def saturate(r, g, b):
    """按 HSV 提饱和度、压一点明度：白米饭和深色描边几乎不动，粉色的碗和筷子更透。"""
    import colorsys

    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    s = min(1.0, s * SATURATION)
    v = min(1.0, v * 0.98)
    nr, ng, nb = colorsys.hsv_to_rgb(h, s, v)
    return round(nr * 255), round(ng * 255), round(nb * 255)


def find_frame(img):
    """从四边向内扫，找方框深色描边的外沿；返回 (left, top, right, bottom, stroke)。"""
    px = img.load()
    w, h = img.size
    cx, cy = w // 2, h // 2
    left = next(x for x in range(w) if is_dark(px, x, cy))
    right = next(x for x in range(w - 1, -1, -1) if is_dark(px, x, cy))
    top = next(y for y in range(h) if is_dark(px, cx, y))
    bottom = next(y for y in range(h - 1, -1, -1) if is_dark(px, cx, y))
    stroke = 0
    while left + stroke < w and is_dark(px, left + stroke, cy):
        stroke += 1
    return left, top, right, bottom, stroke


def find_radius(px, left, top, stroke):
    """外框圆角半径：在描边中线那一行上，第一个暗点就是直边的起点，它与左沿的距离即半径。"""
    y = top + stroke // 2
    x = left
    while x < left + 600 and not is_dark(px, x, y):
        x += 1
    return max(0, x - left)


def detect_bg(px, inner):
    """取方框内部出现最多的颜色当「背景色」。

    源图换过一版，框内底色从粉色变成了近白 #FDFBFD；脚本里若还写死旧色值，
    整块背景都会被判成主体，抠图直接失效（连视觉重心都算不出来）。
    """
    from collections import Counter

    counts = Counter()
    for x in range(inner[0], inner[2], 4):
        for y in range(inner[1], inner[3], 4):
            counts[px[x, y][:3]] += 1
    return counts.most_common(1)[0][0]


def cut_subject(img):
    """抠出圆角描边内部的主体，并返回「深色描边」的局部包围盒。

    先按背景色距离得到「非背景」像素，再从蒙版边缘做一次连通剔除：
    描边是一整圈、必然贴着蒙版边缘，主体永远在中间不与边缘相连，于是整圈描边被一次摘掉。
    比调内缩量可靠 —— 圆角处的描边比直边更厚，按像素卡边总会漏出几个黑点。

    返回的 ink_box 用于定位视觉重心：整块主体含碗底那块浅粉椭圆投影，投影偏大且靠下，
    拿它居中会把饭碗顶高——就是"图标没居中"的来源。
    """
    px = img.load()
    w, h = img.size
    left, top, right, bottom, stroke = find_frame(img)
    radius = find_radius(px, left, top, stroke)
    inset = stroke + 4
    inner = (left + inset, top + inset, right - inset, bottom - inset)
    inside = Image.new("L", (w, h), 0)
    ImageDraw.Draw(inside).rounded_rectangle(inner, radius=radius, fill=255)
    mask_px = inside.load()
    src_bg = detect_bg(px, inner)

    def is_subject(x, y):
        if mask_px[x, y] == 0:
            return False
        r, g, b = px[x, y][:3]
        return abs(r - src_bg[0]) + abs(g - src_bg[1]) + abs(b - src_bg[2]) > BG_TOLERANCE

    # 从贴着蒙版边缘的非背景像素出发，把整圈描边连同与它相连的像素标记为「要去掉」
    edge = 6
    stack = []
    for x in range(inner[0], inner[2]):
        for y in range(inner[1], inner[3]):
            if not is_subject(x, y):
                continue
            if (x < inner[0] + edge or x >= inner[2] - edge
                    or y < inner[1] + edge or y >= inner[3] - edge):
                stack.append((x, y))
    drop = set(stack)
    while stack:
        x, y = stack.pop()
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if (nx, ny) not in drop and is_subject(nx, ny):
                drop.add((nx, ny))
                stack.append((nx, ny))

    keep = [(x, y) for x in range(inner[0], inner[2]) for y in range(inner[1], inner[3])
            if is_subject(x, y) and (x, y) not in drop]
    if not keep:
        raise SystemExit("抠图失败：没剩主体，检查源图或背景色")
    if not KEEP_DECOR:
        keep = drop_detached(keep)
    pad = 6
    box = (
        max(0, min(p[0] for p in keep) - pad), max(0, min(p[1] for p in keep) - pad),
        min(w, max(p[0] for p in keep) + pad + 1), min(h, max(p[1] for p in keep) + pad + 1),
    )

    # 视觉重心：只取深色描边像素（描边 r+g+b<320，浅粉投影约 600+），投影不参与居中。
    ink = [(x, y) for x, y in keep if sum(px[x, y][:3]) < 320]
    if not ink:
        raise SystemExit("找不到深色描边，无法确定视觉重心")
    ink_box = (
        min(p[0] for p in ink) - box[0], min(p[1] for p in ink) - box[1],
        max(p[0] for p in ink) - box[0] + 1, max(p[1] for p in ink) - box[1] + 1,
    )

    subject = Image.new("RGBA", (box[2] - box[0], box[3] - box[1]), (0, 0, 0, 0))
    out = subject.load()
    for x, y in keep:
        if box[0] <= x < box[2] and box[1] <= y < box[3]:
            r, g, b = px[x, y][0], px[x, y][1], px[x, y][2]
            sr, sg, sb = saturate(r, g, b)
            out[x - box[0], y - box[1]] = (sr, sg, sb, 255)
    return subject, box, ink_box


def main():
    img = Image.open(SRC).convert("RGBA")
    subject, box, ink = cut_subject(img)
    subject.save(TRANSPARENT_OUT, "PNG", optimize=True)
    print(f"icons rebuilt: box={box} subject={subject.size} ink={ink}")

    def save(obj, rel_path):
        path = os.path.join(RES, rel_path)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        obj.save(path, "PNG", optimize=True)

    ink_cx = (ink[0] + ink[2]) / 2
    ink_cy = (ink[1] + ink[3]) / 2

    def centered(size, ratio, background):
        canvas = Image.new("RGBA", (size, size), background)
        target = int(size * ratio)
        # 按长边等比缩放：主体不是正方形（含碗下阴影），直接铺成正方形会把它压扁
        scale = target / max(subject.size)
        piece = subject.resize(
            (max(1, int(subject.width * scale)), max(1, int(subject.height * scale))), RESAMPLE,
        )
        # 用深色描边的重心对齐画布中心：整张主体含碗底投影，拿它居中会把饭碗顶高。
        x = round(size / 2 - ink_cx * scale)
        y = round(size / 2 - ink_cy * scale)
        x = max(0, min(size - piece.width, x))
        y = max(0, min(size - piece.height, y))
        canvas.paste(piece, (x, y), piece)
        return canvas

    for dpi, size in LEGACY.items():
        # 0.82：左右各留 9% 呼吸位。按 0.88 铺满时，圆角/圆形遮罩会把碗沿啃掉一圈。
        flat = centered(size, 0.82, BG)
        save(flat, f"mipmap-{dpi}\\ic_launcher.png")

        round_icon = flat.copy()
        mask = Image.new("L", (size, size), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, size - 1, size - 1), fill=255)
        round_icon.putalpha(mask)
        save(round_icon, f"mipmap-{dpi}\\ic_launcher_round.png")

    for dpi, size in ADAPTIVE.items():
        # 自适应图标安全区是中心 66/108：主体压到 63% 才在圆形/方形遮罩下都不被咬边
        save(centered(size, 0.63, (0, 0, 0, 0)), f"mipmap-{dpi}\\ic_launcher_foreground.png")

    save(centered(432, 288 / 432, (0, 0, 0, 0)), "drawable\\ic_splash_logo.png")


if __name__ == "__main__":
    main()
