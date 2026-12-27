package ashore.desktop;
import ashore.sim.*;
/** What stands around a place: Why level x y z reach. */
final class Why { public static void main(String[] a) { Level l = Levels.make(Integer.parseInt(a[0])); float x = Float.parseFloat(a[1]), y = Float.parseFloat(a[2]), z = Float.parseFloat(a[3]), r = Float.parseFloat(a[4]); for (Level.Solid s : l.solids) if (x > s.x0 - r && x < s.x1 + r && z > s.z0 - r && z < s.z1 + r && s.y1 > y - 1 && s.y0 < y + 3) System.out.printf("look %d x %.1f..%.1f y %.1f..%.1f z %.1f..%.1f period %.1f%n", s.look, s.x0, s.x1, s.y0, s.y1, s.z0, s.z1, s.period); for (Level.Grip g : l.grips) if (Math.abs(g.x - x) < 5 && Math.abs(g.z - z) < 6) System.out.printf("grip %d %.1f %.1f %.1f%n", g.kind, g.x, g.y, g.z); } }
