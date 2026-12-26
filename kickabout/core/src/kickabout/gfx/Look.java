package kickabout.gfx;

import kickabout.U;
import kickabout.data.Club;
import kickabout.data.Gear;
import kickabout.data.PlayerInfo;
import kickabout.sim.Match;
import kickabout.sim.Player;

/** Colours for one figure. */
final class Look {
    static final int[] SKIN = {0xF9D8BC, 0xF0C29E, 0xDDA47C, 0xBB8157, 0x8F5D3D, 0x623E2A};
    static final int[] HAIR = {0x2B2321, 0x4A3022, 0x1C1C22, 0x8A5A34, 0xD9B066, 0xB5532F, 0xC9C4BC};
    static final int[] BOOTS = {0x24262E, 0xF4F4F4, 0xF2643C, 0x3FC1C9, 0xF2D544, 0xB04CC8};
    static final int[] KEEPER = {0xB6E04A, 0xF39A3D, 0x9A66D9, 0x46C3E0, 0xF26FA0, 0x444B5C};

    final float[] slots = new float[Body.SLOTS * 4];
    final float[] number = new float[8];
    int hair, pattern, digits, shirtNumber;
    float[] numberColor = {1, 1, 1};

    private void set(int slot, int rgb) {
        slots[slot * 4] = ((rgb >> 16) & 255) / 255f; slots[slot * 4 + 1] = ((rgb >> 8) & 255) / 255f; slots[slot * 4 + 2] = (rgb & 255) / 255f; slots[slot * 4 + 3] = 1;
    }

    static int keeperColor(Club own, Club other, int avoid) {
        int best = KEEPER[0];
        float bd = -1;
        for (int c : KEEPER) {
            float d = Math.min(U.colorDist(c, own.shirt), U.colorDist(c, other.shirt));
            d = Math.min(d, U.colorDist(c, 0x5FAE49) * 1.1f);
            if (avoid != 0) d = Math.min(d, U.colorDist(c, avoid));
            if (d > bd) { bd = d; best = c; }
        }
        return best;
    }

    void fill(Club c, PlayerInfo p, int keeper) {
        set(Body.SKIN, SKIN[p.skin % SKIN.length]);
        set(Body.HAIR, HAIR[p.hairColor % HAIR.length]);
        Gear bt = Gear.ALL[Gear.BOOTS][c.boots];
        set(Body.BOOTS, c.boots > 0 ? bt.a : BOOTS[p.boots % BOOTS.length]); set(Body.SOLE, c.boots > 0 ? bt.b : 0xFFFFFF);
        set(Body.WHITE, 0xFFFFFF); set(Body.DARK, 0x2A2226);
        hair = p.hair % Body.HAIRS;
        shirtNumber = p.number;
        int body;
        if (keeper != 0) {
            pattern = 0; body = keeper;
            set(Body.SHIRT, keeper); set(Body.SHIRT2, U.mix(keeper, 0, 0.35f)); set(Body.SLEEVE, keeper);
            set(Body.SHORTS, U.mix(keeper, 0x181C28, 0.7f)); set(Body.SOCKS, keeper); set(Body.HANDS, Gear.ALL[Gear.GLOVES][c.gloves].a);
        } else {
            pattern = c.pattern == 5 ? 0 : c.pattern; body = c.pattern == 0 || c.pattern >= 4 && c.pattern <= 6 || c.pattern == 8 ? c.shirt : U.mix(c.shirt, c.shirt2, 0.4f);
            set(Body.SHIRT, c.shirt); set(Body.SHIRT2, c.shirt2); set(Body.SLEEVE, c.pattern == 5 ? c.shirt2 : c.shirt);
            set(Body.SHORTS, c.shorts); set(Body.SOCKS, c.socks); set(Body.HANDS, SKIN[p.skin % SKIN.length]);
        }
        int n = U.luma(body) > 0.58f ? 0x23283A : 0xFFFFFF;
        numberColor[0] = ((n >> 16) & 255) / 255f; numberColor[1] = ((n >> 8) & 255) / 255f; numberColor[2] = (n & 255) / 255f;
    }

    /** Boots or gloves on their own, for the menus. */
    void item(Gear g) {
        java.util.Arrays.fill(slots, 1);
        set(Body.BOOTS, g.a); set(Body.SOLE, g.b); set(Body.WHITE, U.luma(g.a) > 0.8f ? g.b : 0xFFFFFF); set(Body.SOCKS, 0x1B2230);
        set(Body.HANDS, g.a); set(Body.SHORTS, U.mix(g.a, 0x141A2C, 0.62f)); set(Body.SHIRT, g.a); set(Body.SHIRT2, g.b);
        pattern = 0;
    }

    static Look[] forMatch(Match m) {
        Look[] l = new Look[22];
        int k0 = keeperColor(m.teams[0].club, m.teams[1].club, 0), k1 = keeperColor(m.teams[1].club, m.teams[0].club, k0);
        for (int i = 0; i < 22; i++) {
            Player p = m.teams[i / 11].p[i % 11];
            l[i] = new Look();
            l[i].fill(m.teams[i / 11].club, p.info, i % 11 == 0 ? (i == 0 ? k0 : k1) : 0);
        }
        return l;
    }
}
