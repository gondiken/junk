package wick.game;

import wick.audio.Sound;
import wick.gfx.*;
import wick.sim.*;

/** One valley being played: the finger's line, the camera, and what the puppets do about it all. */
public final class Play {
    public final int which;
    public final Land land;
    public final World world;
    public final Scene scene;
    public final View view = new View();
    private final Art art;
    private final Sound sound;
    private final Platform device;
    private final Save save;
    private final Herder rival;
    public Dog dog;
    private float rest, time, sinceTouch;
    public float slow = 1;
    /** Pinched larger or smaller, and pushed aside. */
    private float zoom = 1, pushX, pushY;
    private float seenX, seenY, seenW = 13;
    private boolean placed;
    private int finger = -1, second = -1;
    private float fX, fY, gX, gY, fingerFor, pressX, pressY;
    /** Down, and not known yet whether it is a tap: the dog goes round the flock meanwhile. */
    private boolean maybeTap;
    /** The dog runs straight to the finger, not along what it drew. And where that was last. */
    private boolean follows;
    private float drawnX, drawnY;
    /** An order given while the dog was down. */
    private boolean later, laterDrawn;
    private float laterX, laterY;
    /** How often the dog was led by hand and sent by a tap, for the words that explain it. */
    public int led, taps;
    private boolean pinching;
    public boolean touched;
    private float insetTop;
    /** How long ago each animal came home or was lost, for the marks above the screen. */
    public final float[] mark;
    public float warm, over;
    private final float[] keep = new float[2];

    /** missed: how often in a row this valley was not won; a rival takes it a little easier then. */
    public Play(Art art, Land land, int which, int missed, Save save, Sound sound, Platform device) {
        this.art = art;
        this.land = land;
        this.which = which;
        this.sound = sound;
        this.device = device;
        this.save = save;
        world = new World(land, which + 1);
        dog = world.dogs.get(0);
        rival = world.rival == null ? null : new Herder(world, world.rival, 1, land.rivalSkill);
        if (rival != null) rival.ease(Math.min(1, missed / 4f));
        scene = new Scene(art, land);
        scene.world = world;
        scene.flock = new Puppet[world.flock.size()];
        mark = new float[world.flock.size()];
        int hat = save.worn[Gear.WEAR];
        for (int i = 0; i < scene.flock.length; i++) {
            Beast b = world.flock.get(i);
            Puppet p = new Puppet(art, b.kind.art, b.kind.size, 1, (i * 0.618f) % 1);
            p.turnTo((i * 7 & 4) == 0 ? 1 : -1);
            if (hat > 0) if (hat == 1 || hat == 7) p.wearNeck = art.get("wear." + hat); else p.wearHead = art.get("wear." + hat);
            if (b.kind == Kind.GOOSE) p.wearNeck = null;
            p.wash = b.kind.wash;
            if (b.kind == Kind.FURY) p.wearHead = p.wearNeck = null;
            if (b.kind == Kind.BELL) {
                p.bell = art.get("sign.bell");
                p.wearHead = p.wearNeck = null;
            }
            scene.flock[i] = p;
        }
        scene.dogs = new Puppet[world.dogs.size()];
        for (int i = 0; i < scene.dogs.length; i++) {
            boolean other = world.dogs.get(i) == world.rival;
            int k = other ? which / 6 + 1 : save.worn[Gear.DOG];
            if (other && k == save.worn[Gear.DOG]) k = 0;
            if (!other && i == 1) k = (k + 1) % 7;
            scene.dogs[i] = hound(art, k, other ? 0 : i == 0 ? save.worn[Gear.NECK] : (save.worn[Gear.NECK] % 2) + 1, i);
            // Whose dog is whose: the other fold's is blue all over.
            if (other) {
                scene.dogs[i].wearNeck = art.get("neck.1");
                scene.dogs[i].wash = RIVAL;
            }
        }
        scene.wolves = new Puppet[world.wolves.size()];
        for (int i = 0; i < scene.wolves.length; i++) scene.wolves[i] = new Puppet(art, "wolf", 1.08f, 1.12f, i * 0.4f);
        scene.keepers = new Keeper[land.folds.size()];
        for (int i = 0; i < scene.keepers.length; i++) {
            scene.keepers[i] = new Keeper(art);
            if (land.duel && i == 1) scene.keepers[i].tint = 0xFF8CA0F0;
            scene.keepers[i].faceTo = scene.keeperX(i) > land.folds.get(i).mouthX() ? -1 : 1;
        }
    }

