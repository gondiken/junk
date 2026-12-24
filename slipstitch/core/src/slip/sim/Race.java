package slip.sim;

/** A set of skiers on one run: gates, slipstream, elbows and the order they finish in. */
public final class Race {
    public static final float DT = 1 / 120f;
    /** Length of the next step; the game fits it to the screen's own rhythm. */
    public float dt = DT;
    public final Course course;
    /** skiers[0] is the person playing. */
    public final Skier[] skiers;
    public final Rival[] rivals;
    public boolean started;
    public float clock;
    public int done;
    /** Skiers in finishing order. */
    public final int[] order;

    public Race(Course c, Rival[] rivals) {
        course = c;
        this.rivals = rivals;
        skiers = new Skier[rivals.length + 1];
        order = new int[skiers.length];
        int n = skiers.length;
        for (int i = 0; i < n; i++) {
            Skier s = skiers[i] = new Skier();
            s.id = i;
            s.lane = c.spec.twin ? i == 0 ? 1 : 2 : 0;
            // You stand in the middle, the others to both sides.
            float slot = i == 0 ? 0 : ((i & 1) == 1 ? 1 : -1) * ((i + 1) / 2) * 2.1f;
            if (c.spec.twin) slot = i == 0 ? -8.5f : 8.5f;
            else if (n % 2 == 0) slot -= 1.05f;
            s.place(c, c.mid(0) + slot, 0);
            if (i > 0) rivals[i - 1].join(s, slot);
        }
    }

    public void go() {
        if (started) return;
        started = true;
        for (Skier s : skiers) s.go();
    }

    /** One step of dt. */
    public void step() {
        if (!started) return;
        clock += dt;
        course.move(clock);
        for (Rival r : rivals) r.think(this, dt);
        for (Skier s : skiers) {
            float z0 = s.z, x0 = s.x;
            draft(s);
            s.step(course, dt);
            gates(s, x0, z0);
            if (!s.finished && s.z >= course.length) {
                s.finished = true;
                s.finishTime = clock - (s.z - course.length) / Math.max(1, s.vz);
                order[done++] = s.id;
            }
        }
        for (int i = 0; i < skiers.length; i++) for (int j = i + 1; j < skiers.length; j++) elbows(skiers[i], skiers[j]);
        for (Course.Thing t : course.solidNear(skiers[0].z)) if (t.hit < 90) t.hit += dt;
        for (Course.Thing t : course.works) if (t.hit < 90) t.hit += dt;
    }

    private void draft(Skier s) {
        float best = 0;
        for (Skier o : skiers) {
            if (o == s) continue;
            float dz = o.z - s.z, dx = U.abs(o.x - s.x);
            if (dz > 1.2f && dz < 16 && dx < 2.2f) best = Math.max(best, (1 - U.step(5, 16, dz)) * (1 - U.step(0.7f, 2.2f, dx)));
        }
        s.draft += (best - s.draft) * U.ease(dt, 0.25f);
    }

    /** The push a gate gives, in m/s. */
    public static final float GATE_PUSH = 3.4f;

    private void gates(Skier s, float x0, float z0) {
        while (s.nextGate < course.gates.size()) {
            Course.Gate g = course.gates.get(s.nextGate);
            if (g.lane != 0 && g.lane != s.lane) { s.nextGate++; continue; }
            if (s.z < g.z) return;
            s.nextGate++;
            float x = z0 < g.z ? U.mix(x0, s.x, (g.z - z0) / Math.max(1e-4f, s.z - z0)) : s.x;
            if (U.abs(x - g.x) < g.wide * 0.5f + 0.35f && s.state == Skier.RIDE) {
                s.gatesHit++;
                s.run++;
                s.eGate = true;
                float v = Math.max(1, s.speed()), k = 1 + GATE_PUSH / v;
                s.vx *= k; s.vy *= k; s.vz *= k;
                s.push = Math.max(s.push, 0.5f);
            } else {
                s.gatesMissed++;
                s.run = 0;
                s.eMiss = true;
            }
        }
    }

    private void elbows(Skier a, Skier b) {
        float dx = b.x - a.x, dz = b.z - a.z, d2 = dx * dx + dz * dz, r = 1.05f;
        if (d2 > r * r || U.abs(a.y - b.y) > 1.6f || a.state == Skier.STAND) return;
        float d = Math.max(0.05f, U.sqrt(d2)), ux = dx / d, uz = dz / d, push = (r - d) * 0.5f;
        // Shoulders give sideways more than they shove forwards.
        float k = U.ease(dt, 0.05f);
        a.x -= ux * push * k; a.z -= uz * push * k * 0.3f;
        b.x += ux * push * k; b.z += uz * push * k * 0.3f;
        float vn = (b.vx - a.vx) * ux + (b.vz - a.vz) * uz;
        if (vn < 0) {
            float j = -vn * 0.6f * 0.5f;
            a.vx -= j * ux; a.vz -= j * uz * 0.5f;
            b.vx += j * ux; b.vz += j * uz * 0.5f;
            if (vn < -1.2f) { a.bump = Math.max(a.bump, 0.5f); b.bump = Math.max(b.bump, 0.5f); a.eBrush = b.eBrush = true; a.eStrength = b.eStrength = -vn; }
        }
    }

    /** 1 for the leader. */
    public int place(Skier s) {
        if (s.finished) { for (int i = 0; i < done; i++) if (order[i] == s.id) return i + 1; }
        int p = done + 1;
        for (Skier o : skiers) if (o != s && !o.finished && o.z > s.z) p++;
        return p;
    }
}
