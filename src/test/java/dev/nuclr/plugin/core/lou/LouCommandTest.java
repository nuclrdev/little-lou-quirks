package dev.nuclr.plugin.core.lou;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class LouCommandTest {

	@Test
	void readsAnActWithALine() {
		LouCommand command = LouCommand.from(LouEvents.DO,
				Map.of(LouEvents.ACTION, " Cheer ", LouEvents.LINE, "All  copied!", LouEvents.SHOUT, true));

		assertEquals(Act.CHEER, command.act());
		assertEquals("All copied!", command.text());
		assertTrue(command.shout());
		assertTrue(command.seconds() >= Act.CHEER.seconds());
	}

	@Test
	void wearsTheHatHeIsGiven() {
		assertEquals(Hat.SANTA, LouCommand.from(LouEvents.DO, Map.of(LouEvents.ACTION, "wave", LouEvents.HAT, " Santa ")).hat());
		assertEquals(Hat.BOSS, LouCommand.from(LouEvents.SAY, Map.of(LouEvents.TEXT, "Hi", LouEvents.HAT, "boss")).hat());
		assertEquals(Hat.NONE, LouCommand.from(LouEvents.DO, Map.of(LouEvents.ACTION, "wave", LouEvents.HAT, "crown")).hat());
		assertEquals(Hat.NONE, LouCommand.from(LouEvents.DO, Map.of(LouEvents.ACTION, "wave")).hat());
	}

	@Test
	void wearsSantasHatOverChristmas() {
		assertEquals(Hat.NONE, Hat.season(LocalDate.of(2026, 11, 30)));
		assertEquals(Hat.SANTA, Hat.season(LocalDate.of(2026, 12, 1)));
		assertEquals(Hat.SANTA, Hat.season(LocalDate.of(2026, 12, 25)));
		assertEquals(Hat.SANTA, Hat.season(LocalDate.of(2027, 1, 7)));
		assertEquals(Hat.NONE, Hat.season(LocalDate.of(2027, 1, 8)));
	}

	@Test
	void speaksTheVoiceLineWhenThereIsOne() {
		LouCommand voiced = LouCommand.from(LouEvents.DO, Map.of(LouEvents.ACTION, "shrug",
				LouEvents.LINE, "Claude is out of tokens. I checked its pockets. Empty.",
				LouEvents.VOICE, "I checked its pockets. Empty."));
		LouCommand plain = LouCommand.from(LouEvents.SAY, Map.of(LouEvents.TEXT, "Hello"));

		assertEquals("Claude is out of tokens. I checked its pockets. Empty.", voiced.text());
		assertEquals("I checked its pockets. Empty.", voiced.spoken());
		assertEquals("Hello", plain.spoken());
	}

	@Test
	void sayIsTalking() {
		LouCommand command = LouCommand.from(LouEvents.SAY, Map.of(LouEvents.TEXT, "Hello"));

		assertEquals(Act.TALK, command.act());
		assertEquals("Hello", command.text());
	}

	@Test
	void ignoresWhatHeCannotDo() {
		assertNull(LouCommand.from(LouEvents.DO, Map.of(LouEvents.ACTION, "moonwalk")));
		assertNull(LouCommand.from(LouEvents.DO, Map.of()));
		assertNull(LouCommand.from(LouEvents.SAY, Map.of(LouEvents.TEXT, "   ")));
		assertNull(LouCommand.from(LouEvents.SAY, null));
		assertNull(LouCommand.from("lou.fly", Map.of(LouEvents.ACTION, "wave")));
		Map<String, Object> wrongTypes = new HashMap<>();
		wrongTypes.put(LouEvents.ACTION, 42);
		assertNull(LouCommand.from(LouEvents.DO, wrongTypes));
	}

	@Test
	void keepsSecondsWithinLimits() {
		assertEquals(LouCommand.MAX_SECONDS,
				LouCommand.from(LouEvents.DO, Map.of(LouEvents.ACTION, "wave", LouEvents.SECONDS, 600)).seconds());
		assertEquals(LouCommand.MIN_SECONDS,
				LouCommand.from(LouEvents.DO, Map.of(LouEvents.ACTION, "wave", LouEvents.SECONDS, 0.2)).seconds());
		assertEquals(2.5, LouCommand.from(LouEvents.DO, Map.of(LouEvents.ACTION, "wave", LouEvents.SECONDS, 2.5)).seconds());
	}

	@Test
	void longLinesStayLongEnoughToRead() {
		String line = "one two three four five six seven eight nine ten eleven twelve thirteen fourteen";
		LouCommand command = LouCommand.from(LouEvents.SAY, Map.of(LouEvents.TEXT, line));

		assertTrue(command.seconds() > Act.TALK.seconds());
	}

	@Test
	void cutsAParagraphDownToABubble() {
		LouCommand command = LouCommand.from(LouEvents.SAY, Map.of(LouEvents.TEXT, "blah ".repeat(100)));

		assertEquals(LouCommand.MAX_TEXT, command.text().length());
		assertTrue(command.text().endsWith("..."));
	}

	@Test
	void everyActHasAPoseAtAnyTime() {
		for (Act act : Act.values()) {
			assertEquals(act, Act.byId(act.id()));
			for (double t = 0; t < 8; t += 0.37) {
				Pose pose = act.pose(t);
				assertTrue(Double.isFinite(pose.tilt()) && Double.isFinite(pose.lift()), act + " at " + t);
			}
		}
	}
}
