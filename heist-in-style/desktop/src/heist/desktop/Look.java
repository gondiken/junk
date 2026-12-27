package heist.desktop;

import heist.gfx.*;
import heist.sim.*;

/** One building at one moment. */
public final class Look {
    public static void main(String[] a) throws Exception { if (a[0].equals("play")) heist.game.PlayPeek.main(new DesktopGl(1080, 2160), Desk.FILES, java.util.Arrays.copyOfRange(a, 1, a.length)); else heist.game.Peek.main(new DesktopGl(1080, 2160), Desk.FILES, a); }
}