    static final int RIVAL = 0x8C2F62F0;

    /** The kind of my dog, or of the rival's. */
    String dogOf(int side) {
        int mine = save.worn[Gear.DOG], k = which / 6 + 1;
        return Gear.DOGS[side == 0 ? mine : k == mine ? 0 : k];
    }

    static Puppet hound(Art art, int kind, int neck, int seed) {
        Puppet p = new Puppet(art, Gear.DOGS[kind], 1.12f, Gear.LEGS[kind], seed * 0.37f);
        if (neck > 0) p.wearNeck = art.get("neck." + (neck - 1));
        return p;
    }

    public void size(int w, int h, float top) {
        view.w = w;
        view.h = h;
        insetTop = top;
    }

    // ---- The finger --------------------------------------------------------------------------------------------------------------

    public void down(int id, float x, float y) {
        if (finger < 0) {
            finger = id;
            fX = x;
            fY = y;
            pressX = x;
            pressY = y;
            maybeTap = follows = later = false;
            drawnX = drawnY = -999;
            fingerFor = 0;
            pinching = false;
            touched = true;
            sinceTouch = 0;
            if (world.over != 0) return;
            float wx = view.toWorldX(x), wy = view.toWorldY(y);
            if (world.rival == null && world.dogs.size() > 1) {
                // The nearer dog answers.
                Dog best = null;
                float near = 1e9f;
                for (Dog d : world.dogs) {
                    // The one that lies at a gate stays there, unless it is really meant.
                    if (world.holds(d) && Math.hypot(d.x - wx, d.y - wy) > 1.5f) continue;
                    float q = Math.min((float) Math.hypot(d.x - wx, d.y - wy), (float) Math.hypot(d.endX() - wx, d.endY() - wy)) - (d == dog ? 0.7f : 0);
                    if (q < near) {
                        near = q;
                        best = d;
                    }
                }
                if (best != null) dog = best;
            }
            device.tick(0.15f);
            sound.play(Sound.TAP, 0.5f, 1, pan(wx));
            if (Math.hypot(dog.endX() - wx, dog.endY() - wy) < 0.8f && dog.points() > 0) {
                maybeTap = dog.sent;
                return;
            }
            // Thrown over: it goes as soon as it is up.
            if (dog.daze > 0) {
                later = true;
                laterDrawn = false;
                laterX = wx;
                laterY = wy;
                return;
            }
            if (Math.hypot(dog.x - wx, dog.y - wy) < 0.7f) dog.stop();
            else {
                world.send(dog, wx, wy);
                maybeTap = true;
            }
            // As near as it can get already: it answers all the same.
            if (dog.points() == 0) scene.dogs[world.dogs.indexOf(dog)].bleat = 0.7f;
        } else if (second < 0) {
            second = id;
            gX = x;
            gY = y;
            pinching = true;
            maybeTap = false;
            if (fingerFor < 0.3f) dog.stop();
        }
    }

