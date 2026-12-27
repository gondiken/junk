package ashore.game;

import ashore.gfx.Paint;
import ashore.sim.Great;
import ashore.sim.Levels;
import java.util.ArrayList;
import java.util.List;

/** The story between the stretches: short scenes on the same ships, told by Nell in plain words, all of them also spoken (art/voices.py). What was done decides what is shown. */
public final class Story {
    /** Somebody in a scene. Places are measured from the middle of the first deck. */
    public static final class Act { public String who, clip = ""; public float x, z, y = Float.NaN, turn, x2 = Float.NaN, z2, speed = 1.4f, fear, joy, sad, anger, late; public int hold = -1; public boolean ghost;
        Act to(float a, float b, float v) { x2 = a; z2 = b; speed = v; return this; } Act fear(float f) { fear = f; return this; } Act joy(float f) { joy = f; return this; } Act sad(float f) { sad = f; return this; } Act angry(float f) { anger = f; return this; } Act hold(int n) { hold = n; return this; } Act at(float h) { y = h; return this; } Act late(float s) { late = s; return this; } Act ghost() { ghost = true; return this; } }
    public static final int DRY = 0, SIGNS = 1, WAVE = 2, HIGH = 3, SPLASH = 1, ROPE = 2, GONE = 3, EYE = 4, HOOK = 5, FIRE = 6, GLOW = 7, LINK = 8, CHAIN = 9;
   
