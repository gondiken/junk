"""The people and beasts in the boats, their hats, boats and lures, as prints. usage: people.py OUT_DIR
Parts face right. Each picture is PX pixels to a unit; joints are listed in PARTS and written to parts.txt."""
import sys
import numpy as np
from scipy.interpolate import splprep, splev
from plants import Leaf, walk, SS
from fish import smooth

PX = 380


def curve(p, closed=True, n=160):
    p = np.asarray(p, float)
    if closed:
        p = np.concatenate([p, p[:1]])
    t, _ = splprep(p.T, s=0, per=closed, k=min(3, len(p) - 1))
    return np.stack(splev(np.linspace(0, 1, n), t), 1)


class Part(Leaf):
    """Points in units, from the picture's top left."""
    def __init__(self, name, w, h):
        super().__init__(int(w * PX), int(h * PX), name)
        yy, xx = np.mgrid[0:self.h, 0:self.w].astype(np.float32)
        self.X, self.Y = xx / SS / PX, yy / SS / PX

    def shape(self, p, v=255):
        self.poly(curve(p) * PX, v)
        return self

    def path(self, p, w0, w1, v=255, n=40):
        self.stroke(curve(p, False, n) * PX, w0 * PX, w1 * PX, v)
        return self

    def spot(self, x, y, r, v=255, ry=None):
        self.dot(x * PX, y * PX, r * PX, v, None if ry is None else ry * PX)
        return self

    def knit(self, size=0.040, flow=None):
        """Rows of small v's; light comes through between the loops."""
        x, y = self.X / size, self.Y / (size * 0.72)
        if flow is not None:
            y = y + flow / (size * 0.72)
        s = np.abs((x % 1) - 0.5) * 2
        k = (y + s * 0.9) % 1
        return 0.55 + 0.45 * smooth(0.0, 0.30, k) * smooth(1.0, 0.72, k) * (0.55 + 0.45 * smooth(0.02, 0.25, s) * smooth(1.0, 0.8, s)) * 1.3

    def weave(self, size=0.022):
        a = np.sin(self.X / size * 6.283), np.sin(self.Y / size * 6.283)
        return 0.78 + 0.12 * a[0] + 0.12 * a[1]

    def straw(self, cx, cy, squash=0.35):
        r = np.hypot(self.X - cx, (self.Y - cy) / squash)
        a = np.arctan2((self.Y - cy) / squash, self.X - cx)
        return 0.70 + 0.30 * np.sin(r / 0.030 * 6.283) * np.sin(a * 46) + 0.12 * np.sin(r / 0.030 * 6.283)


def hair(L, root, tip, n, w, d, seed=1, wob=0.05, v=0.5):
    """Strands from one curve to another."""
    r = np.random.default_rng(seed)
    a, b = curve(root, False, n), curve(tip, False, n)
    for i in range(n):
        m = (a[i] + b[i]) / 2 + r.normal(0, wob, 2)
        L.path([a[i], a[i] * 0.6 + m * 0.4, m, b[i]], w, w * 0.4, n=12)
        if i % 9 == 8:
            L.lay(d, 0.5)
    L.lay(d, 0.5)


def torso(name, tex, belt=False):
    L = Part(name, 0.95, 1.05)
    body = [(.36, .10), (.50, .05), (.62, .12), (.70, .30), (.735, .55), (.72, .80), (.69, 1.0), (.45, 1.03), (.22, 1.0), (.19, .75), (.21, .45), (.26, .22)]
    flow = 0.10 * np.sin((L.X - 0.45) * 3.0)
    L.shape(body)
    L.lay(0.84, 0.7, {'knit': L.knit(flow=flow), 'weave': L.weave(), 'fine': L.knit(0.024, flow)}[tex])
    L.shape(body)
    L.lay(0.18, 5)
    # Collar.
    L.path([(.36, .13), (.48, .175), (.62, .15)], .07, .07)
    L.lay(0.72, 0.6, 0.7 + 0.3 * np.sin(L.X / 0.018 * 6.283))
    if name == 'torso_stripe':
        for y in (.30, .42, .54, .66, .78, .90):
            L.path([(.15, y - .01), (.45, y + .035), (.80, y)], .045, .045)
        L.cut(0.6, 0.62)
    if name == 'torso_oil':
        for y in (.32, .52, .72):
            L.spot(.655, y, .018)
        L.cut(0.4, 0.9)
        L.path([(.60, .15), (.63, .5), (.615, 1.0)], .010, .010)
        L.cut(0.4, 0.6)
    if name == 'torso_vest':
        L.shape([(.30, .16), (.42, .16), (.50, .50), (.49, 1.0), (.24, 1.0), (.21, .60)])
        L.lay(0.6, 0.6, L.weave(0.03))
        L.path([(.27, .62), (.36, .635), (.45, .62)], .012, .012)
        L.cut(0.4)
    return L


