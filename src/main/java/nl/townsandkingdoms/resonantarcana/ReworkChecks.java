package nl.townsandkingdoms.resonantarcana;

import java.util.*;
import java.util.function.BiConsumer;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;

/** Regressions for the concrete playtest complaints and the 0.4.1 network fix. */
final class ReworkChecks {
    static void run(ServerLevel level,BiConsumer<Boolean,String> check){
        Set<String> profiles=new HashSet<>();
        for(var s:Spell.values())if(TacticalAudio.handles(s)){
            var nativeProfile=NativeSoundDesign.profile(s);for(String id:List.of(nativeProfile.charge(),nativeProfile.pulse(),nativeProfile.release(),nativeProfile.impact()))check.accept(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.containsKey(net.minecraft.resources.ResourceLocation.parse(id)),"all tactical native sounds exist: "+s+" / "+id);
            check.accept(profiles.add(NativeSoundDesign.profile(s).toString()),"distinct native tactical sound profile: "+s);
            check.accept(!SpellAudio.chargeId(s).startsWith("resonant_arcana:"),"tactical charge uses existing game event: "+s);
            check.accept(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.containsKey(net.minecraft.resources.ResourceLocation.parse(TacticalAudio.id(s,"release"))),"native tactical release is registered: "+s);
        }
        for(var s:List.of(Spell.CRIMSON_REVERSAL,Spell.CHOIR_OF_THE_LOST,Spell.PRESSURE_BELL,Spell.MIRROR_ICE,Spell.STORM_RAIL))if(s.available()){
            var nativeSpell=io.redspace.ironsspellbooks.api.registry.SpellRegistry.REGISTRY.get(IronsCompat.id(s));var data=nativeSpell.getEmptyCastData();
            check.accept(data!=null,"native recast has a non-null serialization factory: "+s);
            var instance=new io.redspace.ironsspellbooks.capabilities.magic.RecastInstance(nativeSpell.getSpellId(),1,2,100,io.redspace.ironsspellbooks.api.spells.CastSource.SPELLBOOK,data);
            var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),level.registryAccess());
            try{
                var one=new io.redspace.ironsspellbooks.network.casting.SyncRecastPacket(instance);io.redspace.ironsspellbooks.network.casting.SyncRecastPacket.STREAM_CODEC.encode(buf,one);
                check.accept(io.redspace.ironsspellbooks.network.casting.SyncRecastPacket.STREAM_CODEC.decode(buf)!=null&&buf.readableBytes()==0,"single recast uses the exact client decoder: "+s);
                buf.clear();var all=new io.redspace.ironsspellbooks.network.casting.SyncRecastsPacket(Map.of(nativeSpell.getSpellId(),instance));io.redspace.ironsspellbooks.network.casting.SyncRecastsPacket.STREAM_CODEC.encode(buf,all);
                check.accept(io.redspace.ironsspellbooks.network.casting.SyncRecastsPacket.STREAM_CODEC.decode(buf)!=null&&buf.readableBytes()==0,"bulk recast uses the exact client decoder: "+s);
            }finally{buf.release();}
        }
        var p=new ExpansionChecks.CombatPlayer(level,new GameProfile(UUID.fromString("d036543b-0c3f-43de-81bf-2e479a418181"),"ReworkTest"));ExpansionChecks.reset(p);
        var enemy=ExpansionChecks.enemy(level,0,6);
        try{
            check.accept(SpellEngine.cast(p,Spell.FOLDED_PASSAGE),"portal accepts ordinary horizontal ground aim");var passage=ExpansionSpells.active(p,Spell.FOLDED_PASSAGE);tick(1);var end=passage.second;
            check.accept(p.position().distanceToSqr(end)<.001,"portal arrives at its filled visible aperture");tick(60);
            check.accept(p.position().distanceToSqr(end)<.001,"remaining inside arrival aperture never automatically bounces back");
            p.setPos(end.add(3,0,0));tick(2);p.setPos(end);tick(2);check.accept(p.position().distanceToSqr(passage.first)<.001,"leaving and deliberately re-entering the portal permits return");
            ExpansionChecks.reset(p);for(int x=-1;x<=1;x++)for(int z=10;z<=17;z++)level.setBlockAndUpdate(new BlockPos(x,81,z),Blocks.STONE.defaultBlockState());
            try{check.accept(SpellEngine.cast(p,Spell.FOLDED_PASSAGE),"portal accepts a visible one-block rise");var step=ExpansionSpells.active(p,Spell.FOLDED_PASSAGE);check.accept(step.second.y==82,"portal finds actual support above the caster foot plane");}finally{for(int x=-1;x<=1;x++)for(int z=10;z<=17;z++)level.setBlockAndUpdate(new BlockPos(x,81,z),Blocks.AIR.defaultBlockState());}
            if(Spell.STOLEN_SHADOW.available()){
                ExpansionChecks.reset(p);enemy.setHealth(1024);enemy.invulnerableTime=0;check.accept(SpellEngine.cast(p,Spell.STOLEN_SHADOW),"shadow can begin without waiting for an enemy attack");tick(69);check.accept(enemy.getHealth()==1024,"shadow fallback retains its telegraphed delay");tick(1);check.accept(enemy.getHealth()==1008,"idle enemy still receives the sixteen-damage shadow fallback");
            }
            if(Spell.PRESSURE_BELL.available()){
                ExpansionChecks.reset(p);enemy.setHealth(1024);enemy.invulnerableTime=0;check.accept(SpellEngine.cast(p,Spell.PRESSURE_BELL),"pressure dome expiry fixture starts");var bell=ExpansionSpells.active(p,Spell.PRESSURE_BELL);p.setPos(bell.c.pos);tick(1);check.accept(p.hasEffect(MobEffects.DAMAGE_RESISTANCE)&&p.getEffect(MobEffects.DAMAGE_RESISTANCE).getAmplifier()==1,"pressure dome provides meaningful Resistance II");tick(197);check.accept(enemy.getHealth()==1024,"untriggered bell does not damage before collapse");tick(1);check.accept(enemy.getHealth()==988,"normal bell expiry delivers its thirty-six-damage collapse");tick(5);check.accept(enemy.getHealth()==988,"pressure collapse applies damage exactly once");
            }
            if(Spell.OATHBREAKER_CHAINS.available())check.accept(BossesRiseBridge.OATH_SWORD_SCALE/BossesRiseBridge.SWORD_SCALE<.34,"oath sword is under one third of the previous model scale");
        }finally{enemy.discard();SpellEngine.clear();p.discard();}
    }
    private static void tick(int n){for(int i=0;i<n;i++)SpellEngine.tick();}
    private ReworkChecks(){}
}
