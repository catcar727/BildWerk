#!/usr/bin/env python3
"""Malt drei Beispielfotos (Sonnenuntergang, Berge am Tag, Winternacht) für die Store-Bilder. Aufruf: fotos.py <ordner>"""
import sys, os, numpy as np
from PIL import Image, ImageFilter
B, H = 1500, 2000
def wellen(rng, rau, n=B):
    x = np.arange(n) / n; y = np.zeros(n)
    for k in range(1, 9): y += np.sin(2 * np.pi * (x * 1.35 ** k * 1.3 + rng.random())) * rau ** k
    return y / np.abs(y).max()
def malen(name, oben, unten, sonne, berge, seed, sterne=False):
    rng = np.random.default_rng(seed); yy, xx = np.mgrid[0:H, 0:B]; hor = int(H * .66)
    t = np.clip(yy / hor, 0, 1)[..., None] ** 1.2; im = np.array(oben) * (1 - t) + np.array(unten) * t
    sx, sy, r, sf = sonne; d = np.hypot(xx - sx * B, yy - sy * H)
    im += (np.array(sf) * np.exp(-(d / (r * 5)) ** 1.1)[..., None]) * .55
    im = np.where((d < r)[..., None], np.array(sf) * 1.0, im)
    if sterne:
        for _ in range(260):
            x, y = rng.integers(3, B - 3), int(rng.random() ** 1.4 * hor * .75); im[y - 1:y + 2, x - 1:x + 2] += rng.random() * 190
    for i, f in enumerate(berge):
        h = hor * (.70 + .10 * i) - wellen(rng, .72 - .05 * i) * H * (.095 - .02 * i); m = yy > h[None, :]
        nebel = np.clip((yy - h[None, :]) / (H * .22), 0, 1)[..., None] * .35
        im = np.where(m[..., None], np.array(f) * (1 - nebel) + np.array(unten) * nebel, im)
    im = np.clip(im, 0, 255); see = im[:hor][::-1][:H - hor]; k = np.arange(H - hor)
    ver = (np.sin(k * .55 + np.sin(k * .13) * 3) * (1 + k / 90)).astype(int)
    see = np.stack([np.roll(z, v, 0) for z, v in zip(see, ver)]); im[hor:] = see * .72 + np.array(oben) * .12
    im += rng.normal(0, 2, (H, B, 1))
    Image.fromarray(np.clip(im, 0, 255).astype('uint8')).filter(ImageFilter.GaussianBlur(.8)).save(name, quality=93)
o = sys.argv[1]; os.makedirs(o, exist_ok=True)
malen(o + '/abend.jpg', (58, 52, 104), (255, 164, 96), (.62, .43, 70, (255, 232, 176)), [(150, 92, 118), (96, 58, 92), (44, 30, 56)], 4)
malen(o + '/tag.jpg', (70, 138, 204), (206, 230, 240), (.25, .16, 60, (255, 250, 225)), [(132, 164, 186), (84, 130, 118), (40, 88, 66)], 11)
malen(o + '/winter.jpg', (10, 18, 48), (72, 104, 156), (.72, .17, 52, (240, 244, 255)), [(176, 194, 222), (120, 142, 182), (226, 234, 246)], 23, True)