    public void move(int id, float x, float y) {
        if (pinching && (id == finger || id == second)) {
            float ox = (fX + gX) / 2, oy = (fY + gY) / 2, od = (float) Math.hypot(fX - gX, fY - gY);
            if (id == finger) {
                fX = x;
                fY = y;
            } else {
                gX = x;
                gY = y;
            }
            if (second < 0) return;
            float nd = (float) Math.hypot(fX - gX, fY - gY);
            zoom = Math.max(0.6f, Math.min(1.9f, zoom * Math.max(20, nd) / Math.max(20, od)));
            pushX -= ((fX + gX) / 2 - ox) / view.s;
            pushY -= ((fY + gY) / 2 - oy) / (view.s * View.FLAT);
            pushX = Math.max(-land.w, Math.min(land.w, pushX));
            pushY = Math.max(-land.h, Math.min(land.h, pushY));
        } else if (id == finger) {
            fX = x;
            fY = y;
            if (dog.daze > 0) {
                if (Math.hypot(x - pressX, y - pressY) < view.w * 0.022f && later) return;
                later = laterDrawn = true;
                laterX = view.toWorldX(x);
                laterY = view.toWorldY(y);
                return;
            }
            if (maybeTap && Math.hypot(x - pressX, y - pressY) < view.w * 0.022f) return;
            straight();
            lead();
        }
    }

    public void up(int id) {
        if (id == second) second = -1;
        else if (id == finger) {
            finger = second;
            fX = gX;
            fY = gY;
            second = -1;
            if (finger < 0) pinching = false;
            if (maybeTap) taps++;
            maybeTap = false;
        }
        if (finger < 0) pinching = false;
    }

    /** Drawn or held, not tapped: the dog leaves its own way round and runs straight to the finger. */
    private void straight() {
        if (!maybeTap || pinching || world.over != 0 || dog.daze > 0) return;
        maybeTap = false;
        led++;
        float wx = view.toWorldX(pressX), wy = view.toWorldY(pressY);
        dog.stop();
        dog.sent = false;
        // A line that begins at the dog is run as it is drawn. From anywhere else the dog simply runs to the finger, wherever that goes.
        follows = Math.hypot(wx - dog.x, wy - dog.y) > 2.2f;
        if (!follows) dog.lead(land, wx, wy);
        drawnX = drawnY = -999;
    }

    /** Draws the line on to where the finger is now, over the land. */
    private void lead() {
        if (finger < 0 || pinching || world.over != 0) return;
        if (dog.daze > 0) {
            // It asks again when the dog is up.
            drawnX = drawnY = -999;
            return;
        }
        // While the finger rests, the place it showed stays the same, though the view moves on. At the edge of the screen it leads on.
        boolean edge = fX < view.w * 0.07f || fX > view.w * 0.93f || fY < insetTop + view.h * 0.06f || fY > view.h * 0.92f, still = Math.hypot(fX - drawnX, fY - drawnY) < view.w * 0.012f;
        if (still && !edge) return;
        float wx = view.toWorldX(fX), wy = view.toWorldY(fY);
        if (Math.hypot(wx - dog.endX(), wy - dog.endY()) < 0.16f) return;
        if (follows) dog.stop();
        else if (still) dog.drop();
        drawnX = fX;
        drawnY = fY;
        dog.lead(land, wx, wy);
        dog.sent = false;
    }

    // ---- Time ----------------------------------------------------------------------------------------------------------------------

    private float pan(float wx) { return Math.max(-0.7f, Math.min(0.7f, (wx - view.x) / 8)); }

    public void frame(float dt, boolean runs) {
        fingerFor += dt;
        sinceTouch += dt;
        if (runs) {
            if (later && dog.daze <= 0) {
                later = false;
                if (finger < 0 && !laterDrawn) world.send(dog, laterX, laterY);
                else {
                    follows = true;
                    dog.stop();
                    dog.sent = false;
                    dog.lead(land, laterX, laterY);
                    drawnX = fX;
                    drawnY = fY;
                }
            }
            if (finger >= 0 && fingerFor > 0.32f) straight();
            if (finger >= 0 && fingerFor > 0.12f && !dog.sent) lead();
            if (world.over != 0) {
                over += dt;
                slow += ((world.over > 0 ? 0.8f : 0.5f) - slow) * Math.min(1, dt * 3);
            }
            rest = Math.min(rest + dt * slow, 0.08f);
            while (rest >= World.DT) {
                rest -= World.DT;
                if (rival != null && world.over == 0 && rivalMayStart()) rival.step();
                world.step();
                time += World.DT;
            }
        }
        news();
        puppets(dt);
        look(dt);
        scene.dark = land.night && world.over <= 0;
        scene.lit = world.dogs.indexOf(dog);
        scene.step(dt);
        warm = Math.max(0, warm - dt * 1.2f);
        for (int i = 0; i < mark.length; i++) if (world.flock.get(i).home >= 0 || world.flock.get(i).lost) mark[i] += dt;
    }

