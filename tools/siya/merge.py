#!/usr/bin/env python3
"""Merge hand translations (tr*.tsv + raw.xml) into each module's
values-zh-rCN/strings_by_hand.xml, validate, then mirror values-zh-rCN -> values-zh."""
import json, re, os, glob, shutil, sys
import xml.etree.ElementTree as ET

WM = '/workspace/work/wmkb'
ROOT = WM + '/custom'
src = json.load(open(WM + '/missing_zh.json'))
SKIP = {'com_google_android_gms_fonts_certs_dev', 'com_google_android_gms_fonts_certs_prod'}
XL = 'urn:oasis:names:tc:xliff:document:1.2'

tr = {}
for f in sorted(glob.glob(os.path.dirname(os.path.abspath(__file__)) + '/tr*.tsv')):
    for ln, line in enumerate(open(f, encoding='utf-8'), 1):
        line = line.rstrip('\n')
        if not line.strip():
            continue
        i, t = line.split('\t', 1)
        i = int(i)
        if i in tr:
            sys.exit(f'dup index {i} in {f}')
        tr[i] = t.replace('⏎', '\n')

raw = {}
rawtxt = open(os.path.dirname(os.path.abspath(__file__)) + '/raw.xml', encoding='utf-8').read()
for m in re.finditer(r'<(plurals|string-array)\s+name="([^"]+)">.*?</\1>', rawtxt, re.S):
    raw[m.group(2)] = m.group(0)

PH = re.compile(r'%(?:\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[sdfxXc%]|\{[a-zA-Z_:=.…]+[^}]*\}')
def ph(s):
    return sorted(m for m in PH.findall(s) if m != '%%')
def tags(s):
    return sorted(re.findall(r'<(/?[a-zA-Z:]+)', s))

errors = []
by_module = {}
for i, x in enumerate(src):
    name = x['name']
    if name in SKIP:
        continue
    srcxml = x['xml'].replace('ns0:', 'xliff:').replace(' xmlns:ns0="%s"' % XL, '')
    if x['tag'] == 'string':
        if i not in tr:
            errors.append(f'missing translation {i} {name}'); continue
        m = re.match(r'(<string\b[^>]*>)(.*)</string>\s*$', srcxml, re.S)
        inner_en = m.group(2)
        t = tr[i]
        if ph(inner_en) != ph(t) and i != 141:  # 141: example label {ask:Amount} localised on purpose
            errors.append(f'placeholder mismatch {i} {name}: {ph(inner_en)} vs {ph(t)}')
        if tags(inner_en) != tags(t):
            errors.append(f'tag mismatch {i} {name}: {tags(inner_en)} vs {tags(t)}')
        if re.search(r"(?<!\\)'", t):
            errors.append(f'unescaped apostrophe {i} {name}')
        if re.search(r'(?<!\\)"', re.sub(r'<[^>]*>', '', t)):
            errors.append(f'unescaped quote {i} {name}')
        if re.search(r'&(?!amp;|lt;|gt;|quot;|apos;|#)', t):
            errors.append(f'bad & {i} {name}')
        el = m.group(1) + t + '</string>'
    else:
        if name not in raw:
            errors.append(f'missing raw {i} {name}'); continue
        el = raw[name]
        if ph(srcxml) != ph(el) and x['tag'] != 'string-array':
            # plurals: compare per-item placeholder set
            if set(ph(srcxml)) != set(ph(el)):
                errors.append(f'raw placeholder mismatch {name}')
        if x['tag'] == 'string-array':
            n_en = srcxml.count('<item'); n_zh = el.count('<item')
            if n_en != n_zh:
                errors.append(f'array length {name}: {n_en} vs {n_zh}')
    by_module.setdefault(x['module'], []).append((name, el))

if errors:
    print('\n'.join(errors)); sys.exit(1)
if os.environ.get('DRY'):
    print('ok', sum(len(v) for v in by_module.values())); sys.exit(0)

HEADER = '''<?xml version="1.0" encoding="utf-8"?>
<!-- Translations a person wrote or checked. tools/i18n/pull-play-translations.py
     never writes these keys into strings.xml beside this file, so a Play pull
     keeps them. A key here must not also be in that strings.xml: a resource
     declared twice fails the build. -->
<resources xmlns:xliff="urn:oasis:names:tc:xliff:document:1.2">
'''
MARK_B = '    <!-- [siya-custom] hand translations of strings missing from zh-rCN -->\n'
MARK_E = '    <!-- [/siya-custom] -->\n'

total = 0
for mod, items in by_module.items():
    d = os.path.join(ROOT, mod, 'values-zh-rCN')
    os.makedirs(d, exist_ok=True)
    f = os.path.join(d, 'strings_by_hand.xml')
    # names already defined anywhere in this dir -> skip (avoid duplicates)
    existing = set()
    for g in glob.glob(d + '/*.xml'):
        txt = open(g, encoding='utf-8').read()
        if g == f:
            txt = re.sub(re.escape(MARK_B) + '.*?' + re.escape(MARK_E), '', txt, flags=re.S)
        existing |= set(re.findall(r'<(?:string|plurals|string-array)\s+name="([^"]+)"', txt))
    if os.path.exists(f):
        body = open(f, encoding='utf-8').read()
        body = re.sub(re.escape(MARK_B) + '.*?' + re.escape(MARK_E), '', body, flags=re.S)
        if 'xmlns:xliff' not in body:
            body = body.replace('<resources>', '<resources xmlns:xliff="urn:oasis:names:tc:xliff:document:1.2">', 1)
    else:
        body = HEADER + '</resources>\n'
    block = MARK_B
    n = 0
    for name, el in items:
        if name in existing:
            print('skip (exists)', mod, name); continue
        block += '    ' + el.strip() + '\n'; n += 1
    block += MARK_E
    body = body.replace('</resources>', block + '</resources>', 1)
    open(f, 'w', encoding='utf-8').write(body)
    ET.parse(f)  # well-formedness
    total += n
    print(f'{mod}: {n} strings -> {f}')
print('total', total)

# mirror values-zh-rCN -> values-zh (fallback for zh-TW/zh-HK/plain zh)
for d in glob.glob(ROOT + '/**/src/main/res/values-zh-rCN', recursive=True):
    if '/build/' in d:
        continue
    z = d[:-len('-rCN')]
    if os.path.exists(z):
        shutil.rmtree(z)
    shutil.copytree(d, z)
    for g in glob.glob(z + '/*.xml'):
        ET.parse(g)
    print('mirrored', z)
