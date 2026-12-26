package tide.game;

import tide.sim.Board;

/**
 * Set problems: a crew that is already standing, and a hand that has to be placed so that it wins. All of the hand is
 * played, so only the places matter. Found and checked by desktop MakePuzzles; they have to be made again whenever the
 * numbers of a creature change.
 */
public final class Puzzle {
    /** The hand, and the standing crew as place:kind:size. */
    private static final String[] DATA = {
        "18,5,10 1:0:1,2:1:1,5:8:2",
        "8,18,8 0:10:1,1:0:1,2:3:1,3:10:1",
        "8,10,3 1:18:3,5:2:1",
        "8,0,1 1:3:1,2:18:1,5:5:1",
        "18,0,3 0:1:1,1:10:1,2:1:1",
        "2,5,10 0:1:1,1:18:1,2:1:1",
        "19,1,14,19 0:12:1,1:0:1,2:18:1,3:18:1,5:8:1",
        "18,6,15,12 0:14:1,1:10:2,2:10:1,3:10:1",
        "11,19,16,1 1:10:2,5:2:1,6:2:1",
        "11,0,7,16 1:20:1,2:1:2,5:17:1",
        "19,7,10,19 0:11:1,1:11:1,2:18:1,3:18:1,5:12:1",
        "2,18,6,15 1:12:2,4:13:1,5:17:1,6:5:1",
        "12,5,4,18 1:1:1,4:15:1,5:15:1,6:15:1",
        "20,15,0,20 0:10:1,1:10:1,2:12:2,5:19:1",
        "6,5,3,6 1:0:1,5:16:2,6:17:1",
        "7,18,4,16 1:13:1,4:15:1,5:13:1,6:19:1,7:15:1",
        "17,6,12,11 1:4:1,2:4:1,5:15:2,6:5:1",
        "15,0,6,3 1:12:1,2:10:1,5:8:2,6:2:1",
        "9,1,20,11 4:7:1,5:5:2,6:17:1,7:7:1",
        "12,5,10,11 1:0:3,5:17:1",
        "9,7,13,0,10 0:4:1,1:4:1,2:20:1,5:19:2,6:19:1",
        "1,8,6,9,1 1:17:1,2:15:1,4:17:1,5:15:1,6:16:1,7:15:1",
        "1,20,10,7,4 0:6:1,1:6:1,2:6:1,3:18:1,5:2:1,6:6:1",
        "5,11,12,6,1 0:0:1,1:0:3,2:18:1,5:2:1",
        "12,0,3,8,13 1:6:1,4:16:1,5:16:2,6:9:2",
        "16,6,12,15,3 1:2:1,4:2:1,5:2:1,6:17:1,7:2:1",
        "6,8,20,9,6 0:0:1,1:3:1,2:0:1,5:5:1,6:17:1",
        "7,2,4,9,5 1:12:1,2:0:1,4:8:1,5:8:2,6:8:1",
        "11,2,18,16,11 0:1:1,1:3:1,2:3:1,4:13:1,5:5:1,6:13:1",
        "10,1,11,16,4 1:0:1,2:20:1,5:7:2,6:15:1",
        "17,12,4,0,18 1:11:2,2:14:1,4:13:1,5:13:1,6:16:1",
        "11,4,14,19,11 1:0:1,2:3:3,5:2:2",
        "13,3,0,11,2 1:10:2,2:12:2,5:17:1,6:9:1",
        "4,18,7,13,4 0:11:1,1:11:2,2:11:1,3:20:1,5:9:1",
        "15,16,7,20,1 0:0:1,1:4:1,2:0:1,3:0:1,5:6:1,6:0:1",
        "3,1,20,12,3 0:14:1,1:6:1,2:14:1,3:14:1,5:15:1,6:19:1",
    };
    public static final int COUNT = DATA.length;

    public final int[] hand;
    public final Board foe = new Board();

    public Puzzle(int i) {
        String[] p = DATA[i].split(" ");
        hand = Save.ints(p[0]);
        for (String g : p[1].split(",")) {
            String[] q = g.split(":");
            foe.put(Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2]));
        }
    }

    public Match match() { return match(hand, foe); }

    public static Match match(int[] hand, Board foe) {
        Match m = new Match(hand, new int[0], new int[0], new int[0], hand.length);
        m.board[1].set(foe);
        m.left[0] = hand.length;
        m.left[1] = 0;
        m.turn = 0;
        m.phase = Match.PICK;
        return m;
    }
}
