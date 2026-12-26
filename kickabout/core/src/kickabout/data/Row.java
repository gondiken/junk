package kickabout.data;

/** One line of a table. */
public final class Row {
    public int id, played, won, drawn, lost, gf, ga;
    public int points() { return won * 3 + drawn; }
    void add(int f, int a) { played++; gf += f; ga += a; if (f > a) won++; else if (f == a) drawn++; else lost++; }

    static void sort(java.util.List<Row> l) {
        java.util.Collections.sort(l, new java.util.Comparator<Row>() {
            public int compare(Row a, Row b) {
                if (a.points() != b.points()) return b.points() - a.points();
                int da = a.gf - a.ga, db = b.gf - b.ga;
                if (da != db) return db - da;
                if (a.gf != b.gf) return b.gf - a.gf;
                return a.id - b.id;
            }
        });
    }
}
