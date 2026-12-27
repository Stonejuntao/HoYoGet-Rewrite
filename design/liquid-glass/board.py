from PIL import Image, ImageDraw, ImageFont, ImageFilter
import pathlib
base = pathlib.Path(__file__).resolve().parent
W, H = 1990, 1660
img = Image.new("RGB", (W, H), "#060816")
# subtle background glows
glow = Image.new("RGB", (W, H), "#060816")
gd = ImageDraw.Draw(glow)
gd.ellipse((W*0.05, -300, W*0.45, 500), fill="#171048")
gd.ellipse((W*0.55, -200, W*1.0, 560), fill="#0a2a44")
gd.ellipse((W*0.35, 1200, W*0.8, 1900), fill="#2a0f35")
glow = glow.filter(ImageFilter.GaussianBlur(160))
img.paste(glow)

BOLD = "/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc"
MED = "/usr/share/fonts/opentype/noto/NotoSansCJK-Medium.ttc"
REG = "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc"
def F(path, size, idx=2): return ImageFont.truetype(path, size, index=idx)

d = ImageDraw.Draw(img)
# header
d.text((100, 62), "HoYoGet · Liquid Glass 视觉概念稿", font=F(BOLD, 58), fill="#F4F6FF")
d.text((102, 148), "iOS 26 风格液态玻璃  ·  仅重做视觉层，功能、文案与信息结构保持不变", font=F(REG, 26), fill="#A9B0D6")
d.line((100, 215, W-100, 215), fill="#252A52", width=2)

items = [
    ("concept_A_dark.png", "方案 A · 极夜流光", "深色液态玻璃 · 延续现有「极夜」主题"),
    ("concept_B_light.png", "方案 B · 晨雾虹光", "浅色液态玻璃 · 清透通透，白昼观感"),
    ("concept_C_sheet.png", "登录方式弹层", "液态玻璃 Bottom Sheet · 悬浮胶囊选项"),
]
scale = 0.70
pw, ph = 780, 1688
tw, th = int(pw*scale), int(ph*scale)
gap = (W - 200 - tw*3) // 2
x0, y0 = 100, 262
radius = 46
for i, (fn, title, sub) in enumerate(items):
    ph_img = Image.open(base/fn).convert("RGB").resize((tw, th), Image.LANCZOS)
    # rounded mask
    mask = Image.new("L", (tw, th), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, tw-1, th-1), radius=radius, fill=255)
    x = x0 + i*(tw+gap)
    # shadow
    sh = Image.new("RGBA", (tw+120, th+120), (0,0,0,0))
    ImageDraw.Draw(sh).rounded_rectangle((60, 70, 60+tw, 70+th), radius=radius, fill=(0, 0, 0, 170))
    sh = sh.filter(ImageFilter.GaussianBlur(34))
    img.paste(sh, (x-60, y0-50), sh)
    img.paste(ph_img, (x, y0), mask)
    # rim border
    d.rounded_rectangle((x, y0, x+tw-1, y0+th-1), radius=radius, outline="#3A3F72", width=2)
    d.text((x+6, y0+th+28), title, font=F(BOLD, 30), fill="#F2F4FF")
    d.text((x+6, y0+th+74), sub, font=F(REG, 21), fill="#9AA2CC")

# footer
fy = y0 + th + 150
d.line((100, fy, W-100, fy), fill="#252A52", width=2)
d.text((100, fy+26), "请审核方向：A 深色极夜 / B 浅色晨雾 / 弹层样式  —  确认后按所选风格落地到 Compose 实现（含设置页、ADB、云游戏等全部页面）", font=F(MED, 25), fill="#C9CFF2")

out = base/"HoYoGet_LiquidGlass_概念板.png"
img.save(out)
print(out, img.size)