    /** The other shepherd waits for yours, but not for ever. */
    private boolean rivalMayStart() { return touched || time > 20; }

    public float untouched() { return finger >= 0 || dog.points() > 0 ? 0 : sinceTouch; }
    /** The dog that carries the light. */
    Dog lit() { return dog; }
    public float time() { return time; }

    private void puppets(float dt) {
        for (int i = 0; i < scene.flock.length; i++) {
            Beast b = world.flock.get(i);
            Puppet p = scene.flock[i];
            p.eats = b.eating && b.held == null;
            p.watches = b.alert && b.free();
            Dog d = near(b.x, b.y);
            p.watchX = d.x;
            p.hop = b.hop;
            if (b.stamp > 0) p.stamp = b.stamp;
            if (b.held != null) p.joy = 0;
            boolean faces = (b.kind == Kind.RAM || b.kind == Kind.FURY && b.warn > 0) && b.stamp > 0 && b.speed() < 0.9f;
            // Head down: here it comes.
            p.butts = b.charge > 0;
            if (b.kind == Kind.FURY) p.eats = b.warn > 0 || b.charge > 0;
            if (faces) p.turnTo(d.x > b.x ? 1 : -1);
            p.step(b.x, b.y, faces ? 0 : b.vx, b.vy, dt);
            if (world.over > 0 && b.home >= 0 && b.homeFor > 0.8f) p.joy = 0.4f;
        }
        for (int i = 0; i < scene.dogs.length; i++) {
            Dog d = world.dogs.get(i);
            Puppet p = scene.dogs[i];
            float v = d.speed(), near = world.nearest(d.x, d.y);
            boolean cheer = world.over != 0 && (world.over > 0) == d.mine;
            p.dazed = d.daze;
            p.low01 = d.daze > 0 ? 2 : cheer ? 0 : v < 0.15f && d.idle > 0.9f ? 2 : v < 3.2f && near < 4.5f ? 1 : 0;
            p.pant = v > 4 || d.idle > 0.4f ? 1 : 0.15f;
            p.wag += ((cheer ? 1 : v < 0.2f && near > 5 ? 0.3f : 0) - p.wag) * Math.min(1, dt * 5);
            if (cheer) p.joy = 0.4f;
            p.hop = d.hop;
            p.swim += ((d.swims ? 1 : 0) - p.swim) * Math.min(1, dt * 9);
            if (d.bark > 0.9f) p.bleat = Math.max(p.bleat, 0.5f);
            Beast b = v < 0.3f && d.daze <= 0 ? nearBeast(d.x, d.y) : null;
            p.watches = b != null;
            if (b != null) {
                p.watchX = b.x;
                if (Math.abs(b.x - d.x) > 0.8f) p.turnTo(b.x > d.x ? 1 : -1);
            }
            p.step(d.x, d.y, d.vx, d.vy, dt);
        }
        for (int i = 0; i < scene.wolves.length; i++) {
            Wolf w = world.wolves.get(i);
            Puppet p = scene.wolves[i];
            p.low01 = w.state == Wolf.STALK ? 1 : 0;
            p.pant = w.state == Wolf.DASH || w.state == Wolf.DRAG ? 1 : 0.2f;
            p.backs = w.state == Wolf.DRAG && w.prey != null;
            if (p.backs) p.turnTo(w.prey.x > w.x ? 1 : -1);
            if (w.state == Wolf.DEN) p.turnTo(w.x < land.w / 2f ? 1 : -1);
            p.step(w.x, w.y, w.vx, w.vy, dt);
        }
        for (Keeper k : scene.keepers) k.step(dt);
    }

