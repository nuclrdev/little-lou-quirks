package dev.nuclr.plugin.core.lou;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;

import lombok.extern.slf4j.Slf4j;

/**
 * Lou's voice: the films' ElevenLabs "Little Lou" recordings, the same clips the website plays,
 * re-encoded to 22 kHz mono mu-law WAV so Java Sound plays them without an MP3 decoder.
 * {@code voice/lines.tsv} says which line each clip says; a line he has no recording of gets his
 * squeak instead. A new line starts by cutting off the one before, as on the website.
 */
@Slf4j
final class Voice {

	private static final String DIR = "/dev/nuclr/plugin/core/lou/voice/";

	private final Map<String, String> clips;
	private Clip playing;

	private Voice(Map<String, String> clips) {
		this.clips = clips;
	}

	/** The voice with every clip {@code voice/lines.tsv} lists; without the index, squeaks only. */
	static Voice load() {
		Map<String, String> clips = new HashMap<>();
		try (InputStream in = Voice.class.getResourceAsStream(DIR + "lines.tsv")) {
			if (in != null) {
				var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
				for (String line = reader.readLine(); line != null; line = reader.readLine()) {
					int tab = line.indexOf('\t');
					if (!line.startsWith("#") && tab > 0) {
						clips.put(key(line.substring(tab + 1)), line.substring(0, tab));
					}
				}
			}
		} catch (IOException e) {
			log.warn("Lou lost his voice: {}", e.toString());
		}
		return new Voice(Collections.unmodifiableMap(clips));
	}

	/** Lines match whatever their case, spacing and punctuation: "HEY! that tickles" is the clip too. */
	static String key(String text) {
		return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "");
	}

	/** The clip id that says {@code text}, or {@code null}. */
	String clipFor(String text) {
		return text == null ? null : clips.get(key(text));
	}

	int size() {
		return clips.size();
	}

	/** Say {@code text}, or squeak when there is no recording of it (or nothing to say: a scream squeaks down). */
	void speak(String text, boolean scream) {
		String clip = clipFor(text);
		if (clip == null) {
			Squeak.play(!scream);
			return;
		}
		Thread.ofVirtual().name("lou-voice").start(() -> play(clip));
	}

	/** Stop talking at once: he was muted or the plugin is going away. */
	synchronized void stop() {
		if (playing != null) {
			playing.close();
			playing = null;
		}
	}

	private void play(String clip) {
		try (InputStream raw = Voice.class.getResourceAsStream(DIR + clip + ".wav")) {
			if (raw == null) {
				log.debug("No clip {}", clip);
				return;
			}
			AudioInputStream encoded = AudioSystem.getAudioInputStream(new BufferedInputStream(raw));
			AudioFormat source = encoded.getFormat();
			AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, source.getSampleRate(), 16,
					source.getChannels(), source.getChannels() * 2, source.getSampleRate(), false);
			Clip next = AudioSystem.getClip();
			next.addLineListener(event -> {
				if (event.getType() == LineEvent.Type.STOP) {
					next.close();
				}
			});
			try (AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, encoded)) {
				next.open(decoded);
			}
			synchronized (this) {
				stop();
				playing = next;
				next.start();
			}
		} catch (Exception | LinkageError e) {
			// No sound device, a busy line: the bubble still says it.
			log.debug("Lou could not say {}: {}", clip, e.toString());
		}
	}
}
