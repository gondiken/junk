package far.gfx;

import org.ode4j.math.*;
import org.ode4j.ode.*;

/**
 * Gives the moving players solid bodies. Motion says what each one means to do; here every limb is a rigid body of the Open Dynamics
 * Engine, pulled along that movement by muscles of limited strength, and nobody can go through anybody else. Whoever is hit gives
 * way, loses strength for a moment and then finds their feet again. Whoever has left the ground in a dive or a slide is let go: no
 * hand of ours holds them any more, only gravity, the grass and what their own muscles can do between one limb and the next. Only men
 * near somebody or falling are worked out, which keeps it cheap.
 * It changes how people look, never where the ball goes.
 */
public final class Flesh {
    private static final float DT = 1 / 60f;
    /** The rigid parts, and for each what hangs from what. */
    private static final int HIPS = 0, CHEST = 1, HEAD = 2, UPPER = 3, FORE = 4, THIGH = 5, SHIN = 6, SIDE = 4, PARTS = 11;
    private static final int[] FROM = {-1, HIPS, CHEST, CHEST, UPPER, HIPS, THIGH, CHEST, UPPER + SIDE, HIPS, THIGH + SIDE};
    private static final int[] BONE = {Body.PELVIS, Body.CHEST, Body.HEAD, Body.UARM, Body.FARM, Body.THIGH, Body.SHIN, Body.UARM + Body.LEFT, Body.FARM + Body.LEFT, Body.THIGH + Body.LEFT, Body.SHIN + Body.LEFT};
    /** Which part carries each bone of the drawn body; the spine is between two. */
    private static final int[] PART = {HIPS, -1, CHEST, CHEST, HEAD, CHEST, UPPER, FORE, FORE, THIGH, SHIN, SHIN, SHIN, CHEST, UPPER + SIDE, FORE + SIDE, FORE + SIDE, THIGH + SIDE, SHIN + SIDE, SHIN + SIDE, SHIN + SIDE, FORE, FORE, FORE + SIDE, FORE + SIDE};
    private static final double[] MASS = {14, 27, 5, 2.4, 1.8, 9, 5, 2.4, 1.8, 9, 5};
    /** How hard each part can be pulled, in newtons a kilogram: the legs carry, the arms give. */
    private static final double[] PULL = {55, 38, 45, 45, 45, 60, 70, 45, 45, 60, 70};
    /** Two people this near may touch. */
    private static final float NEAR = 2.1f;
    private static final double GRAV = 9.81;
    /** What the muscles across each joint can do, in newton metres, and how quickly they answer. */
    private static final double[] TWIST = {0, 170, 30, 60, 36, 150, 110, 60, 36, 150, 110};

    /** One round-ended rod of a part, between two places of the modelled stance. */
    private static final class Rod { int part; final float[] a, b; final float r; final double[] p = new double[3], q = new double[3]; DGeom geom; Rod(int part, float[] a, float[] b, float r) { this.part = part; this.a = a; this.b = b; this.r = r; } }

    private static final class One {
        Body shape;
        Limits fit;
        Habit habit;
        float k;
        final DBody[] body = new DBody[PARTS];
        final DBallJoint[] joint = new DBallJoint[PARTS];
        Rod[] rods;
        final Rod[] sole = new Rod[2];
        final double[][] mid = new double[PARTS][3];
        // Where each part is meant to be, now and a step ago: turning row by row, then the place of its middle.
        final double[][] now = new double[PARTS][12], was = new double[PARTS][12];
        boolean live, known;
        /** Strength lost to a knock, 1 all of it. */
        float shaken;
        /** How firmly the ball is held in both arms. */
        float clutch;
        /** Too far from where they mean to be: nobody stops them until they are back. */
        int lost;
        /** 1 for a body in free fall or down on the grass, 0 for one that has its feet under it; and what it was a step ago. */
        float loose, was0;
        boolean alone;
        /** How firmly the legs go where they mean to, from 0 to 1, whoever leans on them. */
        float firm;
        /** Still finding their feet after a fall: everything is done with less haste. */
        float groggy;
        /** How far a fall has carried them from where they meant to be: they get up there and walk on from there. */
        float offX, offZ;
        double hx, hz;
    }

    private static final boolean HABIT = !"0".equals(System.getProperty("habit"));
    private static boolean ready;
    private final DWorld world;
    private final DJointGroup touching;
    private final One[] men;
    private final DContactBuffer hits = new DContactBuffer(4);
    private final DGeom[] posts = new DGeom[2];

    public Flesh(Body[] shapes, float[] tall) {
        synchronized (Flesh.class) { if (!ready) { OdeHelper.initODE2(0); ready = true; } }
        world = OdeHelper.createWorld();
        world.setGravity(0, -GRAV, 0);
        world.setQuickStepNumIterations(14);
        world.setERP(0.5); world.setCFM(1e-7);
        world.setContactMaxCorrectingVel(2.2);
        world.setContactSurfaceLayer(0.004);
        touching = OdeHelper.createJointGroup();
        for (int s = 0; s < 2; s++) { posts[s] = OdeHelper.createCapsule(0.06, 2.4); posts[s].setPosition(s == 0 ? -3.72 : 3.72, 1.2, 0); DMatrix3 up = new DMatrix3(); OdeMath.dRFromAxisAndAngle(up, 1, 0, 0, Math.PI / 2); posts[s].setRotation(up); }
        men = new One[shapes.length];
        for (int i = 0; i < men.length; i++) men[i] = one(shapes[i], tall[i]);
    }

    private static float[] at(float[] a, float x, float y, float z) { return new float[]{a[0] + x, a[1] + y, a[2] + z}; }
    private static float[] mean(float[] a, float[] b, float t) { return new float[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t}; }

