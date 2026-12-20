#!/usr/bin/env python3
"""WCAG AA token contrast check for all themes in design/tokens.json.
Fails if body text pairs are below 4.5:1 or large text/icon pairs below 3:1."""
import json, os, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

def hex_to_rgb(h):
    h = h.strip().lstrip('#')
    if len(h) == 3:
        h = ''.join(c * 2 for c in h)
    return tuple(int(h[i:i+2], 16) / 255.0 for i in (0, 2, 4))

def luminance(rgb):
    def ch(c):
        return c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4
    r, g, b = (ch(x) for x in rgb)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b

def contrast(a, b):
    la, lb = luminance(hex_to_rgb(a)), luminance(hex_to_rgb(b))
    hi, lo = max(la, lb), min(la, lb)
    return (hi + 0.05) / (lo + 0.05)

def main():
    data = json.load(open(os.path.join(ROOT, 'design', 'tokens.json'), encoding='utf-8'))
    themes = data['themes']
    errors = []
    darks = [t for t in themes if t.get('dark')]
    lights = [t for t in themes if not t.get('dark')]
    if len(darks) < 3 or len(lights) < 3:
        errors.append('need at least 3 dark and 3 light themes')
    # (fg, bg, minimum ratio, kind)
    pairs = [
        ('onSurface', 'background', 4.5, 'body'),
        ('onSurface', 'surface', 4.5, 'body'),
        ('onSurfaceVariant', 'background', 4.5, 'body'),
        ('onSurfaceVariant', 'surface', 4.5, 'body'),
        ('onPrimary', 'primary', 4.5, 'button'),
        ('onSecondary', 'secondary', 4.5, 'button'),
        ('onAccent', 'accent', 4.5, 'button'),
        ('primary', 'surface', 3.0, 'large/icon'),
        ('error', 'surface', 3.0, 'large/icon'),
    ]
    for t in themes:
        for fg, bg, minimum, kind in pairs:
            if fg not in t or bg not in t:
                errors.append(f"{t.get('id')}: missing {fg} or {bg}")
                continue
            c = contrast(t[fg], t[bg])
            if c + 1e-6 < minimum:
                errors.append(f"{t['id']}: {fg} on {bg} = {c:.2f} < {minimum} ({kind})")
    if errors:
        print('\n'.join(errors))
        sys.exit(1)
    print(f"contrast ok: {len(darks)} dark + {len(lights)} light themes, WCAG AA")

if __name__ == '__main__':
    main()
