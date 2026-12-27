package heist.desktop;
/** The picture of the app: Icon size out.png. */
public final class Icon { public static void main(String[] a) { int n = Integer.parseInt(a[0]); DesktopGl gl = new DesktopGl(n, n); heist.game.IconPeek.main(gl, Desk.FILES, n); gl.save(a[1]); } }
