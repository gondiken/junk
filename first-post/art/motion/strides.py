"""Turns recordings of people into the tables of core/src/far/gfx/Gait.java. Usage: strides.py <pybullet_data/data/motions> [Gait.java]

The recordings are the motion files that come with pybullet (pypi.org/project/pybullet, zlib licence). Forward is +x there, up y, right z.
Everything is given as the channels of Motion.java, over one stride that starts when the right foot lands.
"""
import json, sys
import numpy as np

HIP, THIGH, SHIN = .084887, .421546, .409870


def mat(q):
    w, x, y, z = np.asarray(q, float) / np.linalg.norm(q)
    m = np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - w * z), 2 * (x * z + w * y)], [2 * (x * y + w * z), 1 - 2 * (x * x + z * z), 2 * (y * z - w * x)], [2 * (x * z - w * y), 2 * (y * z + w * x), 1 - 2 * (x * x + y * y)]])
    return A @ m @ A.T


A = np.array([[0, 0, 1.], [0, 1, 0], [-1, 0, 0]])      # their axes to ours: right +x, up y, forward -z


def rx(a): c, s = np.cos(a), np.sin(a); return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])


def frame(f):
    """One frame as our channels, and where the ankles are and which way the toes point."""
    pos = A @ np.array(f[1:4]); P = mat(f[4:8]); C = mat(f[8:12]); o = {}
    # Pelvis = Ry(-yaw) Rz(-roll) Rx(-pitch); trunk = Rx(-bend) Rz(-side) Ry(-twist).
    o['roll'] = -np.arcsin(np.clip(P[1, 0], -1, 1)); o['yaw'] = -np.arctan2(-P[2, 0], P[0, 0]); o['pitch'] = -np.arctan2(-P[1, 2], P[1, 1])
    o['side'] = np.arcsin(np.clip(C[0, 1], -1, 1)); o['twist'] = -np.arctan2(C[0, 2], C[0, 0]); o['bend'] = -np.arctan2(C[2, 1], C[1, 1])
    o['up'] = pos[1]; o['x'], o['z'] = pos[0], pos[2]
    for n, hip, arm, d in (('r', 16, 25, 1), ('l', 30, 39, -1)):
        U = mat(f[arm:arm + 4]); e = f[arm + 4]; u = U @ np.array([0, -1., 0]); g = U @ rx(e) @ np.array([0, -1., 0])
        s = np.arcsin(np.clip(-u[2], -1, 1)); ph = np.arctan2(u[0], -u[1])
        c0, s0 = np.cos(-ph), np.sin(-ph); v = rx(-s) @ np.array([[c0, -s0, 0], [s0, c0, 0], [0, 0, 1]]) @ g
        o[n + 'swing'] = s; o[n + 'out'] = d * ph; o[n + 'in'] = d * np.arctan2(-v[0], -v[2]); o[n + 'elbow'] = np.arccos(np.clip(-v[1], -1, 1))
        T = P @ mat(f[hip:hip + 4]); K = T @ rx(f[hip + 4]); F = K @ mat(f[hip + 5:hip + 9])
        o[n + 'ank'] = pos + P @ np.array([d * HIP, 0, 0]) + T @ np.array([0, -THIGH, 0]) + K @ np.array([0, -SHIN, 0]); t = F @ np.array([0, 0, -1.]); o[n + 'toe'] = -np.arcsin(np.clip(t[1], -1, 1))
        o[n + 'knee'] = f[hip + 4]
    return o


def clip(folder, name):
    F = json.load(open(f"{folder}/humanoid3d_{name}.txt"))["Frames"]
    return np.array([x[0] for x in F]), [frame(x) for x in F]


def smooth(v, n, keep):
    """A closed curve through values at equal times, without the jump where the recording was joined."""
    F = np.fft.rfft(v); m = np.arange(len(F)); F = F * np.exp(-(m / keep) ** 4); t = np.arange(n) / n
    return sum((F[j] * np.exp(2j * np.pi * j * t)).real * (1 if j == 0 else 2) for j in range(int(keep * 1.6) + 1)) / len(v)


