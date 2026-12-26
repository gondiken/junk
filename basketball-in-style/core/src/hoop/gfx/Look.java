package hoop.gfx;

/** How somebody is dressed and built. Colours are 0xRRGGBB. */
public final class Look {
    public int skin = 0xB4693F, hair = 0x241A22, shirt = 0xE2402F, trim = 0xF6EBD6, shorts = 0x2347A8, stripe = 0xF6EBD6, shoe = 0xF6EBD6, sole = 0x241A22, sock = 0xF6EBD6, band = 0;
    /** 0 short, 1 round and tall, 2 bun, 3 flat top, 4 long tail, 5 none, 6 ridge, 7 locks, 8 bob. */
    public int cut;
    public int beard, number = 7, sleeve = 0, socks = 1;
    /** 0 plain, 1 band across, 2 slanted, 3 leaf, 4 halves, 5 stripes, 6 sun, 7 waves. */
    public int print;
    public float tall = 1, wide = 1;

    public Look() {}

    public Look copy() {
        Look o = new Look();
        o.skin = skin; o.hair = hair; o.shirt = shirt; o.trim = trim; o.shorts = shorts; o.stripe = stripe; o.shoe = shoe; o.sole = sole; o.sock = sock; o.band = band;
        o.cut = cut; o.beard = beard; o.number = number; o.sleeve = sleeve; o.socks = socks; o.print = print; o.tall = tall; o.wide = wide;
        return o;
    }
}
