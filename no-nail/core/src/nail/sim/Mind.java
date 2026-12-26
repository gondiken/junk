package nail.sim;

/** What rusty captains do. They follow the same rules as iron: they gather, reach out chains to one another and try to close rings. */
public final class Mind {
    private final Field f;
    /** Rusty captains stay where they are until somebody comes this near. */
    public boolean calm;
    Mind(Field f) { this.f = f; }

    void step() {
        for (int k = 0; k < f.poles.size(); k++) {
            Pole p = f.poles.get(k);
            if (p.captain() && p.who == Who.SHOE && p.trick > 0) f.drag(p);
            if (!p.captain() || p.side != 1 || p.fixed || p.stun > 0 || p.leap > 0) continue;
            if (p.ready > 0) { p.ready -= Field.DT; p.stop(); if (p.ready <= 0) { f.trick(p); p.wait = 7 / f.rustHand; } continue; }
            p.wait = Math.max(0, p.wait - Field.DT); p.think -= Field.DT; if (p.think > 0) continue; p.think = 0.6f;
            decide(p);
        }
    }

    private Pole nearest(Pole p, int kind, int side) { Pole b = null; float bd = 1e9f; for (Pole q : f.poles) if (q != p && q.side == side && (kind < 0 || q.kind == kind)) { float d = Field.dist(p, q); if (d < bd) { bd = d; b = q; } } return b; }

    private void decide(Pole p) {
        int mine = p.count + p.lent / 2;
        Pole home = nearest(p, Pole.NEST, 1); if (home == null) home = nearest(p, Pole.TIN, 1);
        // Shut in: throw yourself at the nearest chain.
        if (f.inside[f.cell(p.x, p.y)] == 1) { Link b = null; float bd = 1e9f; for (Link l : f.links) if (l.side == 0) { float d = Math.abs(Field.off(l, p.x, p.y)) + l.crew * 0.05f, s = Field.along(l, p.x, p.y); if (s > 0 && s < 1 && d < bd) { bd = d; b = l; } } if (b != null) { p.go((b.a.x + b.b.x) / 2, (b.a.y + b.b.y) / 2); if (p.wait == 0 && f.canTrick(p)) p.ready = 0.5f; } return; }
        // Too few left: back to where the rust is, and take what grows there.
        if (mine < 9 || p.plan == 1 && mine < 24) {
            p.plan = 1; if (home != null) { if (Field.dist(p, home) > 1.2f) go(p, home.x + 0.8f, home.y); else if (home.count > 3) for (int i = 0, k = 0; i < f.n && k < 3; i++) if (f.home[i] == home.id && f.link[i] < 0) { f.home[i] = p.id; k++; } return; }
        }
        p.plan = 0;
        // What to go for: weak and near is good; a captain in trouble is best.
        Pole best = null; float bv = -1e9f;
        for (Pole q : f.poles) { if (q.kind >= Pole.SMALL || q.side != 0 && !(q.side == 2 && q.kind == Pole.TIN) || q.leap > 0) continue; float d = Field.dist(p, q); int s = q.count + (q.captain() ? q.lent / 2 : 0); float v = -d - s * 0.12f + (q.kind == Pole.TIN ? 2.5f : q.kind == Pole.TACK ? -1.5f : 1) + (q.id == p.mark ? 1.5f : 0) + (q.captain() && q.count == 0 ? 3 : 0); if (v > bv) { bv = v; best = q; } }
        if (best == null) { p.stop(); return; }
        p.mark = best.id; float d = Field.dist(p, best); int them = f.near(best.x, best.y, 1.8f, 0);
        // Another rusty captain near: come from the other side, so that the chain between you goes through them.
        Pole mate = null; for (Pole q : f.poles) if (q != p && q.captain() && q.side == 1 && !q.fixed && Field.dist(q, best) < 5.5f) mate = q;
        if (them > mine * 1.35f && mate == null && d < 3.2f) { if (home != null) go(p, home.x + 0.8f, home.y); return; }
        float tx = best.x, ty = best.y;
        if (mate != null && p.id > mate.id) { float ux = best.x - mate.x, uy = best.y - mate.y, l = Math.max(0.1f, (float) Math.sqrt(ux * ux + uy * uy)); tx = best.x + ux / l * 1.6f; ty = best.y + uy / l * 1.6f; }
        else if (d < 1.4f) { tx = p.x; ty = p.y; }
        // Around a chain rather than into it.
        for (Link l : f.links) if (l.side == 0 && l.whole && Field.cross(p.x, p.y, tx, ty, l.a.x, l.a.y, l.b.x, l.b.y) && l.a != best && l.b != best) { Pole e = Field.dist(p, l.a) < Field.dist(p, l.b) ? l.a : l.b; float ux = e.x - (l.a == e ? l.b : l.a).x, uy = e.y - (l.a == e ? l.b : l.a).y, q = Math.max(0.1f, (float) Math.sqrt(ux * ux + uy * uy)); tx = e.x + ux / q * 1.3f; ty = e.y + uy / q * 1.3f; break; }
        go(p, tx, ty);
        if (p.wait == 0 && f.canTrick(p) && mine > Who.COST[p.who] + 8 && (d < 3 || p.who == Who.NAIL)) p.ready = 0.9f;
    }

    /** Straight there, or around a puddle. */
    public void go(Pole p, float tx, float ty) {
        tx = Field.in(tx, 0.9f, Field.W - 0.9f); ty = Field.in(ty, 0.9f, f.h - 0.9f); p.go(tx, ty);
        for (int i = 1; i < 12; i++) if (f.wet(p.x + (tx - p.x) * i / 12, p.y + (ty - p.y) * i / 12)) {
            float dx = tx - p.x, dy = ty - p.y, l = Math.max(0.1f, (float) Math.sqrt(dx * dx + dy * dy));
            for (float s = 1; s < 6; s += 0.7f) for (int k = -1; k < 2; k += 2) { float mx = p.x + dx * 0.5f - dy / l * s * k, my = p.y + dy * 0.5f + dx / l * s * k; if (mx < 0.9f || my < 0.9f || mx > Field.W - 0.9f || my > f.h - 0.9f || f.wet(mx, my) || f.wet((p.x + mx) / 2, (p.y + my) / 2) || f.wet((tx + mx) / 2, (ty + my) / 2)) continue; p.go(mx, my); p.add(tx, ty); return; }
            return;
        }
    }
}
