#!/usr/bin/env python3
"""Ежедневное обновление галереи ArtRaccoon из публичного Telegram-канала.

Что делает:
  1. Читает публичную ленту https://t.me/s/<канал> (без логина и токенов).
  2. Находит посты с картинками, которых ещё нет в arts.json.
  3. Скачивает картинки, делает img/full/*.jpg|webp и img/thumb/*.jpg|webp.
  4. Пересобирает галерею в index.html, счётчики, фильтры и rss.xml.

Запуск:  python3 scripts/update_gallery.py
Переменные окружения (необязательные):
  BACKFILL_PAGES  сколько страниц ленты читать назад (по ~20 постов), по умолчанию 1
  MAX_NEW         максимум новых картинок за один запуск, по умолчанию 30
  RENDER_ONLY=1   ничего не скачивать, только пересобрать страницу из arts.json

Пропустить пост навсегда: впишите его номер в scripts/skip.txt.
"""
import html
import io
import json
import os
import re
import sys
import time
import urllib.request

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CHANNEL = "ArtRaccoon"
SITE = "https://artraccoonis-jpg.github.io"
MIN_POST = 3081          # более старые посты уже отобраны вручную
MAX_SHOWN = 200          # сколько артов показывать на странице
UA = "Mozilla/5.0 (compatible; gallery-updater/1.0)"
CATS = [("new", "Новые"), ("neko", "Неко"), ("hw", "Ведьмы и Хеллоуин"), ("fantasy", "Фэнтези"),
        ("city", "Ночной город"), ("heroes", "Герои"), ("girls", "Аниме-девушки")]
CATN = dict(CATS)


def p(*a):
    return os.path.join(ROOT, *a)


def fetch(url, tries=3):
    for i in range(tries):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=40) as r:
                return r.read()
        except Exception as e:  # noqa: BLE001
            if i == tries - 1:
                raise
            print(f"  повтор {url[:60]}…: {e}")
            time.sleep(3 * (i + 1))


def parse_feed(page):
    """[(post_id, [photo_url, ...])], ссылка на более старую страницу."""
    posts = []
    for chunk in re.split(r'(?=<div class="tgme_widget_message_wrap)', page)[1:]:
        m = re.search(rf'data-post="{CHANNEL}/(\d+)"', chunk)
        if not m:
            continue
        photos = re.findall(r"tgme_widget_message_photo_wrap[^\"]*\"[^>]*?background-image:url\('([^']+)'\)", chunk)
        if photos:
            posts.append((int(m.group(1)), photos))
    prev = re.search(r'<link rel="prev" href="([^"]+)"', page)
    return posts, (("https://t.me" + prev.group(1)) if prev else None)


def plural(n):
    if n % 10 == 1 and n % 100 != 11:
        return "арт"
    if 2 <= n % 10 <= 4 and not 12 <= n % 100 <= 14:
        return "арта"
    return "артов"


def save_images(raw, base):
    im = Image.open(io.BytesIO(raw)).convert("RGB")
    w, h = im.size
    im.save(p("img", "full", base + ".jpg"), "JPEG", quality=92)
    im.save(p("img", "full", base + ".webp"), "WEBP", quality=85, method=6)
    th = im.copy()
    th.thumbnail((800, 800), Image.LANCZOS)
    th.save(p("img", "thumb", base + ".jpg"), "JPEG", quality=85)
    th.save(p("img", "thumb", base + ".webp"), "WEBP", quality=80, method=6)
    return w, h, th.size[0], th.size[1]


def collect(arts):
    known = {a["m"] for a in arts}
    skip = set()
    if os.path.exists(p("scripts", "skip.txt")):
        for line in open(p("scripts", "skip.txt"), encoding="utf-8"):
            line = line.split("#")[0].strip()
            if line.isdigit():
                skip.add(int(line))
    pages = int(os.environ.get("BACKFILL_PAGES", "1"))
    max_new = int(os.environ.get("MAX_NEW", "30"))
    url, found = f"https://t.me/s/{CHANNEL}", []
    for _ in range(pages):
        posts, url = parse_feed(fetch(url).decode("utf-8", "replace"))
        found += posts
        if not url or (posts and min(pid for pid, _ in posts) <= MIN_POST):
            break
    new = []
    for pid, photos in sorted(found, reverse=True):
        if pid <= MIN_POST or pid in known or pid in skip:
            continue
        for k, u in enumerate(photos):
            if len(new) >= max_new:
                break
            base = f"g{pid}_{k:02d}"
            try:
                w, h, tw, th = save_images(fetch(u), base)
            except Exception as e:  # noqa: BLE001
                print(f"  пропуск {base}: {e}")
                continue
            title = f"Арт {pid}" + (f" · {k + 1}" if len(photos) > 1 else "")
            new.append({"f": base + ".jpg", "c": "new", "t": title, "u": f"https://t.me/{CHANNEL}/{pid}",
                        "m": pid, "w": w, "h": h, "tw": tw, "th": th})
            print(f"  + {base} ({w}x{h})")
        known.add(pid)
    return new


def tile(i, a):
    b, t = a["f"][:-4], html.escape(a["t"])
    if a["tw"] < a["w"]:
        src = f'src="img/thumb/{b}.webp" srcset="img/thumb/{b}.webp {a["tw"]}w, img/full/{b}.webp {a["w"]}w" sizes="(max-width:640px) 50vw, 25vw"'
    else:
        src = f'src="img/thumb/{b}.webp"'
    return (f'<figure class="tile rv" data-cat="{a["c"]}" data-i="{i}"><img {src} width="{a["tw"]}" height="{a["th"]}" '
            f'alt="{t} — ArtRaccoon studio" loading="lazy" decoding="async"><figcaption><span>{t}</span>'
            f'<button class="fav" aria-label="В избранное">♡</button></figcaption></figure>')


