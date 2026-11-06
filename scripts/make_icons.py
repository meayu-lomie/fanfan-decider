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
BG = (253, 229, 241, 255)
LEGACY = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
ADAPTIVE = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
RESAMPLE = Image.Resampling.LANCZOS
# 与背景色的曼哈顿距离超过它才算主体：米饭 d≈42、碗身 d≈200 保留，柔光阴影 d≈13 丢掉。
BG_TOLERANCE = 24


def is_dark(px, x, y):
    r, g, b = px[x, y][:3]
    return r + g + b < 320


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


def cut_subject(img):
    """抠出圆角描边内部的主体。

    先按背景色距离得到「非背景」像素，再从蒙版边缘做一次连通剔除：
    描边是一整圈、必然贴着蒙版边缘，主体永远在中间不与边缘相连，于是整圈描边被一次摘掉。
    比调内缩量可靠 —— 圆角处的描边比直边更厚，按像素卡边总会漏出几个黑点。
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

    def is_subject(x, y):
        if mask_px[x, y] == 0:
            return False
        r, g, b = px[x, y][:3]
        return abs(r - BG[0]) + abs(g - BG[1]) + abs(b - BG[2]) > BG_TOLERANCE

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
    pad = 6
    box = (
        max(0, min(p[0] for p in keep) - pad), max(0, min(p[1] for p in keep) - pad),
        min(w, max(p[0] for p in keep) + pad + 1), min(h, max(p[1] for p in keep) + pad + 1),
    )

    subject = Image.new("RGBA", (box[2] - box[0], box[3] - box[1]), (0, 0, 0, 0))
    out = subject.load()
    for x, y in keep:
        if box[0] <= x < box[2] and box[1] <= y < box[3]:
            out[x - box[0], y - box[1]] = (px[x, y][0], px[x, y][1], px[x, y][2], 255)
    return subject, box


def main():
    img = Image.open(SRC).convert("RGBA")
    subject, box = cut_subject(img)
    subject.save(TRANSPARENT_OUT, "PNG", optimize=True)
    print(f"icons rebuilt: box={box} subject={subject.size}")

    def save(obj, rel_path):
        path = os.path.join(RES, rel_path)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        obj.save(path, "PNG", optimize=True)

    def centered(size, ratio, background):
        canvas = Image.new("RGBA", (size, size), background)
        target = int(size * ratio)
        # 按长边等比缩放：主体不是正方形（含碗下阴影），直接铺成正方形会把它压扁
        scale = target / max(subject.size)
        piece = subject.resize(
            (max(1, int(subject.width * scale)), max(1, int(subject.height * scale))), RESAMPLE,
        )
        canvas.paste(piece, ((size - piece.width) // 2, (size - piece.height) // 2), piece)
        return canvas

    for dpi, size in LEGACY.items():
        flat = centered(size, 0.86, BG)
        save(flat, f"mipmap-{dpi}\\ic_launcher.png")

        round_icon = flat.copy()
        mask = Image.new("L", (size, size), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, size - 1, size - 1), fill=255)
        round_icon.putalpha(mask)
        save(round_icon, f"mipmap-{dpi}\\ic_launcher_round.png")

    for dpi, size in ADAPTIVE.items():
        # 自适应图标安全区是中心 66/108，主体压到 62% 才不会被各家启动器的裁形咬到
        save(centered(size, 0.62, (0, 0, 0, 0)), f"mipmap-{dpi}\\ic_launcher_foreground.png")

    save(centered(432, 288 / 432, (0, 0, 0, 0)), "drawable\\ic_splash_logo.png")


if __name__ == "__main__":
    main()
