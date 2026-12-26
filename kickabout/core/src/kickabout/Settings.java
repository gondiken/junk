package kickabout;

/** Preferences. Saved as key=value lines. */
public final class Settings {
    public int level = 1, length = 1, tempo = 1, camera = 1, buttonSize = 1;
    public boolean fouls = true, autoSwitch = true, replays = true, radar = true, haptics = true, leftHanded = false, edgeSprint = false, names = true;
    /** 0..4. */
    public int effects = 3, crowd = 2, music = 2;
    /** The coach: on or off, which lessons have been given (one bit each), and what was advised last. */
    public boolean coach = true;
    public int lessons = 0, tip = -1;
    public int ground = 0, home = 99, away = 3;

    public static final String[] LENGTHS = {"1:30", "2:30", "4:00", "6:00", "10:00"};
    public static final int[] SECONDS = {90, 150, 240, 360, 600};
    public static final String[] TEMPOS = {"Relaxed", "Normal", "Quick"};
    public static final float[] TEMPO = {0.86f, 1f, 1.12f};
    public static final String[] CAMERAS = {"Close", "Normal", "Wide"};
    public static final String[] SIZES = {"Small", "Medium", "Large"};

    private static int b(boolean v) { return v ? 1 : 0; }

    public String save() {
        return "level=" + level + "\nlength=" + length + "\ntempo=" + tempo + "\ncamera=" + camera + "\nbuttons=" + buttonSize + "\nfouls=" + b(fouls)
            + "\nswitch=" + b(autoSwitch) + "\nreplays=" + b(replays) + "\nradar=" + b(radar) + "\nhaptics=" + b(haptics) + "\nleft=" + b(leftHanded)
            + "\nedge=" + b(edgeSprint) + "\nnames=" + b(names) + "\neffects=" + effects + "\ncrowd=" + crowd + "\nmusic=" + music + "\nground=" + ground + "\nhome=" + home
            + "\naway=" + away + "\ncoach=" + b(coach) + "\nlessons=" + lessons + "\ntip=" + tip;
    }

    public void load(String s) {
        if (s == null) return;
        for (String l : s.split("\n")) {
            int e = l.indexOf('=');
            if (e < 0) continue;
            int v;
            try { v = Integer.parseInt(l.substring(e + 1).trim()); } catch (NumberFormatException x) { continue; }
            String k = l.substring(0, e);
            if (k.equals("level")) level = U.clampi(v, 0, 4);
            else if (k.equals("length")) length = U.clampi(v, 0, 4);
            else if (k.equals("tempo")) tempo = U.clampi(v, 0, 2);
            else if (k.equals("camera")) camera = U.clampi(v, 0, 2);
            else if (k.equals("buttons")) buttonSize = U.clampi(v, 0, 2);
            else if (k.equals("fouls")) fouls = v == 1;
            else if (k.equals("switch")) autoSwitch = v == 1;
            else if (k.equals("replays")) replays = v == 1;
            else if (k.equals("radar")) radar = v == 1;
            else if (k.equals("haptics")) haptics = v == 1;
            else if (k.equals("left")) leftHanded = v == 1;
            else if (k.equals("edge")) edgeSprint = v == 1;
            else if (k.equals("names")) names = v == 1;
            else if (k.equals("effects")) effects = U.clampi(v, 0, 4);
            else if (k.equals("crowd")) crowd = U.clampi(v, 0, 4);
            else if (k.equals("music")) music = U.clampi(v, 0, 4);
            else if (k.equals("ground")) ground = U.clampi(v, 0, 5);
            else if (k.equals("home")) home = valid(v, 99);
            else if (k.equals("coach")) coach = v == 1;
            else if (k.equals("lessons")) lessons = v & 127;
            else if (k.equals("tip")) tip = U.clampi(v, -1, 6);
            else if (k.equals("away")) away = valid(v, 3);
        }
    }

    private static int valid(int id, int d) { return id >= 0 && id < 30 || id == 99 || id >= 200 && id < 232 ? id : d; }
}