    private One one(Body s, float k) {
        One o = new One();
        o.shape = s; o.k = k; o.fit = new Limits(s, k); o.habit = new Habit(s, k);
        float[][] q = s.rest;
        java.util.List<Rod> l = new java.util.ArrayList<Rod>();
        float[] h = q[Body.THIGH], h2 = q[Body.THIGH + Body.LEFT], u = q[Body.UARM], u2 = q[Body.UARM + Body.LEFT];
        l.add(new Rod(HIPS, at(h, -0.045f, 0.03f, 0.01f), at(h2, 0.045f, 0.03f, 0.01f), 0.115f));
        l.add(new Rod(CHEST, at(u, -0.07f, -0.07f, 0.01f), at(u2, 0.07f, -0.07f, 0.01f), 0.105f));
        l.add(new Rod(CHEST, at(u, -0.13f, -0.24f, 0.01f), at(u2, 0.13f, -0.24f, 0.01f), 0.105f));
        l.add(new Rod(HEAD, at(q[Body.HEAD], 0, 0.01f, -0.01f), at(s.top, 0, -0.105f, -0.01f), 0.095f));
        for (int i = 0; i < 2; i++) {
            int b = i * Body.LEFT, p = i * SIDE;
            l.add(new Rod(UPPER + p, mean(q[b + Body.UARM], q[b + Body.FARM], 0.15f), q[b + Body.FARM], 0.046f));
            float[] f = s.finger;
            if (i == 1) f = new float[]{-f[0], f[1], f[2]};
            l.add(new Rod(FORE + p, q[b + Body.FARM], mean(q[b + Body.HAND], f, 0.7f), 0.040f));
            l.add(new Rod(THIGH + p, mean(q[b + Body.THIGH], q[b + Body.SHIN], 0.2f), q[b + Body.SHIN], 0.070f));
            l.add(new Rod(SHIN + p, q[b + Body.SHIN], q[b + Body.FOOT], 0.052f));
            // The foot goes wherever the ankle holds it; see mean().
            l.add(o.sole[i] = new Rod(SHIN + p, at(q[b + Body.FOOT], 0, -0.03f, 0.04f), at(q[b + Body.TOE], 0, 0, -0.03f), 0.036f));
        }
        o.rods = l.toArray(new Rod[0]);
        for (int p = 0; p < PARTS; p++) {
            int n = 0;
            for (Rod r : o.rods) if (r.part == p && r != o.sole[0] && r != o.sole[1]) { n++; for (int c = 0; c < 3; c++) o.mid[p][c] += (r.a[c] + r.b[c]) / 2; }
            for (int c = 0; c < 3; c++) o.mid[p][c] /= n;
            o.body[p] = OdeHelper.createBody(world);
            DMass m = OdeHelper.createMass();
            // Round in how it turns, so thin limbs do not spin like needles.
            m.setSphereTotal(MASS[p] * k * k * k, p == CHEST || p == HIPS ? 0.24 : p == HEAD ? 0.13 : 0.17);
            o.body[p].setMass(m);
            o.body[p].setGyroscopicMode(false);
            o.body[p].setAutoDisableFlag(false);
            o.body[p].disable();
        }
        for (Rod r : o.rods) r.geom = OdeHelper.createCapsule(r.r * k, Math.max(0.01, k * len(r.a, r.b)));
        for (int p = 1; p < PARTS; p++) {
            o.joint[p] = OdeHelper.createBallJoint(world);
            o.joint[p].attach(o.body[FROM[p]], o.body[p]);
            o.joint[p].disable();
        }
        return o;
    }

