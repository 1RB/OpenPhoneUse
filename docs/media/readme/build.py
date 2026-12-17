#!/usr/bin/env python3
"""Draws the README illustrations (hero, four cards, download button) in 4 languages, light and dark.

    python3 docs/media/readme/build.py            # all images
    python3 docs/media/readme/build.py hero-en    # names starting with hero-en

Needs Google Chrome (set CHROME to its path if it is elsewhere) the Pretendard font and cwebp.
These are illustrations, not screenshots. Real captures of the app go next to them as app-*.
Colours and fonts live in THEMES and FONTS, the words in TEXT. The character matches ui/theme/Buddy.kt.
"""
import html, os, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

OUT = Path(__file__).resolve().parent
CHROME = os.environ.get("CHROME", "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome")

# Colours follow the app's theme (ui/theme/Theme.kt). Blue is only for the agent and what it did.
THEMES = {
    "light": dict(bg="linear-gradient(155deg,#CFE0FF 0%,#EEF1FA 52%,#FFE9DC 100%)", ink="#0F1216", card="#FFFFFF", line="transparent",
                  shadow="0 14px 34px rgba(38,58,120,.13)", blue="#3D5CFF", bubble="#3555F5", pay="#0B7350", button="#111419", on_button="#FFFFFF"),
    "dark": dict(bg="radial-gradient(120% 120% at 12% 0%,#26305C 0%,#17191E 58%,#2A211F 100%)", ink="#F4F5F7", card="#22252C", line="#363B45",
                 shadow="none", blue="#6E88FF", bubble="#4159F0", pay="#1B8A63", button="#F4F5F7", on_button="#0B0C0F"),
}
FONTS = {
    "en": "'Pretendard'", "ko": "'Pretendard'",
    "ja": "'Pretendard JP','Hiragino Sans'", "zh": "'Hiragino Sans GB','PingFang SC'",
}

TEXT = {
    "en": dict(
        hero=["Say it.", "Your phone does it."], say="Set me up for bed",
        apps=["Works in the apps", "you already have"], ask=["Asks you", "before it pays"],
        models=["Use the AI", "you choose"], open=["Open source.", "No server of ours."], download="Download for Android"),
    "ko": dict(
        hero=["말만 하세요.", "폰이 알아서 해요."], say="자기 전 세팅해 줘",
        apps=["쓰던 앱", "그대로"], ask=["결제 전엔", "꼭 물어봐요"],
        models=["AI는", "내가 골라요"], open=["소스는 공개,", "우리 서버는 없음"], download="안드로이드용 내려받기"),
    "ja": dict(
        hero=["話すだけで、", "スマホがやってくれる。"], say="寝る準備をして",
        apps=["いつものアプリの", "ままで"], ask=["支払いの前に", "必ず確認"],
        models=["AI は", "自分で選べる"], open=["コードは公開、", "サーバーはなし"], download="Android 版をダウンロード"),
    "zh": dict(
        hero=["说一声，", "手机替你办。"], say="帮我准备睡觉",
        apps=["就用你手机里", "的应用"], ask=["付款之前，", "一定先问你"],
        models=["用哪个 AI，", "由你选"], open=["代码公开，", "没有我们的服务器"], download="下载 Android 版"),
}