def arm(name, tex, upper):
    L = Part(name, 0.80, 0.34)
    t = {'knit': L.knit(), 'weave': L.weave(), 'fine': L.knit(0.024)}[tex]
    if upper:
        L.shape([(.06, .17), (.12, .055), (.30, .045), (.55, .075), (.66, .10), (.70, .17), (.66, .235), (.50, .265), (.25, .29), (.11, .28)])
        L.lay(0.88, 0.7, t)
        L.shape([(.06, .17), (.12, .055), (.30, .045), (.55, .075), (.66, .10), (.70, .17), (.66, .235), (.50, .265), (.25, .29), (.11, .28)])
        L.lay(0.15, 4)
    else:
        sleeve = [(.05, .17), (.09, .09), (.25, .075), (.42, .10), (.475, .115), (.475, .225), (.42, .24), (.22, .255), (.09, .25)]
        L.shape(sleeve)
        L.lay(0.88, 0.7, t)
        L.path([(.47, .105), (.485, .17), (.47, .235)], .045, .045)
        L.lay(0.6, 0.6, 0.7 + 0.3 * np.sin(L.Y / 0.016 * 6.283))
        # A fist round the rod; the bones show a little.
        L.shape([(.48, .115), (.56, .088), (.64, .086), (.692, .13), (.698, .20), (.655, .255), (.55, .255), (.48, .225)])
        L.lay(0.66, 0.6)
        for i in range(4):
            y = .105 + .036 * i
            L.path([(.575, y), (.63, y - .004), (.672, y + .010), (.665, y + .028), (.60, y + .030)], .026, .024)
            L.lay(0.34, 0.5)
        L.path([(.50, .125), (.56, .085), (.62, .092)], .038, .030)
        L.lay(0.45, 0.5)
        for i in range(4):
            y = .112 + .036 * i
            L.path([(.50, .13 + .026 * i), (.54, y + .006), (.575, y + .004)], .009, .009)
        L.lay(0.30, 0.8)
    return L


FACE = [(.30, .93), (.29, .74), (.225, .60), (.205, .44), (.26, .28), (.40, .19), (.545, .205), (.645, .29), (.668, .375), (.660, .43), (.700, .49), (.765, .555), (.752, .595), (.695, .605),
        (.690, .64), (.712, .665), (.690, .695), (.705, .725), (.690, .79), (.62, .845), (.54, .86), (.535, .95), (.42, .98)]


def human(name, nose=0.0, chin=0.0):
    L = Part(name, 1.0, 1.0)
    f = np.array(FACE)
    f[11, 0] += nose
    f[12, 0] += nose * 0.9
    f[17:19, 0] += chin
    L.shape(f)
    L.lay(0.70, 0.7, 0.97 + 0.02 * L.noise(30).clip(-1, 1) + 0.10 * smooth(.75, .30, L.X) * 0)
    L.shape(f)
    L.lay(0.12, 6)
    # Ear.
    L.shape([(.405, .47), (.45, .455), (.475, .50), (.455, .56), (.425, .60), (.405, .55)])
    L.lay(0.45, 0.6)
    L.path([(.42, .49), (.45, .50), (.44, .55)], .010, .006)
    L.cut(0.5, 0.6)
    return L


SAD = False


def eye(L, x=.612, y=.455, smile=True, brow=True, closed=False):
    if closed:
        L.path([(x - .035, y), (x, y + .016), (x + .03, y)], .012, .008)
        L.cut(0.4, 0.95)
    else:
        L.spot(x, y, .034, ry=.024)
        L.lay(0.6, 0.5)
        L.spot(x + .010, y + .002, .0165)
        L.cut(0.35, 1)
        L.spot(x + .015, y - .005, .005)
        L.lay(0.9, 0.3)
        L.path([(x - .036, y - .006), (x, y - .028), (x + .034, y - .008)], .010, .007)
        L.cut(0.35, 0.8)
    if brow:
        L.path([(x - .050, y - .040), (x + .002, y - .072), (x + .045, y - .098)] if SAD else [(x - .045, y - .060), (x + .005, y - .085), (x + .045, y - .062)], .026, .014)
        L.lay(0.75, 0.5)
    # Cheek and mouth.
    if smile:
        L.path([(.612, .694), (.650, .668), (.698, .664)] if SAD else [(.612, .662), (.655, .672), (.700, .655)], .010, .007)
        L.cut(0.4, 0.8)


