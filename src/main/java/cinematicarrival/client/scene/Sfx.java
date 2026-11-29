package cinematicarrival.client.scene;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** Sound beds and music suited to the place. Vanilla sounds only, kept quiet: atmosphere, not effects. */
public final class Sfx {
    /** Vanilla's own music for the biome, a calm track otherwise. */
    public static Holder<SoundEvent> music(Env env) {
        return switch (env.biome) {
            case DESERT -> SoundEvents.MUSIC_BIOME_DESERT;
            case JUNGLE -> SoundEvents.MUSIC_BIOME_JUNGLE;
            case SNOW -> SoundEvents.MUSIC_BIOME_SNOWY_SLOPES;
            case MOUNTAIN -> SoundEvents.MUSIC_BIOME_MEADOW;
            case SWAMP -> SoundEvents.MUSIC_BIOME_SWAMP;
            case FOREST -> SoundEvents.MUSIC_BIOME_FOREST;
            case PLAINS -> SoundEvents.MUSIC_BIOME_CHERRY_GROVE;
            default -> SoundEvents.MUSIC_BIOME_LUSH_CAVES;
        };
    }

    /**
     * Ambience along the whole film: wind, water, a distant animal, insects in the jungle, frogs in the swamp.
     * Sounds come from around the anchor, so they sit in the space instead of in the ears.
     */
    public static void ambience(Film f, float from, float to) {
        Env env = f.env;
        var r = f.rnd;
        boolean windy = env.biome == Env.Biome.MOUNTAIN || env.biome == Env.Biome.SNOW || env.biome == Env.Biome.DESERT || env.biome == Env.Biome.BEACH;
        for (float t = from; t < to; t += 3.2f + r.nextFloat() * 2.5f) {
            Vec3 around = Env.dir(r.nextFloat() * 360).scale(6 + r.nextFloat() * 8).add(0, 1 + r.nextFloat() * 2, 0);
            if (windy) f.sound(t, SoundEvents.ELYTRA_FLYING, around, 0.035f, 0.45f + r.nextFloat() * 0.15f);
            if (env.water) f.sound(t + 0.7f, SoundEvents.WATER_AMBIENT, around.multiply(1, 0, 1).add(0, -0.5, 0), 0.3f, 0.8f + r.nextFloat() * 0.3f);
            switch (env.biome) {
                case JUNGLE -> { if (r.nextFloat() < 0.5f) f.sound(t + 1.3f, SoundEvents.PARROT_AMBIENT, around.add(0, 4, 0), 0.25f, 0.9f + r.nextFloat() * 0.3f); }
                case SWAMP -> { if (r.nextFloat() < 0.6f) f.sound(t + 1.1f, SoundEvents.FROG_AMBIENT, around.multiply(1, 0, 1), 0.35f, 0.8f + r.nextFloat() * 0.3f); }
                case FOREST, PLAINS -> { if (r.nextFloat() < 0.35f) f.sound(t + 1.6f, SoundEvents.AZALEA_LEAVES_STEP, around.add(0, 3, 0), 0.25f, 0.6f); }
                default -> {}
            }
            if (r.nextFloat() < 0.12f && !env.snowy) // something living, far off
                f.sound(t + 2f, r.nextBoolean() ? SoundEvents.SHEEP_AMBIENT : SoundEvents.COW_AMBIENT, around.scale(2.5), 0.12f, 0.9f + r.nextFloat() * 0.2f);
        }
    }

    private Sfx() {}
}
