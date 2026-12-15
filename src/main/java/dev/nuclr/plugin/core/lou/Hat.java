package dev.nuclr.plugin.core.lou;

import java.time.LocalDate;
import java.time.Month;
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

	/**
	 * What he wears on {@code date} when the act gives him nothing: {@link #SANTA} from
	 * 1 December to 7 January, so Orthodox Christmas gets one too, else {@link #NONE}.
	 */
	static Hat season(LocalDate date) {
		return date.getMonth() == Month.DECEMBER || date.getMonth() == Month.JANUARY && date.getDayOfMonth() <= 7
				? SANTA : NONE;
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
