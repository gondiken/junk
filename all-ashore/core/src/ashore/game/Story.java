package ashore.game;

import ashore.gfx.Paint;
import ashore.sim.Great;
import ashore.sim.Levels;
import java.util.ArrayList;
import java.util.List;

/** The story between the stretches: short scenes on the same ships, with few words. What was done decides what is shown. */
public final class Story {
    /** Somebody in a scene. Places are measured from the middle of the first deck. */
    public static final class Act { public String who, clip = ""; public float x, z, y = Float.NaN, turn, x2 = Float.NaN, z2, speed = 1.4f, fear, joy, sad, anger, late; public int hold = -1; public boolean ghost;
        Act to(float a, float b, float v) { x2 = a; z2 = b; speed = v; return this; } Act fear(float f) { fear = f; return this; } Act joy(float f) { joy = f; return this; } Act sad(float f) { sad = f; return this; } Act angry(float f) { anger = f; return this; } Act hold(int n) { hold = n; return this; } Act at(float h) { y = h; return this; } Act late(float s) { late = s; return this; } Act ghost() { ghost = true; return this; } }
    public static final int DRY = 0, SIGNS = 1, WAVE = 2, HIGH = 3, SPLASH = 1, ROPE = 2, GONE = 3, EYE = 4, HOOK = 5, FIRE = 6, GLOW = 7, LINK = 8, CHAIN = 9;
   
    /** One picture that moves: where the eye goes from and to, who is there, and what is said. */
    public static final class Shot { public int stage, duo, tide, fx, great, mode, act; public float secs = 3.5f, level = -3, fov = .7f, roll; public float[] a = {0, 6, -6, 0, 5, 6}, b = a, p; public String who = "", words = "", face; /** A question to answer: which one, what can be said, and what follows. */ public int ask = -1; public String yes, no; public List<Shot> ifYes, ifNo; public float side, d0, d1, down, headY = Float.NaN; public Paint.Look look; /** Great sights: what, x, y, z, turn, size; and how far away the stretch itself stops. */ public final List<Object[]> sights = new ArrayList<Object[]>(); public float until = 1e9f; public final List<Act> acts = new ArrayList<Act>(); /** Great creatures that only visit this picture: which, x, y, z, turn. */ public final List<float[]> guests = new ArrayList<float[]>();
        Shot see(float... v) { a = v; b = v; return this; } Shot to(float... v) { b = v; return this; } Shot say(String w, String t) { who = w; words = t; return this; } Shot duo(int d) { duo = d; return this; } Shot tide(int t) { tide = t; return this; } Shot sea(float l) { tide = HIGH; level = l; return this; } Shot fx(int k, float... at) { fx = k; p = at; return this; } Shot secs(float s) { secs = s; return this; } Shot look(Paint.Look l) { look = l; return this; } Shot wide(float f) { fov = f; return this; } Shot sight(String n, float... at) { sights.add(new Object[]{n, at}); return this; } Shot guest(int kind, float x, float y, float z, float turn) { guests.add(new float[]{kind, x, y, z, turn}); return this; } Shot until(float z) { until = z; return this; } Shot roll(float r) { roll = r; return this; } Shot great(int m, float x) { great = 1; mode = m; act = (int) x; return this; }
        Act who(String w, float x, float z, float turn, String clip) { Act q = new Act(); q.who = w; q.x = x; q.z = z; q.turn = (float) Math.toRadians(turn); q.clip = clip; acts.add(q); return q; } }

    private final List<Shot> out = new ArrayList<Shot>(); private int stage; private Paint.Look look;
    private Shot shot() { Shot s = new Shot(); s.stage = stage; s.look = look; out.add(s); return s; }
    private void on(int n) { stage = n; look = null; }
    /** Close to one face, moving slowly closer still. */
    private Act face(String key, String name, String words) { return face(key, name, words, (out.size() % 2 == 0 ? 1 : -1) * (24 + out.size() % 3 * 9)); }
    private Act face(String key, String name, String words, float side) { Shot s = shot().say(name, words).secs(2.6f); s.face = key; s.side = (float) Math.toRadians(side); s.d0 = .56f; s.d1 = .46f; return s.who(key, 0, 1.1f, 188, ""); }
    /** One speaks and one listens with their back to us. */
    private Act to(String key, String name, String words, String other) { float q = out.size() % 2 == 0 ? 1 : -1; Shot s = shot().say(name, words).secs(2.8f); s.face = key; s.side = -.34f * q; s.d0 = 1.3f; s.d1 = 1.12f; s.down = .1f; s.who(other, .46f * q, .22f, 20 * q, ""); return s.who(key, 0, 1.3f, 180 + 6 * q, "talk"); }
    /** Somebody holds something and looks at it. */
    private Act held(String key, String name, String words, int thing) { Act a = face(key, name, words); Shot s = last(); s.d0 = thing >= 7 ? 1.02f : 1.08f; s.d1 = s.d0 - .14f; s.down = thing >= 7 ? .15f : .24f; a.clip = "look"; return a.hold(thing); }
    /** Nell is asked, and the player answers. What is told between here and {@link #or} follows the truth, the rest until {@link #end} follows silence. */
    private List<Shot> kept; private Shot asked;
    private void ask(int n, String yes, String no) { face("nell", "", "").fear(.8f).sad(.4f); asked = last(); asked.ask = n; asked.yes = yes; asked.no = no; kept = new ArrayList<Shot>(out); out.clear(); }
    private void or() { asked.ifYes = new ArrayList<Shot>(out); out.clear(); }
    private void end() { asked.ifNo = new ArrayList<Shot>(out); out.clear(); out.addAll(kept); kept = null; }
    private Shot last() { return out.get(out.size() - 1); }
    /** Several people on a deck round whoever speaks. */
    private Act round(String key, String name, String words, String clip) { Shot s = shot().see(-2.4f, 5.6f + lift(), -3.4f, .25f, 4.75f + lift(), .5f).to(-1.9f, 5.5f + lift(), -2.9f, .25f, 4.75f + lift(), .5f).secs(3).say(name, words); if (!key.equals("nell")) s.who("nell", -.75f, -.1f, 50, ""); crowd(s, .5f, 2.2f, 185, 6, "", .2f); return s.who(key, .75f, .35f, 215, clip); }
    private float lift() { return stage == 0 ? .7f : stage == 53 ? 2.4f : 0; }
    /** Something under the sand that listens. */
    private Shot eye(String words) { return shot().see(0, 13, 2, 0, 0, 13).fx(EYE, 0, .1f, 13).secs(3).say("", words); }
    private static final String[] ONES = {"", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"}, TENS = {"", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"};
    /** A number as the captain says it. */
    static String number(int n) { String q = n >= 200 ? ONES[n / 100] + " hundred" : n >= 100 ? "a hundred" : ""; int r = n % 100; if (r > 0) q += (n >= 100 ? " and " : "") + (r < 20 ? ONES[r] : TENS[r / 10] + (r % 10 > 0 ? "-" + ONES[r % 10] : "")); return q.isEmpty() ? "Nobody" : q.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + q.substring(1); }
    /** Some of those who follow, standing about. */
    private static void crowd(Shot s, float x, float z, float turn, int n, String clip, float fear) { for (int i = 0; i < n; i++) s.who("p" + (i * 3 + 1), x + (i % 3 - 1) * 1.05f + .2f * (i / 3 % 2), z - (i / 3) * .9f, turn + (i * 37 % 40 - 20), i % 3 == 1 ? "" : clip).fear(fear); }

