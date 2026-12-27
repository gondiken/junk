package nose.sim;

/** What is spat. */
public final class Food {
    private Food() { }
    public static final int PIP = 0, TOMATO = 1, NUT = 2, CHILI = 3, GRAPE = 4, PEA = 5, PLUM = 6, POPCORN = 7, COCO = 8, BANANA = 9, SEED = 10, EGG = 11, COUNT = 12;
    public static final String[] SHAPE = {"food-pip", "food-tomato", "food-nut", "chili", "food-grape", "food-pea", "food-plum", "popcorn0", "food-coconut", "food-banana", "food-seed", "food-egg"};
    static final int[] HURT = {1, 2, 3, 2, 2, 1, 2, 1, 4, 2, 1, 2};
    /** How large it looks and is. */
    public static final float[] SIZE = {.10f, .24f, .24f, .30f, .16f, .13f, .23f, .15f, .36f, .32f, .10f, .24f};
    public static boolean hot(int f) { return f == CHILI; }
    /** Only teeth can bite it. */
    public static boolean hard(int f) { return f == NUT || f == COCO; }
    static int letter(char c) { int i = "ptnhgeuocbsw".indexOf(c); return i; }
}
