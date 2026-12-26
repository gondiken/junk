package dive.gfx;

/** The colours of one pot. Greek potters had few: the clay, the black gloss, a purple red and a white. */
public final class Look {
    public static final int CLAY = 0xFFD9682B, BLACK = 0xFF14100F, WHITE = 0xFFF3E3C4, RED = 0xFF9E2A24, CREAM = 0xFFEBDDBE, BROWN = 0xFF7A3216, OCHRE = 0xFFE0A24A;
    public final int ground, skin, hair, line, water, wave, sunk, sunkLine, wall, wallLine, extra, red;

    private Look(int ground, int skin, int hair, int line, int water, int wave, int sunk, int sunkLine, int wall, int wallLine, int extra, int red) {
        this.ground = ground;
        this.skin = skin;
        this.hair = hair;
        this.line = line;
        this.water = water;
        this.wave = wave;
        this.sunk = sunk;
        this.sunkLine = sunkLine;
        this.wall = wall;
        this.wallLine = wallLine;
        this.extra = extra;
        this.red = red;
    }

    /** Black figures on clay; under water the colours change places. */
    public static final Look DAY = new Look(CLAY, BLACK, BLACK, CLAY, BLACK, 0xFFE9CFA4, CLAY, BLACK, BLACK, CLAY, WHITE, RED);
    /** Clay figures on black. */
    public static final Look NIGHT = new Look(BLACK, CLAY, BLACK, BLACK, CLAY, BLACK, BLACK, CLAY, CLAY, BLACK, WHITE, RED);
    /** Coloured drawing on a white ground, as on the oil jars. */
    public static final Look PALE = new Look(CREAM, 0xFF8A3A1C, 0xFF1D1512, CREAM, 0xFF243B45, 0xFFDCD3B4, 0xFFD98A4E, 0xFF243B45, 0xFF1D1512, CREAM, 0xFFC98A2E, RED);
    /** Black figures on the deep coral red some workshops kept secret. */
    public static final Look CORAL = new Look(0xFFB9402A, BLACK, BLACK, 0xFFD98455, BLACK, 0xFFEBC9A0, 0xFFD9683A, BLACK, BLACK, 0xFFC65A38, WHITE, 0xFF7E1A1C);
    /** Gold laid over the black. */
    public static final Look GOLD = new Look(BLACK, 0xFFE3B35C, 0xFF1A1210, 0xFF1A1210, 0xFFCF9A44, 0xFF1A1210, 0xFF1A1210, 0xFFE3B35C, 0xFFEADCBB, 0xFF1A1210, WHITE, 0xFFB03328);
    public static final Look[] ALL = {DAY, NIGHT, PALE, CORAL, GOLD};
    /** The look of each place. */
    public static final Look[] PLACE = {DAY, DAY, PALE, NIGHT, CORAL, DAY, NIGHT, GOLD};
}