def heads():
    out = {}
    # You: a beard like a wave.
    L = human('head_beard', 0.012)
    eye(L)
    L.path([(.565, .60), (.545, .62), (.55, .645)], .006, .006)
    L.cut(0.4, 0.4)
    L.shape([(.40, .56), (.45, .66), (.56, .71), (.69, .70), (.755, .78), (.76, .90), (.70, .965), (.58, .975), (.46, .90), (.40, .74)])
    L.lay(0.62, 0.9, 0.9 + 0.1 * L.noise(6).clip(-1, 1))
    hair(L, [(.42, .56), (.46, .66), (.54, .70), (.63, .72), (.690, .705)], [(.40, .74), (.46, .90), (.60, .99), (.72, .97), (.765, .86)], 66, .013, .34, 3, .016)
    hair(L, [(.60, .615), (.66, .612), (.715, .615)], [(.565, .69), (.68, .665), (.775, .665)], 20, .014, .45, 4, .008)
    hair(L, [(.27, .30), (.24, .45), (.27, .60), (.33, .68)], [(.37, .33), (.37, .46), (.385, .57), (.40, .66)], 34, .012, .32, 5, .012)
    out['head_beard'] = L
    # A grandmother with a bun and round glasses.
    L = human('head_gran', 0.0, 0.02)
    eye(L, closed=False)
    hair(L, [(.62, .27), (.50, .20), (.36, .22), (.26, .32), (.23, .46), (.27, .58)], [(.52, .33), (.46, .36), (.42, .40), (.38, .44), (.36, .48), (.36, .54)], 60, .012, .36, 6, .010)
    t = np.linspace(0, 6 * np.pi, 120)
    L.path(np.stack([.185 + (.028 + .0036 * t) * np.cos(t), .27 + (.028 + .0036 * t) * np.sin(t)], 1), .020, .020, n=160)
    L.lay(0.6, 0.6)
    L.ring(.615 * PX, .46 * PX, .058 * PX, .010 * PX)
    L.path([(.56, .455), (.50, .47), (.44, .485)], .009, .009)
    L.lay(0.95, 0.4)
    out['head_gran'] = L
    # A captain with a pipe and side whiskers.
    L = human('head_captain', 0.045, 0.03)
    eye(L)
    hair(L, [(.40, .52), (.42, .62), (.48, .72), (.55, .78)], [(.50, .60), (.54, .70), (.60, .78), (.63, .84)], 40, .013, .40, 7, .016)
    hair(L, [(.27, .30), (.24, .45), (.27, .60)], [(.37, .33), (.37, .46), (.385, .57)], 26, .012, .30, 8, .010)
    L.path([(.69, .665), (.77, .70), (.835, .715)], .018, .020)
    L.shape([(.80, .60), (.895, .60), (.89, .70), (.85, .735), (.81, .70)])
    L.lay(0.92, 0.5)
    out['head_captain'] = L
    # A heron.
    L = Part('head_heron', 1.35, 1.0)
    neck = [(.30, .98), (.31, .80), (.40, .64), (.37, .50), (.33, .40), (.37, .29), (.50, .245), (.62, .29), (.665, .34), (.60, .42), (.52, .47), (.545, .62), (.50, .76), (.52, .98)]
    L.shape(neck)
    L.lay(0.78, 0.7, 0.95 + 0.05 * L.noise(10).clip(-1, 1))
    L.poly(np.array([(.625, .285), (1.27, .395), (.63, .395)]) * PX)
    L.lay(0.88, 0.5)
    L.path([(.63, .345), (.9, .368), (1.24, .393)], .007, .004)
    L.cut(0.3, 0.9)
    for i in range(5):
        L.path([(.45, .27 + .012 * i), (.30, .24 + .02 * i), (.10 - .015 * i, .32 + .05 * i)], .020, .004)
        L.lay(0.5, 0.5)
    for i in range(16):
        x = .34 + .012 * i
        L.path([(x, .74 + .01 * (i % 3)), (x + .01, .85), (x + .02 * ((i % 3) - 1), .985)], .012, .003)
    L.lay(0.4, 0.5)
    L.path([(.43, .35), (.52, .31), (.61, .285)] if SAD else [(.42, .33), (.52, .30), (.62, .335)], .030, .016)
    L.cut(0.6, 0.75)
    L.spot(.555, .338, .030)
    L.lay(0.95, 0.4)
    L.spot(.560, .338, .014)
    L.cut(0.3)
    out['head_heron'] = L
    # A cat.
    L = Part('head_cat', 1.0, 1.0)
    L.shape([(.30, .95), (.28, .75), (.22, .60), (.21, .42), (.235, .30), (.30, .14), (.375, .25), (.47, .25), (.535, .13), (.60, .30), (.655, .42), (.725, .50), (.745, .55), (.72, .62), (.65, .67), (.56, .71), (.55, .95)])
    L.lay(0.78, 0.7, 0.95 + 0.05 * L.noise(9).clip(-1, 1))
    for i, (a, b, c) in enumerate([((.34, .27), (.36, .33), (.35, .39)), ((.40, .255), (.42, .32), (.42, .38)), ((.465, .26), (.475, .32), (.485, .37)), ((.22, .48), (.29, .50), (.36, .48)), ((.23, .58), (.30, .585), (.37, .56)), ((.29, .70), (.38, .69), (.46, .66)), ((.30, .80), (.40, .79), (.50, .76))]):
        L.path([a, b, c], .026, .008)
    L.cut(0.6, 0.65)
    L.shape([(.295, .20), (.33, .27), (.285, .30)])
    L.shape([(.535, .18), (.565, .28), (.505, .27)])
    L.cut(0.6, 0.5)
    L.spot(.590, .435, .036, ry=.032)
    L.lay(0.9, 0.4)
    L.spot(.598, .435, .009, ry=.027)
    L.cut(0.3)
    if SAD:
        L.path([(.545, .425), (.590, .408), (.640, .400)], .034, .026)
        L.lay(0.78, 0.5)
        L.path([(.550, .440), (.592, .425), (.632, .418)], .008, .008)
        L.cut(0.4, 0.8)
    L.shape([(.70, .505), (.75, .52), (.735, .555), (.705, .54)])
    L.cut(0.4, 0.7)
    L.path([(.72, .57), (.685, .585), (.635, .625)] if SAD else [(.72, .57), (.69, .60), (.63, .595)], .010, .006)
    L.cut(0.4, 0.8)
    for a in (-.10, .0, .10):
        L.path([(.68, .575), (.80, .575 + a * .6), (.95, .60 + a * 1.5)], .006, .003)
    L.lay(0.85, 0.3)
    out['head_cat'] = L
    # A walrus.
    L = Part('head_walrus', 1.0, 1.0)
    L.shape([(.24, .95), (.20, .72), (.20, .48), (.28, .28), (.42, .20), (.56, .25), (.66, .36), (.77, .44), (.82, .54), (.78, .64), (.68, .68), (.62, .76), (.60, .95)])
    L.lay(0.72, 0.7, 0.94 + 0.05 * L.noise(16).clip(-1, 1))
    for p in ([(.27, .62), (.35, .67), (.45, .66)], [(.26, .74), (.36, .79), (.48, .77)], [(.30, .36), (.33, .42), (.32, .50)]):
        L.path(p, .012, .006)
    L.cut(0.6, 0.6)
    for x in (.70, .635):
        L.path([(x, .63), (x + .025, .78), (x - .005, .95)], .046, .010)
        L.lay(0.85, 0.5)
    L.shape([(.62, .52), (.72, .47), (.83, .53), (.82, .63), (.72, .675), (.63, .63)])
    L.lay(0.5, 0.6)
    r = np.random.default_rng(5)
    for i in range(26):
        x, y = .66 + .14 * r.random(), .54 + .09 * r.random()
        L.path([(x, y), (x + .02, y + .05), (x + .03 + .03 * r.random(), y + .11)], .006, .003)
    L.cut(0.3, 0.55)
    L.shape([(.785, .475), (.83, .495), (.815, .525), (.785, .515)])
    L.cut(0.4, 0.8)
    eye(L, .60, .405, False, True)
    out['head_walrus'] = L
    return out


