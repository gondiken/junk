package ashore.desktop;

import ashore.audio.Sound;
import java.io.*;

/** Writes what the game would sound like: Listen out.raw (48 kHz, stereo, 16 bit). Reads lines: wait secs | scene s land | heat h in | on event strength land. */
final class Listen { public static void main(String[] a) throws Exception { Sound s = new Sound(); s.load(Zoo.files()); OutputStream o = new BufferedOutputStream(new FileOutputStream(a[0])); BufferedReader r = new BufferedReader(new InputStreamReader(System.in)); String l; short[] b = new short[384]; long busy = 0; int blocks = 0; while ((l = r.readLine()) != null) { String[] q = l.split(" "); if (q[0].equals("scene")) s.scene(Integer.parseInt(q[1]), Integer.parseInt(q[2])); else if (q[0].equals("heat")) s.heat(Float.parseFloat(q[1]), Float.parseFloat(q[2])); else if (q[0].equals("on")) s.on(Integer.parseInt(q[1]), Float.parseFloat(q[2]), 0, Integer.parseInt(q[3])); else if (q[0].equals("wait")) { int n = (int) (Float.parseFloat(q[1]) * 250); for (int i = 0; i < n; i++) { long t = System.nanoTime(); s.render(b, 192); busy += System.nanoTime() - t; blocks++; for (short v : b) { o.write(v & 255); o.write(v >> 8); } Thread.sleep(0, 700000); } } } o.close(); System.out.printf("%.3f ms for each 4 ms%n", busy / 1e6 / blocks); } }
