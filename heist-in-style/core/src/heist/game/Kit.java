package heist.game;

import heist.gfx.*;

/** All the small things that move, made once and shared by every building. */
final class Kit {
    final People people; final Thing[] door = new Thing[4], lock = new Thing[3], key = new Thing[3], loot = new Thing[40];
    final Thing shutter = new Thing(), ray = new Thing(), pendulum = new Thing(), hands = new Thing(), handle = new Thing(), receiver = new Thing(), puff = new Thing(), camera = new Thing(), sausage = new Thing(), car = new Thing(), cable = new Thing(), weight = new Thing(), tyre = new Thing(), trolley = new Thing(), wheel = new Thing(), chair = new Thing();
    final Thing hip = new Thing(), aid = new Thing(), cap = new Thing(), badge = new Thing(), belt = new Thing(), torch = new Thing(), flatCap = new Thing(), scope = new Thing(), picks = new Thing(), tail = new Thing(), pack = new Thing(), magnet = new Thing(), bun = new Thing(), glasses = new Thing(), stick = new Thing(), bag = new Thing(), braces = new Thing(), line = new Thing(), cup = new Thing(), tooth = new Thing();
    final Thing dogBody = new Thing(), dogHead = new Thing(), dogNeck = new Thing(), dogTail = new Thing(), dogUp = new Thing(), dogLow = new Thing(), dogPaw = new Thing();

    Kit(Files f) {
        people = new People(f);
        for (int i = 0; i < 4; i++) { Thing t = door[i] = new Thing(); if (i == 0) { t.of(Thing.WOOD, 1.5f).box(0, 1.02f, .46f, .05f, 1.98f, .90f, .02f); t.of(Thing.METAL, 3).ball(.05f, 1.0f, .84f, .03f, .03f, .03f, 0).ball(-.05f, 1.0f, .84f, .03f, .03f, .03f, 0).box(0, .3f, .02f, .06f, .10f, .03f).box(0, 1.7f, .02f, .06f, .10f, .03f); } else { t.of(Thing.METAL, .9f).box(0, 1.02f, .46f, .08f, 1.98f, .90f, .02f); t.of(Thing.METAL, 1.6f).rod(.018f, 0, .1f, .2f, 0, 1.95f, .2f).rod(.018f, 0, .1f, .72f, 0, 1.95f, .72f).box(0, 1.02f, .86f, .09f, .5f, .06f); } }
        for (int i = 0; i < 3; i++) { Thing t = lock[i] = new Thing(); t.of(Thing.METAL, 1.4f).box(0, 0, 0, .34f, .34f, .05f, .02f); t.of(Thing.DENSE, 3.4f); if (i == 0) t.disc(0, 0, 0, .05f, .105f, .05f, 20, 0); else if (i == 1) t.box(-.09f, 0, 0, .035f, .2f, .05f).box(.09f, 0, 0, .035f, .2f, .05f).box(0, .085f, 0, .16f, .035f, .05f).box(0, -.085f, 0, .16f, .035f, .05f); else t.rod(.020f, .11f, 0, 0, .02f, .10f, 0, -.07f, .10f, 0, -.10f, .03f, 0, 0, -.01f, 0).rod(.020f, .11f, 0, 0, .02f, -.10f, 0, -.07f, -.10f, 0, -.10f, -.03f, 0, 0, .01f, 0); Things.key(key[i] = new Thing(), i); }
        shutter.of(Thing.METAL, .8f); for (int i = 0; i < 11; i++) shutter.box(0, .10f + i * .193f, 0, .06f, .17f, .92f, .018f); shutter.of(Thing.METAL, 2).box(0, .03f, 0, .08f, .06f, .94f);
        ray.of(Thing.DENSE, 1.6f).rod(.008f, 0, 0, 0, 0, 2.18f, 0); ray.of(Thing.PLASTIC, .8f).rod(.022f, 0, 0, 0, 0, 2.18f, 0);
        Things.pendulum(pendulum); Things.hands(hands); Things.handle(handle); Things.receiver(receiver); puff.of(Thing.PLASTIC, .12f).ball(0, 0, 0, .07f, .07f, .07f, 0); Things.camera(camera); Things.sausage(sausage, 3); Things.tyre(tyre); Things.trolley(trolley); Things.wheel(wheel);
        car.of(Thing.METAL, .75f).box(0, 1.12f, 0, .86f, 2.20f, .74f, .016f); car.of(Thing.METAL, 2).box(0, 2.24f, 0, .4f, .05f, .3f); car.of(Thing.PLASTIC, 1.4f); for (int i = -1; i < 2; i++) car.turned(i * .25f, 2.16f, 0, 10, 0, .001f, 0, .08f, .02f, .06f, .05f); cable.of(Thing.METAL, 2).rod(.012f, 0, 0, 0, 0, 1, 0); weight.of(Thing.METAL, 1.4f).box(0, 0, 0, .14f, .7f, .12f);
        chair.of(Thing.WOOD, 1.4f).box(0, .44f, .02f, .46f, .05f, .46f).box(0, .78f, -.22f, .46f, .60f, .05f); Things.legs(chair, .2f, .2f, .44f, .02f); chair.of(Thing.METAL, 3); for (int i = 0; i < 4; i++) chair.rod(.004f, Things.coil(-.16f + i * .11f, .36f, 0, .025f, 0, .08f, 3, 6));
        Things.hip(hip); Things.phones(aid); Things.cap(cap); Things.badge(badge); Things.belt(belt); Things.torch(torch); Things.flatCap(flatCap); Things.stethoscope(scope); Things.picks(picks); Things.tail(tail); Things.pack(pack); Things.magnet(magnet); Things.bun(bun); Things.glasses(glasses); Things.stick(stick); Things.bag(bag); Things.braces(braces);
        tooth.of(Thing.HEART, 2.2f).ball(-.02f, .02f, 0, .035f, .04f, .03f, 0).ball(.022f, .02f, 0, .035f, .04f, .03f, 0).ball(0, -.02f, 0, .032f, .045f, .03f, 0);
        line.of(Thing.METAL, 5).rod(.006f, 0, 0, 0, 0, -1, 0); cup.of(Thing.PLASTIC, 1.2f).turned(0, -.04f, .04f, 12, .012f, .03f, 0, .05f, .02f, .055f, .09f);
        Things.dogBody(dogBody); Things.dogHead(dogHead); Things.dogNeck(dogNeck); Things.dogTail(dogTail); Things.dogBone(dogUp, .22f, .055f); Things.dogBone(dogLow, .20f, .034f); dogPaw.of(Thing.BONE, 1).rod(.011f, 0, 0, 0, .02f, -.06f, 0, .075f, -.075f, 0); dogPaw.of(Thing.FLESH, 1).ball(.045f, -.06f, 0, .055f, .025f, .03f, 0);
    }
    private Thing icon; /** A folded sign that goes on for ever. */ Thing shutterIcon() { if (icon == null) { icon = new Thing(); float[] q = new float[33 * 3]; for (int i = 0; i < 33; i++) { double t = i * Math.PI / 16; q[i * 3] = .62f * V.sin(t); q[i * 3 + 1] = .28f * V.sin(2 * t); q[i * 3 + 2] = .1f * V.cos(t); } icon.of(Thing.METAL, 1.6f).hose(.07f, .016f, q); } return icon; }
    Thing loot(int look) { if (loot[look] == null) Things.loot(loot[look] = new Thing(), look); return loot[look]; }
}
