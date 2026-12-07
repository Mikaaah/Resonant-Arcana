package nl.townsandkingdoms.resonantarcana;
import net.minecraft.server.level.ServerPlayer;
/** Existing game sounds; only the user's supplied scream is a custom recording. */
final class TacticalAudio {
    static boolean handles(Spell s){return ExpansionSpells.handles(s)||s==Spell.ANGEL_SCREAM||s==Spell.RHO_AIAS;}
    static String id(Spell s,String phase){if(s==Spell.ANGEL_SCREAM&&phase.equals("release"))return "resonant_arcana:angel_scream_voice";var p=NativeSoundDesign.profile(s);return phase.equals("charge")?p.charge():phase.equals("impact")||phase.equals("fracture")?p.impact():p.release();}
    static void register(){RecordedSpells.SOUNDS.register("angel_scream_voice",()->net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.ResourceLocation.parse("resonant_arcana:angel_scream_voice")));}
    static void charge(ServerPlayer p,Spell s){SpellLoops.sync(p,s,true,false,0);}
    static void cast(ServerPlayer p,Spell s){NativeSoundDesign.release(p,s,p.getEyePosition());}
    static void release(SpellEngine.Cast c){NativeSoundDesign.release(c.caster,c.spell,c.pos);}
    static void impact(ServerPlayer p,net.minecraft.world.phys.Vec3 at,Spell s){NativeSoundDesign.impact(p,s,at);}
    private TacticalAudio(){}
}
