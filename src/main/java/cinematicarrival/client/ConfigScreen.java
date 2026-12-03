package cinematicarrival.client;

//? if >=1.21 {
import net.neoforged.neoforge.common.ModConfigSpec;
//?} else
/*import net.minecraftforge.common.ModConfigSpec;*/
import cinematicarrival.client.scene.Director;
import cinematicarrival.client.scene.Scene;
import dev.isxander.yacl3.api.*;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.ColorControllerBuilder;
import dev.isxander.yacl3.api.controller.CyclingListControllerBuilder;
import dev.isxander.yacl3.api.controller.DoubleSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The settings screen, built with YetAnotherConfigLib over the NeoForge config (Config): how the intro is chosen,
 * every scene with a button to watch it, the portal's colour, how the film is presented, and its sound.
 */
public final class ConfigScreen {
    private static final String K = "cinematic_beginning.settings.";

    public static Screen create(Screen parent) {
        Minecraft mc = Minecraft.getInstance();
        boolean inWorld = mc.level != null;
        // watching an intro again is for operators (as /cinematic replay is): a tool for building worlds, not a menu toy
        boolean canWatch = inWorld && mc.player != null && cinematicarrival.ServerHooks.isOp(mc.player);
        String watchTip = !inWorld ? "preview.no_world" : !canWatch ? "preview.ops_only" : null;
        List<String> ids = Director.SCENES.stream().map(Scene::id).toList();

        // ---- the intro: on/off, how the scene is chosen, the scene for "always one", watch it now
        Option<String> fixed = Option.<String>createBuilder()
                .name(t("fixed"))
                .description(id -> scene(id, t("fixed.tip")))
                .binding(Config.FIXED_SCENE.getDefault(), Config.FIXED_SCENE::get, Config.FIXED_SCENE::set)
                .controller(o -> CyclingListControllerBuilder.create(o).values(ids).formatValue(id -> Component.translatable("cinematic_beginning.scene." + id)))
                .available(Config.MODE.get() == Config.Mode.FIXED)
                .build();
        Option<Config.Mode> mode = Option.<Config.Mode>createBuilder()
                .name(t("mode"))
                .description(m -> OptionDescription.of(t("mode." + key(m) + ".tip"), Component.empty(), t("mode.all").withStyle(ChatFormatting.GRAY)))
                .binding(Config.MODE.getDefault(), Config.MODE::get, Config.MODE::set)
                .controller(o -> EnumControllerBuilder.create(o).enumClass(Config.Mode.class).formatValue(m -> t("mode." + key(m))))
                .listener((o, m) -> fixed.setAvailable(m == Config.Mode.FIXED))
                .build();
        ConfigCategory general = ConfigCategory.createBuilder()
                .name(t("general"))
                .tooltip(t("general.tip"))
                .option(Option.<Boolean>createBuilder()
                        .name(t("enabled"))
                        .description(OptionDescription.of(t("enabled.tip"), Component.empty(), t("enabled.once").withStyle(ChatFormatting.GRAY)))
                        .binding(Config.ENABLED.getDefault(), Config.ENABLED::get, Config.ENABLED::set)
                        .controller(o -> BooleanControllerBuilder.create(o).coloured(true).yesNoFormatter())
                        .build())
                .option(mode)
                .option(fixed)
                .option(ButtonOption.createBuilder()
                        .name(t("preview_intro"))
                        .text(t("watch")) // a word, not a ▶: resource packs and mods may draw that glyph as something else
                        .description(OptionDescription.of(t(watchTip == null ? "preview_intro.tip" : watchTip)))
                        .available(canWatch)
                        .action(screen -> watch(screen, null))
                        .build())
                .build();

        // ---- every scene: can it be picked, and watch it here
        ConfigCategory.Builder scenes = ConfigCategory.createBuilder().name(t("scenes")).tooltip(t("scenes.tip"));
        for (String id : ids) {
            OptionDescription about = scene(id, Component.translatable("cinematic_beginning.scene." + id + ".desc"));
            scenes.group(OptionGroup.createBuilder()
                    .name(Component.translatable("cinematic_beginning.scene." + id))
                    .description(about)
                    .option(Option.<Boolean>createBuilder()
                            .name(t("scene_on"))
                            .description(about)
                            .binding(true, () -> !Config.disabled(id), on -> Config.setDisabled(id, !on))
                            .controller(o -> BooleanControllerBuilder.create(o).coloured(true).onOffFormatter())
                            .build())
                    .option(ButtonOption.createBuilder()
                            .name(t("preview"))
                            .text(t("watch")) // a word, not a ▶: resource packs and mods may draw that glyph as something else
                            .description(scene(id, t(watchTip == null ? "preview.tip" : watchTip)))
                            .available(canWatch)
                            .action(screen -> watch(screen, id))
                            .build())
                    .optionIf(id.equals("intotheunknown"), () -> Option.<Config.PortalColor>createBuilder()
                            .name(t("portal_color"))
                            .description(c -> OptionDescription.createBuilder().text(t("portal_color.tip")).customImage(new PortalPreview(c)).build())
                            .binding(Config.PORTAL_COLOR.getDefault(), Config.PORTAL_COLOR::get, Config.PORTAL_COLOR::set)
                            .controller(o -> EnumControllerBuilder.create(o).enumClass(Config.PortalColor.class)
                                    .formatValue(c -> t("portal_color." + c.name().toLowerCase(java.util.Locale.ROOT)).withStyle(st -> st.withColor(c.swatch))))
                            .build())
                    .build());
        }

        // ---- how it looks
        ConfigCategory look = ConfigCategory.createBuilder()
                .name(t("presentation"))
                .tooltip(t("presentation.tip"))
                .option(toggle("letterbox", Config.LETTERBOX))
                .option(toggle("dialogue", Config.DIALOGUE))
                .option(toggle("subtitles", Config.SUBTITLES))
                .option(toggle("subtitle_background", Config.SUBTITLE_BACKGROUND))
                .option(toggle("skip_hint", Config.SKIP_HINT))
                .option(toggle("blinking", Config.BLINKING))
                .option(Option.<String>createBuilder()
                        .name(t("eyes"))
                        .description(OptionDescription.of(t("eyes.tip")))
                        .binding("0", EyePicker::get, EyePicker::set)
                        .customController(EyePicker::new)
                        .build())
                .option(toggle("calm", Config.CALM))
                .build();

        // ---- the words: one's own lines and chapter heading
        ConfigCategory texts = ConfigCategory.createBuilder()
                .name(t("texts"))
                .tooltip(t("texts.tip"))
                .option(text("chapter_title", Config.CHAPTER_TITLE))
                .option(text("chapter_name", Config.CHAPTER_NAME))
                .option(Option.<java.awt.Color>createBuilder()
                        .name(t("divider_color"))
                        .description(OptionDescription.of(t("divider_color.tip")))
                        .binding(new java.awt.Color(Integer.parseInt(Config.DIVIDER_COLOR.getDefault().substring(1), 16)),
                                () -> new java.awt.Color(Config.dividerColor()),
                                c -> Config.DIVIDER_COLOR.set(String.format("#%06X", c.getRGB() & 0xFFFFFF)))
                        .controller(ColorControllerBuilder::create)
                        .build())
                .group(lines("lines_chapter", Config.LINES_CHAPTER))
                .group(lines("lines_unknown", Config.LINES_UNKNOWN))
                .build();

        // ---- how it sounds
        ConfigCategory sound = ConfigCategory.createBuilder()
                .name(t("audio"))
                .tooltip(t("audio.tip"))
                .option(volume("music", Config.MUSIC_VOLUME))
                .option(volume("effects", Config.EFFECTS_VOLUME))
                .build();

        return YetAnotherConfigLib.createBuilder()
                .title(t(""))
                .category(general)
                .category(scenes.build())
                .category(look)
                .category(texts)
                .category(sound)
                .save(Config.SPEC::save)
                .build()
                .generateScreen(parent);
    }

