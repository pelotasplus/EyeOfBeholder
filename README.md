# Eye of the Beholder I & II - Compose Multiplatform Remake

This project aims to bring the classic first-person dungeon crawlers to modern platforms while staying faithful to the original VGA DOS experience. Built entirely in Kotlin, it runs on Android, iOS, Desktop, and Web.

*Eye of the Beholder II* is playable end to end. *Eye of the Beholder* is on its way: its dungeon renders, and the rest follows. A start screen picks which one to play.

It started in Flutter, as a way to learn it, and moved to Compose Multiplatform to go faster. Thanks to Claude Code there is now something to actually look at — and to play, in your browser:

**[eob.pelotasplus.dev →](https://eob.pelotasplus.dev/)**

## Features

- Binary file parsing for original game assets (MAZ, VCN, VMP, PAL, INF, CPS, DEC, DCR, ITEM.DAT)
- LCW and run-length decompression
- 3D viewport rendering with wall depth, decorations, doors, items and monsters
- Level script interpreter (doors, triggers, plates, spawns, set pieces)
- Combat, items, resting, saving and loading
- Full-screen cut scenes, the ending sequence and the credit roll
- AdLib sound rendered ahead of time to samples
- A debug panel: jump to any level and entry point, walk through walls, freeze
  the monsters, and a viewer for the CPS graphics
- **Spells (in progress)** — wands, scrolls and the spells the dungeon casts at
  the party all work; what is missing is the party's own spellbook: memorising
  at rest, praying, scribing scrolls, and the casting UI that goes with them
- Bugs, bugs, and more bugs. Help me squash them!

## Platforms

| Platform | Status |
|----------|--------|
| **[Web (Wasm/JS)](https://eob.pelotasplus.dev/)** | Deployed and played — the only one that gets tested. `?game=eob1` or `?game=eob2` skips the start screen |
| Desktop (JVM) | Built, not play-tested |
| Android | Built, not play-tested |
| iOS | Built, not play-tested |

Everything is one Kotlin Multiplatform codebase, so all four targets build — but
the web build is the one actually played, and it is where any bug will have been
found. The other three are expected to work rather than known to.

## Getting the game data

The games' own data files are not in this repository and never will be. To
build and play it yourself you need your own copy of the DOS release of either
game, or both (English, VGA):

- **Eye of the Beholder** — the folder with `EOBDATA1.PAK` … `EOBDATA6.PAK`
  in it; almost everything the game needs is packed inside those.
- **Eye of the Beholder II: The Legend of Darkmoon** — the folder with
  `LEVEL1.INF`, `ITEM.DAT` and the rest lying loose in it.

Put them beside the checkout as `../EOB1` and `../EOB2`, then stage them,
which copies and unpacks them into the place the app reads them from:

```bash
./gradlew :gameData:stage
```

A game whose folder is not there is skipped. Kept somewhere else, name the
folders — `-` skips a game, and the third is where the staged files go:

```bash
./gradlew :gameData:stage --args="/games/EOB1 /games/EOB2"
./gradlew :gameData:stage --args="- /games/EOB2"
```

That fills `composeApp/src/commonMain/composeResources/files/eob1/` and
`…/files/eob2/`, each with a `manifest.txt` listing what is there. The whole
`files/` folder is ignored by git, so nothing staged can be committed by
mistake. Run it again whenever the game files change; it overwrites what it
staged before.

**Sound.** Both games' AdLib music and effects are scores for a sound chip,
so they are rendered into samples once, ahead of time (a few minutes). The
first game's bank is rendered from where the staging unpacked it:

```bash
brew install adplay ffmpeg
scripts/render-adlib.py ../EOB2 composeApp/src/commonMain/composeResources/files/eob2/audio
scripts/render-adlib.py composeApp/src/commonMain/composeResources/files/eob1 \
    composeApp/src/commonMain/composeResources/files/eob1/audio
```

Without them the game plays silently and `SoundBanksTest` fails.

## Quick Start

```bash
# Run desktop application
./gradlew :composeApp:run

# Run the web build, rebuilding on save
./gradlew :composeApp:wasmJsBrowserDevelopmentRun --continuous
```

### Tests

Most of the suite reads the game's own data files, which are not in this
repository (see [Getting the game data](#getting-the-game-data)), so there
are two ways to run it:

```bash
# Everything, for a checkout with both games staged
./gradlew :composeApp:jvmTest

# Only what needs no game data - what CI can run
./gradlew :composeApp:jvmTest -PwithoutGameData
```

Rendering is guarded by golden-image tests: each one draws a known frame with
the real assets and compares it byte for byte against a reference PNG in
`composeApp/src/jvmTest/goldens/`.

## Letting an agent play

The game can be played by an AI agent through MCP. The agent is told only
what a player could know: the squares in sight as they look, the party, the
messages, the screen as a picture. It acts by naming what a player does
(step, turn, use a hand, cast from the book), and the game stands still
between its actions, running only when it says to wait.

```bash
# Once, and again after changing it: the server the agent talks to
./gradlew :agentServer:installDist
```

1. Start Claude Code in this project. `.mcp.json` registers the server as
   `eob`; allow it when asked.
2. Run the game, open the **Debug** menu and switch **Agent** on. It calls the
   server on `127.0.0.1:47110` and reads **Agent: connected** once it is there.
3. Ask the agent to play.

With the agent switched on, the Debug menu also offers **QA mode**: the agent
is then told everything — the game's own warnings, what has not been written
yet, the whole world behind the view — and can set a check up directly
(teleport, give a spell or an item, spawn a monster, heal). It is for hunting
bugs, and is off unless the person at the game turns it on.

The game only ever connects out, to this machine, and only while the switch is
on. Switching it off, or the server going away, gives the game back to the
player. The design is in `agentServer/` and
`composeApp/src/commonMain/kotlin/pl/pelotasplus/eyeofbeholder/agent/`.

## Credits

This project would not have been possible without the people who worked out
how Westwood's file formats and engine behave, and then wrote it all down.

- **[ScummVM](https://www.scummvm.org/)** — its `engines/kyra/` is a
  reverse-engineered reimplementation of the Eye of the Beholder engines, and
  it is what made the hard bugs findable. When a wall drew wrong, or a script
  did something that made no sense, there was somewhere to go and see how it
  was supposed to behave. Decades of patient work by people who did it for the
  love of these games, and freely given away; this project would have stalled a
  dozen times over without it. ScummVM is licensed GPL-2.0-or-later; it is used
  here as documentation rather than as a source of code.
- **[The Shikadi ModdingWiki](https://moddingwiki.shikadi.net/wiki/Category:Westwood_Studios_File_Formats)**
  — community documentation of the Westwood Studios file formats, including
  the LCW/Format80 compression these assets are packed with.
- **[Eye of the Beholder file formats](https://bitbucket.org/JackAsser/eye-of-the-beholder-file-formats)**
  by JackAsser — notes on the MAZ, VMP, VCN, DEC and INF formats specifically.

And, of course, **Westwood Associates** and **SSI**, who made the game in 1991.

## Legal

This is a fan project for educational purposes. The games' own data files are
not in this repository — you need your own copy of the games to run it; see
[Getting the game data](#getting-the-game-data).

Two things derived from the game are here, and both are here because the tests
need them:

- the golden PNGs in `composeApp/src/jvmTest/goldens/`, which are frames this
  renderer drew from the original artwork and are compared against to catch
  rendering regressions;
- short strings from the game's own text — screen messages, and the dialogue
  of the ending — quoted in the source so that what is drawn can be asserted.

*Eye of the Beholder* and *Advanced Dungeons & Dragons* are trademarks of their
respective owners; this project is not affiliated with or endorsed by any of
them.

## License

MIT, covering the code in this repository. The rendered frames and quoted
strings described above are derived from the original game and are not ours to
license.
