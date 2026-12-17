#!/usr/bin/env python3
"""Draws the README illustrations (hero, four cards, download button) in 4 languages, light and dark.

    python3 docs/media/readme/build.py            # all images
    python3 docs/media/readme/build.py hero-en    # names starting with hero-en

Needs Google Chrome (set CHROME to its path if it is elsewhere) and the Pretendard font.
These are illustrations, not screenshots. Real captures of the app go next to them as app-*.png.
Colours and fonts live in THEMES and FONTS; the words live in TEXT.
"""
import html, os, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

OUT = Path(__file__).resolve().parent
CHROME = os.environ.get("CHROME", "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome")

THEMES = {
    "light": dict(bg="#F4F1EA", ink="#15161A", sub="#5C5D63", card="#FFFFFF", line="#CFCABD", button="#15161A", on_button="#FFFFFF"),
    "dark": dict(bg="#1D1E23", ink="#F7F5F0", sub="#B4B4BB", card="#2C2E35", line="#4A4C55", button="#F7F5F0", on_button="#15161A"),
}
BLUE, GREEN, YELLOW, CORAL, VIOLET = "#2F6BFF", "#16A36B", "#FFC02E", "#FF6A55", "#8B62F5"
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
        hero=["说一声，", "手机替你办。"], say="我要睡了，帮我设置好",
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


def tile(name, x, y, size, color, turn=0, done=False):
    ink = "#15161A" if color == YELLOW else "#fff"
    badge = ""
    if done:
        b = size * .34
        badge = (f'<i class="badge" style="width:{b}px;height:{b}px;right:{-b * .3}px;top:{-b * .3}px">'
                 + icon("check", b * .66, "var(--bg)", 3) + "</i>")
    return (f'<div class="tile" style="left:{x}px;top:{y}px;width:{size}px;height:{size}px;border-radius:{size * .29}px;'
            f'background:{color};transform:rotate({turn}deg)">{icon(name, size * .56, ink)}{badge}</div>')


def lines(rows, size, cls="h"):
    return f'<div class="{cls}" style="font-size:{size}px">' + "<br>".join(html.escape(r) for r in rows) + "</div>"


def hero(t, lang):
    size = {"en": 150, "ko": 154, "ja": 128, "zh": 158}[lang]
    xs, ys = [168, 494, 846, 1172], [652, 704, 704, 652]
    paths = "".join(f'<path d="M800 520 C800 600 {x + 130} 560 {x + 130} {y + 60}"/>'
                    for x, y in zip(xs, ys))
    tiles = "".join(tile(n, x, y, 260, c, r, True) for n, x, y, c, r in
                    zip(["moon", "quiet", "sun", "alarm"], xs, ys, [VIOLET, CORAL, YELLOW, BLUE], [-7, 4, -4, 7]))
    return (1600, 1000, lines(t["hero"], size, "h mid") +
            f'<svg class="lines" width="1600" height="1000">{paths}</svg>'
            f'<div class="say"><span>{html.escape(t["say"])}</span></div>{tiles}')


