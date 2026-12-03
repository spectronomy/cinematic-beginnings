# Cinematic: Beginning: addons and resource packs

Two ways to change the mod:

- **Resource packs, no code.** The look of the dialogue (a box behind each line, its font) and the lines' text.
  A modpack can ship the same files in a theme folder that is always on, with its settings: see
  [MODPACKS.md](MODPACKS.md).
- **Addon mods.** New scenes, replacing a built-in scene, reacting while a film plays, and starting a scene from your
  code.

The mod exists for NeoForge 1.21.1, Fabric 1.21.1, Forge 1.20.1, Fabric 1.20.1, Fabric 1.21.11 and Fabric
26.1.1-26.1.2, 26.2 and 26.3, mod id `cinematic_beginning`. The API is the same on all of them; only how you listen for
its two events depends on the loader (sections 3 and 5), and Minecraft's own names change between versions (on 26.2 and
later, which have no `MultiBufferSource`, a `Film.Prop` draws into the mod's `cinematicarrival.client.render.MultiBufferSource`,
used the same way: `getBuffer(renderType)`).
On 1.20.1 the dialogue boxes of section 1 are the same files: the mod draws them itself there, since 1.20.1 has no GUI
sprites.

---

## 1. The dialogue's look (resource pack)

Lines appear centred in the lower cinema bar. Behind each line the mod draws a **GUI sprite**. By default the sprite
is empty, so you only see text. A resource pack replaces these files:

| What | Path inside the pack |
|---|---|
| Box behind the hero's lines | `assets/cinematic_beginning/textures/gui/sprites/dialogue/line.png` |
| Box behind the narrator's lines | `assets/cinematic_beginning/textures/gui/sprites/dialogue/narrator.png` |
| Font of all lines | `assets/cinematic_beginning/font/dialogue.json` |

The boxes stretch to fit the text, so give each PNG a `.png.mcmeta` with **nine-slice** scaling. The corners stay
crisp and the edges and middle stretch:

```json
{ "gui": { "scaling": { "type": "nine_slice", "width": 16, "height": 16, "border": 4 } } }
```

(`width`/`height`: the size the PNG is drawn at; `border`: the part of each edge that never stretches.)

Sizes: the box reaches 8 GUI pixels past the text on the left and right, 5 above it and 3 below the last row. On large
screens the whole line is drawn 1.25 times bigger. The box fades in and out with its line.

The font file works like any Minecraft font definition. By default it only points at the normal font:

```json
{ "providers": [ { "type": "reference", "id": "minecraft:default" } ] }
```

Replace it with `bitmap` or `ttf` providers to give the dialogue a font of its own.

**A working example:** `tools/example-dialogue-pack` (dark boxes for the hero, warm ones for the narrator). Copy the
folder into `resourcepacks/` and switch it on. Your pack must sit **above** the mods' own resources, which is where the
game's pack menu puts it. If you edit `options.txt` by hand, list the pack after `"mod_resources"`.

**The words:** the lines are translations, `cinematic_beginning.line.<key>.<n>` (for example `unknown.0`–`unknown.2`,
`chapter.0`–`chapter.1`), and the chapter heading is `cinematic_beginning.chapter.title`. A resource pack can override
any of them in `assets/cinematic_beginning/lang/<language>.json`. Players can also type their own lines in the mod's
settings (*Texts* tab). Theirs win over the language files.

---

## 2. Setting up an addon

- A mod for one of the loaders above. Everything in this API is **client side**.
- Build against the mod's jar without shipping it:
  ```groovy
  dependencies {
      compileOnly files('libs/cinematic-beginning-1.0.0+1.21.1-neoforge.jar') // the jar for your loader and version
      // to try it in your dev client, also: runtimeOnly the same jar and YetAnotherConfigLib v3
  }
  ```
- Declare the dependency in your `neoforge.mods.toml` (Forge: `mods.toml` with `mandatory = true` in place of `type`;
  Fabric: `"depends": { "cinematic_beginning": "*" }` in `fabric.mod.json`):
  ```toml
  [[dependencies.yourmod]]
  modId = "cinematic_beginning"
  type = "required"        # or "optional" if your mod also works without it
  versionRange = "[1.0,)"
  ordering = "AFTER"
  side = "CLIENT"
  ```
