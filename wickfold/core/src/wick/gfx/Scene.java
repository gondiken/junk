package wick.gfx;

import java.util.ArrayList;
import java.util.List;
import wick.sim.*;

/** Everything that stands on the land, back to front: trees, walls, the folds, and the animals of a running game. */
public final class Scene {
    /** Which tree grows where. */
    private static final String[] TREE = {"oak", "willow", "pine", "cypress", "pine", "bare"};

    private static final class Prop {
        Art.Piece p;
        float x, y, s = 1, flip = 1, turn, up;
        int tint = -1;
        /** Tall ones thin out when somebody walks behind them. */
        boolean tall;
        float show = 1;
        String kind;
        float shade = 0.6f;
        float sway;
        /** Part of a gate: the lamp at its place, or a piece of it. */
        Land.Gate gate;
        float swing;
    }

    public final Land land;
    private final Art art;
    private final List<Prop> props = new ArrayList<Prop>();
    private final Art.Piece blob, sails, plank;
    public World world;
    public Puppet[] flock = new Puppet[0], dogs = new Puppet[0], wolves = new Puppet[0];
    public Keeper[] keepers = new Keeper[0];
    private final float[] keeperX, keeperY, wolfDim;
    private final int region;
    private float time;
    /** Nothing but the lamp: what must be seen has a light of its own. And where the ram struck: place and seconds since. */
    public boolean dark;
    public int lit;
    public float dustX, dustY, dust = 9;

    public Scene(Art art, Land land) {
        this.art = art;
        this.land = land;
        region = land.region - 1;
        blob = art.get("blob");
        sails = art.get("sails");
        plank = art.get("plank");
        keeperX = new float[land.folds.size()];
        keeperY = new float[land.folds.size()];
        wolfDim = new float[8];
        plant();
    }

    private Prop add(String name, float x, float y, float s, int seed) {
        Prop q = new Prop();
        q.p = art.one(name, seed);
        q.x = x;
        q.y = y;
        q.s = s;
        q.kind = name;
        q.flip = (seed & 1) == 0 ? 1 : -1;
        props.add(q);
        return q;
    }

    private static float chance(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65536f;
    }

