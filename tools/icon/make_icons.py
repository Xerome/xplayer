#!/usr/bin/env python3
"""XPlayer 图标切图管线（位图部分）。

自适应图标（API 26+）的前景/单色层是手写矢量，见：
    app/src/main/res/drawable/ic_launcher_foreground.xml
    app/src/main/res/drawable/ic_launcher_foreground_monochrome.xml
矢量层不需要栅格化，任何密度都清晰，所以本脚本不再生成 drawable-*/ic_launcher_foreground.png。
改图形时请同时改上面两个 vector 与 app/src/main/xplayer.svg。

本脚本负责其余必须为位图的产物：
    mipmap-{m,h,x,xx,xxx}dpi/ic_launcher.webp        旧版方形（API 24-25）
    mipmap-{m,h,x,xx,xxx}dpi/ic_launcher_round.webp  旧版圆形
    ic_launcher-playstore.png                        512 商店图

用法:
    python make_icons.py --master app/src/main/xplayer.png \
        --res app/src/main/res --app app/src/main --bg "#FFFFFF" --preview preview.png

母图要求: 任意尺寸 PNG、透明背景、内容居中；脚本按 alpha 包围盒自动对位。
"""
import argparse
import os
import sys

from PIL import Image, ImageDraw

LEGACY_SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
STORE_SIZE = 512

# 图形占图标边长的比例。对齐自适应图标的观感：矢量层图形宽 49.5/72 可见区 ≈ 69%，
# 旧版图标没有 108/72 的画布关系，用 0.68 让两者在桌面上大小一致。
CONTENT_RATIO = 0.68
# 方形图标的圆角半径（相对边长），贴近现代 launcher 的观感。
CORNER_RATIO = 0.18


def hex2rgb(h):
    h = h.strip().lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def load_content(path):
    """读母图并按 alpha 包围盒裁出图形本体。"""
    master = Image.open(path).convert("RGBA")
    bbox = master.getchannel("A").getbbox()
    if bbox is None:
        raise SystemExit("母图内容为空 (全透明), 无法处理")
    return master.crop(bbox)


def fit(content, box, ratio):
    """把图形等比缩放后居中放进 box x box 的透明画布。"""
    side = max(1, round(box * ratio))
    cw, ch = content.size
    scale = side / max(cw, ch)
    nw, nh = max(1, round(cw * scale)), max(1, round(ch * scale))
    scaled = content.resize((nw, nh), Image.LANCZOS)
    canvas = Image.new("RGBA", (box, box), (0, 0, 0, 0))
    canvas.paste(scaled, ((box - nw) // 2, (box - nh) // 2), scaled)
    return canvas


def legacy_square(content, bg, size):
    """旧版方形: 圆角白底 + 居中图形, 圆角外透明。"""
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    plate = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(plate).rounded_rectangle(
        (0, 0, size - 1, size - 1), radius=round(size * CORNER_RATIO), fill=bg + (255,)
    )
    out.alpha_composite(plate)
    glyph = fit(content, size, CONTENT_RATIO)
    out.alpha_composite(glyph)
    return out


def legacy_round(content, bg, size):
    """旧版圆形: 圆形白底 + 居中图形。"""
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    plate = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(plate).ellipse((0, 0, size - 1, size - 1), fill=bg + (255,))
    out.alpha_composite(plate)
    glyph = fit(content, size, CONTENT_RATIO)
    out.alpha_composite(glyph)
    return out


def store_icon(content, bg, size):
    """Play Store 要求不透明方图, 所以这里铺满背景、不加圆角。"""
    out = Image.new("RGBA", (size, size), bg + (255,))
    out.alpha_composite(fit(content, size, CONTENT_RATIO))
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--master", required=True, help="母图 PNG 路径")
    ap.add_argument("--res", required=True, help="app/src/main/res 目录")
    ap.add_argument("--app", required=True, help="app/src/main 目录 (放 playstore 图)")
    ap.add_argument("--bg", default="#FFFFFF", help="图标底色 (默认 #FFFFFF)")
    ap.add_argument("--preview", default=None, help="预览拼图输出路径")
    args = ap.parse_args()

    bg = hex2rgb(args.bg)
    content = load_content(args.master)
    print(f"母图内容: {content.size} -> 底色 {args.bg}, 图形占比 {CONTENT_RATIO}")

    for dens, size in LEGACY_SIZES.items():
        d = os.path.join(args.res, f"mipmap-{dens}")
        os.makedirs(d, exist_ok=True)
        legacy_square(content, bg, size).save(
            os.path.join(d, "ic_launcher.webp"), "WEBP", lossless=True, quality=100
        )
        legacy_round(content, bg, size).save(
            os.path.join(d, "ic_launcher_round.webp"), "WEBP", lossless=True, quality=100
        )

    store_icon(content, bg, STORE_SIZE).save(os.path.join(args.app, "ic_launcher-playstore.png"))
    print("完成: 旧版方/圆 5 密度 + 512 商店图 (自适应前景为矢量, 未在此生成)")

    if args.preview:
        cells = []
        for label, img in [
            ("square 192", legacy_square(content, bg, 300)),
            ("round 192", legacy_round(content, bg, 300)),
            ("small 48", legacy_square(content, bg, 48).resize((300, 300), Image.NEAREST)),
            ("adaptive 72dp", adaptive_preview(content, bg)),
        ]:
            cell = Image.new("RGBA", (300, 340), (235, 235, 240, 255))
            cell.alpha_composite(img.convert("RGBA"), (0, 0))
            ImageDraw.Draw(cell).text((8, 312), label, fill=(40, 40, 50, 255))
            cells.append(cell)
        sheet = Image.new("RGBA", (4 * 320 + 20, 360), (235, 235, 240, 255))
        for i, c in enumerate(cells):
            sheet.alpha_composite(c, (10 + i * 320, 10))
        sheet.convert("RGB").save(args.preview)
        print(f"预览: {args.preview}")


def adaptive_preview(content, bg, size=300):
    """模拟 72dp 可见区 + 圆形遮罩, 检查图形四角会不会被裁掉。

    矢量层把 48 单位图形放大 1.125 倍（图形本体宽 44 单位, 含描边）, 即 49.5dp,
    所以它在 72dp 可见区里占 49.5/72 ≈ 68.75%, 与旧版图标的 0.68 基本一致。
    """
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(canvas).ellipse((0, 0, size - 1, size - 1), fill=bg + (255,))
    canvas.alpha_composite(fit(content, size, 49.5 / 72))
    return canvas


if __name__ == "__main__":
    main()
