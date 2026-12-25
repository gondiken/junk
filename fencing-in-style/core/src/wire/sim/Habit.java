package wire.sim;

/** How a rival fences. Shares run from 0 to 1. */
public final class Habit {
    /** Seconds until it notices something, and how unsteady its timing is. */
    public float react = 0.30f, wobble = 0.08f;
    /** Lunges a second when it could reach. */
    public float eager = 0.5f;
    /** Answers to a lunge that it sees coming: parry, spring back, or a lunge of its own; the rest is a step back. */
    public float parry = 0.3f, hop = 0.1f, counter = 0.05f;
    /** How often a lunge is only shown first, goes to the low line, or is run. */
    public float feint = 0, low = 0, run = 0;
    /** How often it uses an opening. */
    public float punish = 0.4f;
    /** How often it parries the answer to its own parried lunge. */
    public float again = 0;
    /** The distance it likes, counted from the other's reach: above 0 is out of reach. */
    public float room = 0.15f;
    /** How lively its feet are, and how much of the rival's ways it learns. */
    public float dance = 0.5f, learn = 0;
    /** Walks in without a pause. */
    public float rush = 0;

    public Habit set(String s) {
        for (String p : s.trim().split("\\s+")) {
            int e = p.indexOf('='); if (e < 0) continue; String k = p.substring(0, e); float v = Float.parseFloat(p.substring(e + 1));
            if (k.equals("react")) react = v; else if (k.equals("wobble")) wobble = v; else if (k.equals("eager")) eager = v; else if (k.equals("parry")) parry = v; else if (k.equals("hop")) hop = v;
            else if (k.equals("counter")) counter = v; else if (k.equals("feint")) feint = v; else if (k.equals("low")) low = v; else if (k.equals("run")) run = v; else if (k.equals("punish")) punish = v;
            else if (k.equals("again")) again = v; else if (k.equals("room")) room = v; else if (k.equals("dance")) dance = v; else if (k.equals("learn")) learn = v; else if (k.equals("rush")) rush = v;
            else throw new RuntimeException("No habit called " + k);
        }
        return this;
    }
}
