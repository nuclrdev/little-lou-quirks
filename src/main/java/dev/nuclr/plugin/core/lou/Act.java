package dev.nuclr.plugin.core.lou;

import java.util.Locale;

/**
 * Everything Lou knows how to do. Each act is a pose as a function of the seconds it has been
 * running, plus whatever he carries around for it (a rain cloud, stars, his shades).
 */
enum Act {

	TALK("talk", 2.5, Prop.NONE) {
		@Override
		Pose pose(double t) {
			return Pose.HAPPY.withArms(-12, -8, 30 + 10 * Math.sin(t * 5), 60 + 20 * Math.sin(t * 5));
		}
	},
	WAVE("wave", 3, Prop.NONE) {
		@Override
		Pose pose(double t) {
			return Pose.WAVE.withArms(-10, -6, -150, -120 + 28 * Math.sin(t * 11));
		}
	},
	CHEER("cheer", 3, Prop.NONE) {
		@Override
		Pose pose(double t) {
			double hop = Math.abs(Math.sin(t * 7));
			return Pose.YAY.withLift(hop * 22).withLegs(-14 - hop * 10, -10 + hop * 25, 14 + hop * 10, 10 + hop * 25);
		}
	},
	SAD("sad", 4, Prop.CLOUD) {
		@Override
		Pose pose(double t) {
			return Pose.SAD.withHead(5, 9 + Math.sin(t * 1.5));
		}
	},
	DANCE("dance", 4, Prop.NONE) {
		@Override
		Pose pose(double t) {
			double s = Math.sin(t * 8), c = Math.cos(t * 8);
			return Pose.HAPPY
					.withTilt(10 * s)
					.withArms(110 + 40 * s, 150 + 30 * c, -40 + 60 * c, -90 + 50 * s)
					.withLegs(-10 + 20 * Math.max(0, s), -10, 10 + 20 * Math.max(0, -s), 10)
					.withLift(Math.abs(c) * 6)
					.withEyes(1.2);
		}
	},
	PANIC("panic", 3, Prop.NONE) {
		@Override
		Pose pose(double t) {
			return Pose.walk(t * 14, 0, true).withTilt(Math.sin(t * 30) * 4);
		}
	},
	DIZZY("dizzy", 4, Prop.STARS) {
		@Override
		Pose pose(double t) {
			return Pose.DIZZY.withTilt(12 * Math.sin(t * 2.2));
		}
	},
	SIT("sit", 6, Prop.NONE) {
		@Override
		Pose pose(double t) {
			double swing = Math.sin(t * 2.5) * 14;
			return Pose.SIT.withLegs(88, 4 + swing, 92, 10 - swing);
		}
	},
	SLEEP("sleep", 6, Prop.ZZZ) {
		@Override
		Pose pose(double t) {
			return Pose.SIT.withCup(0).withEyes(0).withMood(0)
					.withHead(4, 8 + 2 * Math.sin(t * 1.4))
					.withArms(20, 10, 30, 14);
		}
	},
	THINK("think", 4, Prop.THOUGHT) {
		@Override
		Pose pose(double t) {
			return Pose.THINK.withHead(2, -3 + Math.sin(t * 1.2) * 2);
		}
	},
	SHRUG("shrug", 3, Prop.NONE) {
		@Override
		Pose pose(double t) {
			double up = Math.min(1, t * 3) * (0.8 + 0.2 * Math.sin(t * 6));
			return Pose.SHRUG.withHead(0, 2 - up * 4).withMood(Math.sin(t * 2) * 0.3);
		}
	},
	JUMP("jump", 3, Prop.NONE) {
		@Override
		Pose pose(double t) {
			double cycle = t % 1.1;
			if (cycle < 0.25) { // crouch
				return Pose.HAPPY.withLift(-14).withLegs(-30, -10, 30, 10).withArms(-40, -30, 40, 30);
			}
			double up = Math.sin((cycle - 0.25) / 0.85 * Math.PI);
			return Pose.YAY.withLift(up * 60).withLegs(-20, 30, 20, 40);
		}
	},
	BOW("bow", 3, Prop.NONE) {
		@Override
		Pose pose(double t) {
			double down = Math.sin(Math.min(1, t / 2.2) * Math.PI);
			return Pose.HAPPY.withTilt(55 * down).withHead(4 * down, 0).withArms(-20 - 30 * down, -10, 40 * down, 60 * down);
		}
	},
	COOL("cool", 4, Prop.SHADES) {
		@Override
		Pose pose(double t) {
			return Pose.HAPPY.withTilt(-5).withArms(-150, -175, 40, 110).withLegs(-6, -6, 18, -10)
					.withHead(0, -2 + Math.sin(t * 4) * 1.5);
		}
	},
	FACEPALM("facepalm", 3, Prop.NONE) {
		@Override
		Pose pose(double t) {
			return Pose.FACEPALM.withHead(4, 4 + Math.sin(t * 2) * 1.5);
		}
	},
	/** Screams across the window and out of it; never stops to stand. */
	RUN("run", 0, Prop.NONE) {
		@Override
		Pose pose(double t) {
			return Pose.walk(t * 16, 0, true);
		}
	};

	/** What he carries for an act. */
	enum Prop { NONE, CLOUD, STARS, ZZZ, THOUGHT, SHADES }

	private final String id;
	private final double seconds;
	private final Prop prop;

	Act(String id, double seconds, Prop prop) {
		this.id = id;
		this.seconds = seconds;
		this.prop = prop;
	}

	/** The name callers use in {@link LouEvents#ACTION}. */
	String id() {
		return id;
	}

	/** How long the act runs when the caller does not say. */
	double seconds() {
		return seconds;
	}

	Prop prop() {
		return prop;
	}

	/** His body {@code t} seconds into the act. */
	abstract Pose pose(double t);

	/** The act called {@code name}, case and blanks aside, or {@code null}. */
	static Act byId(String name) {
		if (name == null) {
			return null;
		}
		String wanted = name.trim().toLowerCase(Locale.ROOT);
		for (Act act : values()) {
			if (act.id.equals(wanted)) {
				return act;
			}
		}
		return null;
	}
}