    private Dog near(float x, float y) {
        Dog best = world.dogs.get(0);
        float n = 1e9f;
        for (Dog d : world.dogs) {
            float q = (d.x - x) * (d.x - x) + (d.y - y) * (d.y - y);
            if (q < n) {
                n = q;
                best = d;
            }
        }
        return best;
    }

    private Beast nearBeast(float x, float y) {
        Beast best = null;
        float n = 1e9f;
        for (Beast b : world.flock) {
            float q = (b.x - x) * (b.x - x) + (b.y - y) * (b.y - y);
            if (b.free() && q < n) {
                n = q;
                best = b;
            }
        }
        return best;
    }

    private void news() {
        for (int i = 0; i < world.told; i++) {
            int what = (int) world.news[i * 4], who = (int) world.news[i * 4 + 3];
            float x = world.news[i * 4 + 1], y = world.news[i * 4 + 2], pan = pan(x);
            // What happens far off the screen is quieter.
            float loud = 1 / (1 + Math.max(0, Math.abs(y - view.y) - 9) * 0.25f);
            Beast b = who < world.flock.size() ? world.flock.get(who) : null;
            switch (what) {
                case World.HOME:
                    int n = land.folds.get(b.home).takes == Land.THEIRS ? -1 : land.duel ? world.mine : world.home;
                    if (n > 0) sound.home(n, land.duel ? world.worth : world.flock.size());
                    else sound.play(Sound.WOOD, 0.7f, 0.8f, pan);
                    scene.keepers[b.home].greet = 0.9f;
                    warm = 1;
                    device.tick(0.35f);
                    break;
                case World.LOST:
                    sound.play(b.lostTo == Beast.WOLF ? Sound.WOLF : Sound.FALL, 1, 1, pan);
                    sound.bleat(b.kind, 1, 1.15f, pan);
                    device.tick(1);
                    break;
                case World.BLEAT:
                    scene.flock[who].bleat = 1;
                    sound.bleat(b.kind, (b.fear > 0.35f ? 0.75f : 0.45f) * loud, 0.92f + 0.16f * ((who * 37 % 10) / 10f), pan);
                    break;
                case World.BOLT:
                    scene.flock[who].bleat = 1;
                    sound.bleat(b.kind, 0.9f * loud, 1.12f, pan);
                    break;
                case World.BARK: sound.play(Sound.BARK, who == 1 ? 1 : 0.8f * loud, 1, pan); break;
                case World.HOP: sound.play(Sound.HOP, 0.6f * loud, 1, pan); break;
                case World.STAMP:
                    scene.flock[who].stamp = 0.8f;
                    sound.play(Sound.STAMP, 0.7f * loud, 0.8f, pan);
                    break;
                case World.RUMBLE:
                    for (int k = 0; k < 3; k++) sound.play(Sound.STAMP, 0.45f + 0.2f * k, 0.34f - 0.03f * k, 0.5f * (k - 1));
                    break;
                case World.THUNDER:
                    sound.play(Sound.FALL, 1, 0.34f, -0.3f);
                    sound.play(Sound.STAMP, 1, 0.27f, 0.3f);
                    device.tick(0.8f);
                    break;
                case World.GATE:
                    sound.play(Sound.WOOD, 0.8f, who == 1 ? 1.05f : 0.72f, pan);
                    if (who == 1) device.tick(0.35f);
                    break;
                case World.HIT:
                    scene.dogs[who].bleat = 1;
                    scene.dogs[who].turnTo(world.dogs.get(who).vx > 0 ? -1 : 1);
                    scene.dustX = x;
                    scene.dustY = y;
                    scene.dust = 0;
                    sound.play(Sound.FALL, 0.8f, 1.5f, pan);
                    sound.play(Sound.BARK, 1, 1.35f, pan);
                    if (world.dogs.get(who).mine) device.tick(1);
                    break;
                case World.SPLASH: sound.play(Sound.SPLASH, 0.6f * loud, 1, pan); break;
                case World.HOWL: sound.play(Sound.HOWL, 0.9f, 1, pan); break;
                case World.SNATCH: sound.play(Sound.WOLF, 1, 1.1f, pan); sound.bleat(b.kind, 1, 1.2f, pan); device.tick(0.8f); break;
                case World.DROP: sound.play(Sound.BARK, 1, 1.05f, pan); break;
                case World.WON:
                    for (int k = 0; k < scene.keepers.length; k++) if (!land.duel || k == 0) scene.keepers[k].cheer = 99;
                    if (land.duel) scene.keepers[1].sorrow = 1;
                    break;
                case World.FAILED:
                    if (!land.duel) scene.keepers[0].sorrow = 1;
                    else {
                        scene.keepers[0].sorrow = 1;
                        scene.keepers[1].cheer = 99;
                    }
                    break;
                default:
            }
        }
        world.told = 0;
        float v = dog.speed();
        sound.paws(v, dog.swims, pan(dog.x));
    }

