#!/usr/bin/env python3
"""Fail if shared JS files drift between web/ and desktop/ copies."""
import os, sys, filecmp
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
pairs = [
    ('shared/wmt-core.js', 'web/core.js'),
    ('shared/wmt-core.js', 'desktop/renderer/core.js'),
]
bad = []
for src, dst in pairs:
    a = os.path.join(ROOT, src); b = os.path.join(ROOT, dst)
    if not os.path.exists(b) or not filecmp.cmp(a, b, shallow=False):
        bad.append(f'{dst} differs from {src}')
if bad:
    print('\n'.join(bad)); sys.exit(1)
print('shared files identical: ' + ', '.join(dst for _, dst in pairs))
