#!/usr/bin/env python3
"""
Reusable importer for Marathi and Hindi Bhagavad-gita content from gitabase.com.

Extracts ONLY word meanings (synonyms), translation, and purport.
Sanskrit shlokas and transliteration remain untouched in gita_data/verses/ (SSOT).

Usage:
    python3 scripts/import_gitabase.py --lang mar
    python3 scripts/import_gitabase.py --lang hin
    python3 scripts/import_gitabase.py --lang both --cache-dir /tmp/gitabase_cache
    python3 scripts/import_gitabase.py --lang both --dry-run
"""

from __future__ import annotations

import argparse
import concurrent.futures
import html as html_lib
import json
import os
import re
import sys
import threading
import time
import urllib.error
import urllib.request
from pathlib import Path
from typing import Dict, List, Optional, Tuple

LANG_CONFIG = {
    "mar": {"out_lang": "mr", "base_url": "https://gitabase.com/mar/BG"},
    "hin": {"out_lang": "hi", "base_url": "https://gitabase.com/hin/BG"},
}

USER_AGENT = "Mozilla/5.0 (compatible; GITAYatharoopContentImporter/1.0)"
_rate_lock = threading.Lock()
_last_req_time = 0.0


def fetch_url(url: str, cache_path: Path, min_delay: float, retries: int = 3) -> bytes:
    """Fetch URL with local disk caching, polite rate limiting, and retries."""
    if cache_path.exists() and cache_path.stat().st_size > 0:
        return cache_path.read_bytes()

    global _last_req_time
    last_err: Optional[Exception] = None
    for attempt in range(1, retries + 1):
        with _rate_lock:
            now = time.monotonic()
            wait = min_delay - (now - _last_req_time)
            if wait > 0:
                time.sleep(wait)
            _last_req_time = time.monotonic()
        try:
            req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
            with urllib.request.urlopen(req, timeout=20) as resp:
                data = resp.read()
            if len(data) < 500:
                raise RuntimeError(f"Unexpectedly short response ({len(data)} bytes) for {url}")
            cache_path.parent.mkdir(parents=True, exist_ok=True)
            cache_path.write_bytes(data)
            return data
        except (urllib.error.URLError, TimeoutError, RuntimeError) as exc:
            last_err = exc
            if attempt < retries:
                time.sleep(1.5 * attempt)
    raise RuntimeError(f"Failed to fetch {url} after {retries} attempts: {last_err}")


def decode_body_utf8(raw: bytes) -> str:
    """
    Decode raw HTML bytes safely.
    gitabase.com pages have one broken byte inside a <head> HTML comment, while
    <body> Devanagari text is clean UTF-8. We slice from <body if possible and
    strict-check UTF-8 there first; fall back to replace only if needed.
    """
    idx = raw.lower().find(b"<body")
    body_bytes = raw[idx:] if idx != -1 else raw
    try:
        return body_bytes.decode("utf-8")
    except UnicodeDecodeError:
        return body_bytes.decode("utf-8", errors="replace")


def clean_inline_html(fragment: str) -> str:
    """Convert an HTML fragment (synonyms or translation) into clean single-block text."""
    # Remove HTML comments and scripts/styles if any
    s = re.sub(r"<!--.*?-->", "", fragment, flags=re.S)
    s = re.sub(r"<(script|style)[^>]*>.*?</\1>", "", s, flags=re.S | re.I)
    # Turn line breaks into spaces for inline blocks
    s = re.sub(r"<br\s*/?>", " ", s, flags=re.I)
    # Remove all remaining HTML tags
    s = re.sub(r"<[^>]+>", "", s)
    s = html_lib.unescape(s)
    # Normalize NBSP and zero-width artifacts
    s = s.replace("\xa0", " ").replace("\u200b", "")
    # Collapse whitespace
    s = re.sub(r"\s+", " ", s).strip()
    return s


