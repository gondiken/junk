package heist.desktop;
import heist.sim.*;
import java.nio.file.*;
import java.util.*;
/** How much slack a plan has: Window "job name" "plan with W" from to: tries every length of the wait W, in quarter seconds. */
public final class Window { public static void main(String[] a) throws Exception { List<String> l = Files.readAllLines(Paths.get("art/campaign.txt")); int i = l.indexOf("name " + a[0]); List<String> q = new ArrayList<String>(); while (++i < l.size() && l.get(i).length() > 0) q.add(l.get(i)); Job j = Job.read(q.toArray(new String[0])); StringBuilder b = new StringBuilder(); for (int w = Integer.parseInt(a[2]); w <= Integer.parseInt(a[3]); w++) { Night n = new Night(j); n.plan[0].set(Plan.read(a[1].replace("W", w > 0 ? "w" + w : "").trim())); b.append(n.won() ? "#" : n.caught() >= 0 ? "." : "?"); } System.out.println(b); } }
