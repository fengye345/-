# -*- coding: utf-8 -*-
"""Generate clean technical diagrams for the consolidated Travelog document (Pillow)."""
import os
import math
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "assets")
os.makedirs(ASSETS, exist_ok=True)

PAPER = (247, 244, 236)
WHITE = (255, 255, 255)
INK = (26, 31, 28)
INK2 = (62, 70, 66)
MUTED = (111, 118, 111)
JADE = (27, 102, 83)
JADE_L = (232, 239, 232)
GOLD = (216, 185, 111)
GOLD_L = (247, 240, 222)
LINE = (217, 211, 196)
CLAY = (188, 90, 55)

REG = r"C:\Windows\Fonts\msyh.ttc"
BOLD = r"C:\Windows\Fonts\msyhbd.ttc"
if not os.path.exists(REG):
    REG = r"C:\Windows\Fonts\simhei.ttf"
if not os.path.exists(BOLD):
    BOLD = REG


def font(size, bold=False):
    return ImageFont.truetype(BOLD if bold else REG, size)


def text(draw, xy, s, f, fill=INK, anchor="la", spacing=1.45):
    draw.multiline_text(xy, s, font=f, fill=fill, anchor=anchor, spacing=int(f.size * (spacing - 1)))


def box(draw, x, y, w, h, title, sub="", fc=WHITE, ec=LINE, tc=INK, ts=38, ss=30):
    draw.rounded_rectangle((x, y, x + w, y + h), radius=26, fill=fc, outline=ec, width=3)
    if sub:
        text(draw, (x + w / 2, y + h * 0.34), title, font(ts, True), tc, "mm")
        text(draw, (x + w / 2, y + h * 0.68), sub, font(ss), MUTED, "mm")
    else:
        text(draw, (x + w / 2, y + h / 2), title, font(ts, True), tc, "mm")


def arrow(draw, x1, y1, x2, y2, color=JADE, width=4, dashed=False):
    if dashed:
        # simple dashed line
        length = math.hypot(x2 - x1, y2 - y1)
        steps = max(2, int(length / 18))
        for i in range(0, steps, 2):
            a = i / steps
            b = min(1, (i + 1) / steps)
            draw.line((x1 + (x2 - x1) * a, y1 + (y2 - y1) * a,
                       x1 + (x2 - x1) * b, y1 + (y2 - y1) * b), fill=color, width=width)
    else:
        draw.line((x1, y1, x2, y2), fill=color, width=width)
    ang = math.atan2(y2 - y1, x2 - x1)
    size = 18
    pts = [(x2, y2),
           (x2 - size * math.cos(ang - 0.4), y2 - size * math.sin(ang - 0.4)),
           (x2 - size * math.cos(ang + 0.4), y2 - size * math.sin(ang + 0.4))]
    draw.polygon(pts, fill=color)


def architecture():
    W, H = 2400, 1260
    img = Image.new("RGB", (W, H), PAPER)
    d = ImageDraw.Draw(img)
    d.text((70, 45), "Travelog 当前实现架构", font=font(34, True), fill=MUTED)

    for x, t in [(340, "客户端"), (1180, "前端运行时"), (1970, "服务与数据")]:
        text(d, (x, 120), t, font(34, True), JADE, "mm")

    box(d, 60, 180, 520, 250, "Web PWA", "React 19 + TS\nVite · Router 7")
    box(d, 60, 470, 520, 245, "Android 壳", "Capacitor 7\nKotlin 插件")
    box(d, 60, 760, 520, 240, "页面", "地图 / 回忆 / 共享\n发现 / 我的", JADE_L, JADE)

    box(d, 820, 180, 620, 260, "状态与路由", "Zustand persist\nHashRouter")
    box(d, 820, 480, 620, 230, "数据适配层", "src/api\nmock → REST")
    box(d, 820, 750, 620, 210, "本地持久化", "localStorage v2\n登录态 / 选择", GOLD_L, GOLD)

    box(d, 1540, 170, 800, 300, "Spring Boot 3.4", "Java 21 · 80+ API\nJWT · 统一信封", ts=36)
    box(d, 1540, 510, 800, 230, "默认空数据", "内存 DataStore\n无用户历史", JADE_L, JADE)
    box(d, 1540, 780, 380, 180, "静态资源", "GeoJSON\n景区目录", ts=30)
    box(d, 1950, 780, 390, 180, "未来", "PostgreSQL\nOSS / AI", ts=30)

    arrow(d, 580, 305, 815, 305)
    arrow(d, 580, 592, 815, 595)
    arrow(d, 1440, 305, 1535, 305)
    arrow(d, 1440, 595, 1535, 595)
    arrow(d, 1440, 855, 1535, 650)
    text(d, (1482, 745), "持久化读取", font(26), MUTED, "mm")
    arrow(d, 1970, 510, 1970, 470, (168, 184, 174), 4, True)
    text(d, (1990, 488), "未来接入", font(26), MUTED, "lm")
    arrow(d, 1930, 870, 1948, 870, (168, 184, 174), 4, True)

    d.text((60, 1200), "实线：当前实现    虚线：演进方向（不参与当前验收）",
           font=font(27), fill=MUTED)
    out = os.path.join(ASSETS, "full-architecture.png")
    img.save(out)
    print("saved", out, img.size)