    private void plant() {
        for (int i = 0; i < land.things.size(); i++) {
            Land.Thing t = land.things.get(i);
            String k = t.kind;
            boolean tree = k.equals("oak") || k.equals("willow") || k.equals("pine") || k.equals("cypress") || k.equals("bare");
            Prop p = add(k, t.x, t.y + (k.equals("rock") ? 0.35f : k.equals("house") || k.equals("mill") ? 0.75f : 0), k.equals("house") ? 1.05f : k.equals("rock") ? 0.95f : tree ? 0.86f : 0.95f, t.seed);
            p.tall = tree || k.equals("house") || k.equals("mill");
            p.shade = k.equals("house") || k.equals("mill") ? 1.4f : tree ? 0.8f : k.equals("rock") ? 0.75f : 0.35f;
            if (k.equals("house") || k.equals("mill")) p.flip = 1;
            if (tree) p.sway = 0.012f;
        }
        // Woods: trees where there is more wood behind them, bushes along the southern side, so that nothing hides the grass.
        String tree = TREE[region];
        int row = 0;
        for (float y = 0.35f; y < land.h; y += 0.62f, row++)
            for (float x = (row & 1) * 0.42f + 0.1f; x < land.w; x += 0.85f) {
                int a = (int) (x * 100), b = (int) (y * 100);
                float px = x + (chance(a, b) - 0.5f) * 0.4f, py = y + (chance(b, a) - 0.5f) * 0.3f;
                if (land.at(land.wood, px, py) > -0.32f) continue;
                boolean deep = py < 1.9f || land.at(land.wood, px, py - 1.0f) < -0.1f && land.at(land.wood, px, py - 1.9f) < 0.1f;
                int seed = (int) (chance(a + 7, b) * 1000);
                Prop p = deep ? add(tree, px, py, 0.68f + 0.16f * chance(b, a + 3), seed) : add(region == 2 ? "rock" : "hedge", px, py, region == 2 ? 0.62f : 0.95f, seed);
                p.tall = deep;
                p.shade = 0.6f;
                if (deep) p.sway = 0.010f;
                if (!deep && region == 5) p.tint = 0xFFC8A8E8;
                if (!deep && region == 4) p.tint = 0xFF90B0D8;
            }
        // Walls stand as rows of pieces.
        for (int i = 0; i < land.walls.size(); i++) {
            Land.Wall w = land.walls.get(i);
            float dx = w.bx - w.ax, dy = w.by - w.ay, l = (float) Math.sqrt(dx * dx + dy * dy);
            boolean across = Math.abs(dx) > Math.abs(dy);
            if (w.kind == Land.GATE) {
                gate(w);
                continue;
            }
            String k = w.kind == Land.STONE ? "stone" : w.kind == Land.HEDGE ? "hedge" : w.kind == Land.FENCE ? "fence" : "pen";
            float gap = across ? w.kind == Land.HEDGE ? 0.56f : w.kind == Land.STONE ? 0.66f : 0.74f : w.kind == Land.HEDGE ? 0.46f : w.kind == Land.STONE ? 0.36f : 0.42f;
            int n = Math.max(1, Math.round(l / gap));
            for (int j = 0; j < n; j++) {
                float t = (j + 0.5f) / n;
                Prop p = add(k, w.ax + dx * t, w.ay + dy * t + 0.10f, 1, i * 5 + j);
                // Seen from its end, a fence is narrow.
                if (!across && (w.kind == Land.FENCE || w.kind == Land.PEN)) p.flip *= 0.30f;
                else if (across && (w.kind == Land.FENCE || w.kind == Land.PEN)) p.flip *= l / n / gap;
                p.shade = 0.45f;
                if (region == 5 && w.kind == Land.STONE) p.tint = 0xFFC8B0E0;
                if (region == 1 && w.kind == Land.HEDGE) p.tint = 0xFFB8E8D0;
                if (region == 4) p.tint = 0xFFB0C0E0;
            }
        }
        for (int i = 0; i < land.folds.size(); i++) {
            Land.Fold f = land.folds.get(i);
            float mx = f.mouthX(), my = f.mouthY(), sx = Math.abs(f.outY) * Land.Fold.HALF, sy = Math.abs(f.outX) * Land.Fold.HALF;
            add("post", mx - sx, my - sy + 0.12f, 0.9f, 0).flip = 1;
            add("post", mx + sx, my + sy + 0.12f, 0.9f, 0).flip = 1;
            if (f.outX == 0) {
                Prop l = add("lintel", mx, my + 0.13f, 0.98f, 0);
                l.up = 1.62f;
                l.flip = 1;
                l.shade = 0;
                Prop q = add("lamp.1", mx, my + 0.14f, 0.95f, 0);
                q.up = 1.66f;
                q.flip = 1;
                q.shade = 0;
                q.sway = 0.07f;
            } else {
                Prop q = add("lamp.1", mx, my - sy + 0.14f, 0.95f, 0);
                q.up = 1.75f;
                q.flip = 1;
                q.shade = 0;
                q.sway = 0.07f;
            }
            if (f.takes != Land.ANY) {
                String[] names = {"", "banner.pale", "banner.dark", "banner.mine", "banner.theirs"};
                for (int q = -1; q <= 1; q += 2) {
                    Prop b = add(names[f.takes], mx + (f.outX == 0 ? q * 1.68f : 0), my + (f.outX == 0 ? 0 : q * 1.75f) + 0.15f, 0.9f, 0);
                    b.up = 1.12f;
                    b.flip = 1;
                    b.shade = 0;
                    b.sway = 0.03f;
                }
            }
            // The shepherd waits beside the opening, on the side with more room.
            float side = f.x < land.w / 2f ? 1 : -1;
            keeperX[i] = f.outX == 0 ? mx + side * 2.55f : mx + f.outX * 0.35f;
            keeperY[i] = f.outX == 0 ? my + f.outY * 0.25f : my + (f.y > 5 ? -2.35f : 2.45f);
            if (f.outX == 0 && (keeperX[i] < 0.6f || keeperX[i] > land.w - 0.6f || land.at(land.water, keeperX[i], keeperY[i]) < 0.3f)) keeperX[i] = mx - side * 2.55f;
        }
        // A few tufts and flowers where nothing else is; quiet ones.
        for (int i = 0; i < land.w * land.h / 9; i++) {
            float x = chance(i, 11) * land.w, y = chance(i, 23) * land.h;
            if (land.shut(x, y, 0.45f) || land.at(land.path, x, y) < 0.3f || x < 0.7f || y < 0.8f || x > land.w - 0.7f || y > land.h - 0.4f) continue;
            boolean flower = chance(i, 5) < 0.16f && region != 4;
            Prop p = add(flower ? "flower" : "tuft", x, y, 0.8f, (int) (chance(i, 3) * 100));
            p.shade = 0;
            int g = Ground.DYES[region][0];
            if (!flower) p.tint = 0xFF000000 | (int) ((g >> 16 & 255) * 0.62f) << 16 | (int) ((g >> 8 & 255) * 0.62f) << 8 | (int) ((g & 255) * 0.58f);
        }
        java.util.Collections.sort(props, new java.util.Comparator<Prop>() {
            @Override
            public int compare(Prop a, Prop b) { return Float.compare(a.y, b.y); }
        });
    }

