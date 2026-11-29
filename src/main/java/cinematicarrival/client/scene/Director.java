package cinematicarrival.client.scene;

import cinematicarrival.client.Config;
import cinematicarrival.client.scenes.*;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Picks an intro that suits the place and builds it; falls back to another (or none) when a scene does not fit. */
public final class Director {
    private static final Logger LOG = LogUtils.getLogger();

    /** Every scene: the built-in ones, then the addons' (RegisterScenesEvent); an addon's may replace a built-in by id. */
    public static List<Scene> SCENES = List.of(new NewChapter(), new IntoTheUnknown());

    /** Asks the addons for their scenes, once, as the client finishes loading. */
    public static void collectAddonScenes() {
        Map<String, Scene> all = new LinkedHashMap<>();
        for (Scene s : SCENES) all.put(s.id(), s);
        net.neoforged.fml.ModLoader.postEvent(new cinematicarrival.api.RegisterScenesEvent(all));
        SCENES = List.copyOf(all.values());
        LOG.info("[cinematic_beginning] scenes: {}", all.keySet());
    }

    public static Scene byId(String id) {
        for (Scene s : SCENES) if (s.id().equals(id)) return s;
        return null;
    }

    /** @param forced a scene to play if it fits at all (preview or fixed mode), else null */
    public static Film direct(Env env, String forced, boolean preview, Random r) {
        List<Scene> pool = new ArrayList<>();
        for (Scene s : SCENES) if ((preview && s.id().equals(forced)) || !Config.disabled(s.id())) pool.add(s);
        Config.Mode mode = Config.MODE.get();
        if (forced == null && mode == Config.Mode.FIXED) forced = Config.FIXED_SCENE.get();

        if (forced != null) {
            Scene s = byId(forced);
            if (s != null && s.suitability(env) > 0) {
                Film f = tryBuild(s, env, preview, r);
                if (f != null) return f;
            }
            LOG.info("[cinematic_beginning] '{}' does not fit here, picking another", forced);
            if (preview && s != null) pool.remove(s);
        }

        while (!pool.isEmpty()) {
            Scene pick = pick(pool, env, mode, r);
            if (pick == null) return null;
            Film f = tryBuild(pick, env, preview, r);
            if (f != null) return f;
            pool.remove(pick);
        }
        return null;
    }

    private static Scene pick(List<Scene> pool, Env env, Config.Mode mode, Random r) {
        String last = Config.LAST.get();
        double total = 0;
        double[] w = new double[pool.size()];
        boolean anyOther = pool.stream().anyMatch(s -> !s.id().equals(last) && s.suitability(env) > 0);
        for (int i = 0; i < pool.size(); i++) {
            int fit = pool.get(i).suitability(env);
            if (fit <= 0 || (anyOther && pool.get(i).id().equals(last))) continue;
            w[i] = mode == Config.Mode.RANDOM ? 1 : fit * fit; // places with a scene of their own mostly get it
            total += w[i];
        }
        if (total <= 0) return null;
        double x = r.nextDouble() * total;
        for (int i = 0; i < w.length; i++) if ((x -= w[i]) < 0) return pool.get(i);
        return null;
    }

    private static Film tryBuild(Scene s, Env env, boolean preview, Random r) {
        try {
            Film f = new Film(s.id(), env, new Random(r.nextLong()), preview);
            s.build(f);
            f.finish();
            return f;
        } catch (Scene.Unfit e) {
            LOG.info("[cinematic_beginning] '{}' skipped: {}", s.id(), e.getMessage());
            return null;
        }
    }

    private Director() {}
}