def hats():
    """The brim's middle sits at (.5, .62) of each hat."""
    o = {}
    def straw(name, crown, brim, tilt, band=True, squash=0.17):
        L = Part(name, 1.0, 0.8)
        a = np.linspace(0, 2 * np.pi, 40)[:-1]
        L.poly(np.stack([.5 + brim * np.cos(a), .60 + tilt * np.cos(a) + brim * squash * np.sin(a)], 1) * PX)
        L.lay(0.80, 0.6, L.straw(.5, .60, squash))
        L.poly(np.stack([.5 + brim * np.cos(a), .60 + tilt * np.cos(a) + brim * squash * np.sin(a)], 1) * PX)
        L.lay(0.40, 0.8)
        L.shape(crown)
        L.lay(0.85, 0.6, L.weave(0.030))
        if band:
            L.path([(crown[0][0], .565), (.5, .60), (crown[-1][0], .565)], .055, .055)
            L.cut(0.5, 0.75)
        return L
    o['hat_straw'] = straw('hat_straw', [(.315, .60), (.33, .42), (.40, .33), (.50, .31), (.60, .33), (.67, .42), (.685, .60)], .40, .012)
    o['hat_wide'] = straw('hat_wide', [(.36, .60), (.40, .45), (.50, .36), (.60, .45), (.64, .60)], .485, -.01, False, .13)
    L = Part('hat_wool', 1.0, 0.8)
    L.shape([(.265, .66), (.27, .48), (.36, .34), (.50, .295), (.63, .36), (.70, .50), (.70, .64)])
    L.lay(0.85, 0.6, L.knit(0.05, 0.16 * np.abs(L.X - .5)))
    L.path([(.255, .655), (.48, .69), (.72, .625)], .10, .10)
    L.lay(0.75, 0.5, 0.65 + 0.35 * np.sin(L.X / 0.028 * 6.283))
    r = np.random.default_rng(2)
    for i in range(90):
        a = r.random() * 6.283
        L.path([(.48, .25), (.48 + .05 * np.cos(a), .25 + .05 * np.sin(a)), (.48 + .085 * np.cos(a), .25 + .085 * np.sin(a))], .008, .003, n=4)
    L.lay(0.6, 0.4)
    o['hat_wool'] = L
    L = Part('hat_cap', 1.0, 0.8)
    L.shape([(.27, .60), (.22, .44), (.33, .345), (.52, .32), (.70, .38), (.745, .46), (.69, .60)])
    L.lay(0.86, 0.6, L.weave(0.02))
    L.path([(.275, .60), (.48, .625), (.69, .595)], .075, .075)
    L.lay(0.5, 0.5)
    L.path([(.275, .575), (.48, .60), (.69, .57)], .008, .008)
    L.cut(0.3, 0.8)
    L.shape([(.62, .62), (.72, .60), (.83, .665), (.78, .70), (.68, .67)])
    L.lay(0.92, 0.5)
    L.ring(.60 * PX, .49 * PX, .035 * PX, .010 * PX)
    L.path([(.60, .45), (.60, .49), (.60, .54)], .010, .010)
    L.cut(0.3, 0.9)
    o['hat_cap'] = L
    L = Part('hat_oil', 1.0, 0.8)
    L.shape([(.31, .60), (.33, .42), (.43, .32), (.56, .33), (.65, .43), (.67, .60)])
    L.lay(0.80, 0.6, 0.97 + 0.03 * L.noise(12))
    L.shape([(.08, .78), (.14, .69), (.31, .58), (.50, .595), (.67, .57), (.80, .60), (.83, .645), (.66, .645), (.46, .665), (.30, .69), (.16, .79)])
    L.lay(0.82, 0.6)
    for x in (.42, .50, .58):
        L.path([(x, .335 + .5 * (x - .5) ** 2), (.5 + (x - .5) * 1.5, .46), (.5 + (x - .5) * 1.7, .585)], .008, .008)
    L.cut(0.3, 0.6)
    o['hat_oil'] = L
    L = Part('hat_flowers', 1.0, 0.8)
    a = np.linspace(0, 2 * np.pi, 40)[:-1]
    L.poly(np.stack([.5 + .44 * np.cos(a), .60 + .02 * np.cos(a) + .070 * np.sin(a)], 1) * PX)
    L.lay(0.55, 0.6, L.straw(.5, .60, .16))
    L.shape([(.33, .60), (.35, .44), (.50, .36), (.65, .44), (.67, .60)])
    L.lay(0.5, 0.6, L.weave(0.03))
    r = np.random.default_rng(9)
    for i in range(9):
        x, y = .33 + .043 * i, .555 + .012 * np.sin(i * 2.2)
        n = 5 + i % 3
        s = .040 + .016 * r.random()
        for q in range(n):
            b = q * 6.283 / n + i
            L.spot(x + s * .62 * np.cos(b), y - .02 + s * .62 * np.sin(b), s * .42)
        L.lay(0.55, 0.4)
        L.spot(x, y - .02, s * .28)
        L.cut(0.3, 0.8)
    o['hat_flowers'] = L
    L = Part('hat_top', 1.0, 0.8)
    L.poly(np.array([(.35, .60), (.325, .12), (.68, .12), (.655, .60)]) * PX)
    L.lay(0.80, 0.6, 0.97 + 0.03 * L.noise(8))
    L.poly(np.array([(.342, .555), (.337, .47), (.667, .47), (.661, .555)]) * PX)
    L.cut(0.4, 0.40)
    L.poly(np.stack([.5 + .29 * np.cos(a), .60 + .045 * np.sin(a)], 1) * PX)
    L.lay(0.88, 0.5)
    L.path([(.35, .52), (.24, .33), (.27, .10)], .012, .004)
    for q in range(22):
        t = q / 22
        x, y = .33 - .085 * np.sin(t * 2.2), .50 - .40 * t
        for s in (-1, 1):
            L.path([(x, y), (x + s * .03, y - .02), (x + s * .05, y - .05)], .006, .002, n=5)
    L.lay(0.6, 0.4)
    o['hat_top'] = L
    return o