    private static final String NELL = "Nell", BO = "Bo", COOK = "Cook", CAP = "Captain", WARD = "Warden";
    public static final String[] NAME = {"", "Net mender", "Stoker", "Diver", "Bell girl", "Fiddler", "Sailmaker", "Keeper"}, KEY = {"", "netwife", "stoker", "diver", "bellgirl", "fiddler", "sailmaker", "keeper"};
    public static final String[] GIFT = {"", "Your rope reaches further.", "You can drag heavy crates on dry sand.", "You can hold your breath twice as long.", "You see the water coming sooner.", "Creatures move more slowly while the fiddle plays.", "Hold a direction in the air, and you glide.", "One more heart."};
    public static final String[] TORN = {"", "The claw: your hook now breaks boards.", "The spark: what you hook, strikes all around it.", "The ink: when you are hurt, you are hidden for a while.", "The light: jaws in the dark notice you later.", "The feather: you jump further and fall softly.", ""};
    public static final String[] FREED = {"", "Crabs leave your people alone now.", "Eels take their time now.", "An arm catches you once on every stretch.", "A light shows you the water sooner.", "The bird fetches you out of the water, once on every stretch.", ""};
    public static final String[] BEAST = {"", "The house that walks", "The eel in the boiler", "The one with eight arms", "The light below", "The old bird", "The sea"};
    public static final String[] LAND = {"The ferry", "The fishing boats", "The steamer", "The lightship", "The trench", "The wall", "The harbour"};

    private static Paint.Look night() { Paint.Look l = new Paint.Look(); l.sky(.4f, .5f, .15f, .8f, 0xf8f4d0, 0x5a86b4, 0x2c4f8a, 0x1c3068, 0x121a48, 0x0a0e2c).sun(-2.3f, .7f, .85f).air(0x1a2a58, .012f).bed(ashore.gfx.Mat.SAND4, 1, .2f, 0); return l; }

    /** What is told before a stretch is played for the first time. */
    public static List<Shot> before(int n, Save v) { Story s = new Story(); s.pre(n, v); return s.out; }
    /** What is told after a stretch. */
    public static List<Shot> after(int n, Save v) { Story s = new Story(); s.post(n, v); return s.out; }

