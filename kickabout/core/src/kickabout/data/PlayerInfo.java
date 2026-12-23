package kickabout.data;

/** One squad member. Every value can be edited by the person playing. */
public final class PlayerInfo {
    public static final String[] ROLES = {"GK", "DEF", "MID", "FWD"};
    public String name = "Player";
    public int number = 1;
    /** 0 keeper, 1 defender, 2 midfielder, 3 forward. */
    public int role = 2;
    /** All 1..99. For keepers "tackling" is goalkeeping. */
    public int pace = 60, shooting = 60, passing = 60, tackling = 60;
    public int skin = 0, hair = 0, hairColor = 0, boots = 0;

    public int overall() {
        switch (role) {
            case 0: return (tackling * 6 + passing + pace) / 8;
            case 1: return (tackling * 4 + pace * 2 + passing * 2) / 8;
            case 2: return (passing * 4 + pace * 2 + tackling + shooting) / 8;
            default: return (shooting * 4 + pace * 3 + passing) / 8;
        }
    }

    public PlayerInfo copy() {
        PlayerInfo p = new PlayerInfo();
        p.name = name; p.number = number; p.role = role;
        p.pace = pace; p.shooting = shooting; p.passing = passing; p.tackling = tackling;
        p.skin = skin; p.hair = hair; p.hairColor = hairColor; p.boots = boots;
        return p;
    }
}