- Never put the mod's jar inside yours or re-upload it. Players install it themselves. Read the mod's licence for what
  addons may and may not do.

---

## 3. Adding a scene

A scene is a class that implements `cinematicarrival.client.scene.Scene`:

| Method | What it does |
|---|---|
| `id()` | A unique id: lowercase `a-z 0-9 _`, starting with your mod id (`examplemod_sunrise`). No colon: the `/cinematic replay` command takes the id as one word. |
| `suitability(Env)` | How well the scene fits this place. 0 means never. The built-in scenes say 3. In the default mode the mod weighs the scenes by fit × fit. |
| `build(Film)` | Fills in the film: the camera, the hero, words, sounds. If the place turns out wrong, throw `new Scene.Unfit("why")` and another scene is tried. |

Register it from your client entry point. NeoForge and Forge: on the **mod** event bus.

```java
modBus.addListener((RegisterScenesEvent e) -> e.register(new SunriseScene()));
```

Fabric: in your `ClientModInitializer`.

```java
RegisterScenesEvent.EVENT.register(e -> e.register(new SunriseScene()));
```

`RegisterScenesEvent` (package `cinematicarrival.api`) is fired once as the client finishes loading. Registering a
scene with a built-in id (`newchapter`, `intotheunknown`) **replaces** that scene. Your scene then also appears in the
mod's settings. Give it a name and a description in your own language file:

```json
"cinematic_beginning.scene.examplemod_sunrise": "Sunrise",
"cinematic_beginning.scene.examplemod_sunrise.desc": "The hero watches the sun come up."
```

### The whole example

This file is compiled with every build of the mod, so it always matches the API:
[`src/test/java/cinematicarrival/api/ExampleAddonScene.java`](../src/test/java/cinematicarrival/api/ExampleAddonScene.java)

```java
public final class ExampleAddonScene implements Scene {
    @Override public String id() { return "examplemod_sunrise"; }
    @Override public int suitability(Env env) { return 2; }

    @Override
    public void build(Film f) {
        Env env = f.env;
        var a = f.actor;
        f.finalYaw = env.scenicYaw(f.rnd);             // where the player looks when the film hands over
        a.start(P.YAW, f.finalYaw);
        f.black.set(1);
        f.black.to(0.2f, 1.5f, 0, Ease.IN_OUT);         // fade in from black

        Vec3 head = a.head(0).subtract(env.anchor);    // film positions are relative to env.anchor
        Vec3 front = Cams.around(env, head, f.finalYaw, 3.0, 0.2);
        f.shot(0, 6).from(front).to(front.add(0, 0.3, 0)).look(head).fov(50, 44).shake(0.3f);

        f.sound(0.5f, SoundEvents.AMETHYST_BLOCK_CHIME, head, 0.6f, 1.2f);
        f.say(1.5f, "examplemod.line.sunrise", 2, false); // examplemod.line.sunrise.0 / .1 in your lang files
        a.to(1.0f, 0.8f, Ease.IN_OUT, P.HEAD_P, -10);     // looks up a little
        float looked = Moves.lookAround(f, 2.5f, f.finalYaw, false);
        Moves.ending(f, looked, 1.2f);                    // the camera flies into the player's eyes; the film ends
    }
}
```

---

## 4. The film toolkit

Time is in **seconds** from the start of the film. Positions are **relative to `env.anchor`**: the spot where the
player stands, at their feet. The film is planned in full before it plays. `build` only adds keys and shots, and
nothing runs until it returns.

**The place: `Env env = f.env`**
- `scenicYaw(rnd)`: a direction with a view.
- `groundRel(pos)`: the ground height at a spot.
- `walkable(a, b)`: whether a person can walk from `a` to `b`.
- `clear(a, b)`: whether the view between two points is free of blocks and foliage.
- `world(rel)`: turns a film position into a world position.

**The hero: `var a = f.actor`.** It is drawn with the player's own skin (or their Figura avatar). It is moved by
channels of `P`:
- `X`, `Z`, `YAW`: where it stands and faces.
- `LEAN`, `BEND`, `ROLL`, `TWIST`: the body.
- `HEAD_P`, `HEAD_Y`, `HEAD_R`: the head.
- `RA_X`/`RA_Y`/`RA_Z` and `LA_*`: the arms. `RL_*` and `LL_*`: the legs.
- `ALPHA`: fade in and out. `EYES`: blinking.