def onboarding():
    W, H = 2400, 1180
    img = Image.new("RGB", (W, H), PAPER)
    d = ImageDraw.Draw(img)
    d.text((60, 45), "注册与首次进入状态机", font=font(34, True), fill=MUTED)

    box(d, 50, 150, 340, 180, "欢迎", "手机号 + 验证码", ts=40, ss=28)
    box(d, 450, 150, 340, 180, "资料", "昵称 / 年龄 / 城市\n偏好 / 头像", ts=40, ss=28)
    box(d, 850, 150, 340, 180, "选城市", "已收录城市\n或「暂不选择」", ts=40, ss=28)
    box(d, 1250, 150, 340, 180, "点亮决定", "点亮 / 暂不点亮", ts=40, ss=28)
    box(d, 1650, 150, 680, 180, "相册选择", "上传预览 / 暂不上传", ts=40, ss=28)

    box(d, 1240, 460, 400, 180, "定位授权", "允许 / 暂不开启", GOLD_L, GOLD, ts=40, ss=28)
    box(d, 1720, 460, 360, 180, "首城卡片", "仅点亮时出现", JADE_L, JADE, ts=40, ss=28)
    box(d, 1240, 770, 400, 180, "进入地图", "空数据起步", JADE, JADE, (247, 242, 228), ts=40, ss=28)

    arrow(d, 392, 240, 446, 240)
    arrow(d, 792, 240, 846, 240)
    arrow(d, 1192, 240, 1246, 240)
    arrow(d, 1592, 240, 1646, 240)
    arrow(d, 1990, 335, 1540, 455)
    text(d, (1810, 375), "上传 / 跳过", font(26), MUTED, "mm")
    arrow(d, 850, 335, 1350, 455, CLAY, 4, True)
    text(d, (1030, 380), "暂不选择", font(26), CLAY, "mm")
    arrow(d, 1260, 335, 1400, 455, CLAY, 4, True)
    text(d, (1248, 395), "暂不点亮", font(26), CLAY, "mm")
    arrow(d, 1440, 645, 1440, 765)
    arrow(d, 1640, 550, 1715, 550)
    text(d, (1710, 512), "已点亮", font(26), MUTED, "rm")
    arrow(d, 1880, 645, 1600, 765)

    d.text((60, 450), "状态持久化", font=font(32, True), fill=JADE)
    text(d, (60, 495),
         "auth / profileComplete / city / light / album / onboarded\n写入 localStorage；中途关闭从对应步骤继续。",
         font(24), INK2, "la")
    d.text((60, 650), "关键约束", font=font(32, True), fill=CLAY)
    text(d, (60, 695),
         "没有选择城市 / 不点亮 / 不上传相册都不阻塞进入；\n新账号不产生任何历史记录，进入地图从 0 开始。",
         font(24), INK2, "la")
    d.text((1240, 1040), "所有分支最终都进入空数据地图", font=font(26), fill=MUTED)
    out = os.path.join(ASSETS, "full-onboarding.png")
    img.save(out)
    print("saved", out, img.size)


if __name__ == "__main__":
    architecture()
    onboarding()