    /** One picture that moves: where the eye goes from and to, who is there, and what is said. */
    public static final class Shot { public int stage, duo, tide, fx, great, mode, act; public float secs = 3.5f, level = -3, fov = .7f, roll; public float[] a = {0, 6, -6, 0, 5, 6}, b = a, p; public String who = "", words = "", face; /** A question to answer: which one, what can be said, and what follows. */ public int ask = -1, /** A map instead of a picture, with this land marked. */ map = -1; public String yes, no; public List<Shot> ifYes, ifNo; public float side, d0, d1, down, headY = Float.NaN; public Paint.Look look; /** Great sights: what, x, y, z, turn, size; and how far away the stretch itself stops. */ public final List<Object[]> sights = new ArrayList<Object[]>(); public float until = 1e9f; public final List<Act> acts = new ArrayList<Act>(); /** Great creatures that only visit this picture: which, x, y, z, turn. */ public final List<float[]> guests = new ArrayList<float[]>();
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
    /** The way so far on a map, with the land they have come to. */
    private void map(int land, String words) { Shot s = shot().say("", words).secs(5); s.map = land; }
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
    public static final String[] GIFT = {"", "Your rope reaches further.", "You can drag heavy crates on dry sand.", "You can hold your breath twice as long.", "My bell warns you sooner when the water comes.", "Creatures move more slowly while the fiddle plays.", "Hold a direction in the air, and you glide.", "One more heart."};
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
                look = night(); s = shot().see(14, 11f, 15.5f, -2.6f, 4.0f, -3).to(11.2f, 9.6f, 12.4f, -3.1f, 4.2f, -3).sight("night sea", 0, 2.9f, 0, 0, 1).sight("ferry top", .4f, 4, -3.2f, 0, 1).secs(4.4f).say("", "I'm Nell. I was a deckhand on the night ferry. We were on our way to the harbour, with thirty-six people on board."); s.who("nell", -3.9f, .7f, -90, "idle1"); s.who("bo", -4.2f, -.4f, -80, "").joy(1); crowd(s, 1.6f, .6f, 200, 5, "", 0);
                s = shot().see(-8.4f, 5.7f, 1.9f, -4.1f, 5.25f, 0).to(-7.4f, 5.7f, 1.4f, -4.1f, 5.25f, 0).sight("night sea", 0, 2.9f, 0, 0, 1).secs(3).say(BO, "What do you catch down there, Nell?"); s.who("bo", -4.3f, -.4f, -60, "").joy(1); s.who("nell", -4, .6f, -110, "").joy(.6f);
                face("nell", NELL, "Old iron, from the bottom of the sea. I sell it for a few pennies.").joy(.8f); last().sight("night sea", 0, 2.9f, 0, 0, 1);
                s = shot().see(-1.6f, 6.6f, 2.6f, -5.4f, 4.9f, -.2f).to(-2, 6.4f, 2.2f, -6, 4.7f, -.4f).sight("night sea", 0, 2.9f, 0, 0, 1).fx(ROPE, -11, 2.5f, -.8f).secs(2.6f).say(NELL, "My hook has caught something. Oh, that's a big one!"); s.who("nell", -4.2f, .2f, -90, "pull").joy(.4f);
                s = shot().see(-3, 3.4f, 7, .3f, 3.2f, 20).to(-2.4f, 3.2f, 8.4f, .3f, 3.2f, 20).until(-50).fx(LINK, .9f, 3.6f, 20, .35f, .1f, 25).secs(3.4f).say("", "I pulled as hard as I could. Deep down, something broke.");
                s = shot().see(-9, 12, -8, -12, 2.6f, 5).to(-9, 9, -6, -12, 2.6f, 5).sight("night sea", 0, 2.9f, 0, 0, 1).fx(EYE, -12, 2.7f, 5).secs(3.2f).say("", "And something huge woke up down there.");
                s = shot().see(-9.6f, 4.9f, 3.6f, -4.4f, 5.2f, .2f).to(-9.2f, 4.5f, 3.2f, -4.4f, 5.4f, .2f).sight("night sea", 0, 3.5f, 0, 0, 1).roll(.4f).fx(SPLASH, -6.6f, 3f, -.5f).secs(2.6f).duo(1).say("", "Then the whole sea ran away. In one single night."); s.who("nell", -4.2f, .3f, -100, "").fear(1); s.who("bo", -4.0f, -.5f, -80, "").fear(1);
                look = null; s = shot().see(-8.4f, 6.2f, -4.6f, -.6f, 5, 2.6f).to(-14, 9, -11, 0, 4.4f, 5).secs(4.4f).say("", "In the morning there was only sand. Our ferry lay on the bottom of the sea."); s.who("nell", -3.6f, .4f, -20, "").fear(.6f); crowd(s, 1.8f, 1.4f, 10, 6, "point", .5f);
                s = shot().see(-5, 1.6f, 13.6f, .2f, 1.3f, 9.6f).to(-4.2f, 1.5f, 15.2f, .6f, 1.3f, 11.6f).secs(3.2f).say(COOK, "It's only sand! We can walk home!"); s.who("cook", -.8f, 7.6f, 0, "").to(-.6f, 13, 1.6f).joy(1); s.who("p7", .9f, 7.2f, 0, "").to(1, 12.2f, 1.5f).joy(1); s.who("p8", 2.1f, 7.6f, 10, "").to(2.6f, 12, 1.4f).joy(1);
                s = shot().see(2.6f, 6.2f, -1.4f, .2f, 5, 7).tide(SIGNS).secs(3.6f).say(CAP, "Come back! Run! The water is coming!"); s.who("captain", 1.3f, 2.4f, 5, "wave").fear(.6f); s.who("nell", -.6f, 2.5f, 0, "").fear(1); s.who("cook", -.3f, 14, 180, "").to(0, 7, 4.6f).fear(1); s.who("p7", 1.3f, 13, 180, "").to(1, 6.6f, 4.4f).fear(1);
                s = shot().see(1.5f, 5.0f, -4.6f, -.2f, 6.9f, 9).to(1.3f, 5.0f, -4.2f, -.2f, 7.4f, 9).until(8).tide(WAVE).secs(4.4f).say("", "The sea keeps coming back. For about a minute it is as high as a house. Then it runs off again."); s.who("captain", 1.3f, 1.4f, 5, "").fear(1); s.who("nell", -.6f, 1.6f, 0, "").fear(1); crowd(s, -2.6f, 1.6f, 20, 5, "", 1);
                face("captain", CAP, "Down on the sand you drown. Up on a ship you live. So we stay on the ships.").sad(.3f);
                on(7); s = shot().see(-13, 11, -16, 4, 2, 18).to(-9, 9.6f, -12, 4, 2.4f, 20).wide(.95f).secs(4.6f).say("", "In front of us lay other ships, one behind the other. They had all been sailing the same narrow road to the harbour."); on(0);
                map(0, "Here is our ferry. Up there is the harbour, and land. It is weeks away, and all those ships lie in between.");
                s = shot().see(-1.8f, 6.4f, -2.2f, .5f, 5.5f, 5).to(-1.6f, 6.4f, -1.8f, .8f, 5.6f, 5).secs(4).say(CAP, "We climb from ship to ship until we reach land. But the way is broken everywhere. Somebody has to go first."); s.who("captain", .9f, 1.9f, 0, "point"); s.who("nell", -.3f, 1.7f, 0, "");
                Act a = face("nell", NELL, "I'll go first! I have my hook and my rope. I'll open the way, and you all come after me.", 30); a.anger = .4f; last().fx(HOOK).secs(4); last().d0 = 1.5f; last().d1 = 1.25f; last().down = .16f;
                to("captain", CAP, "But why did the sea leave? Did anybody see something? Nell, you were on deck.", "nell");
                face("nell", NELL, "No, Captain. I didn't see anything.", 26).fear(.8f).sad(.4f);
                face("nell", "", "That was a lie. I think it was me who broke something, and I'm afraid to tell them.", -24).fear(.7f).sad(.6f);
                face("bo", "", "And Bo stood right next to me that night, and saw it.", -20).sad(.3f); break; }
            case 1: to("captain", CAP, "Look at the sand, Nell. When it turns dark, the water is coming. Then climb up high, and wait.", "nell"); break;
            case 2: to("bo", BO, "That crab is bigger than me!", "nell").fear(.6f); face("nell", NELL, "They always lived down here, where nobody saw them. Now their water is gone, and they are hungry and angry.").fear(.2f);
                face("nell", NELL, "But look: first it opens its claws, and then it snaps. So I hook it quickly, and turn it on its back.").angry(.3f); last().fx(HOOK).secs(4); last().d0 = 1.5f; last().d1 = 1.25f; last().down = .16f; break;
            case 3: round("captain", CAP, "Thirty-six people, and you make thirty-seven. I count every evening, so that nobody is left behind.", "talk");
                to("cook", COOK, "A sea doesn't just run away! Somebody did this. And when I find out who it was!", "captain").angry(.7f);
                face("nell", "", "It was me, Cook. But I didn't say it.").fear(.7f); break;
            case 6: round("captain", CAP, "There are no ropes here. We all have to run across the sand. Go ahead, Nell, and ring the bell when it is safe.", "talk");
                s = shot().see(3, 8, -6.5f, 0, 2, 14).to(2.4f, 7.6f, -5.5f, 0, 2, 16).secs(4).say(CAP, "Ring only when the sand is dry, so that we have time. And keep the crabs away from us."); s.who("nell", -.4f, 2.2f, 0, "");
                face("cook", COOK, "I don't run. I'm a cook. I have to carry the soup.").sad(.3f); break;
            case 7: map(1, "Eleven days later. We have reached the fishing boats. Twenty-three people were living on them, and now they come with us."); s = shot().see(-4.6f, 6.4f, -4.6f, 1.7f, 4.6f, 7).to(-3.6f, 6, -3.6f, 1.7f, 4.6f, 8).secs(4.4f).say("", "I still go first, and light a lantern when the way is safe. Then all the others come after me."); s.who("nell", -1.1f, 1.9f, 10, ""); crowd(s, .9f, 1.2f, 0, 5, "", 0);
                held("nell", NELL, "Look, a compass! It lay next to my pillow this morning. The water must have brought it.", 0);
                to("captain", CAP, "But that is my old compass! It sank with my first ship, twenty years ago.", "nell").fear(.5f);
                face("captain", CAP, "The sea takes things, Nell. It never gives them back.").sad(.3f);
                face("bo", BO, "Maybe it's a present. Maybe it likes Nell!").joy(.5f); break;
            case 12: round("bo", BO, "My gran says the sea used to come and go every day. All by itself, and nobody was afraid of it!", "talk").joy(.7f);
                to("captain", CAP, "That's just a story, Bo. For sixty years our sea never moved at all.", "bo").joy(.4f); break;
            case 14: s = shot().see(6.4f, 5.0f, 2.4f, .3f, 2.6f, 17).to(5.2f, 4.4f, 4.4f, .3f, 2.7f, 17).great(Great.WAIT, 0).secs(4).say("", "At sunset a crab as big as a house stood in our way.");
                s = shot().see(1.6f, 4.0f, 7.0f, 0, 3.2f, 16).to(.6f, 3.8f, 8.6f, 0, 3.3f, 16).great(Great.WAIT, 0).secs(3.6f).say(CAP, "Look, there are iron chain links on its shell! Somebody chained it up. Who would do that?");
                face("nell", NELL, "When it's stuck, I can tear off its claw. Or I stand at a post and pull the chain off it, and it goes free.").angry(.5f); last().fx(HOOK).secs(4.4f); last().d0 = 1.5f; last().d1 = 1.25f; last().down = .16f; break;
            case 15: map(2, "Next comes the big steamer. Thirty-one of her people are still on board. Of course we take them with us."); s = shot().see(-3.0f, 5.6f, -5.4f, 1.2f, 6.4f, 7).to(-2.4f, 5.4f, -4.4f, 1.2f, 6.6f, 8).until(9).sight("steamer", 2.0f, 5.2f, 38, 1.95f, .82f).secs(4.6f).say("", "She broke in two when the sea ran away. The only way is right through her."); s.who("nell", -1.1f, 1.9f, 10, ""); crowd(s, .9f, 1.2f, 0, 5, "", .2f);
                held("nell", NELL, "This time the sea left me a mouth organ. Why does it keep bringing me things?", 1).fear(.3f);
                held("bo", BO, "Can I have it? I know one song. Nearly.", 1).joy(1);
                face("cook", COOK, "Throw it away! I don't want anything from that sea.").sad(.7f);
                eye("From then on Bo played every evening. And every evening, something came close and listened."); break;
            case 18: on(15); s = shot().see(-4, 7.0f, -3.4f, 1.6f, 3.4f, 6).to(-3.4f, 6.8f, -2.6f, 2.0f, 3.2f, 7).fx(CHAIN, 3.4f, .5f, 13.5f, -.2f, 0, 1.7f).secs(4).say(BO, "There's that giant chain again! It has been lying next to us all the way. Where does it go?"); s.who("nell", -.6f, 1.6f, 40, ""); s.who("bo", .5f, 1.9f, 40, "point").joy(.5f); s.who("captain", -1.8f, .8f, 40, ""); on(18);
                to("captain", CAP, "To the harbour. The same way as we are going.", "bo"); face("nell", NELL, "Every link is as big as a house. What could need such a big chain?").fear(.4f); break;
            case 22: s = shot().see(5, 4, 5, 0, 2, 17).to(3, 3.4f, 7, 0, 2, 17).great(Great.TELL, 0).secs(3.6f).say("", "In the old boiler lived an electric eel, as long as a train.");
                face("nell", NELL, v.great[1] == 2 ? "It has a chain on it too. I'll pull that off, just like I did with the crab." : "It has a chain on it too. I can tear at it, or pull the chain off and set it free.").angry(.5f); break;
            case 23: map(3, "Five weeks now. Next is the lightship, behind a field of whale bones. Twenty-eight more people are waiting there."); s = shot().see(-3.0f, 5.6f, -5.4f, 1.0f, 6.6f, 7).to(-2.4f, 5.4f, -4.4f, 1.0f, 6.8f, 8).until(9).sight("lightship", 1.6f, .2f, 27, 2.5f, 1.05f).secs(4.8f).say("", "We need the lamp of that lightship. After that, it gets dark."); s.who("nell", -1.1f, 1.9f, 10, ""); crowd(s, .9f, 1.2f, 0, 5, "", .2f);
                held("nell", NELL, "The sea has brought me a key. What kind of lock is that big?", 2).fear(.3f);
                to("captain", CAP, "It has a crown on it, like the chain. That is the sign of our harbour!", "nell");
                face("bo", BO, "So people from our harbour made the chain. But what did they lock up with it?").fear(.4f); break;
            case 26: round("captain", CAP, "The water came three times today. It never comes so often when Nell stays with us.", "talk");
                face("nell", "", "He's right. I think the sea is following me.").fear(.8f); break;
            case 30: s = shot().see(-4.6f, 6.6f, 3.4f, .5f, 6.0f, 17).to(-3.4f, 6.2f, 4.6f, .5f, 6.4f, 17).until(1).great(Great.WAIT, 0).sight("lightship", 1.2f, -.8f, 21.5f, 1.2f, .82f).secs(4).say("", "A giant octopus was holding on to the lightship, because her lamp was warm.");
                face("nell", NELL, "We need that lamp! Where we go next, there is no light at all."); break;
            case 31: map(4, "Between us and the harbour lies the trench. It is the deepest and darkest place of all."); on(28); s = shot().see(1.6f, 1.1f, 7.4f, -.1f, 5.0f, 2.6f).to(2.0f, .7f, 9.2f, -.1f, 4.7f, 2.6f).secs(4.6f).say(CAP, "Walking round the trench takes ten weeks. But we only have bread for two."); s.who("captain", 1, 2.5f, 10, "point"); s.who("nell", -.2f, 2.6f, 0, ""); s.who("bo", -1.1f, 2.6f, 0, "").fear(.7f); s.who("cook", 2, 2.3f, 0, "").fear(1); crowd(s, -2.6f, 2.2f, 0, 5, "", .5f); on(31);
                face("nell", NELL, "Then we have to go down, and through it.").angry(.4f); face("cook", COOK, "I was afraid you would say that.").fear(.7f); break;
            case 34: to("cook", COOK, "You pull old iron out of the sea, Nell. What did you pull up on the night the sea ran away?", "nell").angry(.8f);
                ask(2, "\"A chain. I broke it.\"", "\"Only an old stove.\"");
                face("nell", NELL, "A big chain. I pulled too hard, and it broke. That's why the sea ran away. It was me.").sad(.8f).fear(.4f); last().secs(4.6f); face("captain", "", "").sad(1); last().secs(2);
                face("cook", COOK, "I wanted to be angry with somebody. I didn't want it to be you.").sad(1); face("bo", "", "").joy(.5f); last().secs(1.8f); or();
                face("nell", NELL, "Only an old stove.").fear(1).sad(.4f); face("bo", "", "Bo knew that it wasn't true. But Bo said nothing.").sad(.7f); end(); break;
            case 35: { boolean open = v.told[2] == 1, diver = v.has(Levels.DIVER) && v.told[0] == 1, bell = v.has(Levels.BELLGIRL) && v.told[1] == 1;
                s = shot().see(-3.8f, 5.6f, 4.6f, .4f, 4.7f, 0).secs(4).say(COOK, open ? "The water follows Nell, even down here! We will all drown. What do we do now?" : "The water follows Nell, even down here! Because of her we will all drown!"); s.who("nell", -1.2f, 1.4f, 160, "").sad(.7f); s.who("cook", .5f, .4f, -40, open ? "talk" : "point").angry(open ? 0 : 1).fear(open ? .8f : 0); crowd(s, 1.6f, -.6f, -30, 6, "talk", .4f);
                if (open) {
                    face("nell", NELL, "It is only looking for me. So I'll go another way, alone. Then you are safe.").sad(.5f).angry(.4f); last().secs(4);
                    to("captain", CAP, "I don't like it. But you are right. Take everything we can give you.", "nell").sad(.8f);
                    s = shot().see(-.6f, 6.4f, -4.5f, 0, 4, 9).to(-.6f, 7.4f, -6, 0, 4, 9).secs(4.6f).say("", "So I went on alone. They all waved until I couldn't see them any more."); s.who("nell", 0, 0, 0, "").to(0, 2.6f, 1.1f); s.who("bo", -1.3f, -.6f, 10, "wave").sad(.4f); s.who("captain", 1.4f, -.8f, 0, "wave").sad(.4f); break;
                }
                to("captain", CAP, "We have voted, Nell. You must go on alone. The rest of us take another way.", "nell").sad(1);
                if (diver) face("diver", "Diver", "I voted for you. You told me the truth, and I trust you. Take my air bag.").joy(.3f);
                if (bell) face("bellgirl", "Bell girl", "I voted for you, because you told me the truth. I'll ring my bell when the water comes.").joy(.3f);
                if (!diver && !bell) face("bo", BO, "That's mean! I voted for Nell!").angry(.8f).sad(.5f);
                s = shot().see(-.6f, 6.4f, -4.5f, 0, 4, 9).to(-.6f, 7.4f, -6, 0, 4, 9).secs(4.6f).say("", diver || bell ? "So I went on alone. Only the friends who knew the truth had helped me." : "So I went on alone, and nobody helped me."); s.who("nell", 0, 0, 0, "").to(0, 2.6f, 1.1f).sad(1); break; }
            case 36: s = shot().see(-5.5f, 6, -6, 1.5f, 5.2f, 6).to(-4, 5.4f, -5, 1.5f, 5.4f, 6).fx(LINK, 3.6f, 2.6f, 7.5f, .5f, 0, 26).secs(4.4f).say("", "At the very bottom I found the end of the giant chain."); s.who("nell", -.2f, 1.6f, 30, "").fear(.5f);
                s = shot().see(-2.4f, 5.6f, -2.6f, .7f, 4.7f, 4.4f).to(-1.9f, 5.6f, -2.0f, .8f, 4.8f, 4.4f).fx(LINK, 1.6f, 3.4f, 6.4f, .15f, 0, 21).secs(4).say(NELL, "This link is broken. And that scratch on it is from my hook!"); s.who("nell", .0f, 1.9f, 25, "look").fear(.9f);
                face("nell", NELL, "So the sea was on a chain. And I broke it.").fear(1).sad(.5f); last().secs(4);
                eye("Then I saw it, and it saw me. The sea has an eye. The sea is alive."); break;
            case 37: s = shot().see(4, 9, -7, 0, 1, 14).to(3, 7, -5, 0, 2, 14).secs(4).fx(GLOW, 1, 3.2f, 16, 8, 6.4f, 25, -7, 5, 30).say("Voices", "Where is the way out? Which light is the right one?");
                face("nell", NELL, "That's our people! They are following the wrong lights. Something will eat them!").fear(.7f);
                to("captain", CAP, v.told[2] == 1 ? "Nell! You came back for us!" : "You came back for us. Even though we sent you away.", "nell").sad(1); break;
            case 38: s = shot().see(2, 4.6f, 3, 0, 2.2f, 12).to(1, 3, 6, 0, 2, 14).fx(GLOW, 0, 4, 15).secs(4.4f).say(CAP, "Nell! There you are! Come here to me, to the light!"); s.who("captain", 0, 13.6f, 180, "wave").at(0).ghost();
                s = shot().see(0, 2.4f, 8.6f, 0, 2.6f, 17).to(0, 2.4f, 9.6f, 0, 3, 17).great(Great.STRIKE, 0).duo(1).secs(2.6f).say("", "It wasn't the Captain. It was a huge fish that could copy his voice."); break;
            case 39: map(5, "We are through the trench! Now there is only one high wall of rock between us and the harbour."); s = shot().see(-3.6f, 6.6f, -9, 1.8f, 6, 12).to(-3.4f, 6.4f, -9, 2.4f, 13, 19).secs(4.6f).say("", "It was so good to see the sun again."); s.who("nell", -1.2f, 1.9f, 0, ""); crowd(s, .8f, 1.2f, 0, 6, "point", 0);
                on(40); face("bo", BO, "Is that grass? Up there?").joy(1); face("cook", COOK, "Grass! I could kiss it. I could cook it!").joy(1); break;
            case 40: held("nell", NELL, "My other hook! I lost it on the night the chain broke.", 3).fear(.6f); face("bo", BO, "The sea has brought it back to you! And it even cleaned it!").joy(.8f);
                face("nell", NELL, "So the sea knows that it was me. And it isn't angry. It keeps bringing me presents!").sad(.7f); break;
            case 42: s = shot().see(-2.6f, 5.6f, 4.4f, .2f, 4.8f, .8f).secs(3.6f).say(COOK, "I made you soup, Nell. I'm no good at saying sorry, so I say it with soup."); s.who("cook", .7f, .9f, -50, "look").hold(6).sad(.5f); s.who("nell", -.5f, 1, 60, "");
                face("cook", COOK, "And everybody breaks something. I have burned down two kitchens!").joy(.5f); face("nell", "", "").joy(1); last().secs(1.8f); break;
            case 44: { boolean f = v.has(Levels.FIDDLER); on(40); look = night();
                s = shot().see(-4.4f, 6, 3.4f, 0, 4.4f, .4f).to(-3.6f, 5.6f, 3.2f, 0, 4.4f, .4f).fx(FIRE, 0, 3.75f, .6f).secs(4.4f).say("", f ? "That night we sat by a fire, high up on the wall. The fiddler played, and Bo nearly kept up." : "That night we sat by a fire, high up on the wall, and Bo played for us."); s.who("nell", -1.1f, .9f, 90, "sit"); s.who("captain", 1.2f, .7f, -90, "sit"); if (f) s.who("fiddler", .3f, -.8f, 0, "fiddle").joy(.6f); s.who("bo", -.5f, -.5f, 20, "play").hold(1).joy(1); crowd(s, 1.6f, -1.1f, -20, 5, "sit", 0);
                face("captain", CAP, "Bo's gran is right. The sea used to come and go. I grew up in the harbour, and I saw it myself.").sad(.5f); last().secs(4.4f);
                face("captain", CAP, "Then one night it stopped. We children asked why, and the grown-ups told us to be quiet. So I was quiet.").sad(.8f);
                s = shot().see(2.2f, 5.6f, 3.6f, .2f, 4.5f, .5f).fx(FIRE, 0, 3.75f, .6f).secs(3.6f).say(CAP, number(all) + "."); s.who("captain", 1.2f, .5f, -60, "sit").joy(.2f); s.who("nell", -.9f, .7f, 60, "sit").sad(.4f);
                face("captain", CAP, "And you, Nell.").joy(.8f); face("nell", "", "").joy(.9f).sad(.5f); last().secs(2.2f);
                s = shot().see(0, 12, 3, 0, 0, 12).fx(EYE, 0, -4, 13).secs(3).say("", "And down below, the sea came close and listened to our music."); break; }
            case 46: s = shot().see(-5, 4, 4, 0, 5, 17).to(-3, 3, 6, 0, 5, 17).great(Great.WAIT, 0).secs(4).say("", "On top of the wall sat a giant old bird. The big chain ran right through its nest.");
                face("nell", NELL, v.freed() >= 3 ? "Hold still, bird! I'll pull that chain off you. I have done this before." : "One more animal on a chain. And after that, the harbour!").angry(.3f); break;
            case 47: map(6, "We have climbed over the wall! There is only one more place on the map, and that is the harbour."); s = shot().see(-2.8f, 5.6f, -5.6f, .6f, 8.2f, 9).to(-2.2f, 5.4f, -4.6f, .6f, 8.8f, 9).until(9).sight("harbour", .8f, 0, 36, 0, 1).secs(4.8f).say("", "Smoke, roofs, washing on a line. Real land! We have nearly made it!"); s.who("nell", -.9f, 2, 0, ""); crowd(s, 1.2f, 1.2f, 0, 6, "cheer", 0);
                face("bo", BO, "The giant chain goes in there too. Right under the houses.").fear(.4f); face("captain", CAP, "And they have shut the gate. Why would they do that?").fear(.3f); break;
            case 48: s = shot().see(-3.0f, 3.4f, 6.4f, .1f, 8.0f, 20).to(-2.4f, 3.2f, 8.2f, .1f, 8.4f, 20).wide(.46f).until(5).sight("gate", 0, 0, 20, 0, 1).secs(4.4f).say("", "The gate stayed shut. Up on the wall stood the Warden, who is in charge of the harbour."); s.who("warden", .1f, 19.2f, 180, "point").at(8.85f).angry(1); s.who("p4", 2.0f, 19.4f, 180, "").at(8.85f); s.who("p1", -1.7f, 19.4f, 180, "").at(8.85f);
                face("warden", WARD, "Stop right there! The water follows that girl. We have been watching you.").angry(.8f); last().down = -.05f;
                face("warden", WARD, "We want our quiet sea back. Give me the girl. The sea will come to her, and then we put it back on its chain.").angry(.3f); last().secs(5);
                face("warden", WARD, "Then all the others may come in. It is only one girl.").joy(.2f);
                face("captain", CAP, "I count everybody, sir. And I count her too.").angry(1);
                face("nell", NELL, "Then I'll climb over that wall and open the gate from inside!").angry(.6f); break;
            case 51: round("nell", NELL, "The sea comes to wherever I am. So I'll run along the quay and lead it away. You get everybody ready!", "talk"); face("captain", CAP, "I don't want you to do that. But I can't think of anything better. Be careful, Nell.").sad(.8f); break;
            case 52: round("captain", CAP, "The gate is open! You go first, Nell, and ring the bells. This is the last run, and then we are on land!", "talk").joy(.6f); face("cook", COOK, "All right, today I'll run. But my pot comes too!").joy(.6f); break;
            case 53: s = shot().see(-3.4f, 8.2f, 3.4f, .2f, 7.2f, -2.4f).secs(3.6f).say(CAP, "We are all on land! Come on, Nell, quick!"); s.who("captain", 1.1f, -4.6f, 0, "wave").joy(.6f); s.who("nell", -.1f, -1.2f, 170, ""); crowd(s, 2.6f, -5, 0, 6, "wave", .3f);
                face("nell", NELL, "No. I have run away from the sea for long enough.").sad(.3f);
                s = shot().see(-2.6f, 7.6f, -3.6f, .2f, 8.6f, 13).to(-2, 7.4f, -2.8f, .2f, 9.4f, 13).great(Great.WAIT, 0).duo(1).secs(4).say("", "And then the whole sea stood up in front of me."); s.who("nell", -.9f, .4f, 8, "").fear(.6f);
                face("warden", WARD, "Its collar is still on! Pull the chain tight, girl, and we have our quiet sea back!").angry(.7f); last().secs(4.4f);
                face("bo", BO, "Or use the key, Nell! The key it gave you! You can set it free!").fear(.6f);
                s = shot().see(1.7f, 7.7f, -3.4f, 0, 8.6f, 13).great(Great.WAIT, 0).secs(5).say(NELL, "If I pull the chain, the sea must lie still for ever. If I open the lock, nobody can ever hold it again. Not even me."); s.who("nell", .8f, .4f, -8, ""); break;
            default:
        }
    }

    private void friend(int f, int group, int stage, String says, String without, String both) {
        on(stage); boolean a = f > 0, b = group == 1; if (a) { to(KEY[f], NAME[f], b ? both : says, "nell").joy(.6f); if (b) crowd(last(), 1.6f, -1.2f, -10, 5, "", .1f); } else if (b) { round("p7", "Woman", without, "talk").sad(.7f); } else { to("captain", CAP, "We came too late. We have lost all of them.", "nell").sad(1); face("nell", "", "").sad(1); last().secs(2); }
    }

    private void post(int n, Save v) {
        Shot s; on(n);
        switch (n) {
            case 0: on(1); s = shot().see(-3.4f, 6.4f, 6.2f, .2f, 4.6f, .4f).to(-2.6f, 6.0f, 5.4f, .2f, 4.6f, .4f).secs(4.2f).say(CAP, "Well done, Nell! When you light a lantern, we know that the way is safe. Then all of us come after you."); s.who("captain", .7f, 1.4f, -30, "talk").joy(.4f); s.who("nell", -.6f, 1.7f, 120, "").joy(.6f); for (int i = 0; i < 5; i++) s.who("p" + (i * 3 + 1), (i % 3 - 1) * .9f, -2.4f - i * .5f, 0, "").to((i % 3 - 1) * 1.0f, .2f - i * .35f, 1.2f); break;
            case 1: on(1); held("bo", BO, "Look what the water left behind! A piece of an old painting.", 7).joy(.8f);
                face("nell", NELL, "That's our harbour, long ago. Let's find the other pieces. Maybe they show what happened to the sea!").joy(.4f); break;
            case 10: friend(v.has(1) ? 1 : 0, v.group[0], 11, "Thank you for coming to get me! Here, I have made your rope longer. Now your hook reaches further.", "You got us out. But the net mender was still up there when the mast fell. We have lost her.", "You got every one of us out! Here, I have made your rope longer. Now your hook reaches further."); break;
            case 14: if (v.great[1] == 1) { s = shot().see(5.4f, 5.0f, 4.6f, .7f, 1.7f, 17).to(5.0f, 4.8f, 5.4f, .7f, 1.8f, 17).secs(4).say("", "The great crab lay down, and didn't get up again."); s.great(Great.LEAVE, 1); s.who("nell", 2.0f, 11.2f, -20, "").at(0).sad(.6f); face("nell", NELL, "I have its claw now. With that, my hook can break boards.").sad(.4f); }
                else { s = shot().see(5.4f, 5.0f, 4.6f, .7f, 1.9f, 17).to(5.0f, 4.8f, 5.4f, .7f, 2.0f, 17).secs(4).say("", "The chain is off! It could have hit me. It only looked at me for a while."); s.great(Great.WAIT, 2); s.who("nell", 2.0f, 11.2f, -20, "").at(0); face("captain", CAP, "The small crabs leave our people alone now. Because you helped the big one, Nell.").joy(.5f); }
                held("bo", BO, "There's a little crown on this piece of chain. So people made it!", 4); break;
            case 19: friend(v.has(2) ? 2 : 0, v.group[1], 20, "You came to get me! I have shovelled coal for thirty years, so I'm strong. I'll help you pull heavy things.", "The stoker held the valve so that we could get out. It blew up. We have lost her.", "You got every one of us out! I'm strong, girl. From now on I'll help you pull heavy things."); break;
            case 20: if (v.has(3)) { on(21); to("diver", "Diver", "I was under water when the sea ran away. It was no storm. It jumped, as if somebody had hurt it.", "nell").fear(.4f); ask(0, "\"I think that was me.\"", "Say nothing");
                face("nell", NELL, "I think that was me. I pulled on something with my hook, and it broke.").sad(.7f).fear(.5f); face("diver", "Diver", "Thank you for telling me. I won't tell the others. But you should, Nell.").sad(.2f); last().secs(4); or();
                face("diver", "Diver", "You've gone all white. If you ever want to tell me something, I'm here.").sad(.2f); end(); } break;
            case 22: if (v.great[2] == 1) { s = shot().see(-3, 3, 9, 0, 1, 17).secs(4).say("", "The eel is dead. Its spark went into my hook. My fingers won't stop tingling."); s.who("nell", -1, 12, 20, "look").at(0); } else { s = shot().see(-4, 3, 8, 1, 2, 17).secs(4).say("", "The eel is free. It lit up from end to end, as if to say thank you. Then it was gone."); s.guests.add(new float[]{Great.EEL, -1.3f, 2.4f, 17.2f, 150, 1}); s.who("nell", -1.6f, 11, 20, "").at(0).joy(.6f); } break;
            case 27: { on(28); boolean b = v.has(4); String k = b ? "bellgirl" : "p7", m = b ? "Bell girl" : "Woman"; held(k, m, b ? "I wrote down every time the water came. It always comes to where you are, Nell. Why?" : "It's all in the bell girl's book. The water always comes to where you are, Nell. Why?", 5).sad(.3f); last().secs(4);
                ask(1, "Tell her the truth", "\"Don't tell the others.\"");
                face("nell", NELL, "Because I broke something, that night, and the sea ran away. I think it's alive. And I think it's looking for me.").sad(.7f); last().secs(3.6f); face(k, m, "Thank you for telling me the truth. I'll write that down too.").joy(.3f); or();
                face("nell", NELL, "Please don't tell the others.").fear(.7f); face(k, m, "I won't tell them. But it's all in the book.").sad(.4f); end(); break; }
            case 30: { boolean torn = v.great[3] == 1; s = shot().see(6.7f, 2.6f, 6.5f, .4f, 1.42f, 13.65f).to(6.1f, 2.5f, 6.9f, .4f, 1.42f, 13.45f).secs(4).say("", torn ? "The octopus let go of the lamp at last. It didn't move any more." : "When its chain was off, it gave me the lamp itself. Very gently."); s.guests.add(new float[]{Great.OCTOPUS, 0, 0, torn ? 20.2f : 19.9f, 150, 1}); if (torn) s.sight("lamp", .1f, 0, 11.9f, 0, 1.2f).fx(GLOW, .1f, .3f, 11.9f); else s.fx(GLOW, -.1f, 1.3f, 11.2f); Act a = s.who("nell", -.1f, 10.75f, torn ? 14 : 52, "look").at(0); if (torn) a.sad(.8f); else a.hold(90).joy(.7f); break; }
            case 34: if (v.has(5)) { on(35); to("fiddler", "Fiddler", "The animals down here aren't evil. They are scared. My music makes them calm, so I'll play for you.", "nell").joy(.3f); } break;
            case 37: { on(37); int all = v.people(4); if (v.told[2] == 1) {
                    face("cook", COOK, "You told us the truth, and we still let you go alone. And then you came back for us. I'm sorry.").sad(1); last().secs(4);
                    face("nell", NELL, "I promised that I would open the way. For everybody.").joy(.4f);
                    face("captain", CAP, number(all) + ".").sad(.4f); last().secs(2);
                    face("captain", CAP, "And you, Nell. I always count you.").joy(.8f); face("nell", "", "").joy(.9f).sad(.5f); last().secs(2);
                    face("bo", BO, "I saw you break the chain that night. I was waiting for you to say it yourself. And you did!").joy(.9f); break; }
                face("cook", COOK, "I was the one who shouted at you. I'm sorry, Nell. It isn't your fault that the sea follows you.").sad(1);
                face("nell", NELL, "It is my fault.", 22).sad(.9f).fear(.3f); last().secs(2);
                face("nell", NELL, "That night I pulled on a chain, and it broke, and the sea ran away. That was me. And then I lied to you.", -30).sad(1); last().secs(5);
                face("captain", CAP, number(all) + ".").sad(1).angry(.3f); last().secs(2.6f);
                s = shot().see(-3.2f, 6, -3.4f, .3f, 4.8f, 1.6f).to(-4, 6.6f, -4.6f, .3f, 4.8f, 1.6f).secs(4).say("", "He always counts us and then says: and you, Nell. This time he didn't say it."); s.who("nell", .4f, 2, 0, "").sad(1); s.who("captain", -.6f, .2f, 200, "").to(-2.6f, -1.2f, .7f).sad(1);
                face("bo", BO, "I knew it all the time. I saw you break it. I was waiting for you to say it yourself.").sad(.3f); face("nell", NELL, "You could have told them.").sad(.8f); face("bo", BO, "But then you couldn't have said it yourself. And now you have!").joy(.5f); break; }
            case 38: if (v.great[4] == 1) { s = shot().see(1.5f, 2.3f, 9.2f, .1f, 1.1f, 12.2f).to(1.2f, 2.2f, 9.6f, .1f, 1.15f, 12.2f).secs(4.4f).fx(GLOW, .05f, 1.1f, 11.7f).say("", "I cut off its light and took it with me. Now the jaws in the dark don't see me so soon."); s.who("nell", 0, 12.2f, 170, "look").at(0).hold(91).sad(.7f); } else { s = shot().see(-3, 3, 9, 0, 1, 17).secs(4.4f).say("", "When the chain was off, it stopped copying his voice. It lit the way out for all of us."); s.who("nell", -1.2f, 12, 20, "").at(0).sad(.3f); s.great(Great.WAIT, 2); } break;
            case 43: if (v.has(6)) { on(45); to("sailmaker", "Sailmaker", "I have sewn my last good sail into your coat. Now you can glide through the air!", "nell").joy(.7f); } break;
            case 46: if (v.great[5] == 1) { s = shot().see(-1.1f, 3.6f, 8.6f, .15f, .55f, 13.2f).to(-.8f, 3.3f, 9.3f, .15f, .6f, 13.2f).secs(4.4f).sight("nest", .1f, 0, 12.6f, .3f, 1).say("", "There were eggs in its nest. Nobody said a word."); s.who("nell", -.3f, 14.9f, 175, "look").at(0).sad(1); } else { s = shot().see(-4.4f, 3.4f, 6.2f, .6f, 3.0f, 17).to(-4.0f, 3.2f, 6.8f, .6f, 3.0f, 17).secs(4.4f).say("", "The bird is free! It opened its great wings and gave me some shade."); s.great(Great.WAIT, 2); s.who("nell", -1.4f, 12, 20, "").at(0); } break;
            case 50: { on(51); String k = v.has(7) ? "keeper" : "captain", m = v.has(7) ? "Keeper" : CAP; held(k, m, v.has(7) ? "My father made that chain, sixty years ago. It's all in his book." : "This is the old keeper's book. His father made that chain, sixty years ago.", 5).sad(.4f);
                face(k, m, "Back then the sea ran in and out all day, like a child playing. Sometimes it broke people's boats.").sad(.3f); last().secs(4.6f);
                face(k, m, "So one night the whole town went out and put a collar and a chain on it, to make it lie still.").sad(1);
                face(k, m, "It pulled on that chain for sixty years. In the end the iron was so rusty that one small pull was enough.").sad(.5f); last().secs(4);
                face("nell", NELL, "My pull! So the sea didn't leave because it was angry with me.").fear(.4f); s = eye(""); s.who = NELL; s.words = "It was free at last. That is why it follows me. It wants to say thank you!"; break; }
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
            s = shot().see(-1.5f, 8.0f, -3.4f, 0, 7.9f, 13).great(Great.LEAVE, 1).secs(4).say("", "I pulled the chain tight. The sea lay down, and didn't move any more."); s.who("nell", -.75f, .4f, 8, "").sad(.6f);
            s = shot().see(-2.2f, 7.8f, .9f, .1f, 7.1f, -1.6f).secs(3.6f).say(WARD, "Quiet! At last! Quiet for ever!"); s.who("warden", .1f, -1.2f, -30, "cheer").joy(1); s.who("nell", 1.5f, -2.2f, 200, "").sad(1); crowd(s, 1.8f, -3, 0, 6, "cheer", 0);
            on(7); s = shot().see(-20, 12, -12, 3, 3, 16).to(-26, 16, -16, 3, 3, 18).sea(1.6f).secs(4.6f).say("", "All the ships came home, and there are plenty of fish. Nobody asks about the sea.");
            on(53); names(v, gone); face("captain", CAP, number(all) + ".").sad(.4f); last().secs(2); face("captain", CAP, "And you. We are home. So why is nobody singing?").sad(.8f);
            face("bo", BO, "The sea gave me a mouth organ. And we put it back on a chain.").sad(1);
            look = night(); s = shot().see(1.2f, 7.5f, -2.2f, .1f, 6.8f, 2).to(1.6f, 8.0f, -4, .1f, 6.6f, 3).sea(5.0f).secs(5.4f).say("", "At night, when the town is asleep, I can hear the sea pulling on its chain."); s.who("nell", 0, 1.4f, 0, "sit").sad(1); return;
        }
        s = shot().see(-1.9f, 8.2f, -5.0f, .1f, 8.2f, 13).to(-1.7f, 8.1f, -4.4f, .1f, 8.3f, 13).great(Great.WAIT, 2).sight("open lock", -2.6f, 6.0f, 2.2f, -.35f, .62f).secs(4).say("", "The lock fell open. The sea looked at me for a long time."); s.who("nell", -.75f, .4f, 8, "").fear(.3f);
        face("nell", NELL, "Go on. I won't pull any more.").sad(.6f).joy(.4f);
        s = shot().see(-1.3f, 7.9f, -3.2f, 0, 7.6f, 13).to(-1.3f, 8.2f, -4.6f, 0, 6.8f, 13).great(Great.LEAVE, 2).secs(4).say("", "And it went. All of it, out to the very edge of the world."); s.who("nell", -.75f, .4f, 8, "").sad(.6f);
        face("warden", WARD, "You foolish girl! It will never come back!").angry(.8f).sad(.4f);
        s = shot().see(1.9f, 7.45f, 3.2f, .1f, 6.75f, 0).to(1.7f, 7.4f, 2.9f, .1f, 6.75f, 0).secs(4).say("", "We waited for an hour. Then for two. Bo played the song, right through to the end."); s.who("bo", .55f, .9f, -10, "play").hold(1); s.who("nell", -.6f, .5f, 30, "sit").sad(.5f); s.who("captain", -1.6f, -.9f, 10, ""); crowd(s, 1.8f, -2, 0, 5, "", 0);
        on(7); s = shot().see(-20, 9, -10, 3, 3, 16).to(-26, 12, -14, 3, 3, 18).sea(2.2f).secs(4.6f).say("", "After six hours the sea came home, all by itself. It lifted the ships off the sand, very gently."); s.who("nell", 0, 1.6f, 0, "").joy(.6f); s.who("captain", 1.3f, .8f, 0, "wave").joy(1); crowd(s, 1.2f, -1, 0, 6, "cheer", 0);
        on(53); if (e == 3) { s = shot().see(-1.6f, 8.6f, -3.4f, .6f, 6.9f, 13).to(-2.0f, 8.9f, -4.2f, .6f, 7.0f, 13).wide(.95f).sea(5.2f).guest(Great.CRAB, -4.6f, 4.7f, 17.5f, 175).guest(Great.OCTOPUS, 2.4f, 4.2f, 19, 180).guest(Great.EEL, 7.6f, 6.6f, 14.5f, 215).guest(Great.ANGLER, -11.5f, 4.6f, 24, 165).guest(Great.SKUA, -3.0f, 14.5f, 24, 180).sight("boat", 2.4f, 10.3f, 17.6f, 1.9f, .9f).sight("red boat", -11.5f, 8.8f, 24.5f, 1.2f, .9f).sight("red boat", 9.5f, 5.0f, 21, .9f, 1).secs(5).say("", "And with it came all the animals I had set free. They carried the last ships home on their backs!"); s.who("nell", -2f, 2.4f, 0, "wave").joy(1); s.who("bo", -1.1f, 2.6f, 0, "wave").joy(1);
            if (gone > 0) { s = shot().see(-1.2f, 8.3f, -3.6f, .1f, 6.1f, .9f).to(-.9f, 8.1f, -3.0f, .1f, 6.1f, .9f).sea(5.2f).sight("lost things", .05f, 6.0f, .2f, .15f, .95f).secs(5.4f).say("", "On the quay lay a cap, a shoe and a pipe. They belonged to the people we had lost. The sea had brought them back to us."); s.who("captain", .7f, 2.0f, 195, "look").sad(1); s.who("nell", -.6f, 1.8f, 165, "look").sad(1); } }
        else names(v, gone);
        face("captain", CAP, number(all) + ".").joy(.8f); last().secs(2); face("captain", CAP, "And you, Nell.").joy(1);
        face("cook", COOK, "And the pot.").joy(1); last().secs(1.8f);
        s = shot().see(-1.2f, 7.5f, -2.0f, .1f, 6.8f, 2).to(-1.8f, 8.2f, -4.4f, .1f, 6.6f, 3).sea(5.2f).secs(5).say("", "Since that day the sea goes out and comes back, twice a day, all over the world."); s.who("nell", -.3f, 1.4f, 0, "sit").joy(.5f); s.who("bo", .5f, 1.4f, 0, "sit").joy(.6f);
        if (e == 1) { eye("It comes to look at us. It isn't quite sure yet whether it can trust us."); }
        else if (e == 2) { s = shot().see(1.8f, 7.2f, 5.2f, 0, 6.6f, 1.6f).sea(5.2f).fx(SPLASH, .4f, 5.4f, 3.6f).secs(4.6f).say("", "It comes to visit us. When Bo plays, it comes right up to our feet."); s.who("bo", .4f, 1.5f, 10, "sit").hold(1).joy(1); s.who("nell", -.4f, 1.5f, 0, "sit").joy(1); }
        else { look = night(); s = shot().see(-1.8f, 8.0f, -4, 0, 8.2f, 13).to(-1.4f, 7.8f, -2.8f, 0, 8.8f, 13).great(Great.WAIT, 2).secs(5.4f).say("", "And once a year it stands up at the quay and waits for me. We are friends now."); s.who("nell", -.9f, .4f, 8, "wave").joy(1); }
        if (v.finds() >= 41) { look = null; held("bo", BO, "The painting is whole! That's the whole town, putting the chain on the sea. Look how sad it is.", 7).sad(.3f); face("nell", NELL, "We'll hang it up where everybody can see it. So that nobody ever does it again.").joy(.5f); }
    }
    /** Those who are missing are not passed over. */
    private void names(Save v, int gone) { if (gone > 0) round("captain", "", gone < 8 ? "That evening we read out the names of everybody we had lost." : "That evening we read out the names of everybody we had lost. It took until dark.", "look").sad(1).hold(5); }
}
