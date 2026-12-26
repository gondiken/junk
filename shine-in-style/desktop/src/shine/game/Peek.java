package shine.game;

import shine.sim.*;

/** Lets the desktop checks into the game. */
public final class Peek {
    public static Save at(int open, int given) { Save s = Save.read(null); s.open = open; s.taught = 126; s.tales = 1; s.coach = false; int[] first = Story.FIRST; for (int i = 0; i < 5; i++) if (open >= first[i + 1]) s.piece[i] = i < given ? 2 : 1; int n = 0; for (int i = 0; i < 5; i++) if (s.piece[i] == 2 && n < 2) s.with[n++] = i; int fl = 1; int[] at = {14, 19, 29, 35, 41}; for (int i = 0; i < 5; i++) if (open > at[i]) fl |= 1 << i + 1; s.flames = fl; for (int i = 0; i < Math.min(45, open); i++) s.marks[i] = 1 + 2 * (i % 2) + 4 * (i % 3 / 2); for (int i = 0; i < open * 6; i++) if (i % 7 != 3) s.folk.set(i); return s; }
    public static World world(App a) { try { java.lang.reflect.Field f = App.class.getDeclaredField("world"); f.setAccessible(true); return (World) f.get(a); } catch (Exception e) { throw new RuntimeException(e); } }
    public static int card(App a) { try { java.lang.reflect.Field f = App.class.getDeclaredField("card"); f.setAccessible(true); return f.getInt(a); } catch (Exception e) { throw new RuntimeException(e); } }
    public static boolean demo(App a) { try { java.lang.reflect.Field f = App.class.getDeclaredField("demo"); f.setAccessible(true); return f.getBoolean(a); } catch (Exception e) { throw new RuntimeException(e); } }
    public static int page(App a) { return a.page; }
    public static String save(int open, int given) { return at(open, given).write(); }
    /** Everybody home, all rooms done. */
    public static String full(int room, int given) { Save s = at(45, given); s.folk.set(0, 700); return s.write(); }
    public static String mid() { return at(19, 2).write(); }
    public static String end() { return at(44, 5).write(); }
    public static void open(App a, String p) { if (p.equals("home")) return; if (p.startsWith("tale")) { int n = Integer.parseInt(p.substring(4)); try { java.lang.reflect.Method m = App.class.getDeclaredMethod("tale", int.class); m.setAccessible(true); m.invoke(a, n); java.lang.reflect.Field g = App.class.getDeclaredField("endFrom"); g.setAccessible(true); if (n == 5) g.setInt(a, a.save.given()); } catch (Exception e) { throw new RuntimeException(e); } return; } int i = java.util.Arrays.asList("home", "road", "x", "folk", "kit", "lessons").indexOf(p); if (i >= 0) { a.go(i); a.scroll = i == 1 ? -1 : 0; } else a.play(Integer.parseInt(p)); }
    /** Presses the button that leads on, if the page shows one. Keeps the great one's piece or gives it back as told. */
    public static boolean onward(App a, boolean give) {
        int[] want = {App.GO, App.TEACH, App.NEXT, give ? App.GIVE : App.KEEP};
        try {
            java.lang.reflect.Field f = App.class.getDeclaredField("hits"); f.setAccessible(true);
            java.lang.reflect.Method m = App.class.getDeclaredMethod("press", int.class); m.setAccessible(true);
            for (int w : want) for (Object h : (java.util.List<?>) f.get(a)) {
                java.lang.reflect.Field id = h.getClass().getDeclaredField("id"); id.setAccessible(true);
                if (id.getInt(h) == w) { m.invoke(a, w); return true; }
            }
            if (a.page == App.TALE) { java.lang.reflect.Method n = App.class.getDeclaredMethod("nextTale"); n.setAccessible(true); n.invoke(a); return true; }
            if (card(a) == App.FALL) { m.invoke(a, App.AGAIN); return true; }
        } catch (Exception e) { throw new RuntimeException(e); }
        return false;
    }
}