    // ---- The view --------------------------------------------------------------------------------------------------------------------

    private final float[] next = new float[2];
    private float leadX, leadY;

    private void look(float dt) {
        // Keeps the dog and those who are not home yet in sight, the nearest ones first.
        float x0 = dog.x, x1 = dog.x, y0 = dog.y, y1 = dog.y;
        float cx = 0, cy = 0;
        int n = 0;
        for (Beast b : world.flock) {
            if (!b.free()) continue;
            float d = (float) Math.hypot(b.x - dog.x, b.y - dog.y);
            if (d > 11 && !land.duel) continue;
            x0 = Math.min(x0, b.x);
            x1 = Math.max(x1, b.x);
            y0 = Math.min(y0, b.y);
            y1 = Math.max(y1, b.y);
            cx += b.x;
            cy += b.y;
            n++;
        }
        for (Dog d : world.dogs) if (d != dog && d.mine && Math.hypot(d.x - dog.x, d.y - dog.y) < 11) {
            x0 = Math.min(x0, d.x);
            x1 = Math.max(x1, d.x);
            y0 = Math.min(y0, d.y);
            y1 = Math.max(y1, d.y);
        }
        float tall = view.h / (view.w * View.FLAT), most = Math.min(15.5f, land.w + 0.6f);
        float want = Math.max(9.4f, Math.max(x1 - x0 + 3.2f, (y1 - y0 + 6.5f) / tall));
        want = Math.min(most, want);
        float mx = (x0 + x1) / 2, my = (y0 + y1) / 2;
        Land.Fold f = land.folds.get(0);
        if (n > 0 && !land.duel) {
            // Looks a little ahead, towards home.
            cx /= n;
            cy /= n;
            land.ahead(f, cx, cy, 7, next);
            float dx = next[0] - cx, dy = next[1] - cy;
            leadX += (dx * 0.42f - leadX) * (placed ? 1 - (float) Math.exp(-dt * 1.2) : 1);
            leadY += (dy * 0.42f - leadY) * (placed ? 1 - (float) Math.exp(-dt * 1.2) : 1);
            mx += leadX;
            my += leadY;
        }
        if (land.duel) {
            // Both folds, both dogs, everybody: a contest is seen whole.
            want = Math.max(land.w + 0.4f, (land.h + 1.6f) / (tall * (1 - insetTop / view.h)));
            mx = land.w / 2;
            my = land.h / 2;
        }
        if (world.over > 0 || world.over < 0 && land.duel) {
            Land.Fold h = land.folds.get(world.over > 0 ? 0 : 1);
            mx = h.x;
            // The prize and the sign are over and under it.
            my = h.y + (h.outY < 0 ? -3.6f : h.outY * 2.5f);
            want = Math.min(most, 9.4f);
        }
        float k = placed ? 1 - (float) Math.exp(-dt * 2.6) : 1;
        // The first look is at home, then at the dog.
        if (time < 0.9f && !touched && !land.duel) {
            mx = f.x;
            my = f.y + f.outY * 3;
        }
        if (placed) {
            // Small movements do not move the view.
            float ex = mx - seenX, ey = my - seenY, room = 0.5f;
            if (Math.abs(ex) < room) mx = seenX; else mx -= Math.signum(ex) * room;
            if (Math.abs(ey) < room) my = seenY; else my -= Math.signum(ey) * room;
        }
        seenW += (want - seenW) * (placed ? 1 - (float) Math.exp(-dt * 1.5) : 1);
        seenX += (mx - seenX) * k;
        seenY += (my - seenY) * k;
        placed = true;
        if (!pinching) {
            float back = 1 - (float) Math.exp(-dt * 0.8);
            pushX -= pushX * back;
            pushY -= pushY * back;
        }
        float wide = Math.min(Math.max(land.w + 1.2f, land.duel ? seenW : 0), seenW / zoom), high = wide * tall, bar = insetTop / (view.w / wide * View.FLAT);
        view.s = view.w / wide;
        float ax = bound(seenX + pushX, wide / 2 - 0.5f, land.w - wide / 2 + 0.5f), ay = bound(seenY + pushY, high / 2 - 0.4f - bar, land.h - high / 2 + (land.duel && world.over > 0 ? 6 : 0.8f));
        view.x = ax;
        view.y = ay;
        // Dogs must never leave the view while led.
        if (!(land.duel && world.over != 0) && !pinching && Math.abs(pushY) < 0.5f && Math.abs(pushX) < 0.5f) {
            view.x = bound(Math.max(dog.x - wide / 2 + 1.2f, Math.min(dog.x + wide / 2 - 1.2f, view.x)), wide / 2 - 0.5f, land.w - wide / 2 + 0.5f);
            view.y = bound(Math.max(dog.y - high / 2 + 1.3f, Math.min(dog.y + high / 2 - 2.4f - bar, view.y)), high / 2 - 0.4f - bar, land.h - high / 2 + 0.8f);
        }
    }