    private void gate(Land.Wall w) {
        Land.Gate g = null;
        for (Land.Gate o : land.gates) if (o.wall == w) g = o;
        float dx = w.bx - w.ax, dy = w.by - w.ay;
        int n = Math.max(2, Math.round((float) Math.sqrt(dx * dx + dy * dy) / 0.74f));
        for (int j = 0; j < n; j++) {
            float t = (j + 0.5f) / n;
            Prop p = add("fence", w.ax + dx * t, w.ay + dy * t + 0.10f, 1.12f, j);
            p.flip = 1;
            p.gate = g;
            p.tint = 0xFFFFC060;
            p.shade = 0.4f;
            p.swing = t < 0.5f ? w.ax : w.bx;
        }
        for (int j = 0; j < 2; j++) add("post", j == 0 ? w.ax : w.bx, (j == 0 ? w.ay : w.by) + 0.12f, 0.72f, 0).flip = 1;
        Prop l = add("lamp.0", g.x, g.y - 0.55f, 1.15f, 0);
        l.up = 0.62f;
        l.flip = 1;
        l.gate = g;
    }

    /** Where a dog must lie for a gate, and the string of lights from there to it. */
    private void places(Brush b, View v) {
        for (int i = 0; i < land.gates.size(); i++) {
            Land.Gate g = land.gates.get(i);
            boolean on = g.wall.open;
            float x = v.toX(g.x), y = v.toY(g.y), s = v.s * (2.5f + (on ? 0 : 0.18f * (float) Math.sin(time * 3.5f)));
            b.own = on ? 0.9f : 0.6f;
            b.piece(blob, s * 1.5f, 0, 0, s * 1.05f, x, y, on ? 0xC0FFD070 : 0x90FFD070);
            b.piece(blob, s * 0.9f, 0, 0, s * 0.62f, x, y, on ? 0xE0FFF0B0 : 0xB0803010);
            float mx = (g.wall.ax + g.wall.bx) / 2 < g.x ? Math.max(g.wall.ax, g.wall.bx) : Math.min(g.wall.ax, g.wall.bx), my = (g.wall.ay + g.wall.by) / 2;
            int n = Math.max(2, Math.round((float) Math.hypot(mx - g.x, my - g.y) / 0.55f));
            for (int k = 1; k < n; k++) {
                float t = k / (float) n, q = v.s * (on ? 0.34f + 0.06f * (float) Math.sin(time * 6 - k) : 0.24f);
                b.piece(blob, q, 0, 0, q * 0.9f, v.toX(g.x + (mx - g.x) * t), v.toY(g.y + (my - g.y) * t), on ? 0xFFFFE890 : 0xC0703818);
            }
            b.own = 0;
        }
    }

    public float keeperX(int i) { return keeperX[i]; }
    public float keeperY(int i) { return keeperY[i]; }

    private float[] whoY = new float[64], depth = new float[64];
    private int[] who = new int[64];

    public void step(float dt) {
        time += dt;
        dust += dt;
    }

