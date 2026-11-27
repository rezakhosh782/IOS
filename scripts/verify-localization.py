#!/usr/bin/env python3
"""Audit shipped text and both catalogs without changing protocol payloads."""
from pathlib import Path
import json
import re
import sys
import struct
import hashlib

root = Path(__file__).resolve().parents[1]
cjk = re.compile('[\u2e80-\u9fff\uf900-\ufaff\U00020000-\U000323af]')
failures = []
checked = 0
for path in root.rglob('*'):
    if not path.is_file() or any(part in {'build', 'build-output', 'node_modules', '.git', '.gradle'} for part in path.parts):
        continue
    try:
        text = path.read_text(encoding='utf-8')
    except (UnicodeDecodeError, OSError):
        continue
    checked += 1
    if cjk.search(text):
        failures.append(f'CJK character in {path.relative_to(root)}')
android = json.loads((root / 'android/phone-control-app/assets/localization-fa.json').read_text())
ios = json.loads((root / 'iOS/Shared/localization-fa.json').read_text())
if android != ios:
    failures.append('Platform catalogs differ')
formats = re.compile(r'%(?:\d+\$)?[-+0 #]*\d*(?:\.\d+)?[a-zA-Z@]')
for key, value in ios.items():
    if key.count('{ARG}') != value.count('{ARG}'):
        failures.append(f'Interpolation count differs: {key!r}')
    if formats.findall(key) != formats.findall(value):
        failures.append(f'Format specifiers differ: {key!r}')
    if not value.strip() and key.strip():
        failures.append(f'Empty translation: {key!r}')
for folder in ['iTamas', 'iTamasWatchApp', 'iTamasLiveActivityExtension']:
    for lang in ['en', 'fa']:
        file = root / 'iOS' / folder / (lang + '.lproj') / 'Localizable.strings'
        pairs = {}
        for line in file.read_text().splitlines():
            match = re.fullmatch(r'("(?:[^"\\]|\\.)*") = ("(?:[^"\\]|\\.)*");', line)
            if not match:
                failures.append(f'Invalid strings entry in {file}')
                continue
            pairs[json.loads(match[1])] = json.loads(match[2])
        expected = ios if lang == 'fa' else {key: key for key in ios}
        if pairs != expected:
            failures.append(f'Strings catalog differs: {file}')
# Binary phone-region labels are visible in the app, so text-only scans are insufficient.
region_file = root / 'iOS/iTamas/PhoneRegionResources/PhoneRegionCN.dat'
data = region_file.read_bytes()
try:
    assert data[:8] == b'ASREG001'
    records, labels = struct.unpack_from('<II', data, 8)
    offset = 16
    for _ in range(labels):
        length = struct.unpack_from('<H', data, offset)[0]
        offset += 2
        label = data[offset:offset + length].decode('utf-8')
        offset += length
        if cjk.search(label): failures.append('CJK in binary phone-region label')
    assert len(data) - offset == records * 10
    metadata = json.loads(region_file.with_name('PhoneRegion-source.json').read_text())
    assert hashlib.sha256(data[offset:]).hexdigest() == metadata['localization']['prefix_records_sha256']
except (AssertionError, UnicodeDecodeError, struct.error, KeyError):
    failures.append('Phone-region binary validation failed')
if failures:
    print('\n'.join(failures))
    sys.exit(1)
print(f'PASS: {checked} UTF-8 files; no literal CJK; {len(ios)} shared translations; matching placeholders and six Apple string tables')
