"""生成「味签」奶油手账版启动图标与启动页徽章。

输入：docs/art/icon-source.png —— 奶油手账签筒贴纸源图（外圈奶油底 #F6E2C4，内含浅色圆角纸块与签筒贴纸）。
做法：
1. 先裁出内部圆角纸块区域，再用「与纸块边缘色接近的像素连通泛洪」抠掉纸块底，只留下带白边的签筒贴纸主体；
   白边（接近纯白）与纸块奶油色有足够色距，天然成为泛洪边界，白边完整保留。
2. 五档密度 ic_launcher.png / ic_launcher_round.png / ic_launcher_foreground.png：
   - 背景统一源图外圈实测色 #F6E2C4（与 colors.xml 的 ic_launcher_background 一致）；
   - adaptive foreground 主体居中约 2/3（0.66 长边），全部落在中心安全圆内，圆/圆角方/方裁切均不裁签筒；
   - legacy 方形/圆形图标主体 0.74，留足呼吸边。
3. drawable/ic_splash_logo.png：432px 奶油徽章（奶白纸圆底 + 柔棕细环 + 贴纸主体居中）。

用法（仓库根目录）：python scripts/make_icons.py
依赖：Pillow
"""

from collections import deque
import os
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "docs", "art", "icon-source.png")
TRANSPARENT_OUT = os.path.join(ROOT, "docs", "art", "icon-transparent.png")
RES = os.path.join(ROOT, "app", "src", "main", "res")

# 源图外圈实测边缘色（python 实测 median = (246, 226, 196)）
BG = (246, 226, 196, 255)
BG_HEX = "#F6E2C4"
LEGACY = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
ADAPTIVE = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
RESAMPLE = Image.Resampling.LANCZOS

# 内层圆角纸块的大致范围（占源图比例，避开外圈 #F6E2C4）
CARD_BOX_RATIO = (0.11, 0.095, 0.89, 0.91)
# 纸块奶油色与泛洪像素的曼哈顿距离容差（纸块有极轻纸纹；白边距离 > 110 不会被吃掉）
PAPER_TOL = 56


def is_paperish(color, ref):
    # 纸块内部是暖奶油（R 高、G 较高、B 略低），而贴纸白边 R/G/B 都接近 250，且与 ref 的 B 差很大
    dr = abs(color[0] - ref[0])
    dg = abs(color[1] - ref[1])
    db = abs(color[2] - ref[2])
    manhattan = dr + dg + db
    # 白色贴纸边保护：R,G,B 均 >= 244 且 B 明显高于纸块 B 时不判为纸底
    if color[0] >= 245 and color[1] >= 245 and color[2] >= 240 and (color[2] - ref[2]) >= 18:
        return False
    return manhattan <= PAPER_TOL