    /** Bridges lie flat, under everybody's feet. */
    private void bridges(Brush b, View v) {
        for (int i = 0; i < land.bridges.size(); i++) {
            float[] q = land.bridges.get(i);
            float dx = q[2] - q[0], dy = q[3] - q[1], l = (float) Math.sqrt(dx * dx + dy * dy), ux = dx / l, uy = dy / l;
            if (q[4] < 1) continue;
            float wide = q[4] + 0.25f;
            int n = Math.round(l / 0.27f);
            b.wash = 0;
            for (int j = 0; j < n; j++) {
                float t = (j + 0.5f) / n, x = q[0] + dx * t, y = q[1] + dy * t;
                // Only where there is something to cross.
                float side = wide / 2 + 0.25f, w1 = Math.min(land.at(land.water, x - uy * side, y + ux * side), land.at(land.gorge, x - uy * side, y + ux * side)),
                    w2 = Math.min(land.at(land.water, x + uy * side, y - ux * side), land.at(land.gorge, x + uy * side, y - ux * side));
                if (Math.min(w1, w2) > 0.25f) continue;
                float a = -uy * wide * v.s, c = ux * wide * v.s * View.FLAT, e = ux * 1.12f * v.s, f = uy * 1.12f * v.s * View.FLAT;
                float g = (chance(i, j) - 0.5f) * 0.06f;
                int shade = 235 + (int) (20 * chance(j, i + 3));
                b.piece(plank, a, c + a * g, e, f, v.toX(x), v.toY(y), 0xFF000000 | shade << 16 | shade << 8 | shade);
            }
        }
    }

    private void shade(Brush b, View v, float x, float y, float r, float dark) {
        float s = r * v.s;
        b.piece(blob, s * 2, 0, 0, s * 1.05f, v.toX(x), v.toY(y), (int) (dark * 255) << 24 | 0x180808);
    }

    /** The glow of a fold's floor. */
    private void folds(Brush b, View v, float warm) {
        for (int i = 0; i < land.folds.size(); i++) {
            Land.Fold f = land.folds.get(i);
            int c = f.takes == Land.THEIRS ? 0xB8C4FF : f.takes == Land.DARK ? 0xFFC070 : 0xFFE6A0;
            float s = v.s * 5.4f;
            b.own = 0.4f;
            b.piece(blob, s, 0, 0, s * 0.85f, v.toX(f.x), v.toY(f.y), (int) (150 + 60 * warm) << 24 | c);
            b.piece(blob, s * 0.9f, 0, 0, s * 0.62f, v.toX(f.mouthX() + f.outX * 0.5f), v.toY(f.mouthY() + f.outY * 0.5f), (int) (70 + 60 * warm) << 24 | c);
            b.own = 0;
        }
    }

