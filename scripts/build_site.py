"""Build the KickyBean GitHub Pages site from PRIVACY.md and TERMS.md.

The Markdown files at the repository root are the only source: edit those, and the
"Pages" workflow republishes https://thanikaiking.github.io/kickybean/ on push to main.

    pip install markdown
    python scripts/build_site.py          # writes _site/ (gitignored)
"""

import html
import pathlib
import re
import shutil

import markdown

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "_site"
BASE = "https://thanikaiking.github.io/kickybean"
REPO = "https://github.com/ThanikaiKing/kickybean"

# Colours from design/tokens.css. Chillax may not be redistributed, so the site uses system fonts.
CSS = """
:root { color-scheme: light; --paper: oklch(97% 0.012 95); --paper-2: oklch(94.5% 0.018 95);
  --ink: oklch(20% 0.014 255); --ink-2: oklch(29% 0.014 255); --muted: oklch(47% 0.014 255);
  --rule: oklch(87% 0.016 95); --accent: oklch(87% 0.175 96); --link: oklch(50% 0.17 250);
  --card: oklch(98.8% 0.007 95); }
* { box-sizing: border-box; }
html { -webkit-text-size-adjust: 100%; }
body { margin: 0; background: var(--paper); color: var(--ink-2);
  font: 1.0625rem/1.65 ui-rounded, "SF Pro Rounded", system-ui, -apple-system, "Segoe UI", Roboto, sans-serif; }
a { color: var(--link); text-underline-offset: 0.15em; }
a:focus-visible { outline: 3px solid var(--link); outline-offset: 2px; border-radius: 4px; }
.top { border-bottom: 1px solid var(--rule); }
.top div, main, footer { max-width: 44rem; margin: 0 auto; padding: 0 1.25rem; }
.top div { display: flex; gap: 1.25rem; align-items: center; min-height: 3.75rem; flex-wrap: wrap; }
.brand { font-weight: 700; color: var(--ink); text-decoration: none; margin-right: auto; letter-spacing: -0.01em; }
.top a:not(.brand) { color: var(--ink-2); }
.top a[aria-current] { color: var(--ink); font-weight: 600; text-decoration-color: var(--accent);
  text-decoration-thickness: 3px; }
main { padding-top: 2.5rem; padding-bottom: 3rem; }
h1 { color: var(--ink); font-size: clamp(1.9rem, 5vw, 2.4rem); line-height: 1.15; letter-spacing: -0.03em; margin: 0 0 0.5rem; }
h2 { color: var(--ink); font-size: 1.25rem; letter-spacing: -0.01em; margin: 2.25rem 0 0.5rem; }
h1 + p em { color: var(--muted); font-style: normal; font-size: 0.95rem; }
li + li { margin-top: 0.35rem; }
table { border-collapse: collapse; width: 100%; margin: 1rem 0; font-size: 0.97rem; }
th, td { text-align: left; vertical-align: top; padding: 0.6rem 0.75rem; border-bottom: 1px solid var(--rule); }
th { color: var(--ink); background: var(--paper-2); }
.note { background: var(--card); border: 1px solid var(--rule); border-left: 6px solid var(--accent);
  border-radius: 16px; padding: 1rem 1.25rem; margin: 1.75rem 0; }
.note strong { color: var(--ink); }
.cards { list-style: none; padding: 0; display: grid; gap: 0.75rem; margin: 1.75rem 0; }
.cards li { margin: 0; }
.cards a { display: block; background: var(--card); border: 1px solid var(--rule); border-radius: 16px;
  padding: 1rem 1.25rem; color: var(--ink-2); text-decoration: none; }
.cards a:hover { border-color: var(--ink-2); }
.cards strong { display: block; color: var(--ink); }
footer { padding-top: 1.5rem; padding-bottom: 2.5rem; border-top: 1px solid var(--rule); color: var(--muted); font-size: 0.9rem; }
"""