# 24x24 line icons, drawn for this file.
ICONS = {
    "moon": '<path d="M20 14.2A8.3 8.3 0 1 1 9.8 4a6.6 6.6 0 0 0 10.2 10.2Z"/>',
    "quiet": '<circle cx="12" cy="12" r="8.4"/><path d="M8 12h8"/>',
    "sun": '<circle cx="12" cy="12" r="3.8"/><path d="M12 3v1.8M12 19.2V21M3 12h1.8M19.2 12H21M5.6 5.6l1.3 1.3M17.1 17.1l1.3 1.3M18.4 5.6l-1.3 1.3M6.9 17.1l-1.3 1.3"/>',
    "alarm": '<circle cx="12" cy="13" r="7.2"/><path d="M12 9.2V13l2.6 1.8M4.2 6.6 7 4.2M19.8 6.6 17 4.2"/>',
    "pin": '<path d="M12 21s6.8-6 6.8-11.2A6.8 6.8 0 0 0 5.2 9.8C5.2 15 12 21 12 21Z"/><circle cx="12" cy="9.8" r="2.3"/>',
    "play": '<path d="M8 5.4v13.2L18.8 12Z"/>',
    "cart": '<path d="M3.4 4.6h2.4l2.2 10h9.4l2-7.2H6.6"/><circle cx="9.2" cy="18.8" r="1.1"/><circle cx="16.4" cy="18.8" r="1.1"/>',
    "chat": '<path d="M4 5.4h16v11H11l-4.4 3.4v-3.4H4Z"/>',
    "camera": '<path d="M4 7.6h3.6L9.2 5h5.6l1.6 2.6H20v11H4Z"/><circle cx="12" cy="12.9" r="3.3"/>',
    "note": '<path d="M9.2 17.4V6l9-1.8v11.2"/><circle cx="6.9" cy="17.4" r="2.3"/><circle cx="15.9" cy="15.4" r="2.3"/>',
    "bell": '<path d="M6 16.6V11a6 6 0 0 1 12 0v5.6l1.4 1.2H4.6ZM10.2 20.4h3.6"/>',
    "mail": '<path d="M3.6 6h16.8v12H3.6Zm0 .6L12 13l8.4-6.4"/>',
    "down": '<path d="M12 4v11.4M7 10.8l5 5 5-5M5 20h14"/>',
    "check": '<path d="m5.4 12.6 4.2 4.2 9-9.4"/>',
}


def icon(name, size, color="#fff", width=1.9):
    return (f'<svg viewBox="0 0 24 24" width="{size}" height="{size}" fill="none" stroke="{color}" '
            f'stroke-width="{width}" stroke-linecap="round" stroke-linejoin="round">{ICONS[name]}</svg>')


def buddy(mood, x, y, s, look=(0, 0), tilt=0):
    """The app's character, with the proportions of drawBuddy in ui/theme/Buddy.kt."""
    w, h = s * .80, s * .94
    left, top, r = (s - w) / 2, (s - h) / 2, w * .40
    fx, fy, fw, fh = left + w * .125, top + h * .17, w * .75, h * .56
    cx, cy = fx + fw / 2 + look[0] * fw * .085, fy + fh / 2 + look[1] * fh * .13
    gap, ew, eh = fw * .215, fw * .165, fh * .46
    body = f'x="{left}" y="{top}" width="{w}" height="{h}" rx="{r}"'
    eyes = ""
    for side in (-1, 1):
        ex = cx + side * gap
        if mood == "happy":
            eyes += (f'<path d="M{ex - ew * .85} {cy + eh * .2}Q{ex} {cy - eh * .62} {ex + ew * .85} {cy + eh * .2}" fill="none" '
                     f'stroke="#fff" stroke-width="{ew * .62}" stroke-linecap="round"/>')
        else:
            pw, ph = (ew * 1.08, eh * 1.12) if mood == "asking" else (ew, eh * (.82 if mood == "working" else 1))
            eyes += f'<rect x="{ex - pw / 2}" y="{cy - ph / 2}" width="{pw}" height="{ph}" rx="{pw / 2}" fill="#fff"/>'
    return (f'<svg class="buddy" style="left:{x}px;top:{y}px" width="{s}" height="{s}" viewBox="0 0 {s} {s}"><defs>'
            f'<linearGradient id="b" gradientUnits="userSpaceOnUse" x1="{left}" y1="{top}" x2="{left + w * .85}" y2="{top + h}">'
            f'<stop offset="0" stop-color="#9CC4FF"/><stop offset=".5" stop-color="#4F74FF"/><stop offset="1" stop-color="#2B3FE0"/></linearGradient>'
            f'<radialGradient id="w"><stop offset="0" stop-color="#FFB38A" stop-opacity=".9"/><stop offset="1" stop-color="#FFB38A" stop-opacity="0"/></radialGradient>'
            f'<radialGradient id="l"><stop offset="0" stop-color="#fff" stop-opacity=".75"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></radialGradient>'
            f'<linearGradient id="f" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0E1230"/><stop offset="1" stop-color="#1B2358"/></linearGradient>'
            f'<clipPath id="bodyclip"><rect {body}/></clipPath></defs><g transform="rotate({tilt} {s / 2} {s * .62})">'
            f'<rect x="{left + w - s * .02}" y="{top + h * .34}" width="{s * .055}" height="{h * .19}" rx="{s * .0275}" fill="#2436BE"/>'
            f'<rect {body} fill="url(#b)"/><g clip-path="url(#bodyclip)">'
            f'<circle cx="{left + w * .86}" cy="{top + h * 1.02}" r="{w * .62}" fill="url(#w)"/>'
            f'<circle cx="{left + w * .24}" cy="{top + h * .07}" r="{w * .44}" fill="url(#l)"/></g>'
            f'<rect x="{fx}" y="{fy}" width="{fw}" height="{fh}" rx="{w * .27}" fill="url(#f)"/>{eyes}</g></svg>')