    public void draw(Brush b, View v, float warm) {
        bridges(b, v);
        folds(b, v, warm);
        places(b, v);
        int nb = world == null ? 0 : world.flock.size(), nd = world == null ? 0 : world.dogs.size(), nw = world == null ? 0 : world.wolves.size(), nk = keepers.length, n = nb + nd + nw + nk;
        if (who.length < n) {
            who = new int[n];
            whoY = new float[n];
            depth = new float[n];
        }
        for (int i = 0; i < n; i++) {
            float y = i < nb ? world.flock.get(i).y : i < nb + nd ? world.dogs.get(i - nb).y : i < nb + nd + nw ? world.wolves.get(i - nb - nd).y : keeperY[i - nb - nd - nw];
            // One in a wolf's teeth hangs behind it.
            if (i < nb && world.flock.get(i).held != null) y = world.flock.get(i).held.y - 0.3f;
            // Two side by side do not change places at every step.
            if (Math.abs(depth[i] - y) > 1) depth[i] = y;
            y = depth[i] = Math.max(y - 0.13f, Math.min(y + 0.13f, depth[i]));
            int j = i;
            while (j > 0 && whoY[j - 1] > y) {
                whoY[j] = whoY[j - 1];
                who[j] = who[j - 1];
                j--;
            }
            whoY[j] = y;
            who[j] = i;
        }
        // Everybody's shadow first, so that none falls on a neighbour.
        for (int i = 0; i < nb; i++) {
            Beast a = world.flock.get(i);
            if (a.lost && a.lostTo == Beast.WOLF || a.lost && a.lostFor > 0.2f) continue;
            shade(b, v, a.x, a.y, 0.62f * a.kind.size, a.hop > 0 ? 0.25f : 0.5f);
            if (a.held != null) {
                // The one in danger is seen at once.
                float q = v.s * (2.6f + 0.3f * (float) Math.sin(time * 12));
                b.own = 0.9f;
                b.piece(blob, q, 0, 0, q * 0.7f, v.toX(a.x), v.toY(a.y) - 0.2f * v.s, 0xA0FF3010);
                b.own = 0;
            }
            if (a.kind == Kind.BELL && a.home < 0) {
                b.own = 0.7f;
                b.piece(blob, v.s * 2.4f, 0, 0, v.s * 1.6f, v.toX(a.x), v.toY(a.y) - 0.15f * v.s, 0x80FFF6D8);
                b.own = 0;
            }
            if (a.kind.worth > 1 && a.home < 0) {
                b.own = 0.8f;
                b.piece(art.get("blob"), v.s * 2.3f, 0, 0, v.s * 1.6f, v.toX(a.x), v.toY(a.y) - 0.2f * v.s, 0x90FFD040);
                b.own = 0;
            }
        }
        // In the dark the dog that is not led has a small light of its own.
        if (dark) for (int i = 0; i < nd; i++) if (i != lit) {
            b.own = 0.7f;
            b.piece(blob, v.s * 4.2f, 0, 0, v.s * 2.8f, v.toX(world.dogs.get(i).x), v.toY(world.dogs.get(i).y), 0x70FFD890);
            b.own = 0;
        }
        // In a contest each dog runs in the light of its own side.
        if (nd > 0 && world.rival != null) for (int i = 0; i < nd; i++) {
            Dog d = world.dogs.get(i);
            b.own = 0.7f;
            b.piece(art.get("blob"), v.s * 3.0f, 0, 0, v.s * 1.9f, v.toX(d.x), v.toY(d.y), d.mine ? 0x90FF7040 : 0x904078FF);
            b.own = 0;
        }
        for (int i = 0; i < nd; i++) if (!world.dogs.get(i).swims) shade(b, v, world.dogs.get(i).x, world.dogs.get(i).y, 0.72f, world.dogs.get(i).hop > 0 ? 0.25f : 0.5f);
        for (int i = 0; i < nk; i++) shade(b, v, keeperX[i], keeperY[i], 0.55f, 0.5f);
        float top = v.toWorldY(0) - 0.5f, bottom = v.toWorldY(v.h) + 3.2f, left = v.toWorldX(0) - 1.6f, right = v.toWorldX(v.w) + 1.6f;
        int at = 0;
        for (int i = 0; i <= props.size(); i++) {
            Prop p = i < props.size() ? props.get(i) : null;
            while (at < n && (p == null || whoY[at] <= p.y)) one(b, v, who[at++], nb, nd, nw);
            if (p == null || p.y < top || p.y > bottom || p.x < left || p.x > right) continue;
            if (p.tall) {
                float want = 1;
                float up = 2.3f * p.s / View.FLAT;
                for (int k = 0; k < nb + nd && want == 1; k++) {
                    float x = k < nb ? world.flock.get(k).x : world.dogs.get(k - nb).x, y = k < nb ? world.flock.get(k).y : world.dogs.get(k - nb).y;
                    if (y < p.y && y > p.y - up && Math.abs(x - p.x) < 1.1f * p.s) want = 0.42f;
                }
                p.show += (want - p.show) * 0.10f;
            }
            float x = v.toX(p.x), y = v.toY(p.y), s = v.s * p.s;
            if (p.shade > 0) shade(b, v, p.x + 0.05f, p.y - 0.02f, p.shade * p.s, 0.42f);
            b.alpha = p.show;
            float sway = p.sway == 0 ? 0 : p.sway * (float) Math.sin(time * 1.3 + p.x * 1.7 + p.y);
            float c = (float) Math.cos(sway) * s, q = (float) Math.sin(sway) * s;
            if (p.gate != null && p.swing != 0) {
                // The gate's two wings fold to their posts.
                p.sway = 0;
                p.show += ((p.gate.wall.open ? 0 : 1) - p.show) * 0.16f;
                float o = 0.16f + 0.84f * p.show;
                x = v.toX(p.swing + (p.x - p.swing) * o);
                b.alpha = 1;
                b.piece(p.p, c * p.flip * o, 0, 0, c, x, y, p.tint);
                continue;
            }
            if (p.gate != null) {
                b.own = p.gate.wall.open ? 0.8f : 0.2f;
                b.piece(art.get(p.gate.wall.open ? "lamp.1" : "lamp.0"), c, 0, 0, c, x, y - p.up * v.s * p.s, -1);
                b.own = 0;
                b.alpha = 1;
                continue;
            }
            b.piece(p.p, c * p.flip, q * p.flip, -q, c, x, y - p.up * v.s * p.s, p.tint);
            if (p.kind.equals("mill")) b.put(sails, x, y - 2.0f * s, time * 0.5f, s * 0.9f, 1, -1);
            b.alpha = 1;
        }
        if (dust < 0.7f) for (int i = 0; i < 9; i++) {
            float a = i * 0.698f, t = dust / 0.7f, r = v.s * (0.3f + 1.3f * (float) Math.sqrt(t)), q = v.s * (0.5f + 0.7f * t);
            b.piece(blob, q, 0, 0, q, v.toX(dustX) + r * (float) Math.cos(a), v.toY(dustY) - 0.35f * v.s + 0.6f * r * (float) Math.sin(a), (int) (200 * (1 - t)) << 24 | 0xFFF0D0);
        }
    }

