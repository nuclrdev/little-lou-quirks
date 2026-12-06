package dev.nuclr.plugin.core.lou;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

import org.junit.jupiter.api.Test;

class VoiceTest {

	private static final Path CLIPS = Path.of("src/main/resources/dev/nuclr/plugin/core/lou/voice");

	private final Voice voice = Voice.load();

	@Test
	void everyLineHasAClipAndEveryClipALine() throws Exception {
		List<String> ids = Files.readAllLines(CLIPS.resolve("lines.tsv")).stream()
				.filter(line -> !line.startsWith("#") && line.contains("\t"))
				.map(line -> line.substring(0, line.indexOf('\t')))
				.sorted().toList();
		try (Stream<Path> files = Files.list(CLIPS)) {
			List<String> wavs = files.map(path -> path.getFileName().toString())
					.filter(name -> name.endsWith(".wav"))
					.map(name -> name.substring(0, name.length() - 4))
					.sorted().toList();
			assertEquals(ids, wavs);
		}
		assertEquals(ids.size(), voice.size(), "two lines share one text");
	}

	@Test
	void everyClipDecodesToPcm() throws Exception {
		try (Stream<Path> files = Files.list(CLIPS)) {
			for (Path wav : files.filter(path -> path.toString().endsWith(".wav")).toList()) {
				try (InputStream in = new BufferedInputStream(Files.newInputStream(wav));
						AudioInputStream encoded = AudioSystem.getAudioInputStream(in)) {
					AudioFormat source = encoded.getFormat();
					AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, source.getSampleRate(), 16,
							source.getChannels(), source.getChannels() * 2, source.getSampleRate(), false);
					try (AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, encoded)) {
						assertTrue(decoded.readAllBytes().length > 10_000, wav + " is too short to be a line");
					}
				}
			}
		}
	}

	@Test
	void matchesWhateverTheCaseAndPunctuation() {
		assertEquals("poke-tickles", voice.clipFor("Hey! That tickles."));
		assertEquals("poke-tickles", voice.clipFor("  HEY that tickles"));
		assertEquals("e404-1", voice.clipFor("I looked everywhere. Even in node_modules."));
		assertNull(voice.clipFor("Something nobody recorded."));
		assertNull(voice.clipFor(null));
	}

	@Test
	void everyClickReactionIsRecorded() {
		for (LouCommand poke : LouDirector.POKES) {
			assertNotNull(voice.clipFor(poke.text()), poke.text());
		}
	}

	/** The lines Commander's LouGreeter says; kept in step by hand, so this checks the copy. */
	@Test
	void commandersGreetingsAreRecorded() {
		for (String line : List.of(
				"Good morning! Or whatever time it is. I do not have a clock.",
				"You came back! I counted to a million. Twice.",
				"Commander is up! I am up! Everybody is up!",
				"Morning. Coffee first. Then files.",
				"Welcome back. Your panels are exactly where you left them.")) {
			assertNotNull(voice.clipFor(line), line);
		}
	}
}
