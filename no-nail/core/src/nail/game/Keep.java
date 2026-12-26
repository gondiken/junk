package nail.game;

/** What is remembered between visits, in lines of words. Read leniently: what is missing keeps its first value. */
final class Keep {
    Story story; boolean sound = true, music = true, coach = true; int hard = 1, ends; int learnt, offered = -1;
    /** Seven bits: who has been met in any story, for free battles. */
    int met; final int[] waves = new int[Free.PLACES], cleaned = new int[Free.PLACES];
    String write() {
        StringBuilder b = new StringBuilder("nail 1\nset ").append(sound ? 1 : 0).append(' ').append(music ? 1 : 0).append(' ').append(coach ? 1 : 0).append(' ').append(hard).append(' ').append(ends).append(' ').append(learnt).append(' ').append(met).append(' ').append(offered).append("\nwaves");
        for (int v : waves) b.append(' ').append(v); b.append("\ncleaned"); for (int v : cleaned) b.append(' ').append(v); if (story != null) b.append("\nstory ").append(story.write()); return b.toString();
    }
    static Keep read(String t) {
        Keep k = new Keep(); if (t == null) return k;
        for (String l : t.split("\n")) try {
            String[] q = l.trim().split(" ");
            if (q[0].equals("set")) { k.sound = q[1].equals("1"); k.music = q[2].equals("1"); k.coach = q[3].equals("1"); k.hard = Math.max(0, Math.min(2, Integer.parseInt(q[4]))); k.ends = Integer.parseInt(q[5]); k.learnt = Integer.parseInt(q[6]); k.met = Integer.parseInt(q[7]); k.offered = Integer.parseInt(q[8]); }
            else if (q[0].equals("waves")) for (int i = 0; i < Free.PLACES; i++) k.waves[i] = Integer.parseInt(q[i + 1]);
            else if (q[0].equals("cleaned")) for (int i = 0; i < Free.PLACES; i++) k.cleaned[i] = Integer.parseInt(q[i + 1]);
            else if (q[0].equals("story")) k.story = Story.read(l.trim().substring(6));
        } catch (RuntimeException e) { }
        return k;
    }
}
