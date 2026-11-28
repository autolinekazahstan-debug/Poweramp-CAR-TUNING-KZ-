#!/usr/bin/env python3
"""Generate a complete Russian Android resource overlay from the upstream English UI strings."""
import concurrent.futures
import json
import re
import time
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/res"
CACHE_FILE = Path(__file__).with_name("ru_translation_cache.json")
SEPARATOR = "\nZXQCARSTRINGSPLITZXQ\n"
PLACEHOLDER = re.compile(r"%(?:\d+\$)?[sdf]")
SKIP = {"CAR TUNING KZ", "Tryptify", "projectM", "FLAC", "MP3", "USB", "Bluetooth"}

cache = {}
if CACHE_FILE.exists():
    try:
        cache = json.loads(CACHE_FILE.read_text(encoding="utf-8"))
    except Exception:
        cache = {}

def google_translate(text):
    params = urllib.parse.urlencode({
        "client": "gtx", "sl": "en", "tl": "ru", "dt": "t", "q": text
    })
    request = urllib.request.Request(
        "https://translate.googleapis.com/translate_a/single?" + params,
        headers={"User-Agent": "Mozilla/5.0 CAR-TUNING-KZ localization/1.0"}
    )
    with urllib.request.urlopen(request, timeout=25) as response:
        payload = json.loads(response.read().decode("utf-8"))
    return "".join(part[0] for part in payload[0] if part and part[0])

def translate_one(text):
    if not text or not text.strip() or not re.search(r"[A-Za-z]{2}", text):
        return text
    if text.strip() in SKIP:
        return text
    key = text
    if key in cache:
        return cache[key]
    protected = []
    def protect(match):
        token = "ZXQPH" + str(len(protected)).zfill(3) + "ZXQ"
        protected.append((token, match.group(0)))
        return token
    source = PLACEHOLDER.sub(protect, text)
    last_error = None
    for attempt in range(5):
        try:
            result = google_translate(source)
            for token, original in protected:
                result = result.replace(token, original)
            cache[key] = result
            return result
        except Exception as error:
            last_error = error
            time.sleep(1.5 * (attempt + 1))
    raise RuntimeError("Translation request failed for " + repr(text[:100])) from last_error

def translate_many(texts):
    missing = [value for value in texts if value not in cache]
    # Batches reduce round trips. If the service changes or drops a separator,
    # retry each item independently rather than shipping a partial translation.
    for offset in range(0, len(missing), 6):
        batch = missing[offset:offset + 6]
        if len(batch) > 1:
            try:
                joined = SEPARATOR.join(batch)
                translated = google_translate(joined)
                pieces = translated.split("ZXQCARSTRINGSPLITZXQ")
                if len(pieces) == len(batch):
                    for original, result in zip(batch, pieces):
                        cache[original] = result.strip()
                    continue
            except Exception:
                pass
        with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
            for original, result in zip(batch, pool.map(translate_one, batch)):
                cache[original] = result
    return [translate_one(value) for value in texts]

def translate_plural(text, sample):
    # Russian has one/few/many/other. Give the translator a real count so it
    # chooses the right grammatical form, then restore Android's placeholder.
    formats = list(PLACEHOLDER.finditer(text))
    numeric = [m for m in formats if m.group(0).endswith(("d", "f"))]
    if not numeric:
        return translate_one(text)
    marker = "ZXQCOUNTZXQ"
    source = text
    target = numeric[0].group(0)
    source = source.replace(target, str(sample), 1)
    translated = translate_one(source)
    return re.sub(r"(?<!\d)" + re.escape(str(sample)) + r"(?!\d)", target, translated, count=1)

def set_translated_text(element, value):
    # Resource strings are plain text in this app. If a future upstream string
    # contains inline XML markup, translate each text node and preserve tags.
    if len(element) == 0:
        element.text = value
        return
    if element.text and element.text.strip():
        element.text = translate_one(element.text)
    for child in element:
        if child.text and child.text.strip():
            child.text = translate_one(child.text)
        if child.tail and child.tail.strip():
            child.tail = translate_one(child.tail)

def main():
    source = RES / "values/strings.xml"
    if not source.exists():
        raise SystemExit("Missing upstream default strings.xml")
    tree = ET.parse(source)
    root = tree.getroot()
    translated_count = 0
    for element in list(root):
        if element.tag == "string":
            if element.get("translatable") == "false" or element.get("name") == "app_name":
                continue
            raw = "".join(element.itertext())
            result = translate_one(raw)
            set_translated_text(element, result)
            translated_count += 1
        elif element.tag == "plurals":
            items = {item.get("quantity"): item for item in element.findall("item")}
            one = items.get("one") or items.get("other")
            other = items.get("other") or one
            if one is None or other is None:
                continue
            one_text = "".join(one.itertext())
            other_text = "".join(other.itertext())
            forms = [
                ("one", translate_plural(one_text, 1)),
                ("few", translate_plural(other_text, 2)),
                ("many", translate_plural(other_text, 5)),
                ("other", translate_plural(other_text, 11)),
            ]
            for child in list(element):
                element.remove(child)
            for quantity, value in forms:
                item = ET.SubElement(element, "item", {"quantity": quantity})
                item.text = value
                translated_count += 1

    output_dir = RES / "values-ru"
    output_dir.mkdir(parents=True, exist_ok=True)
    output = output_dir / "strings.xml"
    ET.indent(tree, space="    ")
    tree.write(output, encoding="utf-8", xml_declaration=True)

    # Also translate literal text embedded directly in Compose UI calls. This
    # catches onboarding and accessibility labels that bypass stringResource().
    source_root = ROOT / "src/main/java"
    patterns = [
        re.compile(r'(\b(?:Text|BasicText)\s*\(\s*(?:text\s*=\s*)?")([^"\n]+)(")'),
        re.compile(r'(\b(?:contentDescription|placeholder|label|title|subtitle|hint|message|emptyText|errorText|buttonText)\s*=\s*")([^"\n]+)(")'),
    ]
    changed_files = 0
    for path in source_root.rglob("*.kt"):
        original = path.read_text(encoding="utf-8")
        updated = original
        for pattern in patterns:
            def replace(match):
                value = match.group(2)
                if "$" in value or "\\" in value or "://" in value:
                    return match.group(0)
                return match.group(1) + translate_one(value) + match.group(3)
            updated = pattern.sub(replace, updated)
        if updated != original:
            path.write_text(updated, encoding="utf-8")
            changed_files += 1

    CACHE_FILE.write_text(json.dumps(cache, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Russian localization generated: {translated_count} resource entries; {changed_files} Kotlin UI files; {len(cache)} cached translations.")

if __name__ == "__main__":
    main()