def clean_purport_html(fragment: str) -> str:
    """Convert purport HTML into clean text while preserving paragraph breaks (\\n\\n)."""
    s = re.sub(r"<!--.*?-->", "", fragment, flags=re.S)
    s = re.sub(r"<(script|style)[^>]*>.*?</\1>", "", s, flags=re.S | re.I)
    # Convert block/paragraph separators into paragraph break markers
    s = re.sub(r"</\s*(p|div|li|h[1-6])\s*>", "\n\n", s, flags=re.I)
    s = re.sub(r"<\s*(p|div|li|h[1-6])(\s[^>]*)?>", "\n\n", s, flags=re.I)
    # Double <br> -> paragraph break; single <br> -> newline/space
    s = re.sub(r"(?:<br\s*/?>\s*){2,}", "\n\n", s, flags=re.I)
    s = re.sub(r"<br\s*/?>", "\n", s, flags=re.I)
    # Strip remaining inline tags (b, i, em, strong, span, a, etc.)
    s = re.sub(r"<[^>]+>", "", s)
    s = html_lib.unescape(s)
    s = s.replace("\xa0", " ").replace("\u200b", "").replace("\r\n", "\n").replace("\r", "\n")

    # Clean each paragraph
    paragraphs = []
    for raw_para in re.split(r"\n\s*\n", s):
        cleaned = re.sub(r"\s+", " ", raw_para).strip()
        if cleaned:
            paragraphs.append(cleaned)

    text = "\n\n".join(paragraphs)
    # Clean rare stray broken tag fragments from source HTML (e.g. leading "> " or trailing "/P>")
    text = re.sub(r"(?m)^>\s*", "", text)
    text = re.sub(r"\s*/[Pp]>\s*$", "", text)
    # Strip duplicate leading purport labels (including visarga "ः" and Marathi typo "ताप्तर्य:")
    text = re.sub(
        r"^(?:तात्पर्य|ताप्तर्य|भावार्थ|Purport)\s*[:：\u0903\-–—]\s*",
        "",
        text,
        flags=re.I,
    ).strip()
    return text


def extract_verse_content(body_html: str) -> Tuple[str, str, str]:
    """
    Extract (synonyms, translation, purport) from gitabase verse page <body> HTML.

    Expected DOM pattern on both /mar/BG/c/v and /hin/BG/c/v:
      1. <div id="div_translit"> ... </div>
      2. Next <div class= "dia_text"> -> synonyms (word-by-word meanings)
      3. <div class="tlabel">...</div> -> followed by <div class= "dia_text"> (translation)
      4. <div class="tlabel">...</div> -> followed by <div class= "dia_text"> (purport, may be empty)
    """
    # Narrow to after div_translit first (there is also a top <ul class="pager">!)
    dt_match = re.search(r'<div\s+id\s*=\s*["\']div_translit["\'][^>]*>', body_html, flags=re.I)
    work = body_html[dt_match.end():] if dt_match else body_html
    pager_match = re.search(r'<ul\s+class\s*=\s*["\']pager["\']', work, flags=re.I)
    if pager_match:
        work = work[:pager_match.start()]

    # Find all tlabel positions
    tlabels = list(re.finditer(r'<div\s+class\s*=\s*["\']tlabel["\'][^>]*>.*?</div>', work, flags=re.S | re.I))
    if len(tlabels) < 1:
        raise ValueError("Could not find tlabel markers on verse page")

    # 1. Synonyms: region between div_translit and first tlabel
    syn_region = work[:tlabels[0].start()]
    syn_match = re.search(r'<div\s+class\s*=\s*["\']dia_text["\'][^>]*>(.*?)</div>', syn_region, flags=re.S | re.I)
    synonyms = clean_inline_html(syn_match.group(1)) if syn_match else ""

    # 2. Translation: region between first tlabel and second tlabel (or end)
    tr_end = tlabels[1].start() if len(tlabels) >= 2 else len(work)
    tr_region = work[tlabels[0].end():tr_end]
    tr_h4 = re.search(r"<h4[^>]*>(.*?)</h4>", tr_region, flags=re.S | re.I)
    if tr_h4:
        translation = clean_inline_html(tr_h4.group(1))
    else:
        tr_div = re.search(r'<div\s+class\s*=\s*["\']dia_text["\'][^>]*>(.*?)</div>', tr_region, flags=re.S | re.I)
        translation = clean_inline_html(tr_div.group(1)) if tr_div else ""

    # 3. Purport: region after second tlabel (if present)
    purport = ""
    if len(tlabels) >= 2:
        pur_region = work[tlabels[1].end():]
        # Strip wrapping outer/inner dia_text containers cleanly
        pur_clean = re.sub(r"</?div[^>]*>", "\n\n", pur_region, flags=re.I)
        purport = clean_purport_html(pur_clean)

    return synonyms, translation, purport


def load_ssot_chapter(verses_dir: Path, chapter_num: int) -> List[Dict]:
    path = verses_dir / f"chapter_{chapter_num:02d}.json"
    with path.open(encoding="utf-8") as f:
        return json.load(f)["verses"]


