package dev.nuclr.plugin.core.lou;

/**
 * The event-bus contract for Little Lou. Commander and every plugin talk to him with plain
 * events on {@link dev.nuclr.platform.events.NuclrEventBus}, so nobody needs this plugin on
 * their classpath, and an event nobody hears (Lou not installed, disabled, sent home) costs
 * nothing:
 *
 * <pre>
 * bus.emit(this, "lou.do", Map.of("action", "cheer", "say", "All copied!"));
 * bus.emit(this, "lou.say", Map.of("text", "I looked everywhere. Even in node_modules."));
 * bus.emit("lou.hide");
 * </pre>
 *
 * Lou queues what he is asked to do and plays it in the window in front, one act after the
 * other; a burst beyond {@link LouShow#MAX_QUEUE} acts is dropped rather than replayed for
 * minutes. He speaks English only, whatever language Commander is in.
 */
public final class LouEvents {

	/** Perform an act: keys {@link #ACTION}, optionally {@link #LINE}, {@link #SHOUT}, {@link #SECONDS}, {@link #HAT}. */
	public static final String DO = "lou.do";

	/** Say something while standing about: key {@link #TEXT}, optionally {@link #SHOUT}, {@link #SECONDS}. */
	public static final String SAY = "lou.say";

	/** Forget everything queued and walk off now. No payload. */
	public static final String HIDE = "lou.hide";

	/** One of the {@link Act} ids: wave, cheer, sad, dance, panic, dizzy, sit, sleep, think, shrug, jump, bow, cool, facepalm, run, talk. */
	public static final String ACTION = "action";

	/** What he says in his bubble while he acts, for {@link #DO} (String). */
	public static final String LINE = "say";

	/** What he says, for {@link #SAY} (String). */
	public static final String TEXT = "text";

	/** {@code true} for a yellow, louder bubble (Boolean). */
	public static final String SHOUT = "shout";

	/** How long the act lasts, 1 to 20 seconds (Number); by default long enough to read the bubble. */
	public static final String SECONDS = "seconds";

	/**
	 * What he says out loud when it is not the whole bubble (String): a fixed part of a line that
	 * also shows a name or a number, so a recording of that part can play. By default the bubble.
	 */
	public static final String VOICE = "voice";

	/** What he wears on his head for the act (String): santa, party or boss; none by default. */
	public static final String HAT = "hat";

	/** The settings namespace Lou keeps his switches in. */
	public static final String SETTINGS = "LittleLou";

	/**
	 * Settings key: {@code true} while the user has hidden Lou, from Lou's own menu or from any
	 * plugin's. He ignores every event until it is {@code false} again, across restarts.
	 */
	public static final String HIDDEN = "hidden";

	private LouEvents() {
	}
}
