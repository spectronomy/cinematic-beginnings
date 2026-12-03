# Cinematic: Beginning for modpack authors

This works the same on every build of the mod (NeoForge 1.21.1, Fabric 1.21.1, 1.21.11 and 26.x, Forge 1.20.1,
Fabric 1.20.1; on Fabric the config files come through Forge Config API Port). You can ship the mod set up the way you want it. Your players then see the intro you prepared without changing any
settings themselves. This takes no code and no extra mods: two config files and, if you like, a theme folder.

| What you want | What to put in your pack |
|---|---|
| Your settings for every player | `defaultconfigs/cinematic_beginning-client.toml` |
| Intro rules and texts for every world | `defaultconfigs/cinematic_beginning-server.toml` |
| Your own look: pages, dialogue boxes, font, texts, music | the folder `config/cinematic_beginning/theme/` |

**On 1.20.1** (Forge, and Fabric with Forge Config API Port) the loader has no game-wide server config and copies only
server configs from `defaultconfigs/`: ship your client settings as `config/cinematic_beginning-client.toml`, and
`defaultconfigs/cinematic_beginning-server.toml` is copied into each new world's `serverconfig/` folder.

---

## 1. Settings for every player

1. In the game, open Mods → Cinematic: Beginning → Config (on Fabric through ModMenu) and set everything the way you want.
2. Copy `config/cinematic_beginning-client.toml` from your game folder into your pack as
   `defaultconfigs/cinematic_beginning-client.toml`.

On a player's first start, the loader copies that file to `config/`. Later the player can still change the settings,
and an update of your pack keeps their changes. To force your settings on every update instead, ship the file as
`config/cinematic_beginning-client.toml`.

The file holds:
- whether an intro plays, how its scene is chosen, and which scenes can be picked;
- the cinema bars, lines, subtitles, skip hint, blinking and calm camera;
- the portal colour, music and sound volume;
- the colour of the ornament under the chapter heading (`dividerColor`, `#RRGGBB`);
- the player's own lines, chapter heading and the name under it.

Every setting has a comment in the file.

## 2. Every world

On the first start, the loader copies `defaultconfigs/cinematic_beginning-server.toml` to
`config/cinematic_beginning-server.toml`. That file applies to every world in the game folder, and to a server
running your pack. A single world can still have its own copy in `<world>/serverconfig/cinematic_beginning-server.toml`,
which then wins for that world.

| Setting | What it does |
|---|---|
| `introForNewPlayers` | Whether newcomers get an intro at all. |
| `scene` | One scene for every newcomer (`newchapter`, `intotheunknown` or an addon's id); empty lets each player's settings choose. |
| `linesNewChapter` | The narrator's line in A New Chapter, e.g. a welcome to your pack. One is picked at random. |
| `linesIntoTheUnknown` | What the hero says as the rift closes. |
| `chapterTitle` | The heading in A New Chapter, instead of "Chapter One". |
| `chapterName` | The name under the heading, e.g. your pack's name, instead of the world's name. |

Keep lines short: a line shows for at most about five seconds.

A player's own texts, set in their settings, come before the server's.

## 3. Your own look: the theme folder

Put a folder `config/cinematic_beginning/theme/` into your pack, laid out like the root of a resource pack (a
`pack.mcmeta` is not needed). The mod loads it by itself, always on and above every other resource pack. Players do
not have to switch anything on, and its order cannot go wrong. It shows in the resource pack list as "Cinematic:
Beginning theme".

Put in only the files you want to change. Everything else stays as built in.

| What | Path inside `theme/` |
|---|---|
| The book's six pages | `assets/cinematic_beginning/textures/gui/page_forest.png`, `page_village.png`, `page_cave.png`, `page_coast.png`, `page_hero.png`, `page_world.png` |
| Box behind the hero's lines | `assets/cinematic_beginning/textures/gui/sprites/dialogue/line.png` |
| Box behind the narrator's lines | `assets/cinematic_beginning/textures/gui/sprites/dialogue/narrator.png` |
| Font of all lines | `assets/cinematic_beginning/font/dialogue.json` |
| Any text (lines, heading, scene names) | `assets/cinematic_beginning/lang/<language>.json` |
| Music | `assets/cinematic_beginning/sounds.json` and your `.ogg` files in `assets/cinematic_beginning/sounds/` |

**Pages.** Each page is a PNG of exactly 80×128 pixels. The book shows them as three spreads: forest and village,
cave and coast, then hero and world. On each page the picture sits at x 8 to 71, y 10 to 57 (64×48). The camera
dives into the picture on `page_world.png`, so keep a picture there. The built-in pages are drawn in 2×2 pixel
squares, so they match the book's pixel size. Finer art works too.

**Dialogue boxes and font.** See section 1 of [ADDONS.md](ADDONS.md) for the nine-slice `.png.mcmeta`. You can start
from `tools/example-dialogue-pack` in this repository.

**Texts.** Override only the keys you need, in each language you support. The keys are in the mod's
`assets/cinematic_beginning/lang/en_us.json`, e.g. `cinematic_beginning.line.chapter.0` and `.1` (narrator),
`cinematic_beginning.line.unknown.0` to `.2` (hero), and `cinematic_beginning.chapter.title`. Texts from the config
files above come before these.

**Music.** Define a sound event in `sounds.json`:
- `music.newchapter` for A New Chapter;
- `music.intotheunknown` for Into the Unknown;
- `music` for every scene.

The scene's own music is used where you define none.

```json
{ "music.newchapter": { "sounds": [ { "name": "cinematic_beginning:my_theme", "stream": true } ] } }
```

That plays `assets/cinematic_beginning/sounds/my_theme.ogg`. The log confirms it with
`[cinematic_beginning] music from the resources: cinematic_beginning:music.newchapter`.

**Checks.** Whenever resources load, the mod checks the theme's pages. A page of the wrong size, or a file that is not
a readable PNG, is reported in a toast with the file's name and in the log. Press F3+T to reload after a change.

## 4. Before you publish

- Start the pack with a fresh game folder and create a new world: the intro should look and sound as you set it.
- Watch the log for lines starting with `[cinematic_beginning]`.
- The same files work on a server running your pack. The server sends the texts of its
  `config/cinematic_beginning-server.toml` to every player who has the mod.
