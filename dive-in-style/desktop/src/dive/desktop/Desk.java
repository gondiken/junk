package dive.desktop;

import dive.game.Platform;

/** Stands in for the phone. */
class Desk implements Platform {
    String stored;
    int ticks;

    Desk(String stored) { this.stored = stored; }

    public String load() { return stored; }
    public void save(String s) { stored = s; }
    public void tick(float s) { ticks++; }
    public void exit() { }
}