def legs():
    """For the jetty and the ice: thigh, and shin with a boot."""
    o = {}
    L = Part('thigh', 0.80, 0.34)
    L.shape([(.05, .17), (.12, .05), (.35, .05), (.60, .08), (.70, .17), (.60, .26), (.35, .29), (.12, .29)])
    L.lay(0.72, 0.7, L.weave(0.018))
    o['thigh'] = L
    L = Part('shin', 0.95, 0.42)
    L.shape([(.05, .15), (.10, .07), (.30, .06), (.50, .08), (.50, .235), (.30, .245), (.10, .24)])
    L.lay(0.72, 0.7, L.weave(0.018))
    # The boot points down the picture's right end and up its toe.
    L.shape([(.44, .055), (.60, .06), (.76, .05), (.88, .06), (.895, .14), (.885, .30), (.86, .385), (.78, .385), (.745, .27), (.60, .25), (.44, .255)])
    L.lay(0.86, 0.7, 0.96 + 0.03 * L.noise(9))
    L.path([(.90, .06), (.912, .20), (.89, .385)], .022, .022)
    L.lay(0.8, 0.5)
    o['shin'] = L
    return o


def boats():
    """Side on, 3.4 units long; the seat's top is at (1.7, .30)."""
    o = {}
    def hull(name, shape, planks, tex=1):
        L = Part(name, 3.5, 0.95)
        s = curve(shape, True, 220)
        L.poly(s * PX)
        g = 0.88 + 0.10 * L.noise(9).clip(-1.5, 1.5) * tex + 0.05 * np.sin(L.Y * 240 + 3 * L.noise(30))
        L.lay(0.72, 0.8, g)
        return L
    base = [(.05, .16), (.40, .27), (1.0, .345), (1.75, .365), (2.5, .335), (3.1, .24), (3.45, .10), (3.36, .32), (3.12, .60), (2.65, .77), (1.75, .82), (.85, .77), (.38, .58), (.15, .36)]
    def lines(L, n, y0, y1, depth):
        for i in range(n):
            t = (i + 1) / (n + 1)
            x = np.linspace(0.16 + .10 * t, 3.34 - .12 * t, 60)
            y = y0 + (y1 - y0) * t + depth * (1 - ((x - 1.75) / 1.75) ** 2) * (1 - .35 * t) - .02
            L.stroke(np.stack([x, y], 1) * PX, .012 * PX, .012 * PX)
        L.cut(0.4, 0.80)
    def rail(L, w=.045):
        x = np.linspace(.05, 3.45, 80)
        top = np.interp(x, [.05, .40, 1.0, 1.75, 2.5, 3.1, 3.45], [.16, .27, .345, .365, .335, .24, .10])
        L.stroke(np.stack([x, top + .01], 1) * PX, w * PX, w * PX)
        L.lay(0.75, 0.5)
    L = hull('boat_plank', base, 4)
    lines(L, 4, .18, .56, .19)
    for x in np.arange(.5, 3.2, .30):
        L.spot(x, .50, .010)
        L.spot(x + .1, .63, .010)
    L.cut(0.3, 0.9)
    rail(L)
    o['boat_plank'] = L
    # Bark canoe, sewn.
    c = [(.10, .02), (.30, .25), (1.0, .36), (1.75, .375), (2.5, .36), (3.2, .25), (3.40, .02), (3.44, .30), (3.22, .60), (2.6, .72), (1.75, .75), (.9, .72), (.28, .60), (.06, .30)]
    L = hull('boat_canoe', c, 0)
    for x in (.75, 1.45, 2.1, 2.8):
        L.path([(x, .34), (x + .03, .52), (x - .02, .74)], .012, .012)
    L.cut(0.4, 0.75)
    for x in np.arange(.35, 3.2, .075):
        y = np.interp(x, [.30, 1.0, 1.75, 2.5, 3.2], [.25, .36, .375, .36, .25])
        L.path([(x, y + .035), (x + .02, y + .065), (x + .04, y + .10)], .014, .014, n=4)
    L.lay(0.8, 0.4)
    r = np.random.default_rng(4)
    for i in range(60):
        x, y = .4 + 2.7 * r.random(), .46 + .22 * r.random()
        L.path([(x, y), (x + .03, y), (x + .07, y + .004)], .006, .004, n=4)
    L.cut(0.3, 0.6)
    o['boat_canoe'] = L
    # A round basket boat.
    c = [(.55, .20), (1.1, .30), (1.75, .33), (2.4, .30), (2.95, .20), (2.98, .42), (2.75, .68), (2.3, .82), (1.75, .86), (1.2, .82), (.75, .68), (.52, .42)]
    L = Part('boat_basket', 3.5, 0.95)
    L.poly(curve(c, True, 200) * PX)
    wv = np.sin(L.X / .055 * 6.283 + np.pi * np.floor(L.Y / .042)) * np.sin(L.Y / .042 * 6.283 / 2)
    L.lay(0.84, 0.6, 0.55 + 0.42 * np.abs(wv))
    x = np.linspace(.53, 2.97, 60)
    L.stroke(np.stack([x, np.interp(x, [.55, 1.1, 1.75, 2.4, 2.95], [.20, .30, .33, .30, .20])], 1) * PX, .07 * PX, .07 * PX)
    L.lay(0.8, 0.5, 0.75 + 0.25 * np.sin((L.X + L.Y) / .05 * 6.283))
    o['boat_basket'] = L
    # A dory, clinker built, with a painted stripe and an eye at the bow.
    L = hull('boat_dory', [(.02, .10), (.40, .25), (1.0, .34), (1.75, .365), (2.5, .33), (3.1, .20), (3.48, .0), (3.30, .34), (3.0, .68), (2.6, .80), (1.75, .82), (.9, .80), (.5, .68), (.22, .38)], 3)
    lines(L, 5, .16, .60, .19)
    x = np.linspace(.12, 3.38, 60)
    L.stroke(np.stack([x, np.interp(x, [.05, .40, 1.0, 1.75, 2.5, 3.1, 3.45], [.19, .33, .42, .445, .41, .28, .10])], 1) * PX, .07 * PX, .07 * PX)
    L.cut(0.4, 0.85)
    L.spot(3.02, .42, .085, ry=.065)
    L.lay(0.95, 0.5)
    L.spot(3.04, .42, .036)
    L.cut(0.4)
    rail(L)
    o['boat_dory'] = L
    # A dragon-necked long boat.
    L = hull('boat_dragon', [(.10, .0), (.22, .18), (.60, .30), (1.2, .36), (1.75, .37), (2.3, .36), (2.9, .30), (3.18, .16), (3.28, .02), (3.46, .02), (3.40, .30), (3.15, .60), (2.6, .75), (1.75, .79), (.9, .75), (.35, .60), (.12, .30), (.02, .05)], 3)
    lines(L, 4, .20, .55, .18)
    for i in range(7):
        x = .72 + .345 * i
        L.spot(x, .455 - .02 * abs(i - 3) * .5, .13)
        L.lay(0.5, 0.5, 0.75 + 0.35 * np.sin(np.arctan2(L.Y - .455, L.X - x) * 8))
        L.ring(x * PX, (.455 - .02 * abs(i - 3) * .5) * PX, .13 * PX, .02 * PX)
        L.spot(x, .455 - .02 * abs(i - 3) * .5, .035)
        L.lay(0.8, 0.4)
    rail(L)
    o['boat_dragon'] = L
    return o