    private void pre(int n, Save v) {
        Shot s; on(n); int all = v.people(Levels.land(n));
        switch (n) {
            case 0: {
                look = night(); s = shot().see(14, 11f, 15.5f, -2.6f, 4.0f, -3).to(11.2f, 9.6f, 12.4f, -3.1f, 4.2f, -3).sight("night sea", 0, 2.9f, 0, 0, 1).sight("ferry top", .4f, 4, -3.2f, 0, 1).secs(4.4f).say("", "The night ferry. The sea lies flat and still, as it has for sixty years."); s.who("nell", -3.9f, .7f, -90, "idle1"); s.who("bo", -4.2f, -.4f, -80, "").joy(1); crowd(s, 1.6f, .6f, 200, 5, "", 0);
                s = shot().see(-8.4f, 5.7f, 1.9f, -4.1f, 5.25f, 0).to(-7.4f, 5.7f, 1.4f, -4.1f, 5.25f, 0).sight("night sea", 0, 2.9f, 0, 0, 1).secs(3).say(BO, "What do you catch down there, Nell?"); s.who("bo", -4.3f, -.4f, -60, "").joy(1); s.who("nell", -4, .6f, -110, "").joy(.6f);
                face("nell", NELL, "Old iron. Fourpence a pound. Once I got half a stove.").joy(.8f); last().sight("night sea", 0, 2.9f, 0, 0, 1);
                s = shot().see(-1.6f, 6.6f, 2.6f, -5.4f, 4.9f, -.2f).to(-2, 6.4f, 2.2f, -6, 4.7f, -.4f).sight("night sea", 0, 2.9f, 0, 0, 1).fx(ROPE, -11, 2.5f, -.8f).secs(2.6f).say(NELL, "Got one! Oh, that's a big one."); s.who("nell", -4.2f, .2f, -90, "pull").joy(.4f);
                s = shot().see(-3, 3.4f, 7, .3f, 3.2f, 20).to(-2.4f, 3.2f, 8.4f, .3f, 3.2f, 20).until(-50).fx(LINK, .9f, 3.6f, 20, .35f, .1f, 25).secs(3.4f).say("", "She pulled. Far below, something snapped.");
                s = shot().see(-9, 12, -8, -12, 2.6f, 5).to(-9, 9, -6, -12, 2.6f, 5).sight("night sea", 0, 2.9f, 0, 0, 1).fx(EYE, -12, 2.7f, 5).secs(3.2f).say("", "And something opened its eye.");
                s = shot().see(-9.6f, 4.9f, 3.6f, -4.4f, 5.2f, .2f).to(-9.2f, 4.5f, 3.2f, -4.4f, 5.4f, .2f).sight("night sea", 0, 3.5f, 0, 0, 1).roll(.4f).fx(SPLASH, -6.6f, 3f, -.5f).secs(2.6f).duo(1).say("", "The whole sea jumped."); s.who("nell", -4.2f, .3f, -100, "").fear(1); s.who("bo", -4.0f, -.5f, -80, "").fear(1);
                look = null; s = shot().see(-8.4f, 6.2f, -4.6f, -.6f, 5, 2.6f).to(-14, 9, -11, 0, 4.4f, 5).secs(4.4f).say("", "And in the morning there was no sea."); s.who("nell", -3.6f, .4f, -20, "").fear(.6f); crowd(s, 1.8f, 1.4f, 10, 6, "point", .5f);
                s = shot().see(-5, 1.6f, 13.6f, .2f, 1.3f, 9.6f).to(-4.2f, 1.5f, 15.2f, .6f, 1.3f, 11.6f).secs(3.2f).say(COOK, "Sand! We can walk home!"); s.who("cook", -.8f, 7.6f, 0, "").to(-.6f, 13, 1.6f).joy(1); s.who("p7", .9f, 7.2f, 0, "").to(1, 12.2f, 1.5f).joy(1); s.who("p8", 2.1f, 7.6f, 10, "").to(2.6f, 12, 1.4f).joy(1);
                s = shot().see(2.6f, 6.2f, -1.4f, .2f, 5, 7).tide(SIGNS).secs(3.6f).say(CAP, "Back! Up here! Run!"); s.who("captain", 1.3f, 2.4f, 5, "wave").fear(.6f); s.who("nell", -.6f, 2.5f, 0, "").fear(1); s.who("cook", -.3f, 14, 180, "").to(0, 7, 4.6f).fear(1); s.who("p7", 1.3f, 13, 180, "").to(1, 6.6f, 4.4f).fear(1);
                s = shot().see(1.5f, 5.0f, -4.6f, -.2f, 6.9f, 9).to(1.3f, 5.0f, -4.2f, -.2f, 7.4f, 9).until(8).tide(WAVE).secs(4.4f).say("", "The water came back, as high as a house. Then it was gone again."); s.who("captain", 1.3f, 1.4f, 5, "").fear(1); s.who("nell", -.6f, 1.6f, 0, "").fear(1); crowd(s, -2.6f, 1.6f, 20, 5, "", 1);
                face("captain", CAP, "On the sand, nobody lives through that. Up on a ship, we do.").sad(.3f);
                s = shot().see(-1.8f, 6.4f, -2.2f, .5f, 5.5f, 5).to(-1.6f, 6.4f, -1.8f, .8f, 5.6f, 5).secs(5).say(CAP, "That night threw us far out. Land is weeks away, up there. We go from ship to ship, all of us."); s.who("captain", .9f, 1.9f, 0, "point"); s.who("nell", -.3f, 1.7f, 0, "");
                to("captain", CAP, "Did anybody see anything, that night? Nell? You were on deck.", "nell");
                face("nell", NELL, "No, Captain. Nothing.", 26).fear(.8f).sad(.4f);
                face("bo", "", "", -20).sad(.3f); last().secs(1.6f);
                Act a = face("nell", NELL, "But I still have a hook. I'll go first, and get everybody to land. I promise.", 30); a.anger = .4f; last().fx(HOOK).secs(4); last().d0 = 1.5f; last().d1 = 1.25f; last().down = .16f; break; }
            case 3: round("captain", CAP, "Thirty-six. And you, that's thirty-seven. I count every night, so that nobody gets forgotten.", "talk");
                to("cook", COOK, "Seas don't just leave. Somebody must have done something.", "captain").angry(.7f);
                face("nell", "", "").fear(.7f); last().secs(1.8f); break;
            case 6: round("captain", CAP, "Go ahead of us, Nell. When you ring the bell, we run.", "talk");
                s = shot().see(3, 8, -6.5f, 0, 2, 14).to(2.4f, 7.6f, -5.5f, 0, 2, 16).secs(4).say(CAP, "Only when the sand is dry. And keep the crabs off us."); s.who("nell", -.4f, 2.2f, 0, "");
                face("cook", COOK, "I don't run. I'm a cook. I have a pot.").sad(.3f); break;
            case 7: s = shot().see(-4.6f, 6.4f, -4.6f, 1.7f, 4.6f, 7).to(-3.6f, 6, -3.6f, 1.7f, 4.6f, 8).secs(4.4f).say("", "Eleven days later. The fishing boats."); s.who("nell", -1.1f, 1.9f, 10, ""); crowd(s, .9f, 1.2f, 0, 5, "", 0);
                held("nell", NELL, "A compass. Somebody put it next to my pillow, while the water was in.", 0);
                to("captain", CAP, "That is mine. It went down with my old ship, twenty years ago.", "nell").fear(.5f);
                face("captain", CAP, "The sea never puts things down, child. It drops them.").sad(.3f);
                face("bo", BO, "Maybe it's learning.").joy(.5f); break;
            case 12: round("bo", BO, "My gran says the water used to come and go. Twice a day, all by itself!", "talk").joy(.7f);
                to("captain", CAP, "Grans say all sorts of things. The sea stands still, Bo. It always has.", "bo").joy(.4f); break;
            case 14: s = shot().see(6.4f, 5.0f, 2.4f, .3f, 2.6f, 17).to(5.2f, 4.4f, 4.4f, .3f, 2.7f, 17).great(Great.WAIT, 0).secs(4).say("", "At sunset, a house walked over the sand.");
                s = shot().see(1.6f, 4.0f, 7.0f, 0, 3.2f, 16).to(.6f, 3.8f, 8.6f, 0, 3.3f, 16).great(Great.WAIT, 0).secs(3.6f).say(CAP, "Look, iron links, grown into its shell! Who chains up a crab that size?");
                face("nell", NELL, "When it's stuck I can tear at its soft spot. Or stand at a post and pull those links off.").angry(.5f); last().fx(HOOK).secs(4.4f); last().d0 = 1.5f; last().d1 = 1.25f; last().down = .16f; break;
            case 15: s = shot().see(-3.0f, 5.6f, -5.4f, 1.2f, 6.4f, 7).to(-2.4f, 5.4f, -4.4f, 1.2f, 6.6f, 8).until(9).sight("steamer", 2.0f, 5.2f, 38, 1.95f, .82f).secs(4.6f).say("", "The steamer Halcyon. Her back is broken, and the only way is through her."); s.who("nell", -1.1f, 1.9f, 10, ""); crowd(s, .9f, 1.2f, 0, 5, "", .2f);
                held("nell", NELL, "A mouth organ this time. Next to my pillow again.", 1).fear(.3f);
                held("bo", BO, "Can I have it? I can play one song. Nearly.", 1).joy(1);
                face("cook", COOK, "Give it back to the sea. Please.").sad(.7f);
                eye("Far below, something listened to every wrong note."); break;
            case 18: on(15); s = shot().see(-4, 7.0f, -3.4f, 1.6f, 3.4f, 6).to(-3.4f, 6.8f, -2.6f, 2.0f, 3.2f, 7).fx(CHAIN, 3.4f, .5f, 13.5f, -.2f, 0, 1.7f).secs(4).say(BO, "That chain again! It lies beside us all the way. Where does it go?"); s.who("nell", -.6f, 1.6f, 40, ""); s.who("bo", .5f, 1.9f, 40, "point").joy(.5f); s.who("captain", -1.8f, .8f, 40, ""); on(18);
                to("captain", CAP, "Up. The same way we do.", "bo"); face("nell", NELL, "Each link is as big as a house. What was that for?").fear(.4f); break;
            case 22: s = shot().see(5, 4, 5, 0, 2, 17).to(3, 3.4f, 7, 0, 2, 17).great(Great.TELL, 0).secs(3.6f).say("", "The boiler was cold. What lived in it was not.");
                face("nell", NELL, v.great[1] == 2 ? "It has links on it too. I know what to do about those." : "Tear, or pull the links off. I have to choose again.").angry(.5f); break;
            case 23: s = shot().see(-3.0f, 5.6f, -5.4f, 1.0f, 6.6f, 7).to(-2.4f, 5.4f, -4.4f, 1.0f, 6.8f, 8).until(9).sight("lightship", 1.6f, .2f, 27, 2.5f, 1.05f).secs(4.8f).say("", "Five weeks. A field of bones, and a lightship in the mist."); s.who("nell", -1.1f, 1.9f, 10, ""); crowd(s, .9f, 1.2f, 0, 5, "", .2f);
                held("nell", NELL, "A key. What door is that big?", 2).fear(.3f);
                to("captain", CAP, "That little crown is our harbour's mark. Somebody there threw this into the sea.", "nell");
                face("bo", BO, "Then they never wanted anybody to open it.").fear(.4f); break;
            case 26: round("captain", CAP, "Three times the water came today. And every time, Nell was out in front.", "talk");
                face("nell", "", "").fear(.8f); last().secs(1.6f); break;
            case 30: s = shot().see(-4.6f, 6.6f, 3.4f, .5f, 6.0f, 17).to(-3.4f, 6.2f, 4.6f, .5f, 6.4f, 17).until(1).great(Great.WAIT, 0).sight("lightship", 1.2f, -.8f, 21.5f, 1.2f, .82f).secs(4).say("", "It had wrapped itself round the lightship, because the lamp was warm.");
                face("nell", NELL, "We need that lamp. After this it gets dark."); break;
            case 31: on(28); s = shot().see(1.6f, 1.1f, 7.4f, -.1f, 5.0f, 2.6f).to(2.0f, .7f, 9.2f, -.1f, 4.7f, 2.6f).secs(4.6f).say(CAP, "The trench. Going round it takes ten weeks. We have bread for two."); s.who("captain", 1, 2.5f, 10, "point"); s.who("nell", -.2f, 2.6f, 0, ""); s.who("bo", -1.1f, 2.6f, 0, "").fear(.7f); s.who("cook", 2, 2.3f, 0, "").fear(1); crowd(s, -2.6f, 2.2f, 0, 5, "", .5f); on(31);
                face("nell", NELL, "Then down.").angry(.4f); face("cook", COOK, "I was afraid she'd say that.").fear(.7f); break;
            case 34: to("cook", COOK, "You fish for old iron, don't you? What did you pull up, that night?", "nell").angry(.8f);
                ask(2, "\"A chain. I broke it.\"", "\"Nothing. A stove.\"");
                face("nell", NELL, "A chain. I pulled for fourpence a pound, and it broke. Then the sea was gone.").sad(.8f).fear(.4f); last().secs(4.6f); face("captain", "", "").sad(1); last().secs(2);
                face("cook", COOK, "I wanted it to be somebody. I didn't want it to be you.").sad(1); face("bo", "", "").joy(.5f); last().secs(1.8f); or();
                face("nell", NELL, "Nothing. A stove.").fear(1).sad(.4f); face("bo", "", "").sad(.7f); last().secs(1.8f); end(); break;
            case 35: { boolean open = v.told[2] == 1, diver = v.has(Levels.DIVER) && v.told[0] == 1, bell = v.has(Levels.BELLGIRL) && v.told[1] == 1;
                s = shot().see(-3.8f, 5.6f, 4.6f, .4f, 4.7f, 0).secs(4).say(COOK, open ? "It comes wherever she goes. Even down here! What do we do now?" : "Even down here! The water comes wherever she goes!"); s.who("nell", -1.2f, 1.4f, 160, "").sad(.7f); s.who("cook", .5f, .4f, -40, open ? "talk" : "point").angry(open ? 0 : 1).fear(open ? .8f : 0); crowd(s, 1.6f, -.6f, -30, 6, "talk", .4f);
                if (open) {
                    face("nell", NELL, "It follows me. So I'll go the other way, and it won't find you.").sad(.5f).angry(.4f); last().secs(4);
                    to("captain", CAP, "Nobody voted for that. But take everything we can give you.", "nell").sad(.8f);
                    s = shot().see(-.6f, 6.4f, -4.5f, 0, 4, 9).to(-.6f, 7.4f, -6, 0, 4, 9).secs(4.6f).say("", "So she went on alone, and everybody waved until they could not see her."); s.who("nell", 0, 0, 0, "").to(0, 2.6f, 1.1f); s.who("bo", -1.3f, -.6f, 10, "wave").sad(.4f); s.who("captain", 1.4f, -.8f, 0, "wave").sad(.4f); break;
                }
                to("captain", CAP, "They have voted, Nell. You go one way. We go the other.", "nell").sad(1);
                if (diver) face("diver", "Diver", "Not me. You told me the truth. Take my air bag.").joy(.3f);
                if (bell) face("bellgirl", "Bell girl", "I know why it follows you, and I voted for you. I'll ring when it comes.").joy(.3f);
                if (!diver && !bell) face("bo", BO, "I didn't vote for that!").angry(.8f).sad(.5f);
                s = shot().see(-.6f, 6.4f, -4.5f, 0, 4, 9).to(-.6f, 7.4f, -6, 0, 4, 9).secs(4.6f).say("", diver || bell ? "So she went on alone. Only those who knew the truth had helped her." : "So she went on alone, with nobody's help but her own."); s.who("nell", 0, 0, 0, "").to(0, 2.6f, 1.1f).sad(1); break; }
            case 36: s = shot().see(-5.5f, 6, -6, 1.5f, 5.2f, 6).to(-4, 5.4f, -5, 1.5f, 5.4f, 6).fx(LINK, 3.6f, 2.6f, 7.5f, .5f, 0, 26).secs(4.4f).say("", "At the bottom of everything lay the end of the chain."); s.who("nell", -.2f, 1.6f, 30, "").fear(.5f);
                s = shot().see(-2.4f, 5.6f, -2.6f, .7f, 4.7f, 4.4f).to(-1.9f, 5.6f, -2.0f, .8f, 4.8f, 4.4f).fx(LINK, 1.6f, 3.4f, 6.4f, .15f, 0, 21).secs(4).say(NELL, "One link is broken. And that scratch on it is from my hook."); s.who("nell", .0f, 1.9f, 25, "look").fear(.9f);
                face("nell", NELL, "So this is what held it. And I let it out.").fear(1).sad(.5f); last().secs(4);
                eye(""); break;
            case 37: s = shot().see(4, 9, -7, 0, 1, 14).to(3, 7, -5, 0, 2, 14).secs(4).fx(GLOW, 1, 3.2f, 16, 8, 6.4f, 25, -7, 5, 30).say("Voices", "Which light is ours? Where is the way?");
                face("nell", NELL, "They followed the wrong lights. They'll be eaten.").fear(.7f);
                to("captain", CAP, "You came back for us. After that.", "nell").sad(1); break;
            case 38: s = shot().see(2, 4.6f, 3, 0, 2.2f, 12).to(1, 3, 6, 0, 2, 14).fx(GLOW, 0, 4, 15).secs(4.4f).say(CAP, "Nell! There you are! And you, child, and you! Come here!"); s.who("captain", 0, 13.6f, 180, "wave").at(0).ghost();
                s = shot().see(0, 2.4f, 8.6f, 0, 2.6f, 17).to(0, 2.4f, 9.6f, 0, 3, 17).great(Great.STRIKE, 0).duo(1).secs(2.6f).say("", "It was not the captain."); break;
            case 39: s = shot().see(-3.6f, 6.6f, -9, 1.8f, 6, 12).to(-3.4f, 6.4f, -9, 2.4f, 13, 19).secs(4.6f).say("", "And then they were through, and it was day. And there was the wall."); s.who("nell", -1.2f, 1.9f, 0, ""); crowd(s, .8f, 1.2f, 0, 6, "point", 0);
                on(40); face("bo", BO, "Is that grass? Up there?").joy(1); face("cook", COOK, "Grass! I could kiss it. I could cook it!").joy(1); break;
            case 40: held("nell", NELL, "My other hook. The one I lost that night.", 3).fear(.6f); face("bo", BO, "It cleaned it!").joy(.8f);
                face("nell", NELL, "So it knows. It knows it was me, and it isn't even angry.").sad(.7f); break;
            case 42: s = shot().see(-2.6f, 5.6f, 4.4f, .2f, 4.8f, .8f).secs(3.6f).say(COOK, "Here. Soup. I am no good at being sorry, so I made soup."); s.who("cook", .7f, .9f, -50, "look").hold(6).sad(.5f); s.who("nell", -.5f, 1, 60, "");
                face("cook", COOK, "I've cooked for thirty years. I have hurt more people than you.").joy(.5f); face("nell", "", "").joy(1); last().secs(1.8f); break;
            case 44: { boolean f = v.has(Levels.FIDDLER); on(40); look = night();
                s = shot().see(-4.4f, 6, 3.4f, 0, 4.4f, .4f).to(-3.6f, 5.6f, 3.2f, 0, 4.4f, .4f).fx(FIRE, 0, 3.75f, .6f).secs(4.4f).say("", f ? "On the ledge that night the fiddler played, and Bo nearly kept up." : "On the ledge that night they made a fire of deck chairs, and Bo played."); s.who("nell", -1.1f, .9f, 90, "sit"); s.who("captain", 1.2f, .7f, -90, "sit"); if (f) s.who("fiddler", .3f, -.8f, 0, "fiddle").joy(.6f); s.who("bo", -.5f, -.5f, 20, "play").hold(1).joy(1); crowd(s, 1.6f, -1.1f, -20, 5, "sit", 0);
                face("captain", CAP, "Bo's gran is right, Nell. The sea did come and go. I was a harbour child, I saw it.").sad(.5f); last().secs(4.4f);
                face("captain", CAP, "Then it stopped, and nobody asked why. The fish were good. So I said nothing either.").sad(.8f);
                s = shot().see(2.2f, 5.6f, 3.6f, .2f, 4.5f, .5f).fx(FIRE, 0, 3.75f, .6f).secs(3.6f).say(CAP, number(all) + "."); s.who("captain", 1.2f, .5f, -60, "sit").joy(.2f); s.who("nell", -.9f, .7f, 60, "sit").sad(.4f);
                face("captain", CAP, "And you.").joy(.8f); face("nell", "", "").joy(.9f).sad(.5f); last().secs(2.2f);
                s = shot().see(0, 12, 3, 0, 0, 12).fx(EYE, 0, -4, 13).secs(3).say("", "Far below, something listened."); break; }
            case 46: s = shot().see(-5, 4, 4, 0, 5, 17).to(-3, 3, 6, 0, 5, 17).great(Great.WAIT, 0).secs(4).say("", "The top belonged to an old bird. The chain had gone right through its nest.");
                face("nell", NELL, v.freed() >= 3 ? "Hold still. I've done this before." : "One more. Then the harbour.").angry(.3f); break;
            case 47: s = shot().see(-2.8f, 5.6f, -5.6f, .6f, 8.2f, 9).to(-2.2f, 5.4f, -4.6f, .6f, 8.8f, 9).until(9).sight("harbour", .8f, 0, 36, 0, 1).secs(4.8f).say("", "The harbour. Smoke, roofs, washing on a line."); s.who("nell", -.9f, 2, 0, ""); crowd(s, 1.2f, 1.2f, 0, 6, "cheer", 0);
                face("bo", BO, "The chain goes in there. Right under the houses.").fear(.4f); face("captain", CAP, "And why is the gate shut?").fear(.3f); break;
            case 48: s = shot().see(-3.0f, 3.4f, 6.4f, .1f, 8.0f, 20).to(-2.4f, 3.2f, 8.2f, .1f, 8.4f, 20).wide(.46f).until(5).sight("gate", 0, 0, 20, 0, 1).secs(4.4f).say("", "The gate stayed shut. Up on the wall stood the warden of the harbour."); s.who("warden", .1f, 19.2f, 180, "point").at(8.85f).angry(1); s.who("p4", 2.0f, 19.4f, 180, "").at(8.85f); s.who("p1", -1.7f, 19.4f, 180, "").at(8.85f);
                face("warden", WARD, "That is far enough! The water follows the girl. We have watched it.").angry(.8f); last().down = -.05f;
                face("warden", WARD, "Thousands of people live from a quiet sea. Give me the girl. It will come for her, and we chain it again.").angry(.3f); last().secs(5);
                face("warden", WARD, "Then you may all come in. It is only one girl.").joy(.2f);
                face("captain", CAP, "I count everybody, sir. And her.").angry(1);
                face("nell", NELL, "Then I'll open that gate from inside.").angry(.6f); break;
            case 51: round("nell", NELL, "It comes to me. So I'll run along the quay, alone, while you get everybody ready.", "talk"); face("captain", CAP, "I can't forbid it. I would like to, very much.").sad(.8f); break;
            case 52: round("captain", CAP, "The gate is open! In front with you, Nell. It runs after you, so we run after it.", "talk").joy(.6f); face("cook", COOK, "All right. I run. But the pot comes too.").joy(.6f); break;
            case 53: s = shot().see(-3.4f, 8.2f, 3.4f, .2f, 7.2f, -2.4f).secs(3.6f).say(CAP, "We are all on land! Come, child! Quick!"); s.who("captain", 1.1f, -4.6f, 0, "wave").joy(.6f); s.who("nell", -.1f, -1.2f, 170, ""); crowd(s, 2.6f, -5, 0, 6, "wave", .3f);
                face("nell", NELL, "No. I have run away from it for long enough.").sad(.3f);
                s = shot().see(-2.6f, 7.6f, -3.6f, .2f, 8.6f, 13).to(-2, 7.4f, -2.8f, .2f, 9.4f, 13).great(Great.WAIT, 0).duo(1).secs(4).say("", "And the sea stood up."); s.who("nell", -.9f, .4f, 8, "").fear(.6f);
                face("warden", WARD, "The collar is still on it! Pull the chain tight, girl, and we have our quiet sea back!").angry(.7f); last().secs(4.4f);
                face("bo", BO, "Or the key, Nell! You have the key!").fear(.6f);
                s = shot().see(1.7f, 7.7f, -3.4f, 0, 8.6f, 13).great(Great.WAIT, 0).secs(5).say(NELL, "Pull the chain, and it lies still for ever. Or open the lock, and nobody can hold it. Not even me."); s.who("nell", .8f, .4f, -8, ""); break;
            default:
        }
    }

