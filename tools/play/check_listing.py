"""Checks the Google Play listing texts in docs/play/listing-*.md.

Each file holds fenced blocks under the headings "App name (30)", "Short description (80)",
"Full description (4000)" and "Release notes ... (500)"; the number is Play's limit in characters.
Also checks the letters: Persian uses ی and ک, Arabic uses ي and ك (CLAUDE.md).

Usage: python3 -I tools/play/check_listing.py
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
WRONG_LETTERS = {"fa": "يك", "ar": "یک"}


def blocks(text: str):
    """Yields (heading, limit, body) for each '## heading (limit)' followed by a fenced block."""
    pattern = re.compile(r"^## (.+?) \((\d+)\)\s*\n+```\n(.*?)\n```", re.S | re.M)
    for match in pattern.finditer(text):
        yield match.group(1), int(match.group(2)), match.group(3)


def main() -> int:
    problems = []
    files = sorted((ROOT / "docs" / "play").glob("listing-*.md"))
    if not files:
        problems.append("no docs/play/listing-*.md")
    for path in files:
        lang = path.stem.split("-", 1)[1]
        found = list(blocks(path.read_text(encoding="utf-8")))
        if len(found) != 4:
            problems.append(f"{path.name}: expected 4 blocks, found {len(found)}")
        for heading, limit, body in found:
            size = len(body)
            status = "ok" if size <= limit else "TOO LONG"
            print(f"{path.name:16} {heading:32} {size:5}/{limit:<5} {status}")
            if size > limit:
                problems.append(f"{path.name}: {heading} is {size} > {limit}")
            wrong = [c for c in WRONG_LETTERS.get(lang, "") if c in body]
            if wrong:
                problems.append(f"{path.name}: {heading} has {''.join(wrong)!r}, not letters of {lang}")
    for problem in problems:
        print("ERROR:", problem)
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