def lures():
    """Each hangs from its eye at the top middle, .5 units wide."""
    o = {}
    def hook(L, x, y, s=1.0):
        L.path([(x, y), (x + .004, y + .08 * s), (x + .002, y + .15 * s), (x - .035 * s, y + .185 * s), (x - .070 * s, y + .155 * s), (x - .066 * s, y + .115 * s)], .017, .010)
        L.path([(x - .066 * s, y + .115 * s), (x - .060 * s, y + .128 * s), (x - .044 * s, y + .143 * s)], .010, .004)
    def eyelet(L):
        L.ring(.25 * PX, .045 * PX, .026 * PX, .012 * PX)
    L = Part('lure_worm', 0.5, 0.55)
    eyelet(L)
    hook(L, .25, .07, 1.5)
    L.lay(0.95, 0.4)
    L.path([(.33, .15), (.26, .18), (.22, .24), (.28, .30), (.23, .36), (.14, .36), (.10, .43), (.16, .50)], .062, .036, n=60)
    L.lay(0.82, 0.5, 0.78 + 0.22 * np.sin((L.X * 0.6 + L.Y) / .017 * 6.283))
    o['lure_worm'] = L
    L = Part('lure_feather', 0.5, 0.55)
    eyelet(L)
    hook(L, .25, .07, 1.3)
    L.lay(0.95, 0.4)
    L.path([(.25, .08), (.25, .15), (.24, .24)], .055, .040)
    L.lay(0.8, 0.4, 0.7 + 0.3 * np.sin(L.Y / .020 * 6.283))
    for s, a0 in ((-1, .55), (1, .55), (-1, 1.0), (1, 1.0)):
        for i in range(30):
            t = i / 30
            x, y = .25 + s * np.sin(a0) * .26 * t, .11 - np.cos(a0) * .10 * t + .03 * t
            L.path([(x, y), (x + s * .030, y + .035), (x + s * .045, y + .085 * (1 - .4 * t))], .007, .003, n=5)
        L.lay(0.5, 0.4)
    for i in range(18):
        a = (i - 8.5) / 8.5
        L.path([(.25, .10), (.25 + a * .10, .13), (.25 + a * .17, .19)], .006, .003, n=6)
    L.lay(0.6, 0.4)
    o['lure_feather'] = L
    L = Part('lure_spoon', 0.5, 0.55)
    eyelet(L)
    L.ring(.25 * PX, .10 * PX, .022 * PX, .010 * PX)
    L.lay(0.95, 0.4)
    L.shape([(.25, .115), (.31, .16), (.335, .25), (.31, .34), (.25, .385), (.19, .34), (.165, .25), (.19, .16)])
    L.lay(0.95, 0.5, 0.80 + 0.20 * smooth(.33, .20, L.X))
    L.path([(.285, .18), (.30, .25), (.285, .32)], .018, .012)
    L.cut(0.6, 0.5)
    hook(L, .25, .385, .95)
    hook(L, .262, .385, .8)
    L.lay(0.95, 0.4)
    o['lure_spoon'] = L
    L = Part('lure_minnow', 0.62, 0.34)
    # This one hangs from its nose, at the right.
    L.shape([(.56, .13), (.50, .075), (.38, .05), (.24, .075), (.11, .13), (.24, .195), (.38, .215), (.50, .185)])
    L.lay(0.85, 0.5)
    L.shape([(.12, .13), (.02, .06), (.045, .13), (.02, .20)])
    L.lay(0.7, 0.5)
    for i in range(4):
        L.path([(.20 + .065 * i, .075), (.215 + .065 * i, .13), (.20 + .065 * i, .185)], .017, .012)
    L.cut(0.4, 0.8)
    L.ring(.485 * PX, .115 * PX, .025 * PX, .010 * PX)
    L.spot(.485, .115, .010)
    L.cut(0.3)
    L.ring(.585 * PX, .13 * PX, .022 * PX, .010 * PX)
    for x in (.40, .20):
        hook(L, x, .205, .55)
        L.path([(x, .205), (x + .003, .26), (x + .035, .30), (x + .045, .265)], .012, .006)
    L.lay(0.9, 0.4)
    o['lure_minnow'] = L
    L = Part('lure_string', 0.5, 1.10)
    eyelet(L)
    L.path([(.25, .07), (.25, .5), (.25, 1.0)], .008, .008)
    for q in range(3):
        y, s = .20 + .28 * q, 1 if q % 2 else -1
        L.path([(.25, y - .05), (.25 + s * .05, y - .02), (.25 + s * .11, y)], .008, .008)
        hook(L, .25 + s * .11, y, .75)
        L.lay(0.9, 0.4)
        for i in range(12):
            L.path([(.25 + s * .11, y), (.25 + s * (.10 + .012 * (i - 5)), y + .07), (.25 + s * (.09 + .018 * (i - 5)), y + .13)], .008, .003, n=6)
        L.lay(0.6, 0.4)
    L.shape([(.25, .93), (.285, .98), (.28, 1.05), (.25, 1.075), (.22, 1.05), (.215, .98)])
    L.lay(0.95, 0.4)
    o['lure_string'] = L
    L = Part('lure_lamp', 0.5, 0.62)
    eyelet(L)
    L.path([(.17, .12), (.25, .075), (.33, .12)], .016, .016)
    L.shape([(.17, .12), (.33, .12), (.36, .20), (.36, .30), (.33, .38), (.17, .38), (.14, .30), (.14, .20)])
    L.lay(0.60, 0.5)
    L.spot(.25, .25, .055, ry=.075)
    L.lay(1.0, 1.6)
    for x in (.175, .25, .325):
        L.path([(x, .12), (.25 + (x - .25) * 1.35, .25), (x, .38)], .012, .012)
    L.path([(.16, .12), (.25, .115), (.34, .12)], .022, .022)
    L.path([(.16, .38), (.25, .385), (.34, .38)], .022, .022)
    L.lay(0.95, 0.4)
    hook(L, .25, .39, 1.0)
    L.lay(0.95, 0.4)
    o['lure_lamp'] = L
    return o


