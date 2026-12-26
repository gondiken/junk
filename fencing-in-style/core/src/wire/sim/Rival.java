package wire.sim;

/** The thirty rivals in the order of the road: how each one fences, on which shelf, and what it looks like. */
public final class Rival {
    public final String name; public final Habit habit; public final Habit later; public final Kit kit = new Kit();
    /** Half the width of the shelf. */
    public final float half;
    /** Oddities of the place. */
    public final String odd;

    private Rival(String name, float half, String odd, String kit, String habit, String later) {
        this.name = name; this.half = half; this.odd = odd; this.habit = new Habit().set(habit); this.later = later == null ? null : new Habit().set(habit).set(later);
        this.kit.wind = 0.38f;
        for (String p : kit.trim().split("\\s+")) { int e = p.indexOf('='); if (e < 0) continue; float v = Float.parseFloat(p.substring(e + 1)); String k = p.substring(0, e);
            if (k.equals("arm")) this.kit.arm = v; else if (k.equals("leap")) this.kit.leap = v; else if (k.equals("wind")) this.kit.wind = v; else if (k.equals("cover")) this.kit.cover = v; else if (k.equals("stray")) this.kit.stray = v; else if (k.equals("speed")) this.kit.speed = v; else if (k.equals("recover")) this.kit.recover = v; else throw new RuntimeException(k); }
    }
    public boolean has(String o) { return odd.contains(o); }
    public void shelf(Duel d) { d.left = -half; d.right = half; }
    /** A rival with two ways changes after the third touch against it. */
    public void turn(Duel d, Brain b) { b.h = later != null && d.f[0].score >= 3 ? later : habit; }

    private static Rival r(String n, float half, String odd, String kit, String habit) { return new Rival(n, half, odd, kit, habit, null); }
    private static Rival r(String n, float half, String odd, String kit, String habit, String later) { return new Rival(n, half, odd, kit, habit, later); }

