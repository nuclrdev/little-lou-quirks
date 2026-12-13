package dev.nuclr.plugin.core.lou;

import java.util.Locale;

/**
 * What Lou may wear on his head for an act: callers pick one with {@link LouEvents#HAT}.
 */
enum Hat {

	NONE("none"),
	/** Red, with a white brim and a bobble: Christmas. */
	SANTA("santa"),
	/** A striped cone: New Year, birthdays, anniversaries. */
	PARTY("party"),
	/** A top hat with a yellow band: Lou in charge. */
	BOSS("boss");

	private final String id;

	Hat(String id) {
		this.id = id;
	}

	String id() {
		return id;
	}

	/** The hat called {@code name}, case and blanks aside, or {@link #NONE}. */
	static Hat byId(String name) {
		if (name == null) {
			return NONE;
		}
		String wanted = name.trim().toLowerCase(Locale.ROOT);
		for (Hat hat : values()) {
			if (hat.id.equals(wanted)) {
				return hat;
			}
		}
		return NONE;
	}
}
