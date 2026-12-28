package heist.game;

import heist.sim.*;

/** Short words for everything one can point at. */
final class Names {
    private Names() { }
    static String loot(int l) { String[] s = {"diamond", "crown", "violin", "cup", "teddy", "telescope", "music box", "snow globe", "mask", "alarm clock"}, h = {"statue", "bell", "piano", "engine", "cake"}; return l == 31 ? "little box" : l < 10 ? s[l] : l >= 20 && l < 25 ? h[l - 20] : "gold"; }
    static String skill(int w) { return w == Job.ME ? "can open any lock" : w == Job.MIA ? "fits through ducts" : w == Job.LEO ? "lifts heavy things" : "is never suspected"; }
    static String guard(Job j, int g, State s) {
        Job.Guard q = j.guards.get(g); if (q.kind == Job.DOG) return "smells you from here"; int w = s.guard(g, State.WHAT); if (w == State.LOO) return "busy for a while"; if (w == State.SLEEP) return q.key >= 0 && s.key(q.key) < 0 ? "asleep, with a key inside" : "fast asleep"; if (q.kind == Job.PORTER) return "can't see past his boxes"; if (q.hip) return "metal hip: always beeps"; if (q.timid) return "heart in his boots"; if (q.deaf) return "only hears his music"; if (s.guard(g, State.FULL) == 1) return "full of tea"; if (q.key >= 0 && s.key(q.key) < 0) return j.keys.get(q.key).belly ? "swallowed the key!" : "key in the back pocket"; return "stay out of the light";
    }
    static String thing(Job j, Job.Thing t) { switch (t.kind) { case Job.WARDROBE: return "hide in here"; case Job.VASE: return "small people fit inside"; case Job.SAFE: return "only I can open it"; case Job.STAND: { Job.Loot l = j.loots.get(t.loot); return l.main ? (l.heavy ? "the " + loot(l.look) + ": only Leo can lift it" : "the " + loot(l.look) + "!") : "gold, if you have time"; } case Job.KETTLE: return "guards love tea"; case Job.LOO: return "the loo"; case Job.PHONE: return "rings the other phone"; case Job.CLOCK: return "guards change places"; case Job.LIGHT: return "lights off"; case Job.SWITCH: return "follow the wire"; case Job.PLATE: return "stand on it: shutter opens"; default: return "sausages for a dog"; } }
    static String edge(Job j, int e) { int k = j.edge[e]; if (k == Job.DOOR) return "door: nobody sees through"; if (k >= Job.LOCK && k < Job.SHUTTER) return "locked: " + new String[]{"round", "square", "clover"}[k - Job.LOCK] + " key"; if (k == Job.SHUTTER || k == Job.SHUTTER + 1) return "shut: follow the wire"; if (k == Job.DETECTOR) return "beeps at metal"; if (k >= Job.LASER) return "go when it blinks off"; return null; }
    static String act(Job j, int w) { if (w >= Plan.RIDE) return "hop in"; if (w >= Plan.BAIT) return "drop sausage"; if (w >= Plan.KEY) return "take key"; switch (j.things.get(w).kind) { case Job.WARDROBE: case Job.VASE: return "hide"; case Job.SAFE: return "open"; case Job.STAND: return "take"; case Job.KETTLE: return "make tea"; case Job.LOO: return "sit"; case Job.PHONE: return "ring"; case Job.CLOCK: return "turn clock"; case Job.LIGHT: return "lights"; case Job.SWITCH: return "pull"; default: return "take sausage"; } }
}