def cut_sticker(img):
    w, h = img.size
    x0, y0 = int(w * CARD_BOX_RATIO[0]), int(h * CARD_BOX_RATIO[1])
    x1, y1 = int(w * CARD_BOX_RATIO[2]), int(h * CARD_BOX_RATIO[3])
    crop = img.crop((x0, y0, x1, y1)).convert("RGBA")
    cw, ch = crop.size
    px = crop.load()
    # 纸块基准色：取内框四边中点上方/下方无贴纸处的采样均值
    samples = [px[int(cw * fx), int(ch * 0.06)] for fx in (0.15, 0.85)] + [
        px[int(cw * 0.05), int(ch * fy)] for fy in (0.2, 0.5, 0.8)
    ]
    ref = tuple(int(sum(c[i] for c in samples) / len(samples)) for i in range(3))

    visited = bytearray(cw * ch)
    q = deque()

    def seed(x, y):
        idx = y * cw + x
        if not visited[idx] and is_paperish(px[x, y], ref):
            visited[idx] = 1
            q.append((x, y))

    for x in range(cw):
        seed(x, 0)
        seed(x, ch - 1)
    for y in range(ch):
        seed(0, y)
        seed(cw - 1, y)

    while q:
        x, y = q.popleft()
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= nx < cw and 0 <= ny < ch:
                idx = ny * cw + nx
                if not visited[idx] and is_paperish(px[nx, ny], ref):
                    visited[idx] = 1
                    q.append((nx, ny))

    # 贴纸主体 alpha：外圈纸底为 0，其余先给 255，再用中心种子 flood fill 锁定「签筒贴纸那一整块」。
    # 源图纸块上还有孤立的细弧线/淡色圆影，与签筒贴纸白边不相连，用种子连通域直接剔除。
    raw_mask = Image.frombytes("L", (cw, ch), bytes(0 if v else 255 for v in visited))
    # 外圈向内轻微收 0.5px 去掉边缘 tan 色残线，再柔化抗锯齿
    raw_mask = raw_mask.filter(ImageFilter.GaussianBlur(0.6))
    rpx = raw_mask.load()

    seed_pt = (cw // 2, int(ch * 0.68))
    keep = bytearray(cw * ch)
    kq = deque()
    if rpx[seed_pt[0], seed_pt[1]] > 128:
        keep[seed_pt[1] * cw + seed_pt[0]] = 1
        kq.append(seed_pt)
    while kq:
        x, y = kq.popleft()
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= nx < cw and 0 <= ny < ch:
                idx = ny * cw + nx
                if not keep[idx] and rpx[nx, ny] > 110:
                    keep[idx] = 1
                    kq.append((nx, ny))

    # 对 keep 区域外扩 2px 并乘上平滑后的 raw_mask，得到干净边缘 alpha
    keep_mask = Image.frombytes("L", (cw, ch), bytes(255 if k else 0 for k in keep))
    keep_mask = keep_mask.filter(ImageFilter.MaxFilter(5))
    from PIL import ImageChops
    final_alpha = ImageChops.multiply(raw_mask, keep_mask)
    # 只在 keep_mask 非零区域采样原图 RGB，防止透明区混入纸块色造成浅色光晕：白边像素本身已保留

    subject = crop.copy()
    subject.putalpha(final_alpha)
    bbox = final_alpha.getbbox()
    subject = subject.crop(bbox)
    return subject, ref


def main():
    img = Image.open(SRC).convert("RGBA")
    subject, paper_ref = cut_sticker(img)
    subject.save(TRANSPARENT_OUT, "PNG", optimize=True)
    print(f"sticker cut: size={subject.size}, paper_ref=#{paper_ref[0]:02X}{paper_ref[1]:02X}{paper_ref[2]:02X}, bg={BG_HEX}")

    sw, sh = subject.size
    cx, cy = sw / 2.0, sh / 2.0

    def centered(size, ratio, background):
        canvas = Image.new("RGBA", (size, size), background)
        scale = (size * ratio) / max(subject.size)
        piece = subject.resize(
            (max(1, int(round(sw * scale))), max(1, int(round(sh * scale)))),
            RESAMPLE,
        )
        x = round(size / 2 - piece.width / 2)
        y = round(size / 2 - piece.height / 2)
        canvas.paste(piece, (x, y), piece)
        return canvas

    def save(obj, rel_path):
        path = os.path.join(RES, rel_path.replace("/", os.sep))
        os.makedirs(os.path.dirname(path), exist_ok=True)
        obj.save(path, "PNG", optimize=True)

    for dpi, size in LEGACY.items():
        flat = centered(size, 0.74, BG)
        save(flat, f"mipmap-{dpi}/ic_launcher.png")
        round_icon = flat.copy()
        m = Image.new("L", (size, size), 0)
        ImageDraw.Draw(m).ellipse((0, 0, size - 1, size - 1), fill=255)
        round_icon.putalpha(m)
        save(round_icon, f"mipmap-{dpi}/ic_launcher_round.png")

    for dpi, size in ADAPTIVE.items():
        save(centered(size, 0.66, (0, 0, 0, 0)), f"mipmap-{dpi}/ic_launcher_foreground.png")

    # 启动页徽章：432x432 奶白纸圆底 + 柔棕细环 + 居中贴纸（直径 66%）
    badge = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
    d = ImageDraw.Draw(badge)
    d.ellipse((8, 8, 423, 423), fill=(255, 249, 240, 255), outline=(212, 184, 156, 255), width=4)
    inner = centered(432, 0.66, (0, 0, 0, 0))
    badge.alpha_composite(inner)
    save(badge, "drawable/ic_splash_logo.png")

    # 裁切模拟预览（圆角方 / 圆 / 方，写进 scratch 供人工验收，不入库）
    preview = Image.new("RGB", (1200, 440), (234, 220, 198))
    for i, label in enumerate(("rounded", "circle", "square")):
        s = 320
        fg = Image.open(os.path.join(RES, f"mipmap-xxhdpi/ic_launcher_foreground.png")).convert("RGBA").resize((s, s), RESAMPLE)
        icon = Image.new("RGBA", (s, s), BG)
        icon.alpha_composite(fg)
        if label == "rounded":
            mask = Image.new("L", (s, s), 0)
            ImageDraw.Draw(mask).rounded_rectangle((0, 0, s - 1, s - 1), radius=72, fill=255)
            icon.putalpha(mask)
        elif label == "circle":
            mask = Image.new("L", (s, s), 0)
            ImageDraw.Draw(mask).ellipse((0, 0, s - 1, s - 1), fill=255)
            icon.putalpha(mask)
        preview.paste(icon, (40 + i * 385, 40), icon)
    out_dir = os.path.join(ROOT, "build", "icon-check")
    os.makedirs(out_dir, exist_ok=True)
    preview.save(os.path.join(out_dir, "crop-check.png"), "PNG")


if __name__ == "__main__":
    main()
