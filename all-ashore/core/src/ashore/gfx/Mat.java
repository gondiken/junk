package ashore.gfx;

/** What things are made of: four flat tones each, from deep shadow to flash. Rows below 16 are the parts of a person, looked up through a map. */
public final class Mat {
    private Mat() { }
    public static final int SAND = 16, ROCK = 17, DECK = 18, PLANK = 19, RED = 20, BLACK = 21, CREAM = 22, RUST = 23, ROPE = 24, STEEL = 25, LIT = 26, WEED = 27, CRAB = 28, SHELL = 29, YELLOW = 30, TOOTH = 31, CLOTH = 32, ROOF = 33, BONE = 34, CORAL = 35,
        BRASS = 36, PAINT = 37, BLUE = 38, EEL = 39, OCTO = 40, FEATHER = 41, ANGLER = 42, GLOW = 43, DEEP = 44, LAMP = 45, DARK = 46, STONE = 47, GRASS = 48, WHITE = 49, SAND2 = 50, SAND3 = 51, SAND4 = 52, SAND5 = 53, SAND6 = 54, SAND7 = 55, JELLY = 56, SCAB = 57, URCHIN = 58, SAIL = 59,
        // people
        SKIN1 = 64, SKIN2 = 65, SKIN3 = 66, SKIN4 = 67, EYE = 68, PUPIL = 69, HAIR1 = 70, HAIR2 = 71, HAIR3 = 72, HAIR4 = 73, TEAL = 74, OCHRE = 75, GLOVE = 76, INDIGO = 77, BOOT = 78, BELT = 79, MAROON = 80, OLIVE = 81, NAVY = 82, WOOL = 83, PLUM = 84, SKY = 85, MOSS = 86, TAN = 87, PINK = 88, COAL = 89, GHOST = 90, TURQ = 91, SCARF = 92, BIRD = 93, IRIS = 94, LIP = 95;
    private static final String[] T = new String[128];
    static {
        p(SAND, "1a1636 4a3558 e08a5a ffd9a0"); p(ROCK, "141228 352a4a 8a5a68 f0b080"); p(DECK, "1c1226 4a2c38 b8743c f6c274"); p(PLANK, "150e20 34202e 7e4a30 d08a48"); p(RED, "200c1e 5a1a2c c0402c ff9a52"); p(BLACK, "0c0c1a 1e2038 444a68 9a9ab0");
        p(CREAM, "2a2040 6a5a68 d8b88a fff0c8"); p(RUST, "1c0e1a 4c1f22 a8481f f29a40"); p(ROPE, "2a2030 77604a e6c98c fff6d0"); p(STEEL, "10131f 3a4152 a9b4b8 ffffff"); p(LIT, "ffb020 ffc030 ffe060 fffbd0"); p(WEED, "0f1420 1c3a36 4c7a48 b8cc70");
        p(CRAB, "2a0f38 6a1c58 f0586a ffd09a"); p(SHELL, "2a0f38 5a1a50 d84c60 ff9a6a"); p(YELLOW, "d89010 f0b020 ffd040 ffffe0"); p(TOOTH, "4a2450 a04a60 ffcf9a fff4d8"); p(CLOTH, "2a1a30 6a4a50 d0a070 ffe6b0"); p(ROOF, "1a0a1e 55122a e0402a ff9a50");
        p(BONE, "2c2444 6e6478 dccfae fff8e0"); p(CORAL, "2a0c34 8a1e50 ff6a5a ffc690"); p(BRASS, "2a1420 7a4418 e0a030 fff09a"); p(PAINT, "2a0a1a 8a1424 e8382c ff9a6a"); p(BLUE, "0a1230 1c3468 3c78a8 a8dcd8"); p(EEL, "0c1c30 14505a 3a9a62 dcf47a");
        p(OCTO, "220a30 561246 c8304c ffa070"); p(FEATHER, "2a2c4c 6a6c8c d8d4cc ffffff"); p(ANGLER, "1c1444 4a2c78 9a5a98 ffb8b0"); p(GLOW, "30d8c0 60f0d0 a0ffe0 f0fff0"); p(TURQ, "083048 14707c 38b8b0 b8f8e4"); p(DEEP, "04101e 0a3448 14848c 8ff0dc"); p(LAMP, "ff9a30 ffb840 ffe080 ffffe8"); p(DARK, "070812 0d0f1c 1c1e30 40425a");
        p(STONE, "20203c 4c4a68 a89a94 f4e4c4"); p(GRASS, "122030 245040 7aa040 e8e480"); p(WHITE, "3a3a5c 8a88a4 e8e0d0 ffffff"); p(SAND2, "14183a 3a3a66 b87a78 ffd0a8"); p(SAND3, "101c30 2c4a50 a8a070 f8eca8"); p(SAND4, "0a0c22 1a2244 3c5078 9ab4c8"); p(SAND5, "1c1430 503048 c86a50 ffc488"); p(SAND6, "22203c 565070 b0a0a0 f8ecd8"); p(SAND7, "281a3c 6a3c5c f0a070 fff0b8");
        p(JELLY, "4a1a70 a03a98 ff90b0 ffe8f0"); p(SCAB, "1a1030 402048 905080 f0a8a0"); p(URCHIN, "0c0820 2a1050 6030a0 d090ff"); p(SAIL, "3a3050 8a7888 f0dcb8 ffffff");
        p(LIP, "5a1c40 9a3448 d4685c ffb8a4"); p(IRIS, "0c3c4c 1c7c80 48c4b0 c8fff0"); p(SKIN1, "6a2840 b85a44 e6965a ffdcac"); p(SKIN2, "4a2440 a85a48 e8a068 ffe8c0"); p(SKIN3, "34162c 6c3030 9c5432 e09a58"); p(SKIN4, "46243e 9e5a44 dc9a5c ffe0ae"); p(EYE, "8a7a80 c8b8a8 f6ecd6 ffffff"); p(PUPIL, "0a0814 100c18 1c1420 40303a"); p(HAIR1, "160a1c 3a1622 7c3424 e08a48"); p(HAIR2, "1a0c18 4a1c1c a04a20 f0a040"); p(HAIR3, "2a2a44 6a6a80 c8c0b8 ffffff"); p(HAIR4, "080812 14121e 2a2434 7a6a80");
        p(TEAL, "0b1a2b 12404f 23807c 8fd8bc"); p(OCHRE, "3a1420 8a3413 f0a01c fff0a0"); p(GLOVE, "2a1020 8a3a24 d8803a ffcc88"); p(INDIGO, "0a0f20 1a2340 3d4668 8f93b8"); p(BOOT, "05060f 0f0e1e 2b2240 7a68a0"); p(BIRD, "1c1636 4a3468 9a6a94 f4c8a8"); p(SCARF, "5a1e14 b85a14 f0a01c ffd860"); p(BELT, "1a0c14 4a1f18 b0541e f8b050"); p(MAROON, "1c0a1c 4a1430 98304a f08a7a"); p(OLIVE, "141420 36362c 7a7438 dcd078"); p(NAVY, "080c20 141c40 2c3e78 8aa0d0"); p(WOOL, "2a2438 6c5c62 c8b090 fff0d0"); p(PLUM, "160a28 3a1a50 7a3c88 d898c0"); p(SKY, "142440 2c5478 64a4b8 d8f0e0"); p(MOSS, "0e1c20 1e4438 488058 b8d890"); p(TAN, "24141e 5c3428 b47844 f8cc88"); p(PINK, "300c30 802850 e86a80 ffd0c0"); p(COAL, "08080f 151520 30303e 787890"); p(GHOST, "0c4a58 1a8088 60d8c8 e8fff0");
    }
    private static void p(int i, String s) { T[i] = s; }

    static byte[] table() {
        byte[] o = new byte[128 * 16];
        for (int i = 0; i < 128; i++) { String s = T[i] == null ? T[SAND] : T[i]; for (int k = 0; k < 4; k++) { int c = Integer.parseInt(s.substring(k * 7, k * 7 + 6), 16); o[i * 16 + k * 4] = (byte) (c >> 16); o[i * 16 + k * 4 + 1] = (byte) (c >> 8); o[i * 16 + k * 4 + 2] = (byte) c; o[i * 16 + k * 4 + 3] = -1; } }
        return o;
    }
}
