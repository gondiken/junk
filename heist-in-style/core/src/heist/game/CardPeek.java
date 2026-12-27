package heist.game;

import heist.gfx.*;

/** For checks: every story card after three seconds. */
public final class CardPeek { public static void main(Gl gl, final Files f, String out) throws Exception { App a = new App(new Platform() { public byte[] file(String n) { return f.file(n); } public String load() { return null; } public void save(String t) { } public void tick(float s) { } public void exit() { } }); a.created(gl); a.resized(540, 1080); java.lang.reflect.Field skip = gl.getClass().getField("skip"); for (int i = 0; i < Stage.ALL; i++) { a.peek(i); skip.set(gl, true); for (int k = 0; k < 75; k++) a.frame(.04f, 0); skip.set(gl, false); a.frame(.04f, 0); gl.getClass().getMethod("save", String.class).invoke(gl, out + (100 + i) + ".jpg"); } } }