    public static final Rival[] ALL = {
        // The studio: one plain idea each. A sleepy one, one that only lunges, one that parries, one that backs off, one that rushes.
        r("Otto",  3.4f, "", "wind=.62 speed=1.0 recover=.8", "react=.55 wobble=.3 eager=.35 parry=.0 hop=0 counter=0 punish=.05 room=0 dance=.3"),
        r("Pim",   3.4f, "", "wind=.58 speed=1.3 recover=.75", "react=.45 wobble=.25 eager=1.1 parry=0.15 hop=0 counter=0 punish=.1 room=-.05 dance=.5"),
        r("Greta", 3.4f, "", "wind=.52 speed=1.3 recover=.65", "react=0.24 wobble=0.08 eager=0.3 parry=0.62 hop=0 counter=0 punish=.25 room=.05 dance=.3"),
        r("Bruno", 3.4f, "", "wind=.52 speed=1.7 recover=.65", "react=0.24 wobble=0.08 eager=.4 parry=0.22 hop=0.6 counter=0 punish=0.35 room=.35 dance=.8"),
        r("Rosa",  3.4f, "", "wind=.46 speed=1.9 recover=.6", "react=0.25 wobble=0.09 eager=1.5 parry=0.5 hop=0 counter=.15 punish=0.45 room=-.1 dance=.6 rush=.8"),
        // The kitchen: feints begin, and a shelf that is short.
        r("Lotte", 3.4f, "", "wind=.46 speed=1.7", "react=0.26 wobble=0.1 eager=0.7 parry=0.45 hop=0.15 counter=.05 punish=0.35 feint=0.4 room=.08 dance=.6 learn=.35"),
        r("Hugo",  2.3f, "short", "wind=.45 speed=1.7", "react=0.25 wobble=0.08 eager=0.9 parry=0.52 hop=.1 counter=.1 punish=.45 feint=.2 room=.0 dance=.6 rush=.4 learn=.4"),
        r("Ines",  3.4f, "", "wind=.44 speed=1.6", "react=0.25 wobble=0.09 eager=.45 parry=0.52 hop=.05 counter=.0 punish=0.3 feint=.2 room=.0 dance=.35 learn=.3"),
        r("Karl",  3.2f, "", "wind=.46 arm=1.72 speed=1.4", "react=0.26 wobble=0.09 eager=.7 parry=0.52 hop=.0 counter=.15 punish=0.42 feint=.2 room=.1 dance=.5 learn=.45"),
        r("Vera",  2.8f, "", "wind=.42 speed=1.9", "react=0.27 wobble=.1 eager=0.8 parry=0.48 hop=.2 counter=.1 punish=0.45 feint=0.3 room=.1 dance=.8 learn=.4"),
        // The harbour: the low line.
        r("Nils",  3.4f, "", "wind=.46 speed=1.6", "react=.265 wobble=.12 eager=1.0 parry=0.5 hop=.05 counter=.05 punish=.4 low=.9 feint=.1 room=.05 dance=.5 learn=.75"),
        r("Dora",  3.4f, "", "wind=.44 speed=1.7", "react=.265 wobble=.11 eager=.9 parry=0.5 hop=.1 counter=.05 punish=.5 low=.5 feint=.15 room=.05 dance=.6 learn=.75"),
        r("Anton", 3.0f, "swing", "wind=.43 speed=1.8", "react=.260 wobble=.1 eager=.8 parry=.4 hop=.3 counter=.1 punish=.6 low=.35 feint=.3 room=.15 dance=.8 learn=.62"),
        r("Mila",  2.2f, "short", "wind=.42 speed=1.9 leap=.70", "react=.255 wobble=.1 eager=1.5 parry=0.55 hop=.0 counter=.15 punish=.6 low=.4 feint=.25 room=-.05 dance=.8 rush=.5 learn=.75"),
        r("Jonas", 3.4f, "", "wind=.42 speed=1.8", "react=.265 wobble=.09 eager=.7 parry=.58 hop=.12 counter=.1 punish=.7 low=.4 feint=.4 again=.35 room=.1 dance=.7 learn=.68"),
        // The fair: running attacks, a shelf that rocks.
        r("Carla", 3.4f, "", "wind=.44 speed=2.0", "react=.260 wobble=.1 eager=1.0 parry=.55 hop=.05 counter=.10 punish=.8 run=.7 room=.12 dance=.7 learn=.85"),
        r("Boris", 3.0f, "rock", "wind=.43 speed=1.7 arm=1.58", "react=.255 wobble=.1 eager=.9 parry=.5 hop=.05 counter=.15 punish=.6 low=.3 feint=.25 room=.05 dance=.6 learn=.68"),
        r("Lena",  3.4f, "", "wind=.40 speed=2.1", "react=.260 wobble=.09 eager=1.0 parry=.35 hop=.30 counter=.05 punish=.6 run=.6 feint=.3 low=.25 room=.35 dance=1 learn=.5"),
        r("Fritz", 3.2f, "", "wind=.41 speed=1.8", "react=.250 wobble=.09 eager=1.8 parry=.25 hop=.0 counter=.4 punish=.6 low=.3 feint=.2 room=-.1 dance=.6 rush=.7 learn=.68", "eager=.3 parry=.7 counter=.05 punish=.9 rush=0 room=.1"),
        r("Olga",  2.4f, "short rock", "wind=.40 speed=1.8 arm=1.6", "react=.250 wobble=.08 eager=1.0 parry=.55 hop=.0 counter=.15 punish=.7 low=.4 feint=.35 again=.4 room=0 dance=.7 learn=.72"),
        // Night: only a small lamp, and shadows.
        r("Selma", 3.4f, "dark", "wind=.42 speed=1.8", "react=.255 wobble=.09 eager=.9 parry=.5 hop=.15 counter=.1 punish=.65 low=.35 feint=.3 again=.3 room=.1 dance=.7 learn=.72"),
        r("Viktor", 3.2f, "dark swing", "wind=.40 speed=1.8", "react=.250 wobble=.08 eager=1.1 parry=.5 hop=.15 counter=.15 punish=.7 low=.4 feint=.4 run=.4 again=.35 room=.1 dance=.8 learn=.72"),
        r("Ada",   3.4f, "screen", "wind=.42 speed=1.8", "react=.255 wobble=.08 eager=.9 parry=.5 hop=.1 counter=.1 punish=.65 low=.35 feint=.25 again=.3 room=.1 dance=.7 learn=.68"),
        r("Emil",  2.6f, "dark", "wind=.39 speed=2.0", "react=.25 wobble=.08 eager=.5 parry=.62 hop=.15 counter=.1 punish=.95 low=.4 feint=.5 again=.5 room=.1 dance=.8 learn=.78", "eager=2 parry=.4 rush=.9 room=-.1 feint=.3"),
        r("Nora",  3.2f, "screen swing", "wind=.39 speed=1.9", "react=.25 wobble=.08 eager=1.1 parry=.55 hop=.1 counter=.1 punish=.75 low=.4 feint=.45 run=.3 again=.45 room=.05 dance=.8 learn=.78"),
        // The palace: everything together.
        r("Leon",  3.4f, "", "wind=.38 speed=2.0", "react=.24 wobble=.07 eager=1.0 parry=.6 hop=.1 counter=.1 punish=.8 low=.4 feint=.45 run=.2 again=.5 room=.05 dance=.8 learn=.78"),
        r("Irma",  2.6f, "rock", "wind=.38 speed=1.9 arm=1.62", "react=.24 wobble=.07 eager=1.1 parry=.58 hop=.05 counter=.15 punish=.8 low=.45 feint=.4 again=.5 room=.05 dance=.7 learn=.65", "eager=1.8 rush=.7 run=.5"),
        r("Oskar", 3.0f, "", "wind=.37 speed=2.1", "react=.23 wobble=.07 eager=.4 parry=.7 hop=.15 counter=.1 punish=1 low=.45 feint=.6 again=.6 room=.1 dance=.9 learn=.7", "eager=1.4 run=.6 feint=.5"),
        r("Clara", 2.8f, "swing", "wind=.36 speed=2.1", "react=.23 wobble=.06 eager=1.2 parry=.62 hop=.15 counter=.12 punish=.9 low=.5 feint=.5 run=.3 again=.6 room=.05 dance=1 learn=.7"),
        r("Maestro", 3.4f, "", "wind=.35 speed=2.1", "react=.22 wobble=.05 eager=1.0 parry=.68 hop=.12 counter=.1 punish=.95 low=.45 feint=.55 run=.25 again=.65 room=.05 dance=.9 learn=.75", "eager=1.6 rush=.5 counter=.2 run=.4"),
    };
}
