#!/usr/bin/env python3
"""Generate Russian Android resources and translate literal Compose UI labels."""
import concurrent.futures, json, re, time, urllib.parse, urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/res"
CACHE_FILE = Path(__file__).with_name("ru_translation_cache.json")
SEP = "\nZXQCARSTRINGSPLITZXQ\n"
PH = re.compile(r"%(?:\d+\$)?[sdf]")
cache = {}
if CACHE_FILE.exists():
    try: cache = json.loads(CACHE_FILE.read_text(encoding="utf-8"))
    except Exception: pass

def request_translation(text):
    query = urllib.parse.urlencode({"client":"gtx","sl":"en","tl":"ru","dt":"t","q":text})
    req = urllib.request.Request("https://translate.googleapis.com/translate_a/single?"+query,
        headers={"User-Agent":"Mozilla/5.0 CAR-TUNING-KZ"})
    with urllib.request.urlopen(req, timeout=25) as response:
        data = json.loads(response.read().decode("utf-8"))
    return "".join(part[0] for part in data[0] if part and part[0])

def translate_one(text):
    if not text or not re.search(r"[A-Za-z]{2}", text): return text
    if text in cache: return cache[text]
    protected = []
    def hide(m):
        token = "ZXQPH"+str(len(protected)).zfill(3)+"ZXQ"
        protected.append((token,m.group(0)))
        return token
    source = PH.sub(hide,text)
    error = None
    for attempt in range(5):
        try:
            result = request_translation(source)
            for token, original in protected: result = result.replace(token,original)
            cache[text] = result
            return result
        except Exception as exc:
            error = exc
            time.sleep(1.5*(attempt+1))
    raise RuntimeError("Translation failed: "+repr(text[:100])) from error

def translate_many(values):
    values = list(dict.fromkeys(v for v in values if v and re.search(r"[A-Za-z]{2}",v) and v not in cache))
    batches = []
    current = []
    current_chars = 0
    for value in values:
        if current and (len(current) >= 20 or current_chars + len(value) > 2500):
            batches.append(current)
            current, current_chars = [], 0
        current.append(value)
        current_chars += len(value)
    if current:
        batches.append(current)
    for batch in batches:
        if len(batch)>1:
            try:
                protected_batches = []
                sources = []
                for batch_index, original in enumerate(batch):
                    protected = []
                    def hide(match):
                        token = "ZXQPH" + str(batch_index).zfill(2) + "_" + str(len(protected)).zfill(3) + "ZXQ"
                        protected.append((token, match.group(0)))
                        return token
                    sources.append(PH.sub(hide, original))
                    protected_batches.append(protected)
                result = request_translation(SEP.join(sources))
                pieces = result.split("ZXQCARSTRINGSPLITZXQ")
                if len(pieces)==len(batch):
                    for original, translated, protected in zip(batch,pieces,protected_batches):
                        for token, placeholder in protected:
                            translated = translated.replace(token, placeholder)
                        cache[original] = translated.strip()
                    continue
            except Exception: pass
        with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
            list(pool.map(translate_one,batch))

def plural_source(text,count):
    matches=[m for m in PH.finditer(text) if m.group(0).endswith(("d","f"))]
    return text.replace(matches[0].group(0),str(count),1) if matches else text

def translate_plural(text,count):
    matches=[m for m in PH.finditer(text) if m.group(0).endswith(("d","f"))]
    if not matches: return translate_one(text)
    target=matches[0].group(0)
    translated=translate_one(plural_source(text,count))
    return re.sub(r"(?<!\d)"+re.escape(str(count))+r"(?!\d)",target,translated,count=1)

def android_escape(text):
    return text.replace("\\","\\\\").replace("'","\\'").replace('"','\\"').replace("\n","\\n")

def main():
    source=RES/"values/strings.xml"
    if not source.exists(): raise SystemExit("Missing default strings.xml")
    tree=ET.parse(source); root=tree.getroot()
    patterns=[
        re.compile(r'(\b(?:Text|BasicText)\s*\(\s*(?:text\s*=\s*)?")([^"\n]+)(")'),
        re.compile(r'(\b(?:contentDescription|placeholder|label|title|subtitle|hint|message|emptyText|errorText|buttonText)\s*=\s*")([^"\n]+)(")')
    ]
    source_root=ROOT/"src/main/java"
    kotlin_files=list(source_root.rglob("*.kt"))
    pending=[]
    for element in list(root):
        if element.tag=="string" and element.get("translatable")!="false" and element.get("name")!="app_name":
            pending.append("".join(element.itertext()))
        elif element.tag=="plurals":
            items={i.get("quantity"):i for i in element.findall("item")}
            one=items.get("one") or items.get("other"); other=items.get("other") or one
            if one is not None and other is not None:
                a="".join(one.itertext()); b="".join(other.itertext())
                pending.extend([plural_source(a,1),plural_source(b,2),plural_source(b,5),plural_source(b,11)])
    for path in kotlin_files:
        content=path.read_text(encoding="utf-8")
        for pattern in patterns:
            for m in pattern.finditer(content):
                value=m.group(2)
                if "$" not in value and "\\" not in value and "://" not in value:
                    pending.append(value)
    translate_many(pending)

    resource_count=0
    for element in list(root):
        if element.tag=="string":
            if element.get("translatable")=="false" or element.get("name")=="app_name": continue
            translated=translate_one("".join(element.itertext()))
            if len(element)==0: element.text=android_escape(translated)
            else:
                if element.text and element.text.strip(): element.text=android_escape(translate_one(element.text))
                for child in element:
                    if child.text and child.text.strip(): child.text=android_escape(translate_one(child.text))
                    if child.tail and child.tail.strip(): child.tail=android_escape(translate_one(child.tail))
            resource_count+=1
        elif element.tag=="plurals":
            items={i.get("quantity"):i for i in element.findall("item")}
            one=items.get("one") or items.get("other"); other=items.get("other") or one
            if one is None or other is None: continue
            a="".join(one.itertext()); b="".join(other.itertext())
            forms=[("one",translate_plural(a,1)),("few",translate_plural(b,2)),
                   ("many",translate_plural(b,5)),("other",translate_plural(b,11))]
            for child in list(element): element.remove(child)
            for quantity,value in forms:
                item=ET.SubElement(element,"item",{"quantity":quantity})
                item.text=android_escape(value)
                resource_count+=1

    outdir=RES/"values-ru"; outdir.mkdir(parents=True,exist_ok=True)
    ET.indent(tree,space="    ")
    tree.write(outdir/"strings.xml",encoding="utf-8",xml_declaration=True)

    changed=0
    for path in kotlin_files:
        original=path.read_text(encoding="utf-8"); updated=original
        for pattern in patterns:
            def replace(m):
                value=m.group(2)
                if "$" in value or "\\" in value or "://" in value: return m.group(0)
                return m.group(1)+translate_one(value).replace("\\","\\\\").replace('"','\\"').replace("$","\\$")+m.group(3)
            updated=pattern.sub(replace,updated)
        if updated!=original:
            path.write_text(updated,encoding="utf-8"); changed+=1
    CACHE_FILE.write_text(json.dumps(cache,ensure_ascii=False,indent=2),encoding="utf-8")
    print(f"Russian UI generated: {resource_count} Android strings/plurals; {changed} Compose source files translated; {len(cache)} translations cached.")

if __name__=="__main__": main()
