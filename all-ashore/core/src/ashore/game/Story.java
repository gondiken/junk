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
    public static final int DRY = 0, SIGNS = 1, WAVE = 2, HIGH = 3, SPLASH = 1, ROPE = 2, GONE = 3, EYE = 4, HOOK = 5, FIRE = 6, GLOW = 7;
    /** One picture that moves: where the eye goes from and to, who is there, and what is said. */
    public static final class Shot { public int stage, duo, tide, fx, great, mode, act; public float secs = 3.5f, level = -3, fov = .7f, roll; public float[] a, b, p; public String who = "", words = ""; public Paint.Look look; public final List<Act> acts = new ArrayList<Act>();
        Shot see(float... v) { a = v; b = v; return this; } Shot to(float... v) { b = v; return this; } Shot say(String w, String t) { who = w; words = t; return this; } Shot duo(int d) { duo = d; return this; } Shot tide(int t) { tide = t; return this; } Shot sea(float l) { tide = HIGH; level = l; return this; } Shot fx(int k, float... at) { fx = k; p = at; return this; } Shot secs(float s) { secs = s; return this; } Shot look(Paint.Look l) { look = l; return this; } Shot wide(float f) { fov = f; return this; } Shot roll(float r) { roll = r; return this; } Shot great(int m, float x) { great = 1; mode = m; act = (int) x; return this; }
        Act who(String w, float x, float z, float turn, String clip) { Act q = new Act(); q.who = w; q.x = x; q.z = z; q.turn = (float) Math.toRadians(turn); q.clip = clip; acts.add(q); return q; } }

    private final List<Shot> out = new ArrayList<Shot>(); private int stage; private Paint.Look look;
    private Shot shot() { Shot s = new Shot(); s.stage = stage; s.look = look; out.add(s); return s; }
    private void on(int n) { stage = n; look = null; }
    /** Some of those who follow, standing about. */
    private static void crowd(Shot s, float x, float z, float turn, int n, String clip, float fear) { for (int i = 0; i < n; i++) s.who("p" + (i * 3 + 1), x + (i % 3 - 1) * 1.05f + .2f * (i / 3 % 2), z - (i / 3) * .9f, turn + (i * 37 % 40 - 20), i % 3 == 1 ? "" : clip).fear(fear); }

    private static final String NELL = "Nell", PIM = "Pim", CAP = "Captain";
    public static final String[] NAME = {"", "Net mender", "Stoker", "Diver", "Bell girl", "Fiddler", "Sailmaker", "Keeper"}, KEY = {"", "netwife", "stoker", "diver", "bellgirl", "fiddler", "sailmaker", "keeper"};
    public static final String[] GIFT = {"", "Your rope reaches further.", "You can drag heavy crates on dry sand.", "You can hold your breath twice as long.", "You see the water coming sooner.", "Creatures move more slowly while the fiddle plays.", "Hold a direction in the air, and you glide.", "One more heart."};
    public static final String[] TORN = {"", "The claw: your hook now breaks boards.", "The spark: what you hook, strikes all around it.", "The ink: when you are hurt, you are hidden for a while.", "The light: jaws in the dark notice you later.", "The feather: you jump further and fall softly.", ""};
    public static final String[] FREED = {"", "Crabs leave your people alone now.", "Eels take their time now.", "An arm catches you once on every stretch.", "A light shows you the water sooner.", "The bird fetches you out of the water, once on every stretch.", ""};
    public static final String[] BEAST = {"", "The house that walks", "The eel in the boiler", "The one with eight arms", "The light below", "The old bird", "The sea"};
    public static final String[] LAND = {"The ferry", "The fishing boats", "The steamer", "The lightship", "The trench", "The wall", "The harbour"};

    private static Paint.Look night() { Paint.Look l = new Paint.Look(); l.sky(.4f, .5f, .15f, .8f, 0xf8f4d0, 0x9ac0d8, 0x3c6aa0, 0x223c78, 0x141f50, 0x0a0e2c).sun(-2.3f, .7f, .85f).air(0x1a2a58, .012f).bed(ashore.gfx.Mat.SAND4, 1, .2f, 0); return l; }

    /** What is told before a stretch is played for the first time. */
    public static List<Shot> before(int n, Save v) { Story s = new Story(); s.pre(n, v); return s.out; }
    /** What is told after a stretch. */
    public static List<Shot> after(int n, Save v) { Story s = new Story(); s.post(n, v); return s.out; }

    private void pre(int n, Save v) {
        Shot s; on(n);
        switch (n) {
            case 0: {
                Paint.Look nt = night(); look = nt; s = shot().see(-15, 8.4f, 9, -3.4f, 4.9f, 0).to(-11, 6.8f, 5.6f, -3.8f, 5, 0).sea(2.9f).secs(4.6f).say("", "The night ferry. Nell and her little brother Pim are going home."); s.who("nell", -3.9f, .7f, -90, "idle1"); s.who("pim", -4.2f, -.4f, -80, "").hold(1).joy(1); crowd(s, 1.6f, .6f, 200, 5, "", 0);
                s = shot().see(-8.4f, 5.6f, 1.9f, -4.1f, 5.05f, 0).to(-7.8f, 5.6f, 1.4f, -4.1f, 5.05f, 0).sea(2.9f).say(PIM, "Look, Nell! It can swim!"); s.who("pim", -4.3f, -.4f, -60, "laugh").hold(1).joy(1); s.who("nell", -4, .6f, -120, "").joy(.6f);
                s = shot().see(-9.6f, 4.9f, 3.6f, -5.4f, 4.2f, -.2f).to(-9.2f, 4.5f, 3.2f, -5.8f, 3.7f, -.4f).sea(2.9f).roll(.16f).fx(SPLASH, -6.6f, 3f, -.5f).secs(2.4f).duo(2).say(NELL, "Pim!"); s.who("nell", -4.5f, .3f, -100, "point").fear(1);
                s = shot().see(-1.6f, 6.6f, 2.6f, -5.4f, 4.9f, -.2f).to(-2, 6.4f, 2.2f, -6, 4.7f, -.4f).sea(2.9f).fx(ROPE, -11, 2.5f, -.8f).secs(3.6f).say("", "She threw her hook after him."); s.who("nell", -4.2f, .2f, -90, "pull").fear(1);
                s = shot().see(-3, 13, -1, -11, 3, -.9f).to(-4, 11.6f, -1, -12, 3, -.9f).sea(2.9f).duo(1).fx(ROPE, -13, 2, -.9f).secs(4.2f).say("", "Something took it. Something very big."); s.who("nell", -4.2f, .2f, -90, "pull").fear(1);
                look = null; s = shot().see(-13, 8, -13, 2, 3.4f, 8).to(-20, 13, -18, 2, 3.4f, 10).secs(5).say("", "And in the morning there was no sea."); s.who("nell", -3.6f, .4f, -20, "").sad(1); crowd(s, 1.8f, 1.4f, 10, 6, "point", .5f);
                s = shot().see(-8, 2.8f, 6, .4f, 1.4f, 10.5f).to(-7.4f, 2.6f, 7, .8f, 1.4f, 11.5f).secs(3.8f).say("Man", "Sand! We can walk home!"); s.who("p2", -.8f, 7.6f, 0, "").to(-.6f, 13, 1.6f).joy(1); s.who("p7", .9f, 7.2f, 0, "").to(1, 12.2f, 1.5f).joy(1); s.who("p8", 2.1f, 7.6f, 10, "").to(2.6f, 12, 1.4f).joy(1);
                s = shot().see(2.4f, 7.2f, -5.5f, 0, 4.4f, 14).tide(SIGNS).secs(4).say(CAP, "Back! Up here! Run!"); s.who("captain", 1.3f, 2.4f, 5, "wave").fear(.6f); s.who("nell", -.6f, 2.5f, 0, "").fear(1); s.who("p2", -.3f, 14, 180, "").to(0, 7, 4.6f).fear(1); s.who("p7", 1.3f, 13, 180, "").to(1, 6.6f, 4.4f).fear(1);
                s = shot().see(2.4f, 7.4f, -5.5f, 0, 4.6f, 14).tide(WAVE).secs(5).say("", "The water came back, as high as a house. Then it was gone again."); s.who("captain", 1.3f, 1.4f, 5, "").fear(1); s.who("nell", -.6f, 1.6f, 0, "").fear(1); crowd(s, -2.6f, 1.6f, 20, 5, "", 1);
                s = shot().see(-1.2f, 5.9f, 5.4f, .7f, 5.45f, 1.6f).to(-.9f, 5.9f, 5, .7f, 5.45f, 1.6f).secs(5).say(CAP, "On the sand, nobody lives through that. On a ship we do."); s.who("captain", 1.1f, 1.4f, -30, "talk"); s.who("nell", -.3f, 1.1f, 40, ""); crowd(s, 2.9f, -.8f, 200, 3, "", .4f);
                s = shot().see(-3.6f, 7.4f, -4.2f, 1.5f, 5.4f, 9).to(-3, 7.2f, -3.4f, 1.8f, 5.6f, 12).secs(5.4f).say(CAP, "That night threw us far out. The harbour is weeks away, up there. We go from ship to ship, all of us."); s.who("captain", .9f, 1.9f, 0, "point"); s.who("nell", -.3f, 1.7f, 0, "");
                s = shot().see(.6f, 5.75f, 4.3f, -.1f, 5.5f, 1.5f).to(.4f, 5.75f, 3.7f, -.1f, 5.55f, 1.5f).secs(4.6f).fx(HOOK).say(NELL, "I still have the other hook. I'll go first and open the way. And I'll find Pim."); s.who("nell", -.1f, 1.5f, 12, "").angry(.5f); break; }
            case 3: s = shot().see(-3.4f, 5.9f, 4.6f, .6f, 4.8f, 0).secs(4.6f).say(CAP, "Thirty-six. I count them every night, and every morning."); s.who("captain", .9f, .6f, -30, "talk"); s.who("nell", -.6f, .9f, 60, ""); crowd(s, 1.7f, -.8f, 0, 6, "", .2f);
                s = shot().see(1.3f, 5, 4.2f, 0, 4.75f, 1.5f).secs(3.4f).say(NELL, "I count one."); s.who("nell", 0, 1.5f, 15, "look").hold(9).sad(.5f); break;
            case 12: s = shot().see(-3, 5.4f, 4.4f, .2f, 4.6f, .4f).secs(4.6f).say("Child", "When you were little, was the sea always there?"); s.who("p18", .5f, 1, -50, "").at(3.7f); s.who("nell", -.5f, .9f, 60, "").joy(.2f);
                s = shot().see(1.3f, 5, 4.2f, 0, 4.75f, 1.5f).secs(3.6f).say(NELL, "Every day. I never once looked at it."); s.who("nell", 0, 1.5f, 15, "").sad(.4f); break;
            case 18: s = shot().see(-3.4f, 5.9f, 4.6f, .6f, 4.8f, 0).secs(4.8f).say("Woman", "They dug a hole in the sand, to drink. It was full of salt, and it was warm."); s.who("p7", .9f, .6f, -30, "talk"); s.who("nell", -.6f, .9f, 60, ""); crowd(s, 1.7f, -.8f, 0, 4, "", .3f); break;
            case 26: s = shot().see(-3.4f, 5.9f, 4.6f, .6f, 4.8f, 0).secs(4.8f).say(CAP, "The water came three times today. Yesterday, when you slept, not once."); s.who("captain", .9f, .6f, -30, "talk"); s.who("nell", -.6f, .9f, 60, "").fear(.3f); break;
            case 34: s = shot().see(1.3f, 5, 4.2f, 0, 4.75f, 1.5f).secs(4.2f).say(NELL, "They stop talking now when I come near."); s.who("nell", 0, 1.5f, 15, "").sad(.6f); crowd(s, -1.8f, -1.5f, 200, 4, "", .3f); break;
            case 42: s = shot().see(-3.4f, 5.9f, 4.6f, .6f, 4.8f, 0).secs(4.8f).say(CAP, "My ship lies down there somewhere. I was the last one off, as one should be."); s.who("captain", .9f, .6f, -30, "talk").sad(.5f); s.who("nell", -.6f, .9f, 60, ""); break;
            case 51: s = shot().see(-3, 5.8f, 4.4f, .3f, 4.8f, 0).secs(5).say(NELL, "It comes to me. Then I'll run along the quay, alone, and draw it off while you get ready."); s.who("nell", -.4f, .9f, 50, "talk"); s.who("captain", .9f, .5f, -40, "").fear(.4f); crowd(s, 1.9f, -.9f, -10, 5, "", .4f); break;
            case 6: s = shot().see(-2.8f, 5.9f, 4.4f, .6f, 4.9f, 0).secs(5).say(CAP, "Go ahead of us, Nell. When you ring the bell, we run."); s.who("captain", .9f, .6f, -30, "talk"); s.who("nell", -.6f, .9f, 60, ""); crowd(s, 1.6f, -.8f, 0, 6, "", .3f);
                s = shot().see(3, 8, -6.5f, 0, 2, 14).to(2.4f, 7.6f, -5.5f, 0, 2, 16).secs(4).say(CAP, "Only when the sand is dry. And keep the crabs off us."); s.who("nell", -.4f, 2.2f, 0, ""); break;
            case 7: s = shot().see(-15, 9, -9, 3, 3, 14).to(-11, 8, -8, 3, 3.4f, 18).secs(4.8f).say("", "Eleven days later. The fishing boats."); s.who("nell", 0, 2, 0, "idle1"); crowd(s, 0, .4f, 0, 5, "", 0);
                s = shot().see(1.5f, 4.9f, 4.8f, .1f, 4.75f, 1.7f).to(1.1f, 4.9f, 4.1f, .1f, 4.75f, 1.7f).secs(4.4f).say(NELL, "Pim's cap. It lay on the sand as if somebody had put it there."); s.who("nell", 0, 1.7f, 25, "look").hold(0).sad(1);
                s = shot().see(-2.4f, 5.2f, 4.4f, .5f, 4.7f, .8f).secs(4.2f).say(CAP, "The sea never puts things down, child. It drops them."); s.who("captain", 1.2f, .9f, -40, "talk"); s.who("nell", -.1f, 1.4f, 70, "look").hold(0).sad(.6f); break;
            case 14: s = shot().see(-6, 4.6f, 4, 0, 2.4f, 16).to(-3.5f, 3.4f, 6.5f, 0, 2.8f, 16).great(Great.WAIT, 0).secs(4.6f).say("", "At night, a house walked over the sand.");
                s = shot().see(4.6f, 3.4f, 10, 0, 3.1f, 16).to(3.6f, 3.4f, 11, 0, 3.4f, 16).great(Great.TELL, 0).duo(2).secs(4).say(CAP, "Whalers' irons in its back. No wonder it is angry.");
                s = shot().see(1.4f, 5, 4.4f, 0, 4.8f, 1.6f).secs(5.4f).fx(HOOK).say(NELL, "When it is stuck I can tear at its soft spot. Or stand at a post and pull its irons out."); s.who("nell", 0, 1.6f, 15, "").angry(.6f); break;
            case 15: s = shot().see(-18, 7, -12, 2, 5, 16).to(-14, 6, -9, 2, 5, 20).secs(4.8f).say("", "The steamer Halcyon. Her back is broken, and the only way is through her."); s.who("nell", 0, 2, 0, ""); crowd(s, 0, .4f, 0, 5, "", .2f);
                s = shot().see(-1.4f, 4.9f, 4.6f, 0, 4.7f, 1.7f).to(-1, 4.9f, 4, 0, 4.7f, 1.7f).secs(4).say(NELL, "His little boat. Dry again."); s.who("nell", 0, 1.7f, -20, "look").hold(1).sad(.8f);
                s = shot().see(0, 13, 2, 0, 0, 13).duo(1).fx(EYE, 0, .1f, 13).secs(3).say(NELL, "Who keeps giving me these?"); s.who("nell", 0, 2, 0, ""); break;
            case 22: s = shot().see(5, 4, 5, 0, 2, 17).to(3, 3.4f, 7, 0, 2, 17).great(Great.TELL, 0).secs(4).say("", "The boiler was cold. What lived in it was not.");
                s = shot().see(-1.6f, 5, 4.4f, 0, 4.7f, 1.6f).secs(4).say(NELL, v.great[1] == 2 ? "More irons. I know what to do about those." : "Tear, or pull out the irons. I have to choose again."); s.who("nell", 0, 1.6f, -15, "").angry(.6f); break;
            case 23: s = shot().see(-16, 8, -10, 3, 4, 18).to(-12, 7, -8, 3, 4, 22).secs(5).say("", "Five weeks. A field of bones, and a lightship in the mist."); s.who("nell", 0, 2, 0, ""); crowd(s, 0, .4f, 0, 5, "", .2f);
                s = shot().see(1.2f, 4.9f, 4.2f, 0, 4.7f, 1.7f).secs(3.8f).say(NELL, "His mitten. Every flood, one thing more."); s.who("nell", 0, 1.7f, 20, "look").hold(2).sad(.6f);
                s = shot().see(2.6f, 5.3f, 4.6f, -.3f, 4.8f, .8f).secs(4).say(CAP, "The sea took hundreds. Why does it only bring back his?"); s.who("captain", -1.1f, .9f, 40, "talk"); s.who("nell", .2f, 1.3f, -60, "").sad(.4f); break;
            case 30: s = shot().see(-6, 5, 3, 0, 4, 17).to(-4, 4, 5, 0, 4, 17).great(Great.WAIT, 0).secs(4.4f).say("", "It had wrapped itself round the lightship, because the lamp was warm.");
                s = shot().see(1.5f, 5, 4.4f, 0, 4.7f, 1.6f).secs(3.6f).say(NELL, "We need that lamp. After this it gets dark."); s.who("nell", 0, 1.6f, 15, ""); break;
            case 31: s = shot().see(-4.4f, 8, -9, 1, 2, 12).to(-3.6f, 9.4f, -8, 1, -1, 14).secs(5).say(CAP, "The trench. Round it is ten weeks. We have bread for two."); s.who("captain", 1, 2, 10, "point"); s.who("nell", -.3f, 2, 0, ""); crowd(s, 0, .4f, 0, 5, "", .5f);
                s = shot().see(2, 5.2f, 5, 0, 4.7f, 1.4f).secs(3.4f).say(NELL, "Then down."); s.who("nell", 0, 1.6f, 20, "").angry(.3f); s.who("captain", 1.4f, .6f, 0, "").sad(.4f); break;
            case 35: s = shot().see(-3.8f, 5.6f, 4.6f, .4f, 4.7f, 0).secs(4.6f).say("Man", "Down here too! The water comes wherever she goes!"); s.who("nell", -1.2f, 1.4f, 160, "").sad(.7f); s.who("p2", .5f, .4f, -40, "point").angry(1); crowd(s, 1.6f, -.6f, -30, 6, "talk", .4f);
                s = shot().see(2.6f, 5.4f, 3.6f, -.2f, 4.8f, .6f).secs(4.6f).say(CAP, "They have voted, Nell. You go one way. We go the other."); s.who("captain", -.9f, .4f, 40, "").sad(1); s.who("nell", .1f, 1, -140, "").sad(1);
                s = shot().see(-.6f, 6.4f, -4.5f, 0, 4, 9).to(-.6f, 7.4f, -6, 0, 4, 9).secs(5.4f).say("", "So she went on alone, with nobody's help but her own."); s.who("nell", 0, 0, 0, "").to(0, 2.6f, 1.1f).sad(1); break;
            case 37: s = shot().see(4, 9, -7, 0, 1, 14).to(3, 7, -5, 0, 2, 14).secs(4.6f).fx(GLOW, 0, 4, 21, 3, 5, 24, -2, 5, 26).say("Voices", "Which light is ours? Where is the way?");
                s = shot().see(1.6f, 5, 4.6f, 0, 4.8f, 1.2f).secs(3.6f).say(NELL, "They followed the wrong lights. They'll be eaten."); s.who("nell", 0, 1.3f, 20, "").fear(.6f);
                s = shot().see(-2.8f, 5.6f, 4.2f, .4f, 4.8f, .2f).secs(4.8f).say(CAP, "You came back for us. After that."); s.who("captain", 1, .4f, -40, "").sad(1); s.who("nell", -.4f, .8f, 60, ""); crowd(s, 1.8f, -.9f, -20, 5, "", 1); break;
            case 38: s = shot().see(2, 4.6f, 3, 0, 2.2f, 12).to(1, 3, 6, 0, 2, 14).fx(GLOW, 0, 4, 15).secs(4.8f).say(PIM, "Nell! Here I am! Come here!"); s.who("pim", 0, 13.6f, 180, "wave").at(0).ghost();
                s = shot().see(0, 2.4f, 8.6f, 0, 2.6f, 17).to(0, 2.4f, 9.6f, 0, 3, 17).great(Great.STRIKE, 0).duo(1).secs(2.6f).say("", "It was not Pim."); break;
            case 39: s = shot().see(-3.6f, 6.6f, -9, .5f, 6, 12).to(-3.4f, 6.4f, -9, .5f, 13, 19).secs(5).say("", "And then they were through, and it was day. And there was the wall."); s.who("nell", 0, 2, 0, ""); crowd(s, 0, .4f, 0, 6, "point", 0);
                on(40); s = shot().see(1.8f, 5, 4.6f, 0, 4.6f, 1).secs(3.8f).say("Child", "Is that grass? Up there?"); s.who("p18", .7f, 1.5f, 0, "point").joy(1); s.who("nell", -.4f, 1.3f, 0, "").joy(.6f); s.who("captain", -1.5f, .5f, 10, "").joy(.5f);
                s = shot().see(-1.4f, 4.9f, 4.3f, 0, 4.75f, 1.6f).secs(4).say(NELL, "His mouth organ. It can't have come up here by itself."); s.who("nell", 0, 1.6f, -20, "look").hold(3); break;
            case 44: { boolean f = v.has(Levels.FIDDLER), b = v.has(Levels.BELLGIRL); on(40); look = night();
                s = shot().see(-4.4f, 6, 3.4f, 0, 4.4f, .4f).to(-3.6f, 5.6f, 3.2f, 0, 4.4f, .4f).fx(FIRE, 0, 3.75f, .6f).secs(5).say("", f ? "On the ledge that night the fiddler played, and nobody was afraid." : "On the ledge that night they made a fire of deck chairs."); s.who("nell", -1.1f, .9f, 90, "sit"); s.who("captain", 1.2f, .7f, -90, "sit"); if (f) s.who("fiddler", .3f, -.8f, 0, "fiddle").joy(.6f); crowd(s, 1.6f, -1.1f, -20, 5, "sit", 0);
                s = shot().see(2.2f, 4.9f, 3, .9f, 4.4f, .4f).fx(FIRE, 0, 3.75f, .6f).secs(4.4f).say(CAP, "On land I shall sleep in a bed that does not lean."); s.who("captain", 1.2f, .5f, 0, "sit").joy(.6f); s.who("p18", 2, .1f, 10, "sit").joy(1);
                s = shot().see(-1.4f, 4.9f, 3.4f, -.6f, 4.3f, .8f).fx(FIRE, .4f, 3.75f, .6f).secs(5).say(NELL, "Cap, boat, mitten, mouth organ. Always his. Always where I am."); s.who("nell", -.6f, .8f, 20, "sit").hold(3); if (b) s.who("bellgirl", -1.6f, .3f, 60, "sit");
                s = shot().see(0, 12, 3, 0, 0, 12).duo(1).fx(EYE, 0, -4, 13).secs(3.4f).say("", "Far below, something listened."); break; }
            case 46: s = shot().see(-5, 4, 4, 0, 5, 17).to(-3, 3, 6, 0, 5, 17).great(Great.WAIT, 0).secs(4.4f).say("", "The top belonged to an old bird, and it had been shot at too.");
                s = shot().see(1.6f, 5, 4.4f, 0, 4.7f, 1.6f).secs(3.8f).say(NELL, v.freed() >= 3 ? "Hold still. I've done this before." : "One more. Then the harbour."); s.who("nell", 0, 1.6f, 15, "").angry(.3f); break;
            case 47: s = shot().see(-14, 8, -10, 2, 5, 18).to(-10, 7, -8, 2, 6, 24).secs(5).say("", "The harbour. Smoke, roofs, washing on a line."); s.who("nell", 0, 2, 0, ""); crowd(s, 0, .4f, 0, 6, "cheer", 0);
                s = shot().see(2, 5.2f, 4.6f, .2f, 4.7f, .8f).secs(4).say(CAP, "Why is the gate shut?"); s.who("captain", 1, .9f, 0, "").fear(.3f); s.who("nell", -.4f, 1.3f, 10, ""); break;
            case 48: s = shot().see(-3, 5, -5.4f, 0, 5.4f, 12).secs(5).say("Voice", "Go away! The water follows the girl! We have seen it!"); s.who("nell", -.3f, 1.6f, 0, "").sad(.6f); s.who("captain", 1, 1.2f, 0, "").angry(1);
                s = shot().see(1.4f, 5, 4.4f, 0, 4.75f, 1.6f).secs(4).say(NELL, "Then I'll open it from inside. For the others."); s.who("nell", 0, 1.6f, 15, ""); break;
            case 52: s = shot().see(-3.6f, 6, 4.4f, .3f, 4.8f, -.2f).secs(4.8f).say(CAP, "The gate is open. Go in front, Nell. It runs after you, so we run after it."); s.who("captain", .9f, .7f, -30, "talk").joy(.6f); s.who("nell", -.5f, 1, 60, ""); crowd(s, 1.7f, -.9f, -10, 6, "", .2f); break;
            case 53: s = shot().see(-3.4f, 8.2f, 3.4f, .2f, 7.2f, -2.4f).secs(4.4f).say(CAP, "Everybody is in. Come, child! Quick!"); s.who("captain", 1.1f, -4.6f, 0, "wave"); s.who("nell", -.1f, -1.2f, 170, ""); crowd(s, 2.6f, -5, 0, 6, "wave", .3f);
                s = shot().see(1.4f, 7.4f, 1.6f, 0, 7.1f, -1.4f).to(1.1f, 7.4f, 1.1f, 0, 7.1f, -1.4f).secs(4.8f).say(NELL, "My first hook is still in it, from that night. It never followed you. It is tied to me."); s.who("nell", 0, -1.4f, 15, "").sad(.4f);
                s = shot().see(-4, 7.6f, -4.6f, .4f, 9, 13).to(-3, 7.4f, -4, .4f, 10, 13).great(Great.WAIT, 0).duo(1).secs(4.4f).say("", "And the sea stood up."); s.who("nell", 0, -.4f, 0, "").fear(.6f);
                s = shot().see(3, 8, -4.4f, 0, 9.4f, 13).great(Great.WAIT, 0).secs(5.6f).say(NELL, "One hard pull, and it never takes anybody again. Or I take my hook out, and trust it."); s.who("nell", -.2f, -.6f, 0, ""); break;
            default:
        }
    }

    private void friend(int f, int group, int stage, String says, String without, String both) {
        on(stage); boolean a = f > 0, b = group == 1; Shot s = shot().see(-2.8f, 5.6f, 4.2f, .3f, 4.8f, .2f).secs(5); if (a) { s.say(NAME[f], b ? both : says); s.who(KEY[f], .9f, .8f, -30, "talk").joy(.5f); } else if (b) s.say("Woman", without); else s.say(CAP, "Nobody. We were too late for all of them."); s.who("nell", -.6f, 1, 50, "").sad(a || b ? 0 : 1); if (b) crowd(s, 1.8f, -.7f, -20, 6, "", .2f); if (!a && !b) s.who("captain", 1, .6f, -30, "").sad(1);
    }

    private void post(int n, Save v) {
        Shot s; on(n);
        switch (n) {
            case 1: on(1); s = shot().see(1.4f, 5.6f, 4.4f, 0, 5, 1.6f).to(1, 5.4f, 3.8f, 0, 5, 1.6f).secs(4.6f).say(NELL, "A marble, here on the deck. Pim had forty-one of them in his pocket."); s.who("nell", 0, 1.6f, 20, "look").hold(9).sad(.5f);
                s = shot().see(-2.4f, 5.4f, 4.2f, .3f, 4.8f, .8f).secs(4).say(CAP, "The water took him. Now it leaves his marbles? Strange water."); s.who("captain", 1.1f, .8f, -40, "talk"); s.who("nell", -.2f, 1.4f, 70, "").sad(.5f); break;
            case 10: friend(v.has(1) ? 1 : 0, v.group[0], 11, "My nets are gone, but I can still tie. Give me that rope.", "The mast fell with the net mender on it. She was calling us over to it.", "Both of us in one tide! Give me that rope, girl, I'll make it longer."); break;
            case 14: if (v.great[1] == 1) { s = shot().see(-3, 3, 9, 0, 1, 17).secs(4.4f).say("", "It lay down, and the lamps in its windows went out."); s.great(Great.LEAVE, 1); s.who("nell", -1.6f, 12.4f, 20, "").at(0).sad(.6f); s = shot().see(1.2f, 5, 4.2f, 0, 4.7f, 1.6f).secs(4).fx(HOOK).say(NELL, "I took its claw. It cuts through anything."); s.who("nell", 0, 1.6f, 15, ""); }
                else { s = shot().see(-4, 3, 8, 1, 2.6f, 17).secs(4.4f).say("", "The irons fell out. It stood still for a while, and looked at her."); s.great(Great.WAIT, 2); s.who("nell", -1.6f, 12, 20, "").at(0); s = shot().see(-2.4f, 5.4f, 4.4f, .3f, 4.8f, .8f).secs(4).say(CAP, "The small ones let us pass now. They have heard."); s.who("captain", 1.1f, .8f, -40, "talk"); s.who("nell", -.2f, 1.4f, 70, "").joy(.6f); } break;
            case 19: friend(v.has(2) ? 2 : 0, v.group[1], 20, "Thirty years I shovelled coal. I can help you pull.", "The stoker held the valve so that we could get out. He held it to the end.", "She came for me and for them. Need somebody strong, girl?"); break;
            case 20: if (v.has(3)) { on(21); s = shot().see(2.6f, 5.4f, 4.4f, -.2f, 4.8f, .8f).secs(5.4f).say("Diver", "I was down there when it went. That was no tide. It jumped, like a cat you step on."); s.who("diver", -1, .8f, 40, "talk"); s.who("nell", .4f, 1.3f, -60, ""); } break;
            case 22: if (v.great[2] == 1) { s = shot().see(-3, 3, 9, 0, 1, 17).secs(4).say("", "It went dark in there. Her fingers would not stop tingling."); s.who("nell", -1, 12, 20, "look").at(0); } else { s = shot().see(-4, 3, 8, 1, 2, 17).secs(4).say("", "It lit up from end to end, once, like a town at night. Then it swam into the sand."); s.who("nell", -1, 12, 20, "").at(0).joy(.6f); } break;
            case 27: on(28); if (v.has(4)) { s = shot().see(-2.6f, 5.4f, 4.2f, .3f, 4.7f, .7f).secs(5.6f).say("Bell girl", "I wrote down every water, Nell. It comes to where you are. Every time."); s.who("bellgirl", .9f, .9f, -40, "talk").sad(.3f); s.who("nell", -.4f, 1.2f, 60, "").fear(.5f); }
                else { s = shot().see(-2.6f, 5.4f, 4.2f, .3f, 4.7f, .7f).secs(6).say(CAP, "The bell girl kept a book. It says: the water comes to where the girl with the hook is."); s.who("captain", 1, .7f, -40, "talk"); s.who("nell", -.4f, 1.2f, 60, "").fear(.7f).sad(.6f); }
                s = shot().see(1.2f, 4.9f, 4.1f, 0, 4.7f, 1.6f).secs(3).say(NELL, "Don't tell the others."); s.who("nell", 0, 1.6f, 15, "").fear(.4f); break;
            case 30: if (v.great[3] == 1) { s = shot().see(-3, 3, 9, 0, 1, 17).secs(4).say("", "It let go of the lamp last of all."); s.great(Great.LEAVE, 1); s.who("nell", -1.6f, 12, 20, "").at(0).sad(.6f); } else { s = shot().see(-4, 3, 8, 1, 3, 17).secs(4.4f).say("", "One arm touched her face, very lightly. Then it handed her the lamp."); s.great(Great.WAIT, 2); s.who("nell", -1.2f, 12, 20, "").at(0).joy(.5f); } break;
            case 34: if (v.has(5)) { on(35); s = shot().see(2.6f, 5.4f, 4.2f, -.2f, 4.8f, .8f).secs(4.8f).say("Fiddler", "Nothing down here is wicked. It only listens badly."); s.who("fiddler", -1, .8f, 40, "fiddle"); s.who("nell", .4f, 1.3f, -60, ""); } break;
            case 37: on(37); s = shot().see(-3, 5.8f, 4.4f, .3f, 4.8f, 0).secs(5).say("Man", "I was the one who shouted. I'm sorry."); s.who("p2", .8f, .6f, -40, "").sad(1); s.who("nell", -.5f, 1, 60, ""); crowd(s, 1.9f, -.8f, -20, 5, "", 0);
                s = shot().see(1.6f, 5, 4.4f, 0, 4.75f, 1.4f).secs(4.4f).say(NELL, "You weren't wrong. It does come where I go."); s.who("nell", 0, 1.4f, 15, "").sad(.6f);
                s = shot().see(-2.8f, 5.6f, 4.2f, .4f, 4.8f, .2f).secs(5.6f).say(CAP, "And without you nobody hangs a rope. We had dry sand for three days, and we got nowhere."); s.who("captain", 1, .4f, -40, "talk"); s.who("nell", -.4f, .8f, 60, ""); break;
            case 38: s = shot().see(-3, 3, 9, 0, 1, 17).secs(4.4f).say("", v.great[4] == 1 ? "She cut its light off and took it with her. For one more day the light spoke with Pim's voice." : "When the irons were out, it stopped using his voice. It lit the way up."); s.who("nell", -1.2f, 12, 20, "").at(0).sad(.5f); break;
            case 43: if (v.has(6)) { on(45); s = shot().see(-2.6f, 5.4f, 4.2f, .3f, 4.7f, .7f).secs(4.6f).say("Sailmaker", "Your coat, my last good sail, and forty stitches. Now fall slowly."); s.who("sailmaker", .9f, .9f, -40, "talk").joy(.7f); s.who("nell", -.4f, 1.2f, 60, "").joy(.6f); } break;
            case 46: s = shot().see(-4, 3, 8, 1, 4, 17).secs(4.4f).say("", v.great[5] == 1 ? "There was a nest. Nobody said anything about it." : "It opened its wings, and for a while she stood in its shade."); if (v.great[5] == 2) s.great(Great.WAIT, 2); s.who("nell", -1.4f, 12, 20, "").at(0).sad(v.great[5] == 1 ? 1 : 0); break;
            case 50: on(51); s = shot().see(-2.6f, 5.4f, 4.2f, .3f, 4.7f, .7f).secs(6).say(v.has(7) ? "Keeper" : CAP, v.has(7) ? "I saw it from the tower, that night. A hook went into the water, and the water leapt away." : "The keeper's book says: a hook went into the water that night, and the water leapt away."); s.who(v.has(7) ? "keeper" : "captain", .9f, .8f, -40, "talk"); s.who("nell", -.4f, 1.2f, 60, "").fear(.8f);
                s = shot().see(0, 13, 2, 0, 0, 13).duo(1).fx(EYE, 0, .1f, 13).secs(3).say(NELL, "It isn't water. It's somebody."); break;
            case 53: ending(v); break; default:
        }
    }

    private void ending(Save v) {
        Shot s; int e = v.ending(); on(53);
        if (e == 0) {
            s = shot().see(-1.4f, 8.3f, -6, 0, 7.6f, 13).great(Great.LEAVE, 1).secs(4.6f).say("", "It fell like rain, all at once, and did not get up again."); s.who("nell", 0, -.6f, 0, "").sad(.6f);
            s = shot().see(-3.6f, 8.4f, 3.4f, 0, 7.2f, -2).secs(4.2f).say(CAP, "It's over! Dry land! Dry land for ever!"); s.who("captain", .8f, -1.6f, 0, "cheer").joy(1); s.who("nell", -.6f, -.6f, 0, "").sad(1); crowd(s, 1.8f, -3, 0, 6, "cheer", 0);
            on(7); s = shot().see(-20, 12, -12, 3, 3, 16).to(-26, 16, -16, 3, 3, 18).secs(5.6f).say("", "No waves came any more. No fish. And by the second summer, no rain.");
            on(53); s = shot().see(1.4f, 7.4f, 1.6f, 0, 7.1f, -1.4f).secs(5.6f).say("", "And nothing of Pim's ever lay on the sand again. Nell keeps his cap."); s.who("nell", 0, -1.4f, 15, "look").hold(0).sad(1); return;
        }
        s = shot().see(-1.4f, 8.3f, -6, 0, 8.4f, 13).great(Great.WAIT, 0).secs(4.6f).say("", "The hook came out. The great eye looked at her for a long time."); s.who("nell", 0, -.6f, 0, "").fear(.3f);
        on(7); s = shot().see(-20, 9, -10, 3, 3, 16).to(-26, 12, -14, 3, 3, 18).sea(2.2f).secs(5.6f).say("", "Then the sea went home, and lay down, and the ships began to float."); s.who("nell", 0, 1.6f, 0, "").joy(.6f); s.who("captain", 1.3f, .8f, 0, "wave").joy(1); crowd(s, 1.2f, -1, 0, 6, "cheer", 0);
        on(53); if (e == 1) { s = shot().see(1.6f, 7.4f, 4.6f, 0, 7, 1.4f).sea(5.2f).secs(6).say("", "Every morning one marble lies on the harbour steps. It is still looking for him."); s.who("nell", 0, 1.4f, 15, "look").hold(9).sad(.4f); s = shot().see(0, 18, 0, 0, 5, 16).sea(5.2f).duo(1).fx(EYE, 0, 5.2f, 17).secs(4).say("", "It was not yet sure that it could trust us."); return; }
        s = shot().see(-1.6f, 7.5f, -1.8f, .3f, 6.5f, 4).sea(5.2f).fx(SPLASH, .4f, 5.4f, 5.6f).secs(4.4f).say(PIM, "Nell! It has such a big eye!"); s.who("pim", .4f, 3, 180, "wave").joy(1); s.who("nell", -.2f, .2f, 0, "").joy(1);
        s = shot().see(-1.5f, 7.5f, -2.3f, .1f, 6.9f, .8f).to(-1.1f, 7.4f, -1.7f, .1f, 6.95f, .8f).sea(5.2f).secs(4.8f).say(NELL, "You're dry. Pim, you're completely dry."); s.who("pim", .36f, .82f, -95, "hug").joy(1); s.who("nell", -.3f, .78f, 88, "hug").joy(1);
        if (e == 3) { s = shot().see(-5, 9.4f, -5, .4f, 5.8f, 8).to(-6, 10.6f, -6.4f, .4f, 5.8f, 8).sea(5.2f).fx(GLOW, -5, 7, 14, 1, 7, 18, 6, 7, 14).secs(6).say("", "And behind him, with their lamps still burning, came everyone the water had ever taken."); s.who("nell", -2f, 2.4f, 0, "wave").joy(1); s.who("pim", -1.1f, 2.6f, 0, "wave").joy(1); for (int i = 0; i < 9; i++) s.who("p" + (20 + i), -5 + i * 1.3f, 9 + (i * 5 % 4) * 1.4f, 180, i % 2 == 0 ? "wave" : "").to(-4 + i * 1.05f, 5.4f + (i * 5 % 4) * .9f, .9f).at(5.0f).joy(1); }
        else { s = shot().see(-5, 9.4f, -5, .4f, 6, 8).sea(5.2f).secs(5.2f).say("", "It gave Pim back. The others it still keeps. It does not trust us with everybody yet."); s.who("nell", -2f, 2.4f, 0, "").joy(.6f); s.who("pim", -1.1f, 2.6f, 0, "wave").joy(1); }
        if (e != 3 && v.gone() > 0) { on(53); s = shot().see(-3.6f, 8.4f, 3.4f, 0, 7.2f, -2).secs(5.4f).say("", v.gone() < 8 ? "That evening they read out the names of those who were missing." : "That evening they read out the names. It took until dark."); s.who("captain", .8f, -1.6f, -20, "look").sad(1); s.who("nell", -.6f, -.8f, 20, "").sad(.8f); s.who("pim", -1.1f, -.7f, 30, "").sad(.4f); crowd(s, 1.8f, -3, 0, 6, "", .3f); }
        else if (e != 3) { on(53); s = shot().see(-3.6f, 8.4f, 3.4f, 0, 7.2f, -2).secs(4.6f).say(CAP, "I have counted three times. Nobody is missing."); s.who("captain", .8f, -1.6f, -20, "talk").joy(1); s.who("nell", -.6f, -.8f, 20, "").joy(.8f); s.who("pim", -1.1f, -.7f, 30, "laugh").joy(1); crowd(s, 1.8f, -3, 0, 6, "cheer", 0); }
        if (v.finds() >= 41) { s = shot().see(1.4f, 7.4f, 3.4f, 0, 6.9f, .8f).sea(5.2f).secs(4.6f).say(PIM, "Thirty-nine, forty, forty-one. All there!"); s.who("pim", .3f, .8f, 20, "look").hold(9).joy(1); s.who("nell", -.5f, .6f, 40, "laugh").joy(1); }
    }
}
