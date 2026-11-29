package cinematicarrival.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** Background music that fades in, and fades out when the film ends instead of stopping dead. */
final class MusicTrack extends AbstractTickableSoundInstance {
    private final float target;
    private float fadeOutPerTick;

    MusicTrack(SoundEvent sound, float volume) {
        super(sound, SoundSource.MUSIC, RandomSource.create());
        this.target = volume;
        this.volume = 0.0001f;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.looping = false;
    }

    void fadeOut(float seconds) { fadeOutPerTick = target / (seconds * 20); }

    @Override
    public void tick() {
        if (fadeOutPerTick > 0) {
            volume -= fadeOutPerTick;
            if (volume <= 0) { volume = 0; stop(); }
        } else volume = Math.min(target, volume + target / 60f); // three seconds in
    }

    @Override
    public boolean canStartSilent() { return true; }
}
