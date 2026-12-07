package nl.townsandkingdoms.resonantarcana;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Compatibility facade for the ritual call sites; all cues are existing game sounds. */
final class RitualAudio {
    static final List<String> IDS=List.of();
    static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(Registries.SOUND_EVENT,ResonantArcana.ID);
    static String charge(Spell s){return NativeSoundDesign.profile(s).charge();}
    static void blast(SpellEngine.Cast c){
        if(c.spell==Spell.DOOM){SpellAudio.world(c.level,c.pos,"block.respawn_anchor.deplete",2,.6f);SpellAudio.world(c.level,c.pos,"entity.warden.sonic_boom",1.8f,.55f);}
        else NativeSoundDesign.impact(c.caster,c.spell,c.pos);
    }
    private RitualAudio(){}
}
