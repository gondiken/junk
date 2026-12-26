package sis.lab;

import sis.sim.*;
import java.util.ArrayList;

/** Rough animals made of ovals and bars, for trying rules before there was any art. */
final class Rough {
    final ArrayList<float[]> p = new ArrayList<float[]>();
    Rough oval(double x, double y, double rx, double ry, double turn) {
        int n = 12; float[] q = new float[2 * n];
        double c = Math.cos(turn), s = Math.sin(turn);
        for (int i = 0; i < n; i++) {
            double t = 2 * Math.PI * i / n, u = rx * Math.cos(t), v = ry * Math.sin(t);
            q[2 * i] = (float) (x + c * u - s * v); q[2 * i + 1] = (float) (y + s * u + c * v);
        }
        p.add(q); return this;
    }
    Rough bar(double x1, double y1, double x2, double y2, double r) {
        double d = Math.hypot(x2 - x1, y2 - y1), a = Math.atan2(y2 - y1, x2 - x1);
        float[] q = new float[16];
        for (int i = 0; i < 8; i++) {
            double t = a - Math.PI / 2 + (i < 4 ? i * Math.PI / 3 : Math.PI + (i - 4) * Math.PI / 3);
            double bx = i < 4 ? x2 : x1, by = i < 4 ? y2 : y1;
            q[2 * i] = (float) (bx + r * Math.cos(t)); q[2 * i + 1] = (float) (by + r * Math.sin(t));
        }
        p.add(q); return this;
    }
    Rough foot(double x, double top, double r) {
        p.add(new float[]{(float) (x - r), 0, (float) (x + r), 0, (float) (x + r * .9), (float) top, (float) (x - r * .9), (float) top}); return this;
    }
    Shape done(double k) {
        for (float[] q : p) for (int i = 0; i < q.length; i++) q[i] *= k;
        return new Shape(p.toArray(new float[0][]));
    }
    static final String[] NAME = {"elephant", "turtle", "croc", "pig", "cat", "giraffe", "dog", "bear", "whale", "rabbit"};
    static Shape[] all(double k) {
        return new Shape[]{
            new Rough().oval(0, .85, .72, .45, 0).foot(-.42, .7, .2).foot(.42, .7, .2).oval(.75, 1.0, .36, .36, 0).bar(1.0, .85, 1.2, .35, .09).done(k),
            new Rough().oval(0, .4, .62, .34, 0).foot(-.4, .3, .13).foot(.4, .3, .13).bar(.55, .4, .85, .55, .14).done(k),
            new Rough().bar(-.9, .32, .3, .32, .2).foot(-.45, .25, .12).foot(.35, .25, .12).bar(.3, .34, 1.2, .3, .12).bar(-.9, .3, -1.3, .42, .06).done(k),
            new Rough().oval(0, .55, .6, .42, 0).foot(-.32, .35, .13).foot(.3, .35, .13).oval(.55, .62, .28, .24, 0).done(k),
            new Rough().oval(0, .42, .33, .42, 0).foot(0, .2, .32).oval(0, .98, .26, .24, 0).done(k),
            new Rough().oval(0, .85, .45, .24, 0).foot(-.32, .8, .09).foot(.3, .8, .09).bar(.36, .9, .62, 1.6, .1).bar(.6, 1.6, .85, 1.55, .1).done(k),
            new Rough().bar(-.75, .45, .75, .45, .2).foot(-.7, .4, .11).foot(.7, .4, .11).oval(.95, .68, .25, .19, 0).done(k),
            new Rough().oval(0, .5, .45, .5, 0).foot(0, .2, .42).oval(0, 1.1, .33, .29, 0).done(k),
            new Rough().oval(0, .42, .85, .42, 0).foot(0, .15, .5).bar(-.8, .5, -1.1, .75, .08).done(k),
            new Rough().oval(0, .32, .33, .3, 0).foot(0, .15, .3).oval(.22, .62, .2, .18, 0).bar(.15, .75, .05, 1.0, .06).done(k),
        };
    }
}
