package dev.nuclr.plugin.core.lou;

import java.util.Map;

/**
 * One thing Lou was asked to do, read from a {@link LouEvents#DO} or {@link LouEvents#SAY} event.
 *
 * @param act     what he does
 * @param text    what his bubble says, or {@code null} for nothing
 * @param shout   a yellow, bigger bubble
 * @param seconds how long the act lasts
 */
record LouCommand(Act act, String text, boolean shout, double seconds) {

	/** Longer lines are cut: a bubble is not a place for a paragraph. */
	static final int MAX_TEXT = 140;

	static final double MIN_SECONDS = 1;
	static final double MAX_SECONDS = 20;

	LouCommand {
		text = clean(text);
		if (seconds <= 0 || Double.isNaN(seconds)) {
			seconds = defaultSeconds(act, text);
		}
		seconds = Math.max(MIN_SECONDS, Math.min(MAX_SECONDS, seconds));
	}

	static LouCommand of(Act act, String text) {
		return new LouCommand(act, text, false, 0);
	}

	/**
	 * The command an event carries, or {@code null} when it is not one Lou understands: an
	 * unknown act, or a {@code lou.say} with nothing to say.
	 */
	static LouCommand from(String type, Map<String, Object> event) {
		Map<String, Object> data = event == null ? Map.of() : event;
		boolean shout = Boolean.TRUE.equals(data.get(LouEvents.SHOUT))
				|| "true".equalsIgnoreCase(String.valueOf(data.get(LouEvents.SHOUT)));
		double seconds = data.get(LouEvents.SECONDS) instanceof Number number ? number.doubleValue() : 0;
		if (LouEvents.SAY.equals(type)) {
			String text = clean(string(data.get(LouEvents.TEXT)));
			return text == null ? null : new LouCommand(Act.TALK, text, shout, seconds);
		}
		if (LouEvents.DO.equals(type)) {
			Act act = Act.byId(string(data.get(LouEvents.ACTION)));
			return act == null ? null : new LouCommand(act, string(data.get(LouEvents.LINE)), shout, seconds);
		}
		return null;
	}

	/** Long enough to read the bubble, and never shorter than the act itself wants. */
	static double defaultSeconds(Act act, String text) {
		double reading = text == null ? 0 : 1.6 + text.split("\\s+").length * 0.35;
		return Math.max(act.seconds(), reading);
	}

	private static String string(Object value) {
		return value instanceof String text ? text : null;
	}

	private static String clean(String text) {
		if (text == null) {
			return null;
		}
		String flat = text.replaceAll("\\s+", " ").strip();
		if (flat.isEmpty()) {
			return null;
		}
		return flat.length() <= MAX_TEXT ? flat : flat.substring(0, MAX_TEXT - 3).stripTrailing() + "...";
	}
}