PAGE = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{title}</title>
<meta name="description" content="{description}">
<link rel="canonical" href="{url}">
<link rel="icon" href="{root}icon.png">
<link rel="stylesheet" href="{root}site.css">
</head>
<body>
<header class="top"><div>
<a class="brand" href="{root}">KickyBean</a>
<a href="{root}privacy/"{privacy_current}>Privacy</a>
<a href="{root}terms/"{terms_current}>Terms</a>
<a href="{repo}">Source</a>
</div></header>
<main>
{body}
</main>
<footer>KickyBean is a counting aid, not a medical device. If your baby's movements slow down, stop, or change, call your maternity unit or midwife straight away.<br>
&copy; PhoenixDev Interactive &middot; <a href="{repo}">Source on GitHub</a></footer>
</body>
</html>
"""

HOME = f"""<h1>KickyBean: Baby Kick Counter</h1>
<p>A calm, private Android app for counting your baby's movements each day, from week 28. Tap Bean each time you feel a movement; the app times how long ten movements take and, over a few days, learns your baby's usual pattern.</p>
<div class="note"><strong>KickyBean is a counting aid, not a medical device.</strong> If your baby's movements slow down, stop, or change in pattern, call your maternity unit or midwife straight away, day or night.</div>
<p>Everything stays on your phone. There's no account, no analytics, no ads, and no internet permission.</p>
<ul class="cards">
<li><a href="privacy/"><strong>Privacy policy</strong>What the app stores, where, and what never leaves your phone.</a></li>
<li><a href="terms/"><strong>Terms of use</strong>The medical disclaimer and the terms for using the app.</a></li>
<li><a href="{REPO}"><strong>Source code</strong>KickyBean is open source under the Apache License 2.0.</a></li>
</ul>
"""


def page(slug: str, title: str, description: str, body: str) -> str:
    root = "../" if slug else "./"
    return PAGE.format(
        title=html.escape(title), description=html.escape(description),
        url=f"{BASE}/{slug + '/' if slug else ''}", root=root, repo=REPO, body=body,
        privacy_current=' aria-current="page"' if slug == "privacy" else "",
        terms_current=' aria-current="page"' if slug == "terms" else "",
    )


def from_markdown(name: str) -> tuple[str, str]:
    text = (ROOT / name).read_text(encoding="utf-8")
    body = markdown.markdown(text, extensions=["tables"], output_format="html")
    # Bare URLs become links.
    body = re.sub(r'(?<!href=")(?<!">)(https://[^\s<)]+[^\s<).,])', r'<a href="\1">\1</a>', body)
    body = re.sub(r"\b([\w.+-]+@[\w-]+\.[\w.]+[a-z])\b", r'<a href="mailto:\1">\1</a>', body)
    title = re.search(r"^# (.+)$", text, re.M).group(1)
    return title, body


def main() -> None:
    if OUT.exists():
        shutil.rmtree(OUT)
    OUT.mkdir()
    (OUT / "site.css").write_text(CSS.strip() + "\n", encoding="utf-8")
    (OUT / ".nojekyll").write_text("", encoding="utf-8")
    shutil.copy(ROOT / "fastlane/metadata/android/en-US/images/icon.png", OUT / "icon.png")
    (OUT / "index.html").write_text(
        page("", "KickyBean: Baby Kick Counter", "A calm, private baby kick counter for Android.", HOME),
        encoding="utf-8",
    )
    for slug, name, description in [
        ("privacy", "PRIVACY.md", "KickyBean's privacy policy: your counts stay on your phone."),
        ("terms", "TERMS.md", "KickyBean's terms of use and medical disclaimer."),
    ]:
        title, body = from_markdown(name)
        (OUT / slug).mkdir()
        (OUT / slug / "index.html").write_text(
            page(slug, f"{title} | KickyBean", description, body), encoding="utf-8"
        )
    print(f"site built in {OUT}")


if __name__ == "__main__":
    main()