    private void friend(int f, int group, int stage, String says, String without, String both) {
        on(stage); boolean a = f > 0, b = group == 1; if (a) { to(KEY[f], NAME[f], b ? both : says, "nell").joy(.6f); if (b) crowd(last(), 1.6f, -1.2f, -10, 5, "", .1f); } else if (b) { round("p7", "Woman", without, "talk").sad(.7f); } else { to("captain", CAP, "Nobody. We were too late for all of them.", "nell").sad(1); face("nell", "", "").sad(1); last().secs(2); }
    }

    private void post(int n, Save v) {
        Shot s; on(n);
        switch (n) {
            case 1: on(1); held("bo", BO, "Look what the water left! A piece of a painting. There's half a boat on it.", 7).joy(.8f);
                face("nell", NELL, "Somebody tore it up. Let's look for the rest.").joy(.4f); break;
            case 10: friend(v.has(1) ? 1 : 0, v.group[0], 11, "My nets are gone, but I can still tie. Give me that rope.", "The mast fell with the net mender on it. She was calling us over to it.", "Both of us in one go! Give me that rope, girl, I'll make it longer."); break;
            case 14: if (v.great[1] == 1) { s = shot().see(5.4f, 5.0f, 4.6f, .7f, 1.7f, 17).to(5.0f, 4.8f, 5.4f, .7f, 1.8f, 17).secs(4).say("", "It lay down, and the lamps in its windows went out."); s.great(Great.LEAVE, 1); s.who("nell", 2.0f, 11.2f, -20, "").at(0).sad(.6f); face("nell", NELL, "I took its claw. It cuts through anything.").sad(.4f); }
                else { s = shot().see(5.4f, 5.0f, 4.6f, .7f, 1.9f, 17).to(5.0f, 4.8f, 5.4f, .7f, 2.0f, 17).secs(4).say("", "The links fell off. It stood still for a while, and looked at her."); s.great(Great.WAIT, 2); s.who("nell", 2.0f, 11.2f, -20, "").at(0); face("captain", CAP, "The small ones let us pass now. They have heard.").joy(.5f); }
                held("bo", BO, "There's a little crown stamped on this link. Somebody made it.", 4); break;
            case 19: friend(v.has(2) ? 2 : 0, v.group[1], 20, "Thirty years I shovelled coal. I can help you pull.", "The stoker held the valve so that we could get out. He held it to the end.", "She came for me and for them. Need somebody strong, girl?"); break;
            case 20: if (v.has(3)) { on(21); to("diver", "Diver", "I was down there when it went. That was no storm. It jumped, like a cat you step on.", "nell").fear(.4f); ask(0, "\"I stepped on it.\"", "Say nothing");
                face("nell", NELL, "It was me. I pulled something off it, with my hook.").sad(.7f).fear(.5f); face("diver", "Diver", "Then you know more than all of us. I won't tell them, girl. But you should.").sad(.2f); last().secs(4); or();
                face("diver", "Diver", "You've gone white. Well. When you want to talk, I'm here.").sad(.2f); end(); } break;
            case 22: if (v.great[2] == 1) { s = shot().see(-3, 3, 9, 0, 1, 17).secs(4).say("", "It went dark in there. Her fingers would not stop tingling."); s.who("nell", -1, 12, 20, "look").at(0); } else { s = shot().see(-4, 3, 8, 1, 2, 17).secs(4).say("", "It lit up from end to end, once, like a town at night. Then it swam into the sand."); s.guests.add(new float[]{Great.EEL, -1.3f, 2.4f, 17.2f, 150, 1}); s.who("nell", -1.6f, 11, 20, "").at(0).joy(.6f); } break;
            case 27: { on(28); boolean b = v.has(4); String k = b ? "bellgirl" : "p7", m = b ? "Bell girl" : "Woman"; held(k, m, b ? "I wrote down every water, Nell. It comes to where you are. Every time. Why?" : "The bell girl's book. It says: the water comes to where you are, Nell. Why?", 5).sad(.3f); last().secs(4);
                ask(1, "Tell her why", "\"Don't tell the others.\"");
                face("nell", NELL, "Because I broke what was holding it. I think it is looking for me.").sad(.7f); last().secs(3.6f); face(k, m, "Then I'll write that down too. The truth belongs in a book.").joy(.3f); or();
                face("nell", NELL, "Don't tell the others.").fear(.7f); face(k, m, "I won't. But it is all written down.").sad(.4f); end(); break; }
            case 30: { boolean torn = v.great[3] == 1; s = shot().see(6.7f, 2.6f, 6.5f, .4f, 1.42f, 13.65f).to(6.1f, 2.5f, 6.9f, .4f, 1.42f, 13.45f).secs(4).say("", torn ? "It let go of the lamp last of all." : "It held still for a while. Then one arm gave her the lamp, very gently."); s.guests.add(new float[]{Great.OCTOPUS, 0, 0, torn ? 20.2f : 19.9f, 150, 1}); if (torn) s.sight("lamp", .1f, 0, 11.9f, 0, 1.2f).fx(GLOW, .1f, .3f, 11.9f); else s.fx(GLOW, -.1f, 1.3f, 11.2f); Act a = s.who("nell", -.1f, 10.75f, torn ? 14 : 52, "look").at(0); if (torn) a.sad(.8f); else a.hold(90).joy(.7f); break; }
            case 34: if (v.has(5)) { on(35); to("fiddler", "Fiddler", "Nothing down here is wicked. It only listens badly.", "nell").joy(.3f); } break;
            case 37: { on(37); int all = v.people(4); if (v.told[2] == 1) {
                    face("cook", COOK, "You told us the truth, and we let you go alone. And you came back.").sad(1); last().secs(4);
                    face("nell", NELL, "I promised. Everybody to land.").joy(.4f);
                    face("captain", CAP, number(all) + ".").sad(.4f); last().secs(2);
                    face("captain", CAP, "And you. Always you.").joy(.8f); face("nell", "", "").joy(.9f).sad(.5f); last().secs(2);
                    face("bo", BO, "I saw you pull, that night. I was waiting for you to say it. And you said it!").joy(.9f); break; }
                face("cook", COOK, "I was the one who shouted. I'm sorry, Nell. It isn't your fault.").sad(1);
                face("nell", NELL, "It is.", 22).sad(.9f).fear(.3f); last().secs(2);
                face("nell", NELL, "I pulled on a chain that night, for fourpence a pound. It broke, and the sea ran away. It was me.", -30).sad(1); last().secs(5);
                face("captain", CAP, number(all) + ".").sad(1).angry(.3f); last().secs(2.6f);
                s = shot().see(-3.2f, 6, -3.4f, .3f, 4.8f, 1.6f).to(-4, 6.6f, -4.6f, .3f, 4.8f, 1.6f).secs(4).say("", "For the first time, he did not say: and you."); s.who("nell", .4f, 2, 0, "").sad(1); s.who("captain", -.6f, .2f, 200, "").to(-2.6f, -1.2f, .7f).sad(1);
                face("bo", BO, "I know. I saw you pull. I waited for you to say it.").sad(.3f); face("nell", NELL, "You could have told them.").sad(.8f); face("bo", BO, "Then you couldn't have.").joy(.5f); break; }
            case 38: if (v.great[4] == 1) { s = shot().see(1.5f, 2.3f, 9.2f, .1f, 1.1f, 12.2f).to(1.2f, 2.2f, 9.6f, .1f, 1.15f, 12.2f).secs(4.4f).fx(GLOW, .05f, 1.1f, 11.7f).say("", "She cut its light off and took it with her. For one more day the light spoke with the captain's voice."); s.who("nell", 0, 12.2f, 170, "look").at(0).hold(91).sad(.7f); } else { s = shot().see(-3, 3, 9, 0, 1, 17).secs(4.4f).say("", "When the links were off, it stopped using his voice. It lit the way up for them."); s.who("nell", -1.2f, 12, 20, "").at(0).sad(.3f); s.great(Great.WAIT, 2); } break;
            case 43: if (v.has(6)) { on(45); to("sailmaker", "Sailmaker", "Your coat, my last good sail, and forty stitches. Now fall slowly.", "nell").joy(.7f); } break;
            case 46: if (v.great[5] == 1) { s = shot().see(-1.1f, 3.6f, 8.6f, .15f, .55f, 13.2f).to(-.8f, 3.3f, 9.3f, .15f, .6f, 13.2f).secs(4.4f).sight("nest", .1f, 0, 12.6f, .3f, 1).say("", "There were eggs in the nest. Nobody said anything about it."); s.who("nell", -.3f, 14.9f, 175, "look").at(0).sad(1); } else { s = shot().see(-4.4f, 3.4f, 6.2f, .6f, 3.0f, 17).to(-4.0f, 3.2f, 6.8f, .6f, 3.0f, 17).secs(4.4f).say("", "It opened its wings, and for a while she stood in its shade."); s.great(Great.WAIT, 2); s.who("nell", -1.4f, 12, 20, "").at(0); } break;
            case 50: { on(51); String k = v.has(7) ? "keeper" : "captain", m = v.has(7) ? "Keeper" : CAP; held(k, m, v.has(7) ? "My father forged that chain, sixty years ago. It is all in his book." : "The keeper's book. His father forged that chain, sixty years ago.", 5).sad(.4f);
                face(k, m, "The sea was wild then. It ran in and out, twice a day, like a child at a door. It broke our boats.").sad(.3f); last().secs(4.6f);
                face(k, m, "So one night the whole town went out and put a collar on it.").sad(1);
                face(k, m, "Sixty years it pulled, and the salt ate the iron. One small tug was enough.").sad(.5f); last().secs(4);
                face("nell", NELL, "Then it didn't leave us.").fear(.4f); s = eye(""); s.who = NELL; s.words = "It got away."; break; }
            case 53: ending(v); break; default:
        }
    }