def stand():
    o = {}
    # The jetty's end: planks on posts; its top is at y .12, its right end at x 2.9.
    L = Part('jetty', 3.0, 2.2)
    for x in (.35, 1.45, 2.55):
        L.path([(x, .20), (x + .01, 1.1), (x - .01, 2.19)], .17, .20)
        L.lay(0.62, 0.8, 0.86 + 0.12 * L.noise(6).clip(-1.5, 1.5) + 0.06 * np.sin(L.X * 260))
    L.path([(.36, 1.05), (.9, .6), (1.44, .28)], .07, .07)
    L.path([(1.46, .28), (2.0, .65), (2.54, 1.05)], .07, .07)
    L.lay(0.4, 0.7)
    for i in range(12):
        x = .02 + .24 * i
        L.poly(np.array([(x, .10), (x + .222, .10), (x + .222, .24), (x, .24)]) * PX)
        L.lay(0.66 + .10 * (i % 3), 0.5, 0.9 + 0.1 * L.noise(7).clip(-1.5, 1.5))
        L.spot(x + .11, .165, .012)
    L.cut(0.3, 0.8)
    o['jetty'] = L
    L = Part('stool', 0.8, 0.65)
    for a, b in ((.18, .10), (.62, .70), (.40, .42)):
        L.path([(a, .10), ((a + b) / 2, .35), (b, .63)], .05, .04)
    L.path([(.15, .42), (.40, .43), (.65, .42)], .03, .03)
    L.lay(0.7, 0.6)
    L.shape([(.05, .10), (.20, .05), (.60, .05), (.75, .10), (.60, .15), (.20, .15)])
    L.lay(0.8, 0.6, L.weave(0.03))
    o['stool'] = L
    L = Part('lantern', 0.5, 0.85)
    L.path([(.13, .26), (.12, .08), (.25, .03), (.38, .08), (.37, .26)], .016, .016)
    L.lay(0.8, 0.5)
    L.shape([(.15, .30), (.35, .30), (.41, .44), (.36, .62), (.14, .62), (.09, .44)])
    L.lay(0.40, 0.6)
    L.shape([(.25, .36), (.295, .46), (.28, .55), (.22, .55), (.205, .46)])
    L.lay(1.0, 1.0)
    L.path([(.12, .29), (.25, .22), (.38, .29)], .055, .055)
    L.path([(.10, .66), (.25, .67), (.40, .66)], .09, .09)
    L.lay(0.85, 0.5)
    o['lantern'] = L
    return o


if __name__ == '__main__':
    parts = {}
    for n, t in (('torso_knit', 'knit'), ('torso_stripe', 'fine'), ('torso_oil', 'weave'), ('torso_vest', 'fine')):
        parts[n] = torso(n, t)
    for n in ('knit', 'fine', 'weave'):
        parts['upper_' + n] = arm('upper_' + n, n, True)
        parts['fore_' + n] = arm('fore_' + n, n, False)
    for f in (heads, hats, legs, boats, lures, stand):
        parts.update(f())
    # The same heads for whoever has lost: brows up in the middle, mouth down.
    SAD = True
    parts.update((n + '_low', L) for n, L in heads().items())
    for n, L in parts.items():
        L.out(0.04, fade=False).save('%s/%s.png' % (sys.argv[1], n))
