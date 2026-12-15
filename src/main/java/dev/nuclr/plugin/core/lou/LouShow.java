package dev.nuclr.plugin.core.lou;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Lou's stage directions, without Swing: where he is, which way he faces, what his body does
 * and what his bubble says, advanced by {@link #tick}. He walks in from the right edge, plays
 * the queued acts one after the other, hangs about for a moment and walks off again.
 *
 * <p>Positions are pixels along the stage, his hip's x; the stage is {@code width} wide. Not
 * thread-safe: the director only touches it on the event-dispatch thread.
 */
final class LouShow {

	/** Acts waiting beyond this are dropped: a plugin in a loop must not keep him busy for minutes. */
	static final int MAX_QUEUE = 6;

	/** How far past an edge he walks before he counts as gone. */
	static final double OFFSTAGE = 70;

	/** Pixels per second. */
	static final double WALK = 150;
	static final double DASH = 430;

	/** How long he stands about after the last act before he leaves. */
	static final double LINGER = 1.2;

	/** Radians of stride per pixel walked. */
	private static final double STRIDE = 0.085;

	enum Phase { AWAY, ENTERING, PERFORMING, LINGERING, LEAVING, RUNNING }

	private final Deque<LouCommand> queue = new ArrayDeque<>();
	private Phase phase = Phase.AWAY;
	private LouCommand current;
	private double width;
	private double x;
	private int face = -1;
	private double t;
	private double stride;
	private Pose pose = Pose.STAND;
	private boolean freshLine;

	/** Queue {@code command}; {@code false} when the queue is full and it was dropped. */
	boolean offer(LouCommand command) {
		if (command == null || queue.size() >= MAX_QUEUE) {
			return false;
		}
		queue.add(command);
		return true;
	}

	/** Forget what is queued and leave now. A run in progress finishes: he is already leaving. */
	void hide() {
		queue.clear();
		if (phase == Phase.ENTERING || phase == Phase.PERFORMING || phase == Phase.LINGERING) {
			current = null;
			phase = Phase.LEAVING;
		}
	}

	/** Off stage at once, nothing queued: his window went away under him. */
	void reset() {
		queue.clear();
		current = null;
		phase = Phase.AWAY;
		pose = Pose.STAND;
	}

	/** Advance the show by {@code dt} seconds on a stage {@code width} pixels wide. */
	void tick(double dt, double width) {
		this.width = width;
		switch (phase) {
			case AWAY -> {
				if (!queue.isEmpty()) {
					x = width + OFFSTAGE;
					face = -1;
					LouCommand next = queue.poll();
					if (next.act() == Act.RUN) {
						start(next, Phase.RUNNING);
					} else {
						current = next;
						phase = Phase.ENTERING;
					}
				}
			}
			case ENTERING -> {
				face = -1;
				if (walkTo(spot(), WALK, dt)) {
					start(current, Phase.PERFORMING);
				}
				pose = Pose.walk(stride, 0, false).withMood(1);
			}
			case PERFORMING -> {
				t += dt;
				x = Math.min(x, Math.max(40, width - 40));
				Pose wanted = current.act().pose(t);
				if (talking()) {
					wanted = wanted.withOpen(((int) (t * 8)) % 2);
				}
				pose = pose.toward(wanted, 1 - Math.exp(-dt * 14));
				if (t >= current.seconds()) {
					next();
				}
			}
			case LINGERING -> {
				t += dt;
				pose = pose.toward(Pose.HAPPY, 1 - Math.exp(-dt * 10));
				if (!queue.isEmpty()) {
					next();
				} else if (t >= LINGER) {
					phase = Phase.LEAVING;
				}
			}
			case LEAVING -> {
				if (!queue.isEmpty() && queue.peek().act() != Act.RUN) {
					// Called back on his way out: he turns round rather than leaving and coming back.
					current = queue.poll();
					phase = Phase.ENTERING;
					return;
				}
				face = 1;
				pose = Pose.walk(stride, 0, false);
				if (walkTo(width + OFFSTAGE, WALK, dt)) {
					phase = Phase.AWAY;
					current = null;
				}
			}
			case RUNNING -> {
				t += dt;
				face = -1;
				pose = Pose.walk(stride, 0, true);
				if (walkTo(-OFFSTAGE, DASH, dt)) {
					phase = Phase.AWAY;
					current = null;
				}
			}
		}
	}

	private void next() {
		LouCommand following = queue.poll();
		if (following == null) {
			current = null;
			t = 0;
			phase = Phase.LINGERING;
		} else {
			start(following, following.act() == Act.RUN ? Phase.RUNNING : Phase.PERFORMING);
		}
	}

	private void start(LouCommand command, Phase to) {
		current = command;
		phase = to;
		t = 0;
		freshLine = command.text() != null || to == Phase.RUNNING;
	}

	/** Step towards {@code goal}; {@code true} once there. */
	private boolean walkTo(double goal, double speed, double dt) {
		double step = speed * dt;
		double gap = goal - x;
		if (Math.abs(gap) <= step) {
			stride += Math.abs(gap) * STRIDE;
			x = goal;
			return true;
		}
		x += Math.signum(gap) * step;
		stride += step * STRIDE;
		return false;
	}

	/** Where he stops to perform: near the right edge, clear of it. */
	double spot() {
		return Math.max(width / 2, width - 150);
	}

	private boolean talking() {
		return current.text() != null && t < Math.min(3.5, current.text().length() * 0.055);
	}

	/** {@code true} once, when a new line or scream starts: the moment he squeaks. */
	boolean takeFreshLine() {
		boolean fresh = freshLine;
		freshLine = false;
		return fresh;
	}

	boolean onStage() {
		return phase != Phase.AWAY;
	}

	/** {@code true} while nothing is on stage or waiting: the timer can stop. */
	boolean idle() {
		return phase == Phase.AWAY && queue.isEmpty();
	}

	Phase phase() {
		return phase;
	}

	double x() {
		return x;
	}

	int face() {
		return face;
	}

	Pose pose() {
		return pose;
	}

	int queued() {
		return queue.size();
	}

	/** What he says out loud for the act he is in, or {@code null}. */
	String spoken() {
		return (phase == Phase.PERFORMING || phase == Phase.RUNNING) && current != null ? current.spoken() : null;
	}

	/** What his bubble says right now, or {@code null}. */
	String bubble() {
		return (phase == Phase.PERFORMING || phase == Phase.RUNNING) && current != null ? current.text() : null;
	}

	boolean shout() {
		return current != null && (current.shout() || current.act() == Act.RUN);
	}

	/** What he carries right now. */
	Act.Prop prop() {
		return phase == Phase.PERFORMING ? current.act().prop() : Act.Prop.NONE;
	}

	/** What he wears right now: the hat of the act he is in, or walking in for, else the season's. */
	Hat hat() {
		Hat hat = current == null || phase == Phase.LINGERING || phase == Phase.LEAVING ? Hat.NONE : current.hat();
		return hat == Hat.NONE ? Hat.season(LocalDate.now()) : hat;
	}

	/** Seconds into the current act, for props that move. */
	double actTime() {
		return t;
	}
}
