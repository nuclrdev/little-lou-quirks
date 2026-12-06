package dev.nuclr.plugin.core.lou;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LouShowTest {

	private static final double WIDTH = 1200;
	private static final double FRAME = 1 / 30.0;

	private final LouShow show = new LouShow();

	/** Run frames until {@code phase} or give up after {@code seconds}. */
	private void runUntil(LouShow.Phase phase, double seconds) {
		for (double t = 0; t < seconds && show.phase() != phase; t += FRAME) {
			show.tick(FRAME, WIDTH);
		}
		assertEquals(phase, show.phase());
	}

	@Test
	void walksInPerformsAndWalksOff() {
		assertTrue(show.idle());
		show.offer(LouCommand.of(Act.WAVE, "Hi!"));
		show.tick(FRAME, WIDTH);

		assertEquals(LouShow.Phase.ENTERING, show.phase());
		assertTrue(show.x() > WIDTH, "he comes in from beyond the right edge");
		assertNull(show.bubble(), "no talking while walking in");

		runUntil(LouShow.Phase.PERFORMING, 5);
		assertEquals(show.spot(), show.x(), 0.001);
		assertEquals("Hi!", show.bubble());
		assertTrue(show.takeFreshLine());
		assertFalse(show.takeFreshLine(), "one squeak per line");

		runUntil(LouShow.Phase.LINGERING, 10);
		runUntil(LouShow.Phase.LEAVING, 3);
		runUntil(LouShow.Phase.AWAY, 10);
		assertTrue(show.idle());
	}

	@Test
	void playsQueuedActsBackToBack() {
		show.offer(LouCommand.of(Act.WAVE, "one"));
		show.offer(LouCommand.of(Act.CHEER, "two"));
		runUntil(LouShow.Phase.PERFORMING, 5);
		assertEquals("one", show.bubble());

		for (int i = 0; i < 300 && "one".equals(show.bubble()); i++) {
			show.tick(FRAME, WIDTH);
		}
		assertEquals(LouShow.Phase.PERFORMING, show.phase(), "straight on to the next act, no leaving in between");
		assertEquals("two", show.bubble());
	}

	@Test
	void dropsABurst() {
		for (int i = 0; i < LouShow.MAX_QUEUE; i++) {
			assertTrue(show.offer(LouCommand.of(Act.WAVE, null)));
		}
		assertFalse(show.offer(LouCommand.of(Act.WAVE, null)));
		assertEquals(LouShow.MAX_QUEUE, show.queued());
	}

	@Test
	void hideClearsTheQueueAndLeaves() {
		show.offer(LouCommand.of(Act.SIT, "coffee"));
		show.offer(LouCommand.of(Act.DANCE, null));
		runUntil(LouShow.Phase.PERFORMING, 5);

		show.hide();

		assertEquals(LouShow.Phase.LEAVING, show.phase());
		assertEquals(0, show.queued());
		assertNull(show.bubble());
		runUntil(LouShow.Phase.AWAY, 10);
	}

	@Test
	void turnsRoundWhenCalledBackOnHisWayOut() {
		show.offer(LouCommand.of(Act.WAVE, null));
		runUntil(LouShow.Phase.LEAVING, 15);

		show.offer(LouCommand.of(Act.BOW, "encore"));
		show.tick(FRAME, WIDTH);

		assertEquals(LouShow.Phase.ENTERING, show.phase());
		runUntil(LouShow.Phase.PERFORMING, 5);
		assertEquals("encore", show.bubble());
	}

	@Test
	void runsAcrossAndOut() {
		show.offer(LouCommand.of(Act.RUN, "AAAAH!"));
		show.tick(FRAME, WIDTH);

		assertEquals(LouShow.Phase.RUNNING, show.phase());
		assertEquals("AAAAH!", show.bubble());
		assertTrue(show.shout());
		runUntil(LouShow.Phase.AWAY, 6);
		assertTrue(show.x() < 0);
	}

	@Test
	void staysInsideAWindowThatShrinks() {
		show.offer(LouCommand.of(Act.SIT, null));
		runUntil(LouShow.Phase.PERFORMING, 5);

		show.tick(FRAME, 300);

		assertTrue(show.x() <= 260);
	}
}
