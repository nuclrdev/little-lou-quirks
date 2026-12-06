package dev.nuclr.plugin.core.lou;

/**
 * One frame of Lou's body, in the units of the films' Stick.tsx and the website's lou.js: hip
 * at (0, 0), limb angles in degrees from straight down, positive towards the way he faces.
 *
 * @param tilt  body lean
 * @param headF head pushed forward
 * @param headD head dropped (negative lifts it)
 * @param lt    left thigh
 * @param ls    left shin
 * @param rt    right thigh
 * @param rs    right shin
 * @param lu    left upper arm
 * @param lf    left forearm
 * @param ru    right upper arm
 * @param rf    right forearm
 * @param mood  mouth curve, -1 sad to 1 happy
 * @param eyes  eye size, 1 normal, 0 closed
 * @param open  mouth open when above 0.5
 * @param cup   coffee in his far hand when above 0.5
 * @param lift  how far his hip is above where he stands; negative sits him down
 */
record Pose(double tilt, double headF, double headD,
		double lt, double ls, double rt, double rs,
		double lu, double lf, double ru, double rf,
		double mood, double eyes, double open, double cup, double lift) {

	static final Pose STAND = new Pose(0, 0, 0, -6, -6, 6, 6, -12, -8, 12, 8, 0, 1, 0, 0, 0);
	static final Pose HAPPY = STAND.withMood(1);
	static final Pose SAD = new Pose(8, 5, 9, -5, -5, 5, 5, 4, 2, -4, -2, -1, 1, 0, 0, 0);
	static final Pose YAY = new Pose(-6, 0, -4, -14, -10, 14, 10, 135, 115, -135, -115, 1, 1.3, 0, 0, 0);
	static final Pose WAVE = new Pose(0, 0, -2, -6, -6, 6, 6, -10, -6, -150, -120, 1, 1.2, 0, 0, 0);
	/** On the edge of the bar: thighs flat, shins hanging over, a coffee in his far hand. */
	static final Pose SIT = new Pose(-4, 0, 0, 88, 4, 92, 10, 30, 20, 40, 130, 1, 1, 0, 1, -84);
	static final Pose DIZZY = new Pose(12, 6, 6, -16, -8, 18, 10, 70, 40, -60, -30, -1, 0.5, 1, 0, 0);
	static final Pose THINK = new Pose(0, 2, 0, -6, -6, 6, 6, -10, -6, 30, 170, 0, 1, 0, 0, 0);
	static final Pose SHRUG = new Pose(0, 0, 2, -6, -6, 6, 6, -45, -140, 45, 140, 0, 1.1, 0, 0, 0);
	static final Pose FACEPALM = new Pose(6, 4, 4, -6, -6, 6, 6, -8, -4, 60, 175, -1, 1, 0, 0, 0);

	/**
	 * A stride: {@code phase} runs on with the distance walked. A sad walk droops, a panicked
	 * one flails both arms over his head with the mouth wide open.
	 */
	static Pose walk(double phase, double sad, boolean panic) {
		double s = Math.sin(phase), c = Math.cos(phase);
		if (panic) {
			return new Pose(16, 0, -6,
					30 * s, 30 * s - 18 - 12 * c, -30 * s, -30 * s - 18 + 12 * c,
					150 + 30 * Math.sin(phase * 2.3), 170 + 40 * c,
					-150 + 30 * Math.cos(phase * 2.1), -170 - 40 * s,
					0, 1.5, 1, 0, 0);
		}
		return new Pose(6 + sad * 6, sad * 6, sad * 8,
				30 * s, 30 * s - 18 - 12 * c, -30 * s, -30 * s - 18 + 12 * c,
				-18 * s * (1 - sad * 0.5), -18 * s + 12, 18 * s * (1 - sad * 0.5), 18 * s + 12,
				-sad, 1, 0, 0, 0);
	}

	/** Part of the way from this pose to {@code target}: {@code k} 0 stays, 1 arrives. */
	Pose toward(Pose target, double k) {
		return new Pose(mix(tilt, target.tilt, k), mix(headF, target.headF, k), mix(headD, target.headD, k),
				mix(lt, target.lt, k), mix(ls, target.ls, k), mix(rt, target.rt, k), mix(rs, target.rs, k),
				mix(lu, target.lu, k), mix(lf, target.lf, k), mix(ru, target.ru, k), mix(rf, target.rf, k),
				mix(mood, target.mood, k), mix(eyes, target.eyes, k), mix(open, target.open, k),
				mix(cup, target.cup, k), target.lift);
	}

	Pose withMood(double value) {
		return new Pose(tilt, headF, headD, lt, ls, rt, rs, lu, lf, ru, rf, value, eyes, open, cup, lift);
	}

	Pose withOpen(double value) {
		return new Pose(tilt, headF, headD, lt, ls, rt, rs, lu, lf, ru, rf, mood, eyes, value, cup, lift);
	}

	Pose withEyes(double value) {
		return new Pose(tilt, headF, headD, lt, ls, rt, rs, lu, lf, ru, rf, mood, value, open, cup, lift);
	}

	Pose withCup(double value) {
		return new Pose(tilt, headF, headD, lt, ls, rt, rs, lu, lf, ru, rf, mood, eyes, open, value, lift);
	}

	Pose withLift(double value) {
		return new Pose(tilt, headF, headD, lt, ls, rt, rs, lu, lf, ru, rf, mood, eyes, open, cup, value);
	}

	Pose withTilt(double value) {
		return new Pose(value, headF, headD, lt, ls, rt, rs, lu, lf, ru, rf, mood, eyes, open, cup, lift);
	}

	Pose withHead(double forward, double down) {
		return new Pose(tilt, forward, down, lt, ls, rt, rs, lu, lf, ru, rf, mood, eyes, open, cup, lift);
	}

	Pose withArms(double lu, double lf, double ru, double rf) {
		return new Pose(tilt, headF, headD, lt, ls, rt, rs, lu, lf, ru, rf, mood, eyes, open, cup, lift);
	}

	Pose withLegs(double lt, double ls, double rt, double rs) {
		return new Pose(tilt, headF, headD, lt, ls, rt, rs, lu, lf, ru, rf, mood, eyes, open, cup, lift);
	}

	private static double mix(double from, double to, double k) {
		return from + (to - from) * k;
	}
}