    /** What the torn painting shows: the night the harbour put its chain on the sea. */
    public static Shot painting() {
        Story q = new Story(); q.on(53); q.look = night(); Shot s = q.shot().see(-3.2f, 9.6f, -9.6f, .2f, 7.4f, 6).great(Great.STUCK, 0).secs(60).wide(.92f).sea(4.4f); for (int i = 0; i < 7; i++) { s.who("p" + (i * 3 + 1), -1.9f + (i % 3) * 1.3f + .3f * (i / 3), 1.4f - (i / 3) * 1.5f, 0, "pull"); } s.fx(ROPE, 0, 8.6f, 12); return s;
    }
    private void ending(Save v) {
        Shot s; int e = v.ending(), all = v.people(6), gone = v.gone(); on(53);
        if (e == 0) {
            s = shot().see(-1.5f, 8.0f, -3.4f, 0, 7.9f, 13).great(Great.LEAVE, 1).secs(4).say("", "The chain went tight. The sea lay down, and lay still."); s.who("nell", -.75f, .4f, 8, "").sad(.6f);
            s = shot().see(-2.2f, 7.8f, .9f, .1f, 7.1f, -1.6f).secs(3.6f).say(WARD, "Quiet! At last! Quiet for ever!"); s.who("warden", .1f, -1.2f, -30, "cheer").joy(1); s.who("nell", 1.5f, -2.2f, 200, "").sad(1); crowd(s, 1.8f, -3, 0, 6, "cheer", 0);
            on(7); s = shot().see(-20, 12, -12, 3, 3, 16).to(-26, 16, -16, 3, 3, 18).sea(1.6f).secs(4.6f).say("", "All the ships came home. The fish are good again. Nobody asks.");
            on(53); names(v, gone); face("captain", CAP, number(all) + ". And you. " + (gone > 0 ? "We are home." : "Everybody is home.") + " Why does nobody sing?").sad(.8f);
            face("bo", BO, "It gave me a mouth organ.").sad(1);
            look = night(); s = shot().see(1.2f, 7.5f, -2.2f, .1f, 6.8f, 2).to(1.6f, 8.0f, -4, .1f, 6.6f, 3).sea(5.0f).secs(5.4f).say("", "At night, when the town is asleep, one can hear it pulling."); s.who("nell", 0, 1.4f, 0, "sit").sad(1); return;
        }
        s = shot().see(-1.9f, 8.2f, -5.0f, .1f, 8.2f, 13).to(-1.7f, 8.1f, -4.4f, .1f, 8.3f, 13).great(Great.WAIT, 2).sight("open lock", -2.6f, 6.0f, 2.2f, -.35f, .62f).secs(4).say("", "The lock fell open. The great eye looked at her for a long time."); s.who("nell", -.75f, .4f, 8, "").fear(.3f);
        face("nell", NELL, "Go on. I won't pull.").sad(.6f).joy(.4f);
        s = shot().see(-1.3f, 7.9f, -3.2f, 0, 7.6f, 13).to(-1.3f, 8.2f, -4.6f, 0, 6.8f, 13).great(Great.LEAVE, 2).secs(4).say("", "Then it went. All of it, out to the very edge of the world."); s.who("nell", -.75f, .4f, 8, "").sad(.6f);
        face("warden", WARD, "You foolish girl. It will never come back.").angry(.8f).sad(.4f);
        s = shot().see(1.9f, 7.45f, 3.2f, .1f, 6.75f, 0).to(1.7f, 7.4f, 2.9f, .1f, 6.75f, 0).secs(4).say("", "They waited one hour. Two. Bo played the song, all the way through."); s.who("bo", .55f, .9f, -10, "play").hold(1); s.who("nell", -.6f, .5f, 30, "sit").sad(.5f); s.who("captain", -1.6f, -.9f, 10, ""); crowd(s, 1.8f, -2, 0, 5, "", 0);
        on(7); s = shot().see(-20, 9, -10, 3, 3, 16).to(-26, 12, -14, 3, 3, 18).sea(2.2f).secs(4.6f).say("", "After six hours the sea came home. By itself. And it lifted the ships, very gently."); s.who("nell", 0, 1.6f, 0, "").joy(.6f); s.who("captain", 1.3f, .8f, 0, "wave").joy(1); crowd(s, 1.2f, -1, 0, 6, "cheer", 0);
        on(53); if (e == 3) { s = shot().see(-1.6f, 8.6f, -3.4f, .6f, 6.9f, 13).to(-2.0f, 8.9f, -4.2f, .6f, 7.0f, 13).wide(.95f).sea(5.2f).guest(Great.CRAB, -4.6f, 4.7f, 17.5f, 175).guest(Great.OCTOPUS, 2.4f, 4.2f, 19, 180).guest(Great.EEL, 7.6f, 6.6f, 14.5f, 215).guest(Great.ANGLER, -11.5f, 4.6f, 24, 165).guest(Great.SKUA, -3.0f, 14.5f, 24, 180).sight("boat", 2.4f, 10.3f, 17.6f, 1.9f, .9f).sight("red boat", -11.5f, 8.8f, 24.5f, 1.2f, .9f).sight("red boat", 9.5f, 5.0f, 21, .9f, 1).secs(5).say("", "With it came everybody she had set free. They carried the last ships in on their backs."); s.who("nell", -2f, 2.4f, 0, "wave").joy(1); s.who("bo", -1.1f, 2.6f, 0, "wave").joy(1);
            if (gone > 0) { s = shot().see(-1.2f, 8.3f, -3.6f, .1f, 6.1f, .9f).to(-.9f, 8.1f, -3.0f, .1f, 6.1f, .9f).sea(5.2f).sight("lost things", .05f, 6.0f, .2f, .15f, .95f).secs(5.4f).say("", "And on the quay lay a cap, a shoe, a pipe: something from everybody they had lost. It had put them down. It had not dropped them."); s.who("captain", .7f, 2.0f, 195, "look").sad(1); s.who("nell", -.6f, 1.8f, 165, "look").sad(1); } }
        else names(v, gone);
        face("captain", CAP, number(all) + ". And you.").joy(1);
        face("cook", COOK, "And the pot.").joy(1); last().secs(1.8f);
        s = shot().see(-1.2f, 7.5f, -2.0f, .1f, 6.8f, 2).to(-1.8f, 8.2f, -4.4f, .1f, 6.6f, 3).sea(5.2f).secs(5).say("", "Since that day it goes away and comes back, twice a day, all over the world."); s.who("nell", -.3f, 1.4f, 0, "sit").joy(.5f); s.who("bo", .5f, 1.4f, 0, "sit").joy(.6f);
        if (e == 1) { eye("It comes to look at us. It is not quite sure of us yet."); }
        else if (e == 2) { s = shot().see(1.8f, 7.2f, 5.2f, 0, 6.6f, 1.6f).sea(5.2f).fx(SPLASH, .4f, 5.4f, 3.6f).secs(4.6f).say("", "It comes to look at us. When Bo plays, it comes right up to their feet."); s.who("bo", .4f, 1.5f, 10, "sit").hold(1).joy(1); s.who("nell", -.4f, 1.5f, 0, "sit").joy(1); }
        else { look = night(); s = shot().see(-1.8f, 8.0f, -4, 0, 8.2f, 13).to(-1.4f, 7.8f, -2.8f, 0, 8.8f, 13).great(Great.WAIT, 2).secs(5.4f).say("", "And once a year something very large waits at the quay, for one person."); s.who("nell", -.9f, .4f, 8, "wave").joy(1); }
        if (v.finds() >= 41) { look = null; held("bo", BO, "The picture is whole! Look how small they all are, and how it looks at them.", 7).sad(.3f); face("nell", NELL, "We'll hang it up where everybody can see it.").joy(.5f); }
    }
    /** Those who are missing are not passed over. */
    private void names(Save v, int gone) { if (gone > 0) round("captain", "", gone < 8 ? "That evening they read out the names of those who were missing." : "That evening they read out the names. It took until dark.", "look").sad(1).hold(5); }
}