    private static float bound(float v, float a, float b) { return a > b ? (a + b) / 2 : Math.max(a, Math.min(b, v)); }

    /** The way still to run, pricked into the hide as points of light. */
    public void line(Brush b, float dim) {
        Art.Piece dot = art.get("blob");
        for (Dog d : world.dogs) {
            if (!d.mine || d.points() == 0) continue;
            float s = view.s, gap = 0.30f, x = d.x, y = d.y, walked = (d.left() % gap);
            b.own = 1;
            // Its own way is fine and pale, the way drawn for it strong and warm.
            float big = d.sent ? 0.8f : 1.15f;
            int light = d.sent ? 0xE8F0E8 : 0xFFDC90;
            for (int i = 0; i < d.points(); i++) {
                float tx = d.pointX(i), ty = d.pointY(i), l = (float) Math.hypot(tx - x, ty - y);
                while (walked < l) {
                    // None under the dog itself.
                    if (Math.hypot(x + (tx - x) * walked / l - d.x, y + (ty - y) * walked / l - d.y) < 0.6) {
                        walked += gap;
                        continue;
                    }
                    float px = view.toX(x + (tx - x) * walked / l), py = view.toY(y + (ty - y) * walked / l), q = s * 0.17f * big;
                    b.piece(dot, q * 1.5f, 0, 0, q * 1.4f, px, py, (int) (190 * dim) << 24 | 0x200A08);
                    b.piece(dot, q * 0.8f, 0, 0, q * 0.75f, px, py, (int) (255 * dim) << 24 | light);
                    b.piece(dot, q * 0.55f, 0, 0, q * 0.5f, px, py, (int) (255 * dim) << 24 | 0xFFFFFF);
                    walked += gap;
                }
                walked -= l;
                x = tx;
                y = ty;
            }
            if (Math.hypot(d.endX() - d.x, d.endY() - d.y) < 0.6) {
                b.own = 0;
                continue;
            }
            float px = view.toX(d.endX()), py = view.toY(d.endY()), q = s * (0.5f + 0.05f * (float) Math.sin(time * 6));
            b.piece(dot, q * 1.2f, 0, 0, q * 1.0f, px, py, (int) (120 * dim) << 24 | 0x200A08);
            b.piece(dot, q * 0.7f, 0, 0, q * 0.6f, px, py, (int) (250 * dim) << 24 | light);
            b.own = 0;
        }
    }
}
