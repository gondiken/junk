package kickabout.sim;

import kickabout.data.Club;
import kickabout.data.Formation;

public final class Team {
    public final int side;
    /** +1 when attacking towards positive x. */
    public final float dir;
    public final Club club;
    public Formation formation;
    public final Player[] p = new Player[11];
    public Skill skill;
    public boolean human;
    public int score, shots, onTarget, saves, corners, fouls, tackles, passes, passesDone, yellows, reds;
    public float possession;
    Player presser, second, chaser;
    final Player[] marks = new Player[11];

    Team(int side, Club club, Skill skill) {
        this.side = side; this.dir = side == 0 ? 1 : -1; this.club = club; this.skill = skill;
        formation = Formation.ALL[club.formation];
        for (int i = 0; i < 11; i++) p[i] = new Player(side, i, club.squad.get(i));
    }

    public int onPitch() { int n = 0; for (Player q : p) if (!q.off) n++; return n; }

    /** Apply squad or formation changes made while paused. */
    public void refresh() {
        formation = Formation.ALL[club.formation];
        for (int i = 0; i < 11; i++) if (p[i].info != club.squad.get(i)) {
            p[i].info = club.squad.get(i);
            p[i].yellows = 0; p[i].goals = 0; p[i].energy = 1;
        }
    }
}
