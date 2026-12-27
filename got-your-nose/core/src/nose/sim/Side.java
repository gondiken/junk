package nose.sim;

import java.util.ArrayList;
import java.util.List;
import nose.game.Heads;

/** One of the two faces in a duel, as the rules know it. */
public final class Side {
    public final int id; public final Heads.Head head; public final Part[] worn = new Part[Part.SLOTS];
    /** Where the head rests, how near it is, and how far it leans just now. */
    public final float homeX, homeY, z, size; public float dx, dy;
    /** What it holds in its cheeks, last in first out; and how much of it was loaded for a volley. */
    public final List<int[]> store = new ArrayList<int[]>();
    // seconds that are left of
    public float pursed, pipWait, spitWait, clack, chew, cry, stun, sneeze, burn, guard, gape;
    public int pips = 0, cushion, grapes, landed, caught, lost, won; float mend, radish; /** One bite fills these cheeks. */ boolean small;

    Side(int id, Heads.Head h, float x, float y, float z, float size) { this.id = id; head = h; homeX = x; homeY = y; this.z = z; this.size = size; }
    public void wear(int slot, int kind, int hp) { worn[slot] = new Part(kind, hp); if (kind == Part.GRAPES) grapes = 6; }
    public boolean has(int kind) { for (Part p : worn) if (p != null && p.kind.id == kind) return true; return false; }
    public int count() { int n = 0; for (Part p : worn) if (p != null) n++; return n; }
    /** How many bites fit in: one in the mouth, more in the cheeks. */
    public int room() { if (small) return 1; int n = 1; for (int s = Part.CHEEK_L; s <= Part.CHEEK_R; s++) if (worn[s] != null) n += worn[s].kind.id == Part.PEACH ? 2 : 1; return n; }
    public boolean full() { return store.size() >= room(); }
    public float x() { return homeX + dx; }
    public float y() { return homeY + dy; }

    /** The middle of a part and its reach, on the head, unscaled. */
    public float slotX(int s) { return s == Part.EYE_L ? -head.eyeX : s == Part.EYE_R ? head.eyeX : s == Part.CHEEK_L ? -head.cheekX : s == Part.CHEEK_R ? head.cheekX : 0; }
    public float slotY(int s) { return s == Part.HAIR ? head.hairY + .45f : s == Part.EYE_L || s == Part.EYE_R ? head.eyeY : s == Part.NOSE ? head.noseY : s == Part.TEETH ? head.mouthY : head.cheekY; }
    public float reach(int s) {
        Part p = worn[s]; switch (s) {
            case Part.HAIR: return .72f; case Part.EYE_L: case Part.EYE_R: return head.eyeR * (p != null && p.kind.id == Part.BERRY ? .66f : 1.05f); case Part.NOSE: return p != null && p.kind.id == Part.MUSHROOM ? .42f : .34f; case Part.TEETH: return head.mouthW * .9f; default: return .44f * head.cheekS;
        }
    }
    /** Which part is at a place of the scene; -1 bare skin, -2 beside the head. The mouth counts only while it is open. */
    public int at(float px, float py, boolean open) {
        float a = (px - x()) / size, b = (py - y()) / size; int best = -1; float d = 1; for (int s = 0; s < Part.SLOTS; s++) { if (s == Part.TEETH && !open) continue; if (s != Part.TEETH && worn[s] == null) continue; float u = a - slotX(s), v = b - slotY(s), r = reach(s), e = s == Part.HAIR ? (u * u / 1.4f + v * v) / (r * r) : s == Part.TEETH ? (u * u + v * v * 1.7f) / (r * r) : (u * u + v * v) / (r * r); if (e < d) { d = e; best = s; } }
        if (best < 0) return a * a / 1.6f + (b + .1f) * (b + .1f) / 2.6f < 1 ? -1 : -2; return best;
    }
}
