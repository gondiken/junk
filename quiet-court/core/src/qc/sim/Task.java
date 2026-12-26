package qc.sim;

/** What a coach sets up in a lesson: where everybody stands, which ball comes and which answer is right. */
public abstract class Task {
    /** Set while a ball is played: the answer to it was the right one, so the coach will not get it back. */
    public boolean good;

    /** Both players go to their places. */
    public abstract void place(Match m);

    /** True once the ball may come. */
    public abstract boolean ready(Match m);

    public abstract void feed(Match m);

    /** Looks at the pupil's stroke before it leaves the racket. */
    public abstract void judge(Match m, Stroke s);

    /** The ball is over; touched tells whether the pupil hit it. */
    public abstract void ended(Match m, boolean touched);

    public abstract boolean done();
}