    private void one(Brush b, View v, int i, int nb, int nd, int nw) {
        if (i < nb) {
            Beast a = world.flock.get(i);
            Puppet p = flock[i];
            float x = v.toX(a.x), y = v.toY(a.y);
            if (a.lost) {
                if (a.lostFor > 1.1f) return;
                if (a.lostTo == Beast.WOLF) {
                    // Into the dark between the trees.
                    b.alpha = Math.max(0, 1 - a.lostFor / 0.8f);
                    p.draw(b, x, y, a.x, a.y, v.s);
                    b.alpha = 1;
                    return;
                }
                // Off the screen it goes: smaller, blurred, gone.
                float t = a.lostFor / 1.1f;
                b.blur = t * 4;
                b.alpha = 1 - t;
                p.draw(b, x, y + t * t * 1.6f * v.s, a.x, a.y, v.s * (1 - 0.45f * t));
                b.blur = 0;
                b.alpha = 1;
                return;
            }
            p.draw(b, x, y, a.x, a.y, v.s);
        } else if (i < nb + nd) {
            Dog d = world.dogs.get(i - nb);
            if (dark && i - nb != lit) b.own = 0.45f;
            dogs[i - nb].draw(b, v.toX(d.x), v.toY(d.y), d.x, d.y, v.s);
            b.own = 0;
        } else if (i < nb + nd + nw) {
            int k = i - nb - nd;
            Wolf w = world.wolves.get(k);
            // In its den only a dim shape.
            float want = w.state == Wolf.DEN ? w.wait < 2.5f ? 0.75f : 0.0f : 1;
            wolfDim[k] += (want - wolfDim[k]) * 0.06f;
            if (wolfDim[k] < 0.03f) return;
            b.alpha = wolfDim[k];
            shade(b, v, w.x, w.y, 0.75f, 0.5f);
            if (dark && w.state != Wolf.DEN) {
                b.own = 0.7f;
                b.piece(blob, v.s * 3.4f, 0, 0, v.s * 2.4f, v.toX(w.x), v.toY(w.y) - 0.3f * v.s, 0x70FF6030);
            }
            if (dark) b.own = 0.45f;
            wolves[k].draw(b, v.toX(w.x), v.toY(w.y), w.x, w.y, v.s);
            b.own = 0;
            b.alpha = 1;
        } else {
            int k = i - nb - nd - nw;
            keepers[k].draw(b, v.toX(keeperX[k]), v.toY(keeperY[k]), v.s * 0.92f);
        }
    }
}
