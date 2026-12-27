"""Turns football movements into assets/stunts.bin. Usage: stunts.py <folder "animations" of Google Research Football> assets/stunts.bin

The movements are the ones made for the engine of Google Research Football (github.com/google-research/football, Apache License 2.0),
which Bastiaan Konings Schuiling animated by hand for Gameplay Football. Dives, slides, falls and getting up again are nowhere in the
recordings that clips.py reads. Each clip keeps, sixty times a second: where the hips are (seen from where they stood, x to the right,
z backwards, y above standing height, in legs), the turn of the pelvis, of the chest on it and of the head on that, for either arm the ways of upper arm, forearm and
bend as seen from the chest, for either leg the ways of thigh, shin and kneecap as seen from the pelvis, and the turn of both feet.
"""
import struct, sys
import numpy as np

FPS, LEG = 60, .84
SAVE, UP_FRONT, UP_BACK, UP_BALL, SLIDE, BLOCK, KNEE, CHEST, OVERHEAD, DIVE_HEAD, VOLLEY, TRIP = range(12)
CLIPS = [(SAVE, 'deflect/' + n) for n in (
    'idle/000_ground_holdball', 'idle/000_kneeheight_holdball', 'idle/000_trunk_holdball', 'idle/000_high_holdball', 'idle/000_high_deflect_close', 'idle/000_high_deflect_far', 'idle/000_high_deflect_sideclose',
    'idle/090_ground_holdball_close', 'idle/090_ground_deflect_far', 'idle/090_midheight_holdball_close', 'idle/090_midheight_deflect_far', 'idle/090_trunk_deflect_far', 'idle/090_high_deflect_far', 'walk/045_kneeheight_deflect_far')] + [
    (UP_FRONT, 'movement_special/idle/special/000_stand_up_from_front'), (UP_BACK, 'movement_special/idle/special/000_stand_up_from_back'), (UP_BALL, 'movement_special/idle/special/000_stand_up_from_front_holdball'),
    (SLIDE, 'sliding/idle/000'), (SLIDE, 'sliding/idle/090'), (SLIDE, 'sliding/walk/000'), (SLIDE, 'sliding/sprint/000'), (SLIDE, 'sliding/sprint/000_ballside'),
    (BLOCK, 'interfere/idle/000_front'), (BLOCK, 'interfere/idle/000_side'), (BLOCK, 'interfere/walk/000_stretch'), (BLOCK, 'interfere/sprint/000_reach'),
    (KNEE, 'trap/idle/highballs/000_knee'), (KNEE, 'trap/walk/highballs/000_knee'), (KNEE, 'trap/walk/highballs/000_control_highball_decel'), (KNEE, 'trap/sprint/highballs/000_fromside_kneeheight'),
    (CHEST, 'trap/idle/highballs/000_chest'), (CHEST, 'trap/walk/highballs/000_chest_ballfrombelow'), (CHEST, 'trap/sprint/highballs/000_chest'),
    (OVERHEAD, 'shot/idle/180_bicycle'), (DIVE_HEAD, 'shot/sprint/000_headerdive'),
    (VOLLEY, 'pass/walk/nonbase/000_kneeheight'), (VOLLEY, 'pass/idle/nonbase/090_kneeheight'), (VOLLEY, 'pass/dribble/nonbase/090_highball'), (VOLLEY, 'highpass/walk/045_air_left'),
    (TRIP, 'trip/trip_t3/sprint/000'), (TRIP, 'trip/trip_t3/walk/000_000'), (TRIP, 'trip/trip_t2/idle/000_000'), (TRIP, 'trip/trip_t2/idle/000_180')]
# What hangs from what, and where, standing still: metres, x to the left, y backwards, z up.
TREE = [('body', None, (0, 0, .96)), ('middle', 'body', (0, 0, .15)), ('neck', 'middle', (0, -.03, .5))]
for s, d in (('left', 1), ('right', -1)):
    TREE += [(s + '_shoulder', 'middle', (.16 * d, -.01, .48)), (s + '_elbow', s + '_shoulder', (-.01 * d, 0, -.33)), (s + '_thigh', 'body', (.1 * d, 0, -.05)), (s + '_knee', s + '_thigh', (0, 0, -.42)), (s + '_ankle', s + '_knee', (0, 0, -.42))]
OURS = np.array([[-1, 0, 0], [0, 0, 1], [0, 1, 0.]])


def mat(q):
    x, y, z, w = q / np.linalg.norm(q)
    return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)], [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)], [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])


def load(path):
    keys, ball, props = {}, None, {}
    for line in open(path):
        t = line.strip().split(',')
        if t[0] == 'extension' and t[1] == 'football' and ball is None: ball = (int(t[2]), np.array(t[3:6], float))
        if t[0] == 'extension' or len(t) < 3 or line[0] == '<': continue
        n = 3 if t[0] == 'player' else 4
        keys[t[0]] = [(int(t[i]), np.array(t[i + 1:i + 1 + n], float)) for i in range(1, len(t) - n, n + 1)]
    return keys, ball


