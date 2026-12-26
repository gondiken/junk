"""Writes baked surfaces the way core/src/wax/gfx/Assets.java reads them."""
import struct
import zlib
import numpy as np


def tile(path, a):
    """a: layers x height x width x 4, bytes."""
    l, h, w, _ = a.shape
    head, body = [], []
    for p in range(l * 4):
        c = a[p // 4, :, :, p % 4]
        d = c.copy()
        d[:, 1:] = c[:, 1:] - c[:, :-1]
        flat, step = zlib.compress(c.tobytes(), 9), zlib.compress(d.tobytes(), 9)
        s = len(step) < len(flat)
        body.append(step if s else flat)
        head.append(struct.pack('<ii', int(s), len(body[-1])))
    with open(path, 'wb') as f:
        f.write(struct.pack('<iii', w, h, l) + b''.join(head) + b''.join(body))