def tile(name, x, y, size, done=False):
    badge = ""
    if done:
        b = size * .34
        badge = f'<i class="badge" style="width:{b}px;height:{b}px">{icon("check", b * .66, "#fff", 3)}</i>'
    return (f'<div class="tile" style="left:{x}px;top:{y}px;width:{size}px;height:{size}px;border-radius:{size * .29}px">'
            f'{icon(name, size * .5, "var(--ink)")}{badge}</div>')


def lines(rows, size, cls="h"):
    return f'<div class="{cls}" style="font-size:{size}px">' + "<br>".join(html.escape(r) for r in rows) + "</div>"


def hero(t, lang):
    size = {"en": 150, "ko": 154, "ja": 128, "zh": 158}[lang]
    tiles = "".join(tile(n, 1070 + i % 2 * 222, 500 + i // 2 * 222, 190, True) for i, n in enumerate(["moon", "quiet", "sun", "alarm"]))
    return (1600, 1000, lines(t["hero"], size, "h mid") + f'<div class="say"><span>{html.escape(t["say"])}</span></div>'
            + buddy("happy", 572, 478, 456, tilt=-3) + tiles)


def apps(t, lang):
    names = ["chat", "pin", "play", "cart", "camera", "mail", None, "note", "bell", "alarm"]
    tiles = "".join(tile(n, -56 + (i % 5) * 186, 262 + (i // 5) * 186, 156) for i, n in enumerate(names) if n)
    return 800, 600, lines(t["apps"], 66, "h left") + tiles + buddy("working", 104, 420, 208, (.4, .7), 3)


def ask(t, lang):
    return (800, 600, lines(t["ask"], 66, "h left") + '<div class="pay"><i></i><b></b></div>'
            + buddy("asking", 430, 250, 320, (-.5, -.12), 7))


def models(t, lang):
    pills = [("ChatGPT", 34, 300), ("Claude", 66, 446), ("Gemini", 530, 318), ("Grok", 552, 460)]
    return 800, 600, lines(t["models"], 66, "h left") + buddy("thinking", 300, 290, 220, (.3, -.75)) + "".join(
        f'<div class="pill" style="left:{x}px;top:{y}px">{n}</div>' for n, x, y in pills)


def open_(t, lang):
    return 800, 600, lines(t["open"], 66, "h left") + '<div class="brace"><em>{</em><em>}</em></div>' + buddy("happy", 275, 272, 250, tilt=3)


def download(t, lang):
    w = {"en": 560, "ko": 560, "ja": 640, "zh": 470}[lang]
    return w, 112, f'<div class="btn">{icon("down", 46, "var(--on_button)", 2.4)}<span>{html.escape(t["download"])}</span></div>'


CSS = """
*{margin:0;box-sizing:border-box}html,body{background:transparent;overflow:hidden}
#c{position:relative;overflow:hidden;background:var(--bg);color:var(--ink)}
.h{position:absolute;font-weight:700;letter-spacing:-.035em;line-height:1.14;white-space:nowrap}
.ja,.zh{font-feature-settings:"palt"}.ja .h,.zh .h{letter-spacing:-.01em}
.mid{left:0;right:0;top:72px;text-align:center}.left{left:54px;top:46px}
.say{position:absolute;right:1034px;top:604px}
.say span{display:block;background:var(--bubble);color:#fff;font-size:54px;font-weight:600;padding:28px 44px 32px;border-radius:56px 56px 18px 56px;letter-spacing:-.025em;white-space:nowrap}
.buddy{position:absolute;overflow:visible}
.tile,.badge{position:absolute;display:flex;align-items:center;justify-content:center}
.tile,.pill{background:var(--card);box-shadow:var(--shadow),inset 0 0 0 2px var(--line)}
.badge{right:-14px;top:-14px;background:var(--blue);border-radius:50%}
.pay{position:absolute;left:70px;top:296px;width:430px;height:268px;border-radius:38px;background:var(--pay);transform:rotate(-6deg)}
.pay i{position:absolute;left:42px;top:52px;width:78px;height:58px;border-radius:14px;background:#fff;opacity:.9}
.pay b{position:absolute;left:42px;bottom:50px;width:210px;height:18px;border-radius:9px;background:#fff;opacity:.75}
.pill{position:absolute;font-size:50px;font-weight:600;letter-spacing:-.03em;padding:18px 38px 22px;border-radius:60px}
.brace em{position:absolute;top:262px;font:700 250px/1 'Pretendard';color:var(--ink)}.brace em:first-child{left:132px}.brace em:last-child{right:132px}
.btn{width:100%;height:112px;background:var(--button);color:var(--on_button);border-radius:56px;display:flex;align-items:center;justify-content:center;gap:18px;font-size:42px;font-weight:600;letter-spacing:-.02em;white-space:nowrap}
"""
DRAW = dict(hero=hero, apps=apps, ask=ask, models=models, open=open_, download=download)
RADIUS = dict(hero=64, download=56)


def render(job):
    kind, lang, theme = job
    w, h, body = DRAW[kind](TEXT[lang], lang)
    css_vars = ";".join(f"--{k}:{v}" for k, v in THEMES[theme].items())
    page = (f'<!doctype html><html lang="{"zh-CN" if lang == "zh" else lang}"><meta charset="utf-8"><style>{CSS}</style>'
            f'<body style="{css_vars};font-family:{FONTS[lang]},sans-serif"><div id="c" class="{lang}" '
            f'style="width:{w}px;height:{h}px;border-radius:{RADIUS.get(kind, 44)}px">{body}</div></body></html>')
    out = OUT / f"{kind}-{lang}-{theme}.webp"
    with tempfile.TemporaryDirectory() as tmp:
        src, png = Path(tmp) / "page.html", Path(tmp) / "page.png"
        src.write_text(page, encoding="utf-8")
        subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", f"--user-data-dir={tmp}/profile",
                        "--default-background-color=00000000", f"--window-size={w},{h}", f"--screenshot={png}", src.as_uri()],
                       check=True, capture_output=True, timeout=90)
        subprocess.run(["cwebp", "-quiet", "-q", "90", "-sharp_yuv", str(png), "-o", str(out)], check=True)
    return out.name


if __name__ == "__main__":
    jobs = [(k, l, m) for k in DRAW for l in TEXT for m in THEMES]
    if len(sys.argv) > 1:
        jobs = [j for j in jobs if any("-".join(j).startswith(a) for a in sys.argv[1:])]
    with ThreadPoolExecutor(4) as pool:
        for name in pool.map(render, jobs):
            print(name)
