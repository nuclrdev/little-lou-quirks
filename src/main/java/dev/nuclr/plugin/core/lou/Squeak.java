package dev.nuclr.plugin.core.lou;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

import lombok.extern.slf4j.Slf4j;

/**
 * Lou's squeak, the same chirp as on the website: a quiet square wave sliding up (a new line)
 * or down (a scream), for whatever he says that {@link Voice} has no recording of. Made on the
 * spot and played on a virtual thread so the event-dispatch thread never waits for a sound card.
 */
@Slf4j
final class Squeak {

	private static final float RATE = 22050f;

	private Squeak() {
	}

	static void play(boolean up) {
		Thread.ofVirtual().name("lou-squeak").start(() -> {
			byte[] samples = chirp(up ? 520 : 900, up ? 1400 : 260, 0.2);
			AudioFormat format = new AudioFormat(RATE, 8, 1, true, false);
			try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
				line.open(format, samples.length);
				line.start();
				line.write(samples, 0, samples.length);
				line.drain();
			} catch (Exception | LinkageError e) {
				log.debug("No squeak: {}", e.toString());
			}
		});
	}

	/** An exponential slide from {@code from} to {@code to} Hz, fading out over {@code seconds}. */
	static byte[] chirp(double from, double to, double seconds) {
		int n = (int) (RATE * seconds);
		byte[] out = new byte[n];
		double phase = 0;
		for (int i = 0; i < n; i++) {
			double k = (double) i / n;
			double freq = from * Math.pow(to / from, Math.min(1, k / 0.9));
			phase += freq / RATE;
			double gain = 0.12 * Math.pow(0.0001 / 0.12, k);
			out[i] = (byte) ((phase % 1 < 0.5 ? 1 : -1) * gain * 127);
		}
		return out;
	}
}