def apps(t, lang):
    grid = [("chat", GREEN), ("pin", CORAL), ("play", BLUE), ("cart", YELLOW), ("camera", VIOLET),
            ("mail", BLUE), ("note", VIOLET), ("bell", GREEN), ("alarm", CORAL), ("chat", YELLOW)]
    tiles = "".join(tile(n, -62 + (i % 5) * 190 + (i // 5) * 26, 292 + (i // 5) * 190, 160, c, 0) for i, (n, c) in enumerate(grid))
    return 800, 600, lines(t["apps"], 66, "h left") + f'<div style="position:absolute;inset:0;transform:rotate(-5deg)">{tiles}</div>'


def ask(t, lang):
    card = (f'<div class="pay"><i></i><b></b></div><div class="hand">?</div>')
    return 800, 600, lines(t["ask"], 66, "h left") + card


def models(t, lang):
    pills = [("ChatGPT", GREEN, 70, 300, -4), ("Claude", CORAL, 420, 284, 5), ("Gemini", BLUE, 116, 446, 3), ("Grok", "var(--ink)", 466, 440, -5)]
    return 800, 600, lines(t["models"], 66, "h left") + "".join(
        f'<div class="pill" style="left:{x}px;top:{y}px;background:{c};color:{"var(--bg)" if "ink" in c else "#fff"};transform:rotate({r}deg)">{n}</div>' for n, c, x, y, r in pills)


def open_(t, lang):
    return 800, 600, lines(t["open"], 66, "h left") + '<div class="brace"><em>{</em><u></u><u></u><u></u><em>}</em></div>'


def download(t, lang):
    w = {"en": 560, "ko": 560, "ja": 640, "zh": 470}[lang]
    return w, 112, f'<div class="btn">{icon("down", 46, "var(--on_button)", 2.4)}<span>{html.escape(t["download"])}</span></div>'


CSS = """
*{margin:0;box-sizing:border-box}html,body{background:transparent;overflow:hidden}
#c{position:relative;overflow:hidden;background:var(--bg);color:var(--ink)}
.h{position:absolute;font-weight:800;letter-spacing:-.035em;line-height:1.12;white-space:nowrap}
.ja,.zh{font-feature-settings:"palt"}.ja .h,.zh .h{letter-spacing:-.01em}
.mid{left:0;right:0;top:72px;text-align:center}.left{left:54px;top:48px}
.say{position:absolute;left:0;right:0;top:456px;text-align:center}
.say span{display:inline-block;background:var(--ink);color:var(--bg);font-size:54px;font-weight:700;padding:22px 52px 24px;border-radius:60px;letter-spacing:-.02em}
.lines{position:absolute;left:0;top:0;fill:none;stroke:var(--line);stroke-width:7;stroke-linecap:round}
.tile,.badge,.hand{position:absolute;display:flex;align-items:center;justify-content:center}
.badge{background:var(--ink);border-radius:50%;box-shadow:0 0 0 9px var(--bg)}
.pay{position:absolute;left:96px;top:284px;width:470px;height:290px;border-radius:38px;background:#2F6BFF;transform:rotate(-7deg)}
.pay i{position:absolute;left:44px;top:56px;width:84px;height:62px;border-radius:14px;background:#FFC02E}
.pay b{position:absolute;left:44px;bottom:54px;width:250px;height:20px;border-radius:10px;background:#fff;opacity:.85;box-shadow:0 -38px 0 -0px rgba(255,255,255,.4)}
.hand{left:486px;top:306px;width:224px;height:224px;border-radius:50%;background:#FF6A55;color:#fff;font-size:156px;font-weight:800;box-shadow:0 0 0 16px var(--bg)}
.pill{position:absolute;font-size:62px;font-weight:700;letter-spacing:-.03em;padding:20px 44px 24px;border-radius:70px}
.brace{position:absolute;left:0;right:0;top:262px;display:flex;align-items:center;justify-content:center;gap:30px}
.brace em{font:800 270px/1 'Pretendard';color:#8B62F5}.brace u{width:56px;height:56px;border-radius:50%;background:#16A36B}
.brace u:nth-of-type(2){background:#FFC02E}.brace u:nth-of-type(3){background:#FF6A55}
.btn{width:100%;height:112px;background:var(--button);color:var(--on_button);border-radius:56px;display:flex;align-items:center;justify-content:center;gap:18px;font-size:42px;font-weight:700;letter-spacing:-.02em;white-space:nowrap}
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
    out = OUT / f"{kind}-{lang}-{theme}.png"
    with tempfile.TemporaryDirectory() as tmp:
        src = Path(tmp) / "page.html"
        src.write_text(page, encoding="utf-8")
        subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", f"--user-data-dir={tmp}/profile",
                        "--default-background-color=00000000", f"--window-size={w},{h}", f"--screenshot={out}", src.as_uri()],
                       check=True, capture_output=True, timeout=90)
    return out.name


if __name__ == "__main__":
    jobs = [(k, l, m) for k in DRAW for l in TEXT for m in THEMES]
    if len(sys.argv) > 1:
        jobs = [j for j in jobs if any("-".join(j).startswith(a) for a in sys.argv[1:])]
    with ThreadPoolExecutor(4) as pool:
        for name in pool.map(render, jobs):
            print(name)
