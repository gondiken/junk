package sis.game;

/** One of the two things the screen can show. */
abstract class Scene {
    /** Pictures it needs, as name_coat, and which place it is in. */
    abstract void wants(java.util.HashSet<String> keys);
    abstract int place();
    abstract void layout();
    abstract void frame(float dt);
    abstract void down(int id, float x, float y);
    abstract void move(int id, float x, float y);
    abstract void up(int id, float x, float y, boolean lost);
    abstract void back();
    abstract String where();
}