    private static double len(float[] a, float[] b) { double x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2]; return Math.sqrt(x * x + y * y + z * z); }

    /** After a jump in time: everybody is simply where they are. */
    public void reset() { for (One o : men) { o.known = false; o.habit.reset(); o.clutch = o.shaken = o.groggy = o.loose = o.was0 = o.offX = o.offZ = 0; o.lost = 0; if (o.live) rest(o); } }

    public void free() { touching.empty(); world.destroy(); }

    private final DMatrix3 rot = new DMatrix3();
    private final double[] v = new double[3], w = new double[3];

    /** Takes the bones everybody means to have at this step and leaves in their place the ones their bodies let them have. */
    public void step(float[][] bones, float[] falling) {
        for (int i = 0; i < men.length; i++) {
            One o = men[i];
            float[] m = bones[i];
            o.was0 = o.loose; o.loose = falling == null ? 0 : Math.max(0, falling[i]);
            // In the middle of a leap that has to go just so, nobody's hands are on them.
            o.alone = falling != null && falling[i] <= -1;
            // And somebody striking the ball is not to be held back from it: whoever is in the way gives.
            o.firm = falling != null && falling[i] < 0 && !o.alone ? -falling[i] : 0;
            if (o.loose < 1 && o.was0 >= 1 && o.live) {
                // Gets up where they lie.
                DVector3C q = o.body[HIPS].getPosition();
                double[] c = o.mid[HIPS];
                int e = Body.PELVIS * 12;
                o.offX = (float) (q.get0() - (m[e] * c[0] + m[e + 1] * c[1] + m[e + 2] * c[2] + m[e + 3]));
                o.offZ = (float) (q.get2() - (m[e + 8] * c[0] + m[e + 9] * c[1] + m[e + 10] * c[2] + m[e + 11]));
                for (int j = 0; j < Body.BONES; j++) { m[j * 12 + 3] += o.offX; m[j * 12 + 11] += o.offZ; }
                mean(o, m);
                for (int p = 0; p < PARTS; p++) System.arraycopy(o.now[p], 0, o.was[p], 0, 12);
            } else {
                if (o.offX != 0 || o.offZ != 0) {
                    // Made good a little with every step they take, so that nobody slides.
                    double hx = m[Body.PELVIS * 12 + 3], hz = m[Body.PELVIS * 12 + 11], went = Math.sqrt((hx - o.hx) * (hx - o.hx) + (hz - o.hz) * (hz - o.hz)), off = Math.sqrt(o.offX * o.offX + o.offZ * o.offZ);
                    if (o.loose == 0 && o.known) { float k = (float) Math.max(0, 1 - Math.min(0.05, went * 0.45) / (off + 1e-6)); o.offX *= k; o.offZ *= k; }
                    o.hx = hx; o.hz = hz;
                    for (int j = 0; j < Body.BONES; j++) { m[j * 12 + 3] += o.offX; m[j * 12 + 11] += o.offZ; }
                }
                mean(o, m);
            }
        }
        // Who is near somebody, or still finding their way back.
        for (int i = 0; i < men.length; i++) {
            One o = men[i];
            if (o.alone) { if (o.live) rest(o); o.shaken = 0; o.lost = 0; continue; }
            boolean near = o.loose > 0 || o.live && o.shaken > 0.02f;
            for (int j = 0; j < men.length && !near; j++) near = j != i && close(o, men[j]);
            double[] h = o.now[HIPS];
            if (!near && Math.abs(Math.abs(h[9]) - 3.72) < 1.1 && Math.abs(h[11]) < 1.1) near = true;
            if (!near && o.live) near = astray(o) > 0.006;
            if (near && !o.live) wake(o);
            else if (!near && o.live) rest(o);
        }
        boolean any = false;
        for (One o : men) if (o.live) { if (o.loose < 1) pull(o); else flex(o); hang(o); any = true; }
        if (any) {
            touching.empty();
            for (int i = 0; i < men.length; i++) {
                One a = men[i];
                // Whatever else happens, the ground is there for anybody falling.
                if (a.live && a.lost > 0 && a.loose > 0) grass(a);
                if (!a.live || a.lost > 0) continue;
                if (a.loose > 0 || a.shaken > 0.3f) { grass(a); if (a.loose > 0) self(a); }
                for (int j = 0; j < i; j++) if (men[j].live && men[j].lost == 0 && close(a, men[j])) meet(a, men[j]);
                for (int s = 0; s < 2; s++) if (Math.abs(a.now[HIPS][9] - (s == 0 ? -3.72 : 3.72)) < 1.1 && Math.abs(a.now[HIPS][11]) < 1.1) for (Rod r : a.rods) touch(a, r, null, null, posts[s]);
            }
            world.quickStep(DT);
        }
        for (int i = 0; i < men.length; i++) {
            One o = men[i];
            if (o.live) give(o, bones[i]);
            if (HABIT) o.habit.hold(bones[i]);
            if (o.live || o.habit.changed) o.fit.hold(bones[i]); else o.fit.feet(bones[i]);
            if (o.live) { if (o.loose > 0 && o.fit.changed > 1) stay(o, bones[i]); if (o.lost > 0) o.lost--; else if (o.loose == 0 && astray(o) > 0.55) o.lost = 45; }
            o.shaken *= 0.945f;
            o.groggy = o.loose >= 1 ? 1 : o.groggy * 0.965f;
            for (int p = 0; p < PARTS; p++) System.arraycopy(o.now[p], 0, o.was[p], 0, 12);
            o.known = true;
        }
    }

    private boolean close(One a, One b) {
        double x = a.now[HIPS][9] - b.now[HIPS][9], z = a.now[HIPS][11] - b.now[HIPS][11];
        return x * x + z * z < NEAR * NEAR;
    }

    /** How far the furthest limb is from where it should be. */
    private double astray(One o) {
        double most = 0;
        for (int p = 0; p < PARTS; p++) {
            DVector3C q = o.body[p].getPosition();
            double x = q.get0() - o.now[p][9], y = q.get1() - o.now[p][10], z = q.get2() - o.now[p][11];
            most = Math.max(most, x * x + y * y + z * z);
        }
        return Math.sqrt(most);
    }

    private void mean(One o, float[] m) {
        for (int p = 0; p < PARTS; p++) {
            int e = BONE[p] * 12;
            double[] t = o.now[p], c = o.mid[p];
            for (int y = 0; y < 3; y++) {
                for (int x = 0; x < 3; x++) t[y * 3 + x] = m[e + y * 4 + x] / o.k;
                t[9 + y] = m[e + y * 4] * c[0] + m[e + y * 4 + 1] * c[1] + m[e + y * 4 + 2] * c[2] + m[e + y * 4 + 3];
            }
        }
        if (!o.known) for (int p = 0; p < PARTS; p++) System.arraycopy(o.now[p], 0, o.was[p], 0, 12);
        if (o.loose > 0) for (int i = 0; i < 2; i++) for (int e = 0; e < 2; e++) {
            int f = (Body.FOOT + i * Body.LEFT) * 12, s = (Body.SHIN + i * Body.LEFT) * 12;
            float[] a = o.shape.rest[(e == 0 ? Body.FOOT : Body.TOE) + i * Body.LEFT], to = e == 0 ? o.sole[i].a : o.sole[i].b;
            float x = a[0], y = a[1] - (e == 0 ? 0.03f : 0), z = a[2] + (e == 0 ? 0.04f : -0.03f);
            for (int c = 0; c < 3; c++) w[c] = m[f + c * 4] * x + m[f + c * 4 + 1] * y + m[f + c * 4 + 2] * z + m[f + c * 4 + 3] - m[s + c * 4 + 3];
            for (int c = 0; c < 3; c++) to[c] = (float) ((m[s + c] * w[0] + m[s + 4 + c] * w[1] + m[s + 8 + c] * w[2]) / (o.k * o.k));
        }
    }

    private void wake(One o) {
        o.live = true;
        for (int p = 0; p < PARTS; p++) {
            double[] t = o.was[p];
            rot.set(t[0], t[1], t[2], t[3], t[4], t[5], t[6], t[7], t[8]);
            DBody b = o.body[p];
            b.enable();
            b.setRotation(rot);
            b.setPosition(t[9], t[10], t[11]);
            speed(o, p);
            b.setLinearVel(v[0], v[1], v[2]);
            b.setAngularVel(w[0], w[1], w[2]);
            if (p > 0) o.joint[p].enable();
        }
    }

    private void rest(One o) {
        o.live = false;
        for (int p = 0; p < PARTS; p++) { o.body[p].disable(); if (p > 0) o.joint[p].disable(); }
    }

    /** The speed with which a part is meant to move into this step. */
    private void speed(One o, int p) {
        double[] a = o.was[p], b = o.now[p];
        for (int c = 0; c < 3; c++) v[c] = (b[9 + c] - a[9 + c]) / DT;
        turn(b, a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7], a[8]);
        for (int c = 0; c < 3; c++) w[c] /= DT;
    }

    /** Into w: the turn, as an axis times an angle, that takes the second attitude to the first. */
    private void turn(double[] b, double a0, double a1, double a2, double a3, double a4, double a5, double a6, double a7, double a8) {
        // b times a, the other way about.
        double r01 = b[0] * a3 + b[1] * a4 + b[2] * a5, r02 = b[0] * a6 + b[1] * a7 + b[2] * a8, r10 = b[3] * a0 + b[4] * a1 + b[5] * a2, r12 = b[3] * a6 + b[4] * a7 + b[5] * a8, r20 = b[6] * a0 + b[7] * a1 + b[8] * a2, r21 = b[6] * a3 + b[7] * a4 + b[8] * a5;
        double tr = b[0] * a0 + b[1] * a1 + b[2] * a2 + b[3] * a3 + b[4] * a4 + b[5] * a5 + b[6] * a6 + b[7] * a7 + b[8] * a8;
        double x = (r21 - r12) / 2, y = (r02 - r20) / 2, z = (r10 - r01) / 2, s = Math.sqrt(x * x + y * y + z * z), an = Math.atan2(s, (tr - 1) / 2), f = s < 1e-6 ? 1 : an / s;
        w[0] = x * f; w[1] = y * f; w[2] = z * f;
    }

    /** The muscles: towards where each part should be at the end of this step, as hard as they can and no harder. */
    private void pull(One o) {
        // Getting up, strength comes back little by little.
        double some = (1 - 0.80 * o.shaken) * (1 - 0.55 * o.loose);
        for (int p = 0; p < PARTS; p++) {
            double sure = p == HIPS || p >= THIGH && p <= SHIN || p >= THIGH + SIDE ? o.firm : 0, able = some + (8 - some) * sure;
            DBody b = o.body[p];
            double[] t = o.now[p];
            DVector3C q = b.getPosition(), lv = b.getLinearVel(), av = b.getAngularVel();
            DMatrix3C m = b.getRotation();
            speed(o, p);
            double[] a = o.was[p];
            // Meant speed, plus a share of whatever has been lost.
            double back = (0.13 + 0.55 * sure) / DT * (1 - 0.62 * o.groggy), fx = v[0] + (a[9] - q.get0()) * back - lv.get0(), fy = v[1] + (a[10] - q.get1()) * back - lv.get1() + GRAV * DT, fz = v[2] + (a[11] - q.get2()) * back - lv.get2();
            double kg = b.getMass().getMass(), n = Math.sqrt(fx * fx + fy * fy + fz * fz), most = PULL[p] * able * DT * (1 + hurry(o, p)), g = kg / DT * (n > most ? most / n : 1);
            b.addForce(fx * g, fy * g, fz * g);
            double wx = w[0], wy = w[1], wz = w[2];
            turn(a, m.get00(), m.get01(), m.get02(), m.get10(), m.get11(), m.get12(), m.get20(), m.get21(), m.get22());
            wx += w[0] * back - av.get0(); wy += w[1] * back - av.get1(); wz += w[2] * back - av.get2();
            double in = b.getMass().getI().get00(), wn = Math.sqrt(wx * wx + wy * wy + wz * wz), can = 420 * able * (1 - 0.72 * o.groggy) * DT * (1 + hurry(o, p)), gw = in / DT * (wn > can ? can / wn : 1);
            b.addTorque(wx * gw, wy * gw, wz * gw);
        }
    }

    /** The muscles of a falling body: they can only turn one part against the next, never lift the whole. */
    private void flex(One o) {
        // Flesh is not sprung steel: what rocks, soon stops rocking.
        boolean down = o.body[CHEST].getPosition().get1() < 0.45;
        for (int p = 0; p < PARTS; p++) {
            DVector3C a = o.body[p].getAngularVel();
            double k = down ? 0.86 : 0.985;
            o.body[p].setAngularVel(a.get0() * k, a.get1() * k, a.get2() * k);
        }
        for (int p = 1; p < PARTS; p++) {
            int f = FROM[p];
            DBody b = o.body[p], c = o.body[f];
            DMatrix3C m = b.getRotation(), n = c.getRotation();
            double[] t = o.now[p], u = o.now[f], q = aim;
            // The attitude meant towards the next part, carried by that part as it is.
            for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) rel[y * 3 + x] = u[y] * t[x] + u[y + 3] * t[x + 3] + u[y + 6] * t[x + 6];
            for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) q[y * 3 + x] = n.get(y, 0) * rel[x] + n.get(y, 1) * rel[x + 3] + n.get(y, 2) * rel[x + 6];
            turn(q, m.get00(), m.get01(), m.get02(), m.get10(), m.get11(), m.get12(), m.get20(), m.get21(), m.get22());
            DVector3C av = b.getAngularVel(), cv = c.getAngularVel();
            double in = b.getMass().getI().get00() * 2.2, g = 11, x = (w[0] * g - av.get0() + cv.get0()) * in * 0.30 / DT, y = (w[1] * g - av.get1() + cv.get1()) * in * 0.30 / DT, z = (w[2] * g - av.get2() + cv.get2()) * in * 0.30 / DT;
            double l = Math.sqrt(x * x + y * y + z * z), k = l > TWIST[p] ? TWIST[p] / l : 1;
            x *= k; y *= k; z *= k;
            b.addTorque(x, y, z); c.addTorque(-x, -y, -z);
        }
    }
    private final double[] rel = new double[9], aim = new double[9];

    private void hang(One o) {
        for (int p = 1; p < PARTS; p++) {
            // The two halves of a joint meet where the bones do in the movement that is meant.
            float[] r = o.shape.rest[p == CHEST ? Body.SPINE : p == HEAD ? Body.NECK : BONE[p]];
            place(o, p, r);
            double x = w[0], y = w[1], z = w[2];
            into(o, FROM[p], x, y, z);
            o.joint[p].setAnchor(w[0], w[1], w[2]);
            // This one is asked for in the part's own frame.
            double[] c = o.mid[p];
            o.joint[p].setAnchor2((r[0] - c[0]) * o.k, (r[1] - c[1]) * o.k, (r[2] - c[2]) * o.k);
        }
    }

    /** Fast movements take more strength, and have it. */
    private double hurry(One o, int p) {
        double[] a = o.was[p], b = o.now[p];
        double x = b[9] - a[9], y = b[10] - a[10], z = b[11] - a[11];
        return Math.min(3, Math.sqrt(x * x + y * y + z * z) / DT * 0.28);
    }

    /** Into w: a place of the modelled stance, carried by a part as it is meant to be. */
    private void place(One o, int p, float[] r) {
        double[] t = o.now[p], c = o.mid[p];
        double x = (r[0] - c[0]) * o.k, y = (r[1] - c[1]) * o.k, z = (r[2] - c[2]) * o.k;
        for (int i = 0; i < 3; i++) w[i] = t[9 + i] + t[i * 3] * x + t[i * 3 + 1] * y + t[i * 3 + 2] * z;
    }

    /** Into w: where a place fixed to a part as meant is on the part as it is. */
    private void into(One o, int p, double x, double y, double z) {
        double[] t = o.now[p];
        x -= t[9]; y -= t[10]; z -= t[11];
        double a = t[0] * x + t[3] * y + t[6] * z, b = t[1] * x + t[4] * y + t[7] * z, c = t[2] * x + t[5] * y + t[8] * z;
        DMatrix3C m = o.body[p].getRotation();
        DVector3C q = o.body[p].getPosition();
        w[0] = q.get0() + m.get00() * a + m.get01() * b + m.get02() * c;
        w[1] = q.get1() + m.get10() * a + m.get11() * b + m.get12() * c;
        w[2] = q.get2() + m.get20() * a + m.get21() * b + m.get22() * c;
    }

    // ---- Touching ----------------------------------------------------------------------------------------------

    /** The ground under somebody who is down. */
    private void grass(One o) {
        for (Rod r : o.rods) {
            set(o, r);
            for (int e = 0; e < 2; e++) {
                double[] t = e == 0 ? r.p : r.q;
                double deep = r.r * o.k - t[1];
                if (deep <= -0.004) continue;
                DContact c = hits.get(0);
                c.surface.mode = OdeConstants.dContactSoftERP | OdeConstants.dContactSoftCFM | OdeConstants.dContactApprox1;
                c.surface.mu = 0.62; c.surface.soft_erp = 0.2; c.surface.soft_cfm = r == o.sole[0] || r == o.sole[1] || r.part == FORE || r.part == FORE + SIDE ? 1e-3 : 1.5e-4;
                c.geom.pos.set(t[0], Math.min(0, t[1] - r.r * o.k) , t[2]);
                c.geom.normal.set(0, 1, 0);
                c.geom.depth = Math.max(0, deep);
                c.geom.g1 = r.geom; c.geom.g2 = null;
                OdeHelper.createContactJoint(world, touching, c).attach(o.body[r.part], null);
            }
        }
    }

    /** A falling body does not go through itself: arms rest on the trunk, legs on each other. */
    private void self(One o) {
        for (Rod r : o.rods) for (Rod s : o.rods) {
            int a = r.part, b = s.part;
            boolean arm = a == FORE || a == FORE + SIDE, leg = a == THIGH || a == SHIN;
            if (arm && (b <= HEAD || b == FORE + SIDE && a == FORE || b == THIGH || b == THIGH + SIDE) || leg && (b == THIGH + SIDE || b == SHIN + SIDE)) touch(o, r, o, s, null);
        }
    }

    private void meet(One a, One b) {
        for (Rod r : a.rods) for (Rod s : b.rods) touch(a, r, b, s, null);
    }

    /** Puts a rod where its part is. */
    private void set(One o, Rod r) {
        DBody b = o.body[r.part];
        DMatrix3C m = b.getRotation();
        DVector3C q = b.getPosition();
        double[] c = o.mid[r.part];
        for (int e = 0; e < 2; e++) {
            float[] f = e == 0 ? r.a : r.b;
            double[] t = e == 0 ? r.p : r.q;
            double x = (f[0] - c[0]) * o.k, y = (f[1] - c[1]) * o.k, z = (f[2] - c[2]) * o.k;
            t[0] = q.get0() + m.get00() * x + m.get01() * y + m.get02() * z;
            t[1] = q.get1() + m.get10() * x + m.get11() * y + m.get12() * z;
            t[2] = q.get2() + m.get20() * x + m.get21() * y + m.get22() * z;
        }
    }

    private void touch(One a, Rod r, One b, Rod s, DGeom post) {
        set(a, r);
        double x = (r.p[0] + r.q[0]) / 2, y = (r.p[1] + r.q[1]) / 2, z = (r.p[2] + r.q[2]) / 2, reach = len(r.a, r.b) / 2 + r.r + 0.02;
        DGeom other = post;
        if (post == null) {
            set(b, s);
            double dx = x - (s.p[0] + s.q[0]) / 2, dy = y - (s.p[1] + s.q[1]) / 2, dz = z - (s.p[2] + s.q[2]) / 2;
            reach += len(s.a, s.b) / 2 + s.r;
            if (dx * dx + dy * dy + dz * dz > reach * reach) return;
            lay(s);
            other = s.geom;
        } else if (Math.abs(x - post.getPosition().get0()) > reach + 0.06 || Math.abs(z) > reach + 0.06) return;
        lay(r);
        int n = OdeHelper.collide(r.geom, other, 2, hits.getGeomBuffer());
        for (int i = 0; i < n; i++) {
            DContact c = hits.get(i);
            c.surface.mode = OdeConstants.dContactSoftERP | OdeConstants.dContactSoftCFM | OdeConstants.dContactApprox1;
            c.surface.mu = 0.25;
            c.surface.soft_erp = 0.2;
            c.surface.soft_cfm = 2e-4;
            DBody one = a.body[r.part], two = b == null ? null : b.body[s.part];
            OdeHelper.createContactJoint(world, touching, c).attach(one, two);
            // Run into at speed, they are knocked out of their stride.
            DVector3 g = c.geom.normal;
            DVector3C p = one.getLinearVel(), q = two == null ? null : two.getLinearVel();
            double in = -((p.get0() - (q == null ? 0 : q.get0())) * g.get0() + (p.get1() - (q == null ? 0 : q.get1())) * g.get1() + (p.get2() - (q == null ? 0 : q.get2())) * g.get2());
            if (a != b && in > 1.8) { float k = (float) Math.min(0.85, (in - 1.8) * 0.16 * (r.part <= CHEST || b != null && s.part <= CHEST ? 1.4 : 0.8)); a.shaken = Math.max(a.shaken, k); if (b != null) b.shaken = Math.max(b.shaken, k); }
        }
    }

    /** Lays the engine's capsule, which points along its third axis, along a rod. */
    private void lay(Rod r) {
        double x = r.q[0] - r.p[0], y = r.q[1] - r.p[1], z = r.q[2] - r.p[2], n = Math.sqrt(x * x + y * y + z * z) + 1e-9;
        x /= n; y /= n; z /= n;
        double ax = Math.abs(y) < 0.9 ? 0 : 1, ay = 1 - ax, bx = ay * z, by = -ax * z, bz = ax * y - ay * x, q = 1 / Math.sqrt(bx * bx + by * by + bz * bz);
        bx *= q; by *= q; bz *= q;
        double cx = y * bz - z * by, cy = z * bx - x * bz, cz = x * by - y * bx;
        rot.set(bx, cx, x, by, cy, y, bz, cz, z);
        r.geom.setRotation(rot);
        r.geom.setPosition((r.p[0] + r.q[0]) / 2, (r.p[1] + r.q[1]) / 2, (r.p[2] + r.q[2]) / 2);
    }

    // ---- Back to the drawn body --------------------------------------------------------------------------------

    /** For every part, what carries it from where it was meant to be to where it is. */
    private final double[][] moved = new double[PARTS][12];

    private void give(One o, float[] m) {
        for (int p = 0; p < PARTS; p++) {
            DMatrix3C r = o.body[p].getRotation();
            DVector3C q = o.body[p].getPosition();
            double[] t = o.now[p], d = moved[p];
            for (int y = 0; y < 3; y++) {
                double a = r.get(y, 0), b = r.get(y, 1), c = r.get(y, 2);
                for (int x = 0; x < 3; x++) d[y * 3 + x] = a * t[x * 3] + b * t[x * 3 + 1] + c * t[x * 3 + 2];
                d[9 + y] = q.get(y) - d[y * 3] * t[9] - d[y * 3 + 1] * t[10] - d[y * 3 + 2] * t[11];
            }
        }
        for (int j = 0; j < Body.BONES; j++) {
            int p = PART[j], e = j * 12;
            double[] d = moved[p < 0 ? HIPS : p], d2 = moved[p < 0 ? CHEST : p];
            for (int x = 0; x < 4; x++) {
                double a = m[e + x], b = m[e + 4 + x], c = m[e + 8 + x], on = x == 3 ? 1 : 0;
                for (int y = 0; y < 3; y++) m[e + y * 4 + x] = (float) (((d[y * 3] + d2[y * 3]) * a + (d[y * 3 + 1] + d2[y * 3 + 1]) * b + (d[y * 3 + 2] + d2[y * 3 + 2]) * c + on * (d[9 + y] + d2[9 + y])) / 2);
            }
        }
    }

    /** A falling body whose joints have gone past their ends is brought back to where they stop, and loses some of the turning that took it there. */
    private void stay(One o, float[] m) {
        for (int p = 0; p < PARTS; p++) {
            int e = BONE[p] * 12;
            double[] c = o.mid[p];
            rot.set(m[e] / o.k, m[e + 1] / o.k, m[e + 2] / o.k, m[e + 4] / o.k, m[e + 5] / o.k, m[e + 6] / o.k, m[e + 8] / o.k, m[e + 9] / o.k, m[e + 10] / o.k);
            DBody b = o.body[p];
            b.setRotation(rot);
            b.setPosition(m[e] * c[0] + m[e + 1] * c[1] + m[e + 2] * c[2] + m[e + 3], m[e + 4] * c[0] + m[e + 5] * c[1] + m[e + 6] * c[2] + m[e + 7], m[e + 8] * c[0] + m[e + 9] * c[1] + m[e + 10] * c[2] + m[e + 11]);
            DVector3C a = b.getAngularVel();
            b.setAngularVel(a.get0() * 0.9, a.get1() * 0.9, a.get2() * 0.9);
        }
    }

    private final float[] ball = new float[3];
    /** Keeps the ball with whoever has it in their arms or drops it onto their boot, once the bodies of a step are known. */
    public void carry(far.sim.Reel r, int i, float[][] bones) {
        int has = r.held(i), drops = r.drops(i);
        if (has >= 0) { arms(has, bones[has], ball); r.carried(i, ball[0], ball[1], ball[2]); }
        else if (drops >= 0) r.dropped(men[drops].offX, men[drops].offZ);
    }

    /** Into o: where a ball in both hands is, given somebody's bones. */
    public void arms(int who, float[] m, float[] o) {
        One a = men[who];
        a.clutch = Math.min(1, a.clutch + 0.07f);
        float w = a.clutch * a.clutch * (3 - 2 * a.clutch);
        java.util.Arrays.fill(o, 0);
        for (int s = 0; s < 2; s++) { palm(a, m, s, 0.08f, t0); for (int y = 0; y < 3; y++) o[y] += t0[y] / 2; }
        // In front of the lower ribs, wherever those are.
        float[] c = a.shape.rest[Body.CHEST];
        spot(m, Body.CHEST, 0, c[1] - 0.10f, c[2] - 0.27f, t1);
        for (int y = 0; y < 3; y++) o[y] += (t1[y] - o[y]) * w;
        o[1] = Math.max(o[1], 0.11f);
        // One hand on either side of it, a little under it.
        for (int s = 0; s < 2; s++) {
            float d = s == 0 ? 0.09f : -0.09f;
            int e = Body.CHEST * 12;
            for (int y = 0; y < 3; y++) goal[y] = o[y] + (m[e + y * 4] * d - m[e + y * 4 + 1] * 0.05f - m[e + y * 4 + 2] * 0.02f) / a.k;
            goal[1] = Math.max(goal[1], 0.04f);
            for (int n = 0; n < 4; n++) {
                int u = s * Body.LEFT + Body.UARM;
                // The elbow opens or closes until the hand is as far away as it has to be; then the whole arm swings there.
                spot(m, u, a.shape.rest[u], t0); spot(m, u + 1, a.shape.rest[u + 1], t1); palm(a, m, s, 0.02f, t2);
                float l0 = far(t0, t1), l1 = far(t1, t2), l = Math.max(Math.abs(l0 - l1) + 0.05f, Math.min((l0 + l1) * 0.98f, far(t0, goal))), is = far(t0, t2);
                double turn = Math.acos(lim((l0 * l0 + l1 * l1 - l * l) / (2 * l0 * l1))) - Math.acos(lim((l0 * l0 + l1 * l1 - is * is) / (2 * l0 * l1)));
                for (int y = 0; y < 3; y++) { ax[y] = t0[y] - t1[y]; ay[y] = t2[y] - t1[y]; }
                about(m, s, 1, t1, ax, ay, turn * w);
                palm(a, m, s, 0.02f, t2);
                for (int y = 0; y < 3; y++) { ax[y] = t2[y] - t0[y]; ay[y] = goal[y] - t0[y]; }
                double la = Math.sqrt(ax[0] * ax[0] + ax[1] * ax[1] + ax[2] * ax[2]), lb = Math.sqrt(ay[0] * ay[0] + ay[1] * ay[1] + ay[2] * ay[2]) + 1e-6;
                about(m, s, 0, t0, ax, ay, Math.acos(lim((ax[0] * ay[0] + ax[1] * ay[1] + ax[2] * ay[2]) / (la * lb))) * w);
                if (w < 1) break;
            }
        }
        a.fit.hold(m);
    }

    private final float[] t0 = new float[3], t1 = new float[3], t2 = new float[3], goal = new float[3], ax = new float[3], ay = new float[3];
    private static double lim(double x) { return Math.max(-1, Math.min(1, x)); }
    private static float far(float[] a, float[] b) { float x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2]; return (float) Math.sqrt(x * x + y * y + z * z); }
    private static void spot(float[] m, int bone, float x, float y, float z, float[] o) { for (int c = 0; c < 3; c++) { int e = bone * 12 + c * 4; o[c] = m[e] * x + m[e + 1] * y + m[e + 2] * z + m[e + 3]; } }
    private static void spot(float[] m, int bone, float[] r, float[] o) { spot(m, bone, r[0], r[1], r[2], o); }
    private static void palm(One a, float[] m, int s, float off, float[] o) {
        float[] r = a.shape.rest[Body.FINGERS + s * 2], h = a.shape.palm[s];
        spot(m, Body.HAND + s * Body.LEFT, r[0] + h[0] * off, r[1] + h[1] * off, r[2] + h[2] * off, o);
    }

    /** Turns an arm (from 0) or a forearm (from 1) with all that hangs on it about a joint, from one direction towards another. */
    private static void about(float[] m, int s, int from, float[] at, float[] f, float[] t, double turn) {
        double x = f[1] * t[2] - f[2] * t[1], y = f[2] * t[0] - f[0] * t[2], z = f[0] * t[1] - f[1] * t[0], n = Math.sqrt(x * x + y * y + z * z);
        if (n < 1e-7 || Math.abs(turn) < 1e-5) return;
        x /= n; y /= n; z /= n;
        double c = Math.cos(turn), q = Math.sin(turn), d = 1 - c;
        double[] r = {c + x * x * d, x * y * d - z * q, x * z * d + y * q, y * x * d + z * q, c + y * y * d, y * z * d - x * q, z * x * d - y * q, z * y * d + x * q, c + z * z * d};
        for (int j = from; j < 5; j++) {
            int e = (j < 3 ? s * Body.LEFT + Body.UARM + j : Body.FINGERS + s * 2 + j - 3) * 12;
            for (int i = 0; i < 4; i++) {
                double a = m[e + i] - (i == 3 ? at[0] : 0), b = m[e + 4 + i] - (i == 3 ? at[1] : 0), g = m[e + 8 + i] - (i == 3 ? at[2] : 0);
                for (int k = 0; k < 3; k++) m[e + k * 4 + i] = (float) (r[k * 3] * a + r[k * 3 + 1] * b + r[k * 3 + 2] * g) + (i == 3 ? at[k] : 0);
            }
        }
    }

    // ---- For the checks ----------------------------------------------------------------------------------------

    /** How deep the bones given are inside one another at worst, in metres, and how many pairs of rods overlap by more than two centimetres. */
    public float overlap(float[][] bones, int[] pairs) {
        double worst = 0;
        double[][][] e = new double[men.length][][];
        for (int i = 0; i < men.length; i++) {
            e[i] = new double[men[i].rods.length * 2][3];
            for (int r = 0; r < men[i].rods.length; r++) for (int s = 0; s < 2; s++) {
                Rod q = men[i].rods[r];
                float[] f = s == 0 ? q.a : q.b, m = bones[i];
                int o = BONE[q.part] * 12;
                for (int y = 0; y < 3; y++) e[i][r * 2 + s][y] = m[o + y * 4] * f[0] + m[o + y * 4 + 1] * f[1] + m[o + y * 4 + 2] * f[2] + m[o + y * 4 + 3];
            }
        }
        for (int i = 0; i < men.length; i++) for (int j = 0; j < i; j++) {
            if (Math.abs(e[i][0][0] - e[j][0][0]) > 3 || Math.abs(e[i][0][2] - e[j][0][2]) > 3) continue;
            for (int r = 0; r < men[i].rods.length; r++) for (int s = 0; s < men[j].rods.length; s++) {
                double d = men[i].rods[r].r * men[i].k + men[j].rods[s].r * men[j].k - apart(e[i][r * 2], e[i][r * 2 + 1], e[j][s * 2], e[j][s * 2 + 1]);
                if (d > 0.02) pairs[0]++;
                worst = Math.max(worst, d);
            }
        }
        return (float) worst;
    }

    /** How far a place is from the skin of somebody, given their bones. */
    public float from(int who, float[] m, double x, double y, double z) {
        double least = 1e9;
        double[][] e = new double[2][3];
        double[] c = {x, y, z};
        for (Rod q : men[who].rods) {
            int o = (q == men[who].sole[0] ? Body.FOOT : q == men[who].sole[1] ? Body.FOOT + Body.LEFT : BONE[q.part]) * 12;
            for (int s = 0; s < 2; s++) {
                float[] f = s == 0 ? q.a : q.b;
                if (o / 12 % 8 == Body.FOOT % 8 && o / 12 >= Body.FOOT) f = men[who].shape.rest[(s == 0 ? Body.FOOT : Body.TOE) + (q == men[who].sole[1] ? Body.LEFT : 0)];
                for (int i = 0; i < 3; i++) e[s][i] = m[o + i * 4] * f[0] + m[o + i * 4 + 1] * f[1] + m[o + i * 4 + 2] * f[2] + m[o + i * 4 + 3];
            }
            double t = nearest(e[0], e[1], c, c, 0), d = 0;
            for (int i = 0; i < 3; i++) { double g = e[0][i] + (e[1][i] - e[0][i]) * t - c[i]; d += g * g; }
            least = Math.min(least, Math.sqrt(d) - q.r * men[who].k);
        }
        return (float) least;
    }

    /** Where the joints of somebody are, given their bones. */
    public void joints(int who, float[] m, float[] o) {
        for (int j = 0; j < Body.BONES; j++) for (int y = 0; y < 3; y++) { int e = j * 12 + y * 4; float[] r = men[who].shape.rest[j]; o[j * 3 + y] = m[e] * r[0] + m[e + 1] * r[1] + m[e + 2] * r[2] + m[e + 3]; }
    }

    /** Between two lines with ends, by going to and fro between nearest places. */
    private static double apart(double[] a, double[] b, double[] c, double[] d) {
        double t = 0.5, u = 0.5;
        for (int i = 0; i < 12; i++) { u = nearest(c, d, a, b, t); t = nearest(a, b, c, d, u); }
        double q = 0;
        for (int i = 0; i < 3; i++) { double x = a[i] + (b[i] - a[i]) * t - c[i] - (d[i] - c[i]) * u; q += x * x; }
        return Math.sqrt(q);
    }

    private static double nearest(double[] a, double[] b, double[] c, double[] d, double u) {
        double n = 0, l = 1e-9;
        for (int i = 0; i < 3; i++) { double e = b[i] - a[i]; n += (c[i] + (d[i] - c[i]) * u - a[i]) * e; l += e * e; }
        return Math.max(0, Math.min(1, n / l));
    }
}
