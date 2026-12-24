package qc.game;

import java.util.Map;
import java.util.TreeMap;
import qc.gfx.Look;
import qc.sim.Stats;

/** Everything that is remembered, stored as plain "key=value" lines on the phone and nowhere else. */
public final class Save {
    private final Map<String, String> m = new TreeMap<String, String>();
    private final Platform os;
    private boolean dirty;

    public Save(Platform os) {
        this.os = os;
        String s = os.load();
        if (s != null) for (String line : s.split("\n")) {
            int i = line.indexOf('=');
            if (i > 0) m.put(line.substring(0, i), line.substring(i + 1).trim());
        }
    }

    public int get(String k, int d) {
        try {
            String s = m.get(k);
            return s == null ? d : Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return d;
        }
    }

    public void put(String k, int v) {
        String s = Integer.toString(v);
        if (!s.equals(m.put(k, s))) dirty = true;
    }

    public void add(String k, int v) {
        put(k, get(k, 0) + v);
    }

    public void max(String k, int v) {
        if (v > get(k, 0)) put(k, v);
    }

    public void clear() {
        m.clear();
        dirty = true;
    }

    /** Writes to storage if anything changed. */
    public void flush() {
        if (!dirty) return;
        dirty = false;
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, String> e : m.entrySet()) b.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        os.save(b.toString());
    }

    // ---- Progress ----------------------------------------------------------------------------------------------

    public boolean beaten(int rival) {
        return get("beat" + rival, 0) > 0;
    }

    public int beatenAt(int venue) {
        int n = 0;
        for (int i = 0; i < 5; i++) if (beaten(venue * 5 + i)) n++;
        return n;
    }

    public int beatenTotal() {
        int n = 0;
        for (int i = 0; i < 40; i++) if (beaten(i)) n++;
        return n;
    }

    /** A venue opens once three opponents at the one before it have been beaten, or when all places are opened in settings. */
    public boolean open(int venue) {
        return venue == 0 || get("openall", 0) == 1 || beatenAt(venue - 1) >= 3;
    }

    public int level(int stat) {
        return get("lv" + stat, 0);
    }

    public static int cost(int level) {
        return level < 5 ? 1 : 2;
    }

    /** How far along an item is, counted the way it is earned. */
    public int progress(Data.Item it) {
        return it.how == Data.PEOPLE ? beatenTotal() : it.how == Data.MATCHES ? get("won", 0) : 0;
    }

    public boolean has(Data.Item it) {
        return it.how == Data.CLUB ? get("cup" + it.wins, 0) > 0 : progress(it) >= it.wins;
    }

    public int pick(String kind, Data.Item[] items) {
        int i = get(kind, 0);
        return i >= 0 && i < items.length && has(items[i]) ? i : 0;
    }

    public Stats stats() {
        Data.Kind k = Data.KINDS[Math.max(0, Math.min(Data.KINDS.length - 1, get("kind", 0)))];
        Stats s = new Stats();
        float[] a = Data.RACKETS[pick("racket", Data.RACKETS)].d, b = Data.STRINGS[pick("string", Data.STRINGS)].d, c = Data.SHOES[pick("shoe", Data.SHOES)].d;
        for (int i = 0; i < Stats.N; i++) s.v[i] = Math.max(.05f, Math.min(1, k.base.v[i] + level(i) * 0.05f + a[i] + b[i] + c[i]));
        return s;
    }

    /** The player's own choice of clothes, without an outfit over it. */
    void plain(Look l) {
        l.shirt = Data.CLOTH[at("shirt", 0, 12)];
        l.trim = Data.CLOTH[at("trim", 7, 12)];
        l.bottom = Data.CLOTH[at("bottom", 2, 12)];
        l.pattern = Look.PLAIN;
    }

    public Look look() {
        Look l = new Look(Data.SKIN[at("skin", 2, 8)], Data.HAIR[at("hair", 1, 10)], at("hairstyle", 7, 8), Data.CLOTH[at("shirt", 0, 12)],
                Data.CLOTH[at("bottom", 2, 12)], Data.CLOTH[at("trim", 7, 12)], get("skirt", 0) == 1, 0.92f + 0.09f * at("build", 1, 3));
        Data.Item r = Data.RACKETS[pick("racket", Data.RACKETS)];
        l.racket = r.color;
        l.racketTip = r.color2;
        l.strings = Data.STRINGS[pick("string", Data.STRINGS)].color;
        int k = pick("kit", Data.KITS);
        if (k > 0) wear(l, Data.KITS[k]);
        l.shoe = Data.SHOES[pick("shoe", Data.SHOES)].color;
        return l;
    }

    static void wear(Look l, Data.Kit k) {
        l.shirt = k.color;
        l.second = k.color2;
        l.bottom = k.bottom;
        l.trim = k.trim;
        l.pattern = k.pattern;
    }

    /** People who have been beaten keep practising: each later meeting is a touch harder, up to a point. */
    public float practised(int rival) {
        return 0.015f * Math.min(6, get("beat" + rival, 0));
    }

    public int at(String k, int d, int n) {
        int v = get(k, d);
        return v < 0 || v >= n ? d : v;
    }

    public int hand() {
        return get("left", 0) == 1 ? -1 : 1;
    }
}
