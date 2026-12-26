package umber.gfx;

/** What the climber wears. */
public final class Outfit {
    public int skin = 0xB9714A, hair = 0x3A1E22, top = 0x1F7F86, legs = 0x2C3358, shoes = 0xE8402E, sole = 0x241A28, bag = 0xF2C230, rope = 0xF0E4C8, ropeMark = 0xD8452E, harness = 0x2A2030;
    /** 0 a knot of hair, 1 woollen hat, 2 straw hat, 3 helmet, 4 headscarf, 5 cap. */
    public int head;
    public int hat = 0xE8402E, hatBand = 0xF4DDA8;
    /** A second colour on the top: 0 none, 1 stripes, 2 yoke. */
    public int pattern;
    public int topMark = 0xF4DDA8;
    /** 0 round, 1 long, 2 rolled basket. */
    public int bagShape;
}
