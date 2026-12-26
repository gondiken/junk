package nail.desktop;
import nail.game.*; import nail.sim.*; import nail.audio.Sound;
/** What stands where after some seconds of a battle: Links AT SECONDS. */
public final class Links { public static void main(String[] a) { int at = Integer.parseInt(a[0]); Story st = new Story(); st.first = st.second = 1; for (int i = 0; i < at; i++) { st.at = i; Levels.skip(st, i); } st.at = at; Battle b = new Battle(Levels.get(st), st, null, null, new Sound(), null); Bot bot = new Bot(2, 0.2f, 3); while (b.result == 0 && b.clock < Float.parseFloat(a[1])) { bot.act(b, 1 / 30f); b.advance(1 / 30f + 1e-5f); }
    for (Pole p : b.f.poles) System.out.printf("%d kind %d who %d side %d at %.1f %.1f has %d lent %d steady %b%n", p.id, p.kind, p.who, p.side, p.x, p.y, p.count, p.lent, p.steady); for (Link l : b.f.links) System.out.printf("%d-%d crew %d of %d whole %b%n", l.a.id, l.b.id, l.crew, l.need, l.whole); } }
