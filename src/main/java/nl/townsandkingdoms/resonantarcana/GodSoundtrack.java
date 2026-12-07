package nl.townsandkingdoms.resonantarcana;

import java.util.function.Consumer;
import net.minecraft.world.phys.Vec3;

final class GodSoundtrack {
    static Consumer<GodSoundtrack.Impact> testSink;

    static void impact(SpellEngine.Cast cast, Vec3 at, boolean finale) {
        if (finale) {
            if (cast.god.lastFinalAudioAge == cast.age) {
                return;
            }

            cast.god.lastFinalAudioAge = cast.age;
        } else {
            if (cast.age - cast.god.lastAudioAge < 8) {
                return;
            }

            cast.god.lastAudioAge = cast.age;
        }

        NativeSoundDesign.Profile profile = NativeSoundDesign.profile(cast.spell);
        float gain = (float)(ArcanaConfig.IMPACT_VOLUME.get() * (finale ? 1.65 : 0.95));
        SpellAudio.cue(cast.caster, at, profile.impact(), gain, profile.pitch(), ArcanaConfig.CASTER_IMPACTS.get());
        if (finale) {
            String tail = switch (cast.spell) {
                case SOLAR_SUPERNOVA, DRAGON_PRIMORDIAL_INFERNO -> "minecraft:entity.generic.explode";
                case HELVAR_FINAL_EDICT, PLANETARY_POLARITY, PRIMORDIAL_SOVEREIGN -> "irons_spellbooks:entity.earthquake_aoe.impact";
                case FORSAKEN_ECLIPSE, EVENTIDE_HORIZON -> "irons_spellbooks:spell.black_hole.cast";
                default -> null;
            };
            if (tail != null) {
                SpellAudio.cue(cast.caster, at, tail, gain * 0.75F, 0.75F, ArcanaConfig.CASTER_IMPACTS.get());
            }
        }

        if (IntegrationChecks.enabled() && testSink != null) {
            testSink.accept(new GodSoundtrack.Impact(cast.spell, cast.age, at, finale));
        }
    }

    private GodSoundtrack() {
    }

    record Impact(Spell spell, int age, Vec3 position, boolean finale) {
    }
}