def render(arts):
    s = open(p("index.html"), encoding="utf-8").read()
    gi = s.index('<div class="grid">\n') + len('<div class="grid">\n')
    ge = s.index("\n</div></section>", gi)
    # картинки, на которые страница ссылается вне галереи, всегда остаются
    outside = re.sub(r"const D=\[\[.*?\]\],N=", "", s[:gi] + s[ge:], flags=re.S)
    pinned = set(re.findall(r"g\d+_\d+(?=\.(?:jpg|webp))", outside))
    shown = arts[:MAX_SHOWN] + [a for a in arts[MAX_SHOWN:] if a["f"][:-4] in pinned]
    n = len(shown)

    s = s[:gi] + "\n".join(tile(i, a) for i, a in enumerate(shown)) + s[ge:]

    # самые свежие арты: лента «Свежие работы», фон первого экрана, превью для соцсетей
    reel = "".join(
        f'<figure class="rc" data-f="{a["f"]}"><div class="rc-im"><img src="img/full/{a["f"][:-4]}.webp" '
        f'width="{a["w"]}" height="{a["h"]}" alt="{html.escape(a["t"])} — ArtRaccoon studio" loading="lazy" decoding="async">'
        f'</div><figcaption><b>{k:02d}</b><span>{html.escape(a["t"])}<i>{html.escape(CATN.get(a["c"], ""))}</i></span>'
        f'</figcaption></figure>' for k, a in enumerate(shown[:8], 1))
    s, c = re.subn(r'<div class="reel-track">.*?</div><div class="reel-bar">',
                   lambda _: f'<div class="reel-track">{reel}</div><div class="reel-bar">', s, count=1, flags=re.S)
    assert c == 1, "не найдена лента"
    bg = "".join(f'<img src="img/thumb/{a["f"][:-4]}.webp" alt="">' for a in shown[:6])
    s, c = re.subn(r'<div class="bg">(?:<img [^>]*>)+</div>', lambda _: f'<div class="bg">{bg}</div>', s, count=1)
    assert c == 1, "не найден фон первого экрана"
    s = re.sub(r'(<meta property="og:image" content=")[^"]*(")',
               lambda m: f'{m.group(1)}{SITE}/img/full/{shown[0]["f"]}{m.group(2)}', s, count=1)
    d = json.dumps([[a["f"], a["c"], a["t"], a["u"]] for a in shown], ensure_ascii=False)
    nmap = json.dumps({k: v for k, v in CATS}, ensure_ascii=False)
    s, c = re.subn(r"const D=\[\[.*?\]\],N=\{[^}]*\}", lambda _: f"const D={d},N={nmap}", s, count=1, flags=re.S)
    assert c == 1, "не найден массив D"
    s = re.sub(r"\d+ арт(?:ов|а)?(?=[\s<\"])", f"{n} {plural(n)}", s)
    counts = {k: sum(a["c"] == k for a in shown) for k, _ in CATS}
    btns = f'<button class="on" data-f="all">Все <i>{n}</i></button>' + "".join(
        f'<button data-f="{k}">{v} <i>{counts[k]}</i></button>' for k, v in CATS if counts[k])
    btns += '<button data-f="fav">♥ Избранное <i id="favn">0</i></button>'
    s, c = re.subn(r'<div class="filters">.*?</div>', lambda _: f'<div class="filters">{btns}</div>', s, count=1, flags=re.S)
    assert c == 1, "не найдены фильтры"
    open(p("index.html"), "w", encoding="utf-8").write(s)

    items = []
    for a in shown[:60]:
        url = f'{SITE}/img/full/{a["f"]}'
        size = os.path.getsize(p("img", "full", a["f"])) if os.path.exists(p("img", "full", a["f"])) else 0
        t = html.escape(a["t"])
        items.append(f'<item><title>{t}</title><link>{a["u"]}</link><guid isPermaLink="false">{url}</guid>'
                     f'<category>{html.escape(CATN.get(a["c"], ""))}</category><description>&lt;img src="{url}" alt="{t}"&gt;</description>'
                     f'<enclosure url="{url}" type="image/jpeg" length="{size}"/></item>')
    rss = ('<?xml version="1.0" encoding="UTF-8"?>\n<rss version="2.0"><channel><title>ArtRaccoon Gallery</title>'
           f'<link>{SITE}/</link><description>SFW anime art by ArtRaccoon studio</description><language>ru</language>\n'
           + "\n".join(items) + "\n</channel></rss>\n")
    open(p("rss.xml"), "w", encoding="utf-8").write(rss)
    return n


def main():
    arts = json.load(open(p("arts.json"), encoding="utf-8"))
    new = [] if os.environ.get("RENDER_ONLY") else collect(arts)
    arts = sorted(new + arts, key=lambda a: (-a["m"], a["f"]))
    if new:
        open(p("arts.json"), "w", encoding="utf-8").write(json.dumps(arts, ensure_ascii=False))
    n = render(arts)
    print(f"Новых картинок: {len(new)}. На странице: {n}.")


if __name__ == "__main__":
    sys.exit(main())