def at(k, t):
    if t <= k[0][0]: return k[0][1]
    for (a, u), (b, v) in zip(k, k[1:]):
        if t <= b:
            if len(u) == 4 and u @ v < 0: v = -v
            r = u + (v - u) * (t - a) / (b - a)
            return r / np.linalg.norm(r) if len(u) == 4 else r
    return k[-1][1]


def unit(v): return v / (np.linalg.norm(v) + 1e-9)


def quat(m):
    t = [1 + m[0, 0] + m[1, 1] + m[2, 2], 1 + m[0, 0] - m[1, 1] - m[2, 2], 1 - m[0, 0] + m[1, 1] - m[2, 2], 1 - m[0, 0] - m[1, 1] + m[2, 2]]; i = int(np.argmax(t)); s = 2 * np.sqrt(t[i])
    return np.array([[t[0], m[2, 1] - m[1, 2], m[0, 2] - m[2, 0], m[1, 0] - m[0, 1]], [m[2, 1] - m[1, 2], t[1], m[0, 1] + m[1, 0], m[0, 2] + m[2, 0]],
                     [m[0, 2] - m[2, 0], m[0, 1] + m[1, 0], t[2], m[1, 2] + m[2, 1]], [m[1, 0] - m[0, 1], m[0, 2] + m[2, 0], m[1, 2] + m[2, 1], t[3]]][i]) / s


def bake(path):
    keys, ball = load(path); end = keys['body'][-1][0]; rows = []; hips0 = None
    for t in np.arange(0, end + .01, 100 / FPS):
        P, R = {}, {}
        for n, up, o in TREE:
            q = mat(at(keys[n], t)) if n in keys else np.eye(3)
            if up is None: P[n] = at(keys['player'], t) + np.array(o); R[n] = q
            else: P[n] = P[up] + R[up] @ np.array(o); R[n] = R[up] @ q
        turn = lambda n: OURS @ R[n] @ OURS.T
        hip = OURS @ (P['left_thigh'] + P['right_thigh']) / 2
        if hips0 is None: hips0 = np.array([hip[0], .91, hip[2]])
        pel, che, hea = turn('body'), turn('middle'), turn('neck')
        row = [(hip - hips0) / LEG, quat(pel), quat(pel.T @ che), quat(che.T @ hea)]
        for s in ('right', 'left'):
            a, e = R[s + '_shoulder'], R[s + '_elbow']; u = unit(P[s + '_elbow'] - P[s + '_shoulder']); g = e @ np.array([0, 0, -1.]); w = g - (g @ u) * u; much = np.linalg.norm(w); w0 = a @ np.array([0, -1., 0]); w0 = unit(w0 - (w0 @ u) * u)
            q = np.clip((much - .1) / .3, 0, 1); b = unit(unit(w) * q + w0 * (1 - q))
            row += [che.T @ OURS @ v for v in (u, g, b)]
        for s in ('right', 'left'):
            a = R[s + '_thigh']; u = a @ np.array([0, 0, -1.]); g = R[s + '_knee'] @ np.array([0, 0, -1.]); w = -(g - (g @ u) * u); much = np.linalg.norm(w); w0 = a @ np.array([0, -1., 0])
            q = np.clip((much - .1) / .3, 0, 1); b = unit(unit(w) * q + w0 * (1 - q)); b = unit(b - (b @ u) * u)
            row += [pel.T @ OURS @ v for v in (u, g, b)]
        for s in ('right', 'left'): row.append(quat(turn(s + '_ankle')))
        rows.append(np.concatenate(row))
    v = np.array(rows); assert v.shape[1] == W
    for c in [3, 7, 11] + [W - 8, W - 4]:
        for i in range(1, len(v)):
            if v[i, c:c + 4] @ v[i - 1, c:c + 4] < 0: v[i, c:c + 4] *= -1
    # Keys joined by straight lines jerk; a body does not.
    s = v.copy()
    for i in range(1, len(v) - 1): s[i] = v[max(0, i - 2):i + 3].mean(0) if 2 <= i < len(v) - 2 else v[i - 1:i + 2].mean(0)
    hit, b = (round(ball[0] * FPS / 100), OURS @ ball[1] - np.array([hips0[0], 0, hips0[2]])) if ball else (0, np.zeros(3))
    return s, hit, b


W = 3 + 12 + 18 + 18 + 8
if __name__ == '__main__':
    out = [struct.pack('>H', len(CLIPS))]
    for kind, name in CLIPS:
        v, hit, b = bake('%s/%s.anim' % (sys.argv[1], name))
        out.append(struct.pack('>BHBfff', kind, len(v), hit, *b) + np.clip(np.round(v * 8000), -32767, 32767).astype('>i2').tobytes())
        print(kind, name, 'frames', len(v), 'ball at', hit, np.round(b, 2), 'hips end', np.round(v[-1, :3] * LEG, 2))
    open(sys.argv[2], 'wb').write(b''.join(out)); print(sum(map(len, out)) // 1024, 'KB')