def stride(folder, name, off):
    """Channels over a stride for both sides taken together, and the way of a foot through the air. off: when a foot leaves the ground."""
    dt, o = clip(folder, name); T = dt[:-1].sum(); at = np.concatenate([[0], np.cumsum(dt[:-1])]) / T; g = np.arange(120) / 120
    get = lambda k: np.interp(g, at, [q[k] if np.isscalar(q[k]) or np.ndim(q[k]) == 0 else 0 for q in o]); half = lambda v: np.roll(v, -60)
    out = [(get(k) + s * half(get(k))) / 2 for k, s in (('up', 1), ('yaw', -1), ('pitch', 1), ('roll', -1), ('bend', 1), ('twist', -1), ('side', -1))]
    out += [(get('r' + k) + half(get('l' + k))) / 2 for k in ('swing', 'out', 'in', 'elbow')]
    out = [smooth(v, N, 5) for v in out]; out[0] = out[0] - out[0].mean()
    # A foot from the ground to the ground, over the ground it covers.
    far = o[-1]['z'] - o[0]['z']; low = min(q['rank'][1] for q in o); way = []
    for foot, lag in (('r', 0), ('l', .5)):
        a = off + (1 - off) * np.arange(N + 1) / N + lag
        def seen(f, step):
            v = np.array([f(q) for q in o]); return np.interp(a % 1, at, v) + step * np.floor(a)
        way.append([seen(lambda q: q[foot + 'ank'][2], far), seen(lambda q: q[foot + 'ank'][1], 0), seen(lambda q: q[foot + 'toe'], 0)])
    z, y, toe = np.mean(way, 0); k = np.array([1, 2, 3, 2, 1.]) / 9; soft = lambda v: np.convolve(np.pad(v, 2, 'edge'), k, 'valid')
    go = (z - z[0]) / (z[-1] - z[0]); y = soft(np.maximum(0, y - low)); a = np.arange(N + 1) / N
    y = y * np.clip(a / .12, 0, 1) * np.clip((1 - a) / .12, 0, 1); go = soft(go); go = (go - go[0]) / (go[-1] - go[0])
    print(name, 'speed %.2f, strides a second %.2f, foot up to %.2f' % (abs(far) / T, 1 / T, y.max()), 'means', [round(float(v.mean()), 2) for v in out])
    return out, [go, y / y.max(), soft(toe)]


N = 32

if __name__ == '__main__':
    rows = []
    for name, off in (('walk', .62), ('run', .27)):
        body, foot = stride(sys.argv[1], name, off)
        for what, t in ((name.upper(), body), (name.upper() + '_FOOT', foot)):
            rows.append(f"    static final short[][] {what} = {{\n" + ",\n".join("        {" + ", ".join(str(int(round(1000 * v))) for v in r) + "}" for r in t) + "};\n")
    if len(sys.argv) > 2:
        open(sys.argv[2], 'w').write("""package far.gfx;

/**
 * How recorded people walk and run, made by art/motion/strides.py. Thousandths of a metre or radian over one stride that starts as the right
 * foot lands: up, yaw, pitch, roll, bend, twist, side, then the right arm's swing, out, in and elbow (the left arm is half a stride on).
 * A foot in the air: share of the way covered, height as a share of the highest, and how far the toes point down.
 */
final class Gait {
""" + "\n".join(rows) + """
    /** A value at a part of the stride, on a smooth curve through the table. */
    static float at(short[] t, float part) {
        int n = t.length; float a = (part - (float) Math.floor(part)) * n; int i = (int) a; float f = a - i;
        return curve(t[(i + n - 1) % n], t[i % n], t[(i + 1) % n], t[(i + 2) % n], f);
    }

    /** The same for a foot on its way, from 0 to 1. */
    static float way(short[] t, float part) {
        int n = t.length - 1; float a = Math.max(0, Math.min(1, part)) * n; int i = Math.min(n - 1, (int) a); float f = a - i;
        return curve(t[Math.max(0, i - 1)], t[i], t[i + 1], t[Math.min(n, i + 2)], f);
    }

    private static float curve(float a, float b, float c, float d, float f) {
        return 0.001f * (b + 0.5f * f * (c - a + f * (2 * a - 5 * b + 4 * c - d + f * (3 * (b - c) + d - a))));
    }
}
""")
