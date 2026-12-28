package heist.desktop;
import heist.game.*;
/** Finishes jobs with only the idea button: Ideas from to [prefix for pictures of the film]; endless ones are -1, -2 and so on. */
public final class Ideas { public static void main(String[] a) throws Exception { Levels l = new Levels(Desk.FILES); Robot r = new Robot(new DesktopGl(1080, 2160), Desk.FILES, null); if (a.length > 2) r.shots = a[2]; int bad = 0; for (int n = Integer.parseInt(a[0]); n < Integer.parseInt(a[1]); n++) { if (n < 0 && -1 - n >= l.ready()) continue; String o = r.ideas(n); if (!o.startsWith("ok")) { bad++; System.out.println(n + " " + o); } } System.out.println("bad " + bad); } }
