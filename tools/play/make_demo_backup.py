"""Writes a Qintar backup file with a believable demo history, for store screenshots.

Six weeks of reading ending on the given day: a khatm with a goal of 4 pages a day, now past page
170; morning and night bookmarks; a streak; a few days from a paper mushaf. Restore it in a copy of
the app that holds no real data (docs/play/README.md, "Screenshots").

Usage: python3 -I tools/play/make_demo_backup.py 2026-12-12 Europe/Paris en|fa|ar out.json
"""
import datetime as dt
import json
import pathlib
import random
import sqlite3
import sys
from zoneinfo import ZoneInfo

# Names the user would have typed, per store language.
NAMES = {
    "en": dict(khatm="My khatm", morning="Morning", night="Night", morning_desc="After fajr prayer",
               fajr="After fajr", sleep="Before sleep", friday="Fridays"),
    "fa": dict(khatm="ختم من", morning="صبح", night="شب", morning_desc="بعد از نماز صبح",
               fajr="بعد از صبح", sleep="قبل از خواب", friday="جمعه‌ها"),
    "ar": dict(khatm="ختمتي", morning="الصباح", night="الليل", morning_desc="بعد صلاة الفجر",
               fajr="بعد الفجر", sleep="قبل النوم", friday="أيام الجمعة"),
}

ROOT = pathlib.Path(__file__).resolve().parents[2]
QURAN = ROOT / "data" / "src" / "main" / "assets" / "quran.db"


def main() -> None:
    today = dt.date.fromisoformat(sys.argv[1])
    zone = ZoneInfo(sys.argv[2])
    names = NAMES[sys.argv[3]]
    out = pathlib.Path(sys.argv[4])
    rng = random.Random(12)

    db = sqlite3.connect(f"file:{QURAN}?mode=ro", uri=True)
    first = {s: i for s, i in db.execute("SELECT surah, MIN(id) FROM ayah GROUP BY surah")}
    last = {s: i for s, i in db.execute("SELECT surah, MAX(id) FROM ayah GROUP BY surah")}
    pages = {p: (a, b) for p, a, b in db.execute("SELECT page, MIN(id), MAX(id) FROM ayah GROUP BY page")}

    def ayah(surah: int, number: int) -> int:
        return first[surah] + number - 1

    events = []

    def read(ids, day, hour, context, context_id, method="TAP"):
        moment = dt.datetime.combine(day, dt.time(hour, rng.randint(0, 50)), zone)
        for k, a in enumerate(ids):
            at = moment + dt.timedelta(seconds=20 * k)
            events.append([a, day.isoformat(), int(at.timestamp() * 1000), context, context_id, method, None])

    start = today - dt.timedelta(days=41)
    bookmarks = [
        # id, start, end, kind, label, description, group
        (1, ayah(2, 255), ayah(2, 257), "RANGE", None, names["fajr"], 1),
        (2, first[36], ayah(36, 12), "RANGE", None, None, 1),
        (3, first[67], last[67], "SURAH", None, names["sleep"], 2),
        (4, first[32], last[32], "SURAH", None, None, 2),
        (5, first[18], last[18], "SURAH", None, names["friday"], None),
        (6, ayah(2, 285), ayah(2, 286), "RANGE", None, None, None),
        (7, first[56], last[56], "SURAH", None, None, None),
    ]
    groups = [(1, names["morning"], names["morning_desc"]), (2, names["night"], None)]

    page = 1
    day = start
    while day <= today:
        n = (day - start).days
        skipped = n in (3, 9, 16)  # a few days off, so the streak is 25 days
        if not skipped:
            # The khatm, about four pages a day; today three so far.
            todays_pages = 3 if day == today else rng.choice([3, 4, 4, 5, 6])
            for _ in range(todays_pages):
                a, b = pages[page]
                read(range(a, b + 1), day, 6, "KHATM", 1, "BULK")
                page += 1
            # Morning group, most days; Al-Mulk at night; Al-Kahf on Fridays.
            read(range(ayah(2, 255), ayah(2, 257) + 1), day, 7, "BOOKMARK", 1)
            if rng.random() < 0.8:
                read(range(first[36], ayah(36, 12) + 1), day, 7, "BOOKMARK", 2)
            if day != today and rng.random() < 0.85:
                read(range(first[67], last[67] + 1), day, 22, "BOOKMARK", 3, "BULK")
            if day.weekday() == 4:
                read(range(first[18], last[18] + 1), day, 10, "BOOKMARK", 5, "BULK")
            # Now and then a long session from a paper mushaf at the mosque.
            if n % 9 == 5 and day != today:
                read(range(first[2] + 100, first[2] + 100 + rng.randint(120, 260)), day, 19, "LOG", None, "MANUAL")
            # Today also al-Waqi'a, so the day stands between two ranks.
            if day == today:
                read(range(first[56], last[56] + 1), day, 9, "BOOKMARK", 7, "BULK")
        day += dt.timedelta(days=1)

    exported = dt.datetime.combine(today, dt.time(12, 0), zone)
    created = int((exported - dt.timedelta(days=60)).timestamp() * 1000)
    backup = {
        "format": "qintar-backup",
        "version": 2,
        "exportedAt": exported.astimezone(dt.timezone.utc).isoformat().replace("+00:00", "Z"),
        "app": {"versionName": "demo", "versionCode": 0},
        "khatms": [{
            "id": 1, "name": names["khatm"], "startedDay": start.isoformat(), "dailyPages": 4.0,
            "assumedCoveredUpTo": 0, "completedAt": None, "countFrom": None,
        }],
        "groups": [
            {"id": g, "name": name, "description": desc, "schedule": None, "sortIndex": i, "createdAt": created}
            for i, (g, name, desc) in enumerate(groups)
        ],
        "bookmarks": [
            {"id": b, "start": s, "end": e, "kind": kind, "label": label, "description": desc,
             "repeatTarget": 1, "groupId": group, "schedule": None, "sortIndex": i,
             "createdAt": created, "updatedAt": created}
            for i, (b, s, e, kind, label, desc, group) in enumerate(bookmarks)
        ],
        "events": {"columns": ["ayahId", "day", "readAt", "contextType", "contextId", "method", "batchId"],
                   "rows": events},
        "tallies": [],
    }
    out.write_text(json.dumps(backup, ensure_ascii=False), encoding="utf-8")
    today_count = sum(1 for e in events if e[1] == today.isoformat())
    print(f"{len(events)} events, khatm at page {page}, today {today_count} ayahs -> {out}")


if __name__ == "__main__":
    main()