Moving it:
- `start(P, value)`: the value at time 0.
- `to(t, duration, Ease, P, value, P, value, ...)`: a smooth change.
- `walk(t, x, z, speed)`: walks there and returns when it arrives.
- `look(t, duration, pos)`: turns the head to a point.
- `head(t)`, `local(t, x, y, z)`: where things are.

**Ready-made gestures: `Moves`**
- `lookAround(f, t, yaw, big)`, `lookAtHands(f, t)`, `turnInPlace(f, t, yaw)`.
- `ending(f, t, hold)`: the camera's flight into the player's eyes. End every film with it. The film is over when the
  camera lands.

**The camera: `f.shot(t0, t1)`**, chained: `.from(pos)`, `.to(pos)`, `.look(pos)` or `.look(t -> pos)` to follow
something, `.fov(a, b)`, `.shake(s)`, `.move(Ease)`. The newest shot that has started is the one you see.
`.blend(seconds)` glides from the previous shot instead of cutting. If the glide would pass through the hero, the
camera swings around them. With the player's *calm camera* setting, every blend becomes a fade through black. To find
good camera spots, use `Cams.around(env, focus, yaw, distance, height)`, `Cams.shoulder(...)` and
`Cams.aroundSeeing(...)`. They keep the lens out of blocks and leaves.

**Words, sound and screen**
- `f.say(t, key, variants, narrator)`: shows a random one of `key.0` … `key.(variants-1)`. A key with a dot is your own
  translation key; a plain one is the mod's.
- `f.sound(t, sound, pos, volume, pitch)`.
- `f.music` and `f.musicAt`.
- `f.black` (a fade track: `set`, `to`), `f.bars` (the cinema bars), `f.dip(t, half)` (a short dip through black).

**Your own drawing**
- `f.props.add(Film.Prop)`: something drawn in the world for the film only, never a real block or entity.
- `f.overlays.add(Film.Overlay)`: something drawn on the screen, under the cinema bars.

---

## 5. When a film plays

Two events on the client, in package `cinematicarrival.api`. NeoForge: on `NeoForge.EVENT_BUS`; Forge: on
`MinecraftForge.EVENT_BUS`:

```java
NeoForge.EVENT_BUS.addListener((FilmEvent.Start e) -> myOverlay.hide());          // e.scene(): the scene's id
NeoForge.EVENT_BUS.addListener((FilmEvent.End e) -> myOverlay.show());            // e.skipped(): skipped or not
```

Fabric:

```java
FilmEvent.START.register(e -> myOverlay.hide());
FilmEvent.END.register(e -> myOverlay.show());
```

While a film plays the mod already hides the HUD (it sets the F1 state, so most mods' overlays follow), keeps the player
still, and owns the camera. Use these events for anything of yours that does not follow on its own.

---

## 6. Starting a scene yourself

- **From client code:** `cinematicarrival.client.FilmManager.preview("examplemod_sunrise")`. It plays here and now,
  the way an operator's replay does. Pass `null` to let the player's settings choose.
- **From the server:** `/cinematic replay <players> [scene]` (operators). From server code you can run the same command:
  ```java
  server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "cinematic replay " + playerName + " examplemod_sunrise");
  ```
  A player whose client lacks that scene gets another one.

Servers can also choose the intro for new players in `config/cinematic_beginning-server.toml` (a world's own copy in
`<world>/serverconfig/` overrides it). The `scene`
setting there can be an addon's id too. The same file holds what the built-in scenes say to newcomers, such as a
welcome to the server: `linesNewChapter`, `linesIntoTheUnknown`, `chapterTitle` and `chapterName`. A player's own
texts, set in their settings, come first.

---

## 7. What stays stable

**API version 1.** Within 1.x these keep working:
- `cinematicarrival.api.*` (`RegisterScenesEvent`, `FilmEvent`, on Fabric their `EVENT`, `START` and `END`).
- The `Scene` interface.
- The public methods of `Film`, `Shot`, `Env`, `Actor`, `Cams`, `Moves`, `P` and `Ease` used above.
- `FilmManager.preview`.
- The resource paths in section 1.

Everything else, such as the renderers, mixins and the built-in scenes' code, is internal and may change in any
release.