    /** Saves what was changed, closes the settings and plays the scene here (null: as the settings would choose). */
    private static void watch(dev.isxander.yacl3.gui.YACLScreen screen, String scene) {
        screen.finishOrSave();
        Minecraft.getInstance().setScreen(null);
        FilmManager.preview(scene);
    }

    private static Option<Boolean> toggle(String name, ModConfigSpec.BooleanValue value) {
        return Option.<Boolean>createBuilder()
                .name(t(name))
                .description(OptionDescription.of(t(name + ".tip")))
                .binding(value.getDefault(), value::get, value::set)
                .controller(o -> BooleanControllerBuilder.create(o).coloured(true).onOffFormatter())
                .build();
    }

    private static Option<String> text(String name, ModConfigSpec.ConfigValue<String> value) {
        return Option.<String>createBuilder()
                .name(t(name))
                .description(OptionDescription.of(t(name + ".tip")))
                .binding(value.getDefault(), value::get, value::set)
                .controller(StringControllerBuilder::create)
                .build();
    }

    /** One's own lines for a scene, one picked at random each time; an empty list keeps the built-in ones. */
    private static ListOption<String> lines(String name, ModConfigSpec.ConfigValue<List<? extends String>> value) {
        return ListOption.<String>createBuilder()
                .name(t(name))
                .description(OptionDescription.of(t(name + ".tip")))
                .binding(List.of(), () -> new ArrayList<String>(value.get()), value::set)
                .controller(StringControllerBuilder::create)
                .initial("")
                .collapsed(false) // collapsed and empty, YACL draws its "empty" label over the next row
                .build();
    }

    private static Option<Double> volume(String name, ModConfigSpec.DoubleValue value) {
        return Option.<Double>createBuilder()
                .name(t(name))
                .description(OptionDescription.of(t(name + ".tip")))
                .binding(value.getDefault(), value::get, value::set)
                .controller(o -> DoubleSliderControllerBuilder.create(o).range(0.0, 1.0).step(0.05)
                        .formatValue(v -> v <= 0.001 ? t("volume.off") : Component.literal(Math.round(v * 100) + "%")))
                .build();
    }

    // shortcut: text only for now; the animated previews come back once the scenes are final
    private static OptionDescription scene(String id, Component text) { return OptionDescription.of(text); }

    private static String key(Config.Mode m) { return m.name().toLowerCase(java.util.Locale.ROOT); }

    private static net.minecraft.network.chat.MutableComponent t(String key) {
        return Component.translatable(key.isEmpty() ? "cinematic_beginning.settings" : K + key);
    }

    private ConfigScreen() {}
}
