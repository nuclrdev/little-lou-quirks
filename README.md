# Little Lou

Little Lou, the stickman from the Nuclr films, lives on Commander's function key bar. He stays
off screen until somebody asks him to do something; then he walks in from the right, does it,
hangs about for a moment and walks off again.

Commander and any plugin can drive him through the event bus. Nobody needs this plugin on the
classpath: if Lou is not installed, is disabled, or was sent home, nobody hears the event and
nothing happens.

```java
var bus = context.getEventBus();

bus.emit(this, "lou.do", Map.of("action", "cheer", "say", "All copied!"));
bus.emit(this, "lou.do", Map.of("action", "sad", "say", "Something broke. I am as surprised as you.", "seconds", 5));
bus.emit(this, "lou.say", Map.of("text", "I looked everywhere. Even in node_modules.", "shout", true));
bus.emit("lou.hide");
```

## Events

| Event | Keys | What he does |
|---|---|---|
| `lou.do` | `action` (required), `say`, `shout`, `seconds`, `hat`, `voice` | performs an act, saying `say` in his bubble |
| `lou.say` | `text` (required), `shout`, `seconds`, `hat`, `voice` | stands about and says `text` |
| `lou.hide` | none | forgets everything queued and walks off |

- `action`: `wave`, `cheer`, `sad` (own rain cloud), `dance`, `panic`, `dizzy` (stars), `sit`
  (with coffee), `sleep`, `think`, `shrug`, `jump`, `bow`, `cool` (shades), `facepalm`, `talk`,
  and `run` (screams across the window and out).
- `say` / `text`: up to 140 characters; longer lines are cut. Lou speaks English only.
- `shout`: `true` for a yellow, bigger bubble.
- `seconds`: 1 to 20. By default the act lasts long enough to read the bubble.
- `voice`: what he says out loud when it is not the whole bubble, such as the fixed part of a
  line that also shows a name or a number ("I checked its pockets. Empty." for "Claude is out of
  tokens. I checked its pockets. Empty."), so a recording of that part plays.
- `hat`: `santa`, `party` or `boss` (a top hat) for him to wear during the act. Unknown hats are
  ignored.

Acts queue up and play back to back. A burst of more than six waiting acts is dropped, so a
plugin in a loop cannot keep him busy for minutes. Unknown actions are ignored.

## His voice

Lou talks in the films' ElevenLabs "Little Lou" voice when he has a recording of the line:
the website's lines plus the ones made for Commander and for AI Projects' coach, all listed in
`src/main/resources/dev/nuclr/plugin/core/lou/voice/lines.tsv`. Case, spacing and punctuation
do not matter when matching. Any other line gets a squeak, and the bubble still shows it.

A new line takes an ElevenLabs clip in the same voice (Eleven v3), re-encoded with
`ffmpeg -i in.mp3 -ar 22050 -ac 1 -c:a pcm_mulaw <id>.wav`, plus a row in `lines.tsv`.
`VoiceTest` checks that every row has a clip and every clip a row.

## The user stays in charge

- Click Lou and he reacts. Right-click him to mute his squeak or send him home until Commander
  restarts.
- Disabling the plugin in Plugin Management silences him at once.
- A plugin may offer to hide him for good: it sets `hidden` to `true` in the `LittleLou` settings
  namespace (`LouEvents.SETTINGS`, `LouEvents.HIDDEN`) and sends `lou.hide`. He then ignores every
  event, across restarts, until `hidden` is `false` again. AI Projects does this from its UI menu.

## Licence

The code is Apache-2.0 ([LICENSE](LICENSE)). The Little Lou character and his voice
recordings are not: they stay © nuclr.dev, all rights reserved, and may only be used as part
of this plugin inside Nuclr Commander. See [NOTICE](NOTICE).

## Build

```
mvn clean package
```

`deploy.bat` builds, signs and copies the ZIP into a local Commander checkout.