def load_en_no_purport(en_dir: Path) -> Dict[int, set]:
    result: Dict[int, set] = {}
    for ch in range(1, 19):
        with (en_dir / f"chapter_{ch:02d}.json").open(encoding="utf-8") as f:
            vs = json.load(f)["verses"]
        result[ch] = {v["verse_number"] for v in vs if not (v.get("purport") or "").strip()}
    return result


def import_language(
    site_lang: str,
    repo_root: Path,
    cache_dir: Path,
    min_delay: float,
    workers: int,
    dry_run: bool,
) -> Dict:
    cfg = LANG_CONFIG[site_lang]
    out_lang = cfg["out_lang"]
    base_url = cfg["base_url"]
    verses_dir = repo_root / "app/src/main/assets/gita_data/verses"
    en_dir = repo_root / "app/src/main/assets/gita_data/content/en"
    out_dir = repo_root / f"app/src/main/assets/gita_data/content/{out_lang}"
    lang_cache = cache_dir / site_lang
    en_no_purport = load_en_no_purport(en_dir)

    print(f"\n{'='*70}\nIMPORTING {site_lang.upper()} -> content/{out_lang}/ ({base_url})\n{'='*70}")

    # Step 1: Verify all 18 chapter index pages match SSOT EXACTLY
    chapter_tasks: List[Tuple[int, int, str, str]] = []  # (ch, verse_num, slug, url)
    for ch in range(1, 19):
        ssot_verses = load_ssot_chapter(verses_dir, ch)
        ssot_slugs = [
            f"{v['verse_number']}-{v['range_end']}" if v.get("range_end") else str(v["verse_number"])
            for v in ssot_verses
        ]
        ch_url = f"{base_url}/{ch}"
        ch_raw = fetch_url(ch_url, lang_cache / f"index_ch{ch:02d}.html", min_delay)
        ch_html = decode_body_utf8(ch_raw)
        found = re.findall(rf"href=[\"']?{re.escape(base_url)}/{ch}/(\d+(?:-\d+)?)[\"'\s>]", ch_html)
        seen = set()
        gb_slugs = [x for x in found if not (x in seen or seen.add(x))]
        if gb_slugs != ssot_slugs:
            only_ssot = [x for x in ssot_slugs if x not in gb_slugs]
            only_gb = [x for x in gb_slugs if x not in ssot_slugs]
            raise RuntimeError(
                f"[{site_lang}] Ch {ch:02d} mismatch vs SSOT! only_ssot={only_ssot} only_gb={only_gb}"
            )
        for v, slug in zip(ssot_verses, ssot_slugs):
            chapter_tasks.append((ch, v["verse_number"], slug, f"{base_url}/{ch}/{slug}"))

    print(f"Verified 18/18 chapters: {len(chapter_tasks)} verse pages EXACT MATCH with SSOT.")

    # Step 2: Fetch & parse all 657 verse pages concurrently (polite rate limit)
    def process_one(task: Tuple[int, int, str, str]) -> Tuple[int, int, str, str, str, str]:
        ch, vn, slug, url = task
        raw = fetch_url(url, lang_cache / f"ch{ch:02d}" / f"{slug}.html", min_delay)
        body = decode_body_utf8(raw)
        syn, trn, pur = extract_verse_content(body)
        return ch, vn, slug, syn, trn, pur

    results: Dict[int, Dict[int, Dict]] = {ch: {} for ch in range(1, 19)}
    done = 0
    errors: List[str] = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=workers) as pool:
        futs = {pool.submit(process_one, t): t for t in chapter_tasks}
        for fut in concurrent.futures.as_completed(futs):
            task = futs[fut]
            try:
                ch, vn, slug, syn, trn, pur = fut.result()
                results[ch][vn] = {
                    "verse_number": vn,
                    "synonyms": syn,
                    "translation": trn,
                    "purport": pur,
                }
            except Exception as exc:
                errors.append(f"BG {task[0]}.{task[2]}: {exc}")
            done += 1
            if done % 100 == 0 or done == len(chapter_tasks):
                print(f"  Progress: {done}/{len(chapter_tasks)} pages processed...")

    if errors:
        print(f"ERRORS ({len(errors)}):")
        for e in errors[:20]:
            print(" ", e)
        raise RuntimeError(f"Aborting write for {site_lang} due to {len(errors)} errors.")

    # Step 3: Strict Audit Gate
    tot = syn_ok = trn_ok = pur_ok = 0
    empty_syn: List[str] = []
    empty_trn: List[str] = []
    bad_chars: List[str] = []
    leftover_tags: List[str] = []
    pur_only_en: List[str] = []
    pur_only_gb: List[str] = []

    for ch in range(1, 19):
        ssot_verses = load_ssot_chapter(verses_dir, ch)
        ordered = []
        for v in ssot_verses:
            vn = v["verse_number"]
            rec = results[ch][vn]
            ordered.append(rec)
            tot += 1
            lbl = f"{ch}.{vn}" + (f"-{v['range_end']}" if v.get("range_end") else "")

            if rec["synonyms"].strip():
                syn_ok += 1
            else:
                empty_syn.append(lbl)
            if rec["translation"].strip():
                trn_ok += 1
            else:
                empty_trn.append(lbl)
            if rec["purport"].strip():
                pur_ok += 1

            for field in ("synonyms", "translation", "purport"):
                val = rec[field]
                if "\ufffd" in val:
                    bad_chars.append(f"{lbl}.{field}")
                if re.search(r"<[a-zA-Z/][^>]{0,30}>|<ul\b|<div\b|<p\b", val, flags=re.I):
                    leftover_tags.append(f"{lbl}.{field}")

            en_empty = vn in en_no_purport[ch]
            gb_empty = not rec["purport"].strip()
            if gb_empty and not en_empty:
                pur_only_en.append(lbl)
            elif en_empty and not gb_empty:
                pur_only_gb.append(lbl)

        if not dry_run:
            out_dir.mkdir(parents=True, exist_ok=True)
            out_path = out_dir / f"chapter_{ch:02d}.json"
            payload = {"chapter_id": ch, "verses": ordered}
            out_path.write_text(
                json.dumps(payload, ensure_ascii=False, indent=2) + "\n",
                encoding="utf-8",
            )

    summary = {
        "lang": out_lang,
        "total": tot,
        "synonyms_ok": syn_ok,
        "translation_ok": trn_ok,
        "purport_ok": pur_ok,
        "empty_syn": empty_syn,
        "empty_trn": empty_trn,
        "bad_chars": bad_chars,
        "leftover_tags": leftover_tags,
        "pur_missing_vs_en": pur_only_en,
        "pur_extra_vs_en": pur_only_gb,
        "dry_run": dry_run,
    }
    print(f"\n--- AUDIT REPORT ({out_lang.upper()}) ---")
    print(f"Total entries     : {tot}")
    print(f"Synonyms filled   : {syn_ok}/{tot}")
    print(f"Translation filled: {trn_ok}/{tot}")
    print(f"Purport filled    : {pur_ok}/{tot} (EN has {tot - sum(len(s) for s in en_no_purport.values())}/{tot})")
    print(f"Empty synonyms    : {len(empty_syn)} {empty_syn[:15]}")
    print(f"Empty translation : {len(empty_trn)} {empty_trn[:15]}")
    print(f"Replacement chars : {len(bad_chars)} {bad_chars[:15]}")
    print(f"Leftover HTML tags: {len(leftover_tags)} {leftover_tags[:15]}")
    print(f"No purport in {out_lang.upper()} but HAS in EN ({len(pur_only_en)}): {pur_only_en[:20]}")
    print(f"HAS purport in {out_lang.upper()} but NO in EN ({len(pur_only_gb)}): {pur_only_gb[:20]}")

    # Print sample sanity checks
    for ch, vn in [(1, 1), (1, 5), (1, 16), (13, 8), (18, 51), (18, 78)]:
        rec = results[ch][vn]
        print(f"\n  [Sample {ch}.{vn}] syn({len(rec['synonyms'])}): {rec['synonyms'][:70]!r}")
        print(f"                   trn({len(rec['translation'])}): {rec['translation'][:90]!r}")
        print(f"                   pur({len(rec['purport'])}): {rec['purport'][:90]!r}")

    return summary


def main() -> int:
    parser = argparse.ArgumentParser(description="Import Marathi/Hindi BG content from gitabase.com")
    parser.add_argument("--lang", choices=["mar", "hin", "both"], required=True)
    parser.add_argument("--cache-dir", default="/tmp/gitabase_cache")
    parser.add_argument("--delay", type=float, default=0.06, help="Min seconds between HTTP requests")
    parser.add_argument("--workers", type=int, default=4)
    parser.add_argument("--dry-run", action="store_true", help="Fetch and audit without writing JSON files")
    args = parser.parse_args()

    repo_root = Path(__file__).resolve().parent.parent
    cache_dir = Path(args.cache_dir)
    langs = ["mar", "hin"] if args.lang == "both" else [args.lang]

    for lang in langs:
        import_language(lang, repo_root, cache_dir, args.delay, args.workers, args.dry_run)

    return 0


if __name__ == "__main__":
    sys.exit(main())
