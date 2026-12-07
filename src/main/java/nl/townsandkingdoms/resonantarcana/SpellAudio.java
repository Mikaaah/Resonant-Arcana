package nl.townsandkingdoms.resonantarcana;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Layered spell audio. The caster can hear their own impacts independently of world attenuation. */
final class SpellAudio {
    private SpellAudio() {}
    static String castId(Spell.Theme theme){return irons(switch(theme){
        case HOLY->"cast.generic.holy";case ICE->"cast.generic.ice";
        case MAGIC->"magic_arrow_release";case BLOOD->"cast.generic.blood";case POISON->"spell.acid_orb.cast";
        case FIRE->"cast.fireball";case THUNDER->"lightning_lance_cast";case DARK->"spell.shadow_slash.cast";
        case GRAVITY->"spell.gust.cast";case SOUL->"spell.eldritch_blast.cast";
    });}
    private static String irons(String path){return "irons_spellbooks:"+path;}
    static String chargeId(Spell spell){if(TacticalAudio.handles(spell))return TacticalAudio.id(spell,"charge");if(GodSpells.handles(spell))return NativeSoundDesign.profile(spell).charge();if(CavesCompat.optional(spell))return CavesCompat.chargeSound(spell);return switch(spell){
        case VOID_DOMAIN->"block.portal.trigger";case VOID_EXILE->"block.respawn_anchor.charge";
        case EXPLOSION->"entity.ghast.warn";case SERAPH_ASCENDANT->"block.beacon.activate";case ARCANE_DEVASTATOR->irons("spell.soulfire_ray.charge");
        case ASTRAL_APOCALYPSE->"block.amethyst_block.resonate";
        case CRIMSON_ECLIPSE->irons("heartstop_cast");case WORLD_PYRE->irons("spell.fire_bomb.charge");
        case VOID_CORONATION->irons("spell.black_hole.charge");case HEAVENS_THUNDER->irons("spell.thunderstorm.prepare");
        case RIFT_COLLISION->irons("spell.gravity_fissure.charge");case SOUL_REQUIEM->"entity.warden.sonic_charge";
        case WORLDROOT_CATASTROPHE->irons("spell.firefly_swarm.prepare");case FINAL_JUDGEMENT->irons("entity.sunbeam.windup");
        case ETERNAL_WINTER->irons("spell.frostbite.freeze");
        case KRAKENS_WRATH->BossesRiseCompat.MOD+":item.undying_tentacle.charging";
        case RIFT_DRAW,SPELLBREAKER->irons("spell.summon_swords.charge");
        case FUNERAL_BELL->"block.bell.resonate";case LAST_STAND->irons("cast.generic.holy");
        case PHANTOM_FORMATION->irons("spell.summon_swords.charge");case THUNDERBRAND->irons("spell.thunderstorm.prepare");
        case KRAKENS_GRASP->"block_factorys_bosses:item.undying_tentacle.spawn_tentacles";
        case ICE_SPIKE_ERUPTION->"block_factorys_bosses:item.ice_gauntlet.blast_1";
        case HELVARS_RIFT->"block_factorys_bosses:entity.barrage_rift.rift_fireball";
        case HELVARS_SWORDFALL->"block_factorys_bosses:item.knight_sword_swing";
        case WARSCREAM->"entity.ender_dragon.growl";case SOULBLAST->"entity.warden.sonic_boom";
        case CINDER_CLEAVE,BLOOD_REND,RIME_THRUST->irons("entity.generic.swing_blade");
        case SOUL_CANNON->"entity.warden.sonic_charge";case SONIC_SCREAM->"entity.enderman.stare";
        case DOOM->"entity.warden.heartbeat";case SANCTUARY->irons("cast.generic.holy");
        case GLACIAL_RUPTURE->irons("spell.frostwave.prepare");case EVOKERS_EDICT->"entity.evoker.prepare_attack";
        case SOLAR_CATACLYSM->irons("spell.fire_bomb.charge");
        case TEMPEST_SPEAR->irons("spell.thunderstorm.prepare");case EVENT_HORIZON->irons("spell.black_hole.charge");
        case SMITE->irons("spell.divine_smite.windup");case STORM_CALL->irons("spell.thunderstorm.prepare");
        case SINGULARITY->irons("spell.black_hole.charge");case GRAVITY_WELL->irons("spell.gravity_fissure.charge");
        case FIRE_COMET->irons("spell.fire_bomb.charge");case ASTRAL_COMET,ARCANE_VOLLEY->irons("spell.summon_swords.charge");
        case SOUL_PRISON,CAPTURE,GRAVITY_CHOKE->irons("spell.arcane_shackle.charge");
        case PRISMATIC_RUIN->irons("spell.soulfire_ray.charge");
        case SERAPHIC_DESCENT,JUDGEMENT_RAY->irons("entity.sunbeam.windup");
        case CRIMSON_HARVEST,SHATTER,MEMORY_FRACTURE->irons("spell.summon_swords.charge");
        case GLACIAL_PRISON,ABSOLUTE_ZERO->irons("spell.frostbite.freeze");
        case DRAGON_BREATH->irons("spell.heat_surge.prepare");
        case NIGHT_BLOOM,DREAD_EFFIGY->irons("cast.void_tentacles.start");
        default->irons(switch(spell.theme){
            case HOLY->"cast.generic.holy";case ICE->"spell.frostwave.prepare";
            case MAGIC->"magic_arrow_charge";case BLOOD->"heartstop_cast";case POISON->"spell.acid_orb.charge";
            case FIRE->"spell.heat_surge.prepare";case THUNDER->"spell.shockwave.prepare";
            case DARK->"cast.raise_dead.start";case GRAVITY->"spell.gust.charge";case SOUL->"cast.generic.eldritch_prepare";
        });
    };}
    static String castAccentId(Spell.Theme theme){return switch(theme){
        case HOLY->"block.beacon.activate";case ICE->"block.glass.break";
        case BLOOD->"entity.player.attack.strong";case POISON->"block.brewing_stand.brew";
        case FIRE->"item.firecharge.use";case THUNDER->"entity.lightning_bolt.impact";
        case DARK->"entity.illusioner.cast_spell";case SOUL->"block.amethyst_block.resonate";
        case GRAVITY->"entity.breeze.wind_burst";case MAGIC->"block.amethyst_block.chime";
    };}
    static String impactId(Spell.Theme theme){return irons(switch(theme){
        case HOLY->"cast.generic.holy";case ICE->"ice_impact";
        case MAGIC->"entity.generic.arcane_impact";case BLOOD->"entity.blood_needle.impact";
        case POISON->"entity.acid_orb.impact";case FIRE->"entity.generic.fire_impact";
        case THUNDER->"entity.lightning_strike.strike";case DARK,GRAVITY->"force_impact";
        case SOUL->"entity.echoing_strike.echoing_strike";
    });}
    static String impactAccentId(Spell.Theme theme){return switch(theme){
        case HOLY->"block.amethyst_block.resonate";case ICE->"block.glass.break";
        case BLOOD,POISON->"block.slime_block.break";case FIRE->"item.firecharge.use";
        case THUNDER->"entity.firework_rocket.blast";case DARK->"entity.evoker_fangs.attack";
        case SOUL,MAGIC->"block.amethyst_block.break";case GRAVITY->"block.respawn_anchor.deplete";
    };}
    static String sustainId(Spell.Theme theme){return switch(theme){
        case HOLY->"block.amethyst_block.chime";case ICE->"block.powder_snow.step";
        case BLOOD->"block.bubble_column.whirlpool_inside";case POISON->"block.bubble_column.upwards_inside";case FIRE->"block.fire.ambient";
        case THUNDER->"block.conduit.ambient.short";case DARK->"block.portal.ambient";
        case SOUL->"entity.warden.heartbeat";case GRAVITY->"block.beacon.ambient";case MAGIC->"block.amethyst_block.chime";
    };}
    static String sustainId(Spell spell){return switch(spell){
        case WISP_LANTERN -> "block.amethyst_block.chime";
        case DREAD_EFFIGY -> "block.soul_sand.step";
        case SPORE_TOTEM -> "block.brewing_stand.brew";
        case CONSECRATION,LAST_STAND -> "block.beacon.ambient";
        case CORROSIVE_RAIN -> "weather.rain";
        case HAILSTORM,ABSOLUTE_ZERO -> "block.powder_snow.step";
        case RENEWAL_HYMN -> "block.amethyst_block.resonate";
        case ORBITAL_BLADES,PHANTOM_FORMATION -> "entity.player.attack.sweep";
        case CRIMSON_TETHER -> "block.bubble_column.whirlpool_inside";
        default -> sustainId(spell.theme);
    };}
    static SoundEvent event(String id){return BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.parse(id));}
    static float volume(float base){return (float)(base*ArcanaConfig.SOUND_VOLUME.get());}
    static String spellCastId(Spell spell){if(TacticalAudio.handles(spell))return TacticalAudio.id(spell,"release");if(GodSpells.handles(spell))return NativeSoundDesign.profile(spell).release();if(CavesCompat.optional(spell))return CavesCompat.castSound(spell);return switch(spell){
        case VOID_DOMAIN->"block.respawn_anchor.deplete";case VOID_EXILE->"entity.enderman.teleport";
        case EXPLOSION->"entity.blaze.shoot";case SERAPH_ASCENDANT->irons("spell.cleanse.cast");case ARCANE_DEVASTATOR->irons("spell.soulfire_ray.cast");
        case ASTRAL_APOCALYPSE->irons("spell.summon_swords.cast");case CRIMSON_ECLIPSE->irons("cast.generic.blood");
        case WORLD_PYRE->irons("spell.fire_bomb.cast");case VOID_CORONATION->irons("spell.black_hole.cast");
        case HEAVENS_THUNDER->irons("entity.lightning_strike.strike");case RIFT_COLLISION->irons("force_impact");
        case SOUL_REQUIEM->"entity.warden.roar";case WORLDROOT_CATASTROPHE->irons("entity.root.emerge");
        case FINAL_JUDGEMENT->irons("entity.sunbeam.impact");case ETERNAL_WINTER->irons("entity.ice_block.impact");
        case KRAKENS_WRATH->BossesRiseCompat.MOD+":item.undying_tentacle.spawn_tentacles";
        case GLACIAL_COUNTER->irons("spell.frostbite.freeze");case RIFT_DRAW,SPELLBREAKER->irons("entity.generic.swing_blade");
        case CRIMSON_REVERSAL->irons("cast.blood_step");case ASHEN_REBIRTH->irons("spell.heat_surge.prepare");
        case THUNDERBRAND->irons("lightning_lance_cast");case PHANTOM_FORMATION->irons("spell.summon_swords.cast");
        case FUNERAL_BELL->"entity.warden.heartbeat";case LAST_STAND->"block.beacon.activate";
        case KRAKENS_GRASP->"block_factorys_bosses:item.undying_tentacle.spawn_tentacles";
        case ICE_SPIKE_ERUPTION->"block_factorys_bosses:item.ice_gauntlet.blast_1";
        case HELVARS_RIFT->"block_factorys_bosses:entity.barrage_rift.rift_fireball";
        case WARSCREAM->"entity.ender_dragon.growl";case SOULBLAST->"entity.warden.sonic_boom";
        case CINDER_CLEAVE,BLOOD_REND,RIME_THRUST->irons("entity.generic.swing_blade");
        case SOUL_CANNON->"entity.warden.sonic_charge";case SONIC_SCREAM->"entity.enderman.scream";
        case DOOM->irons("spell.black_hole.cast");case SANCTUARY->irons("cast.generic.holy");
        case GLACIAL_RUPTURE->irons("cast.generic.ice");case EVOKERS_EDICT->"entity.evoker.cast_spell";
        case SOLAR_CATACLYSM->irons("spell.fire_bomb.cast");
        case TEMPEST_SPEAR->irons("lightning_lance_cast");case EVENT_HORIZON->irons("spell.black_hole.cast");
        case SMITE->irons("spell.divine_smite.cast");case SINGULARITY->irons("spell.black_hole.cast");
        case FIRE_COMET->irons("spell.fire_bomb.cast");case ASTRAL_COMET,ARCANE_VOLLEY->irons("spell.summon_swords.cast");
        case FLAME_SHOCK_WAVE->irons("spell.flaming_strike.cast");case THUNDER_PULSE->irons("spell.shockwave.cast");
        case SHRIEKING_PULSE->"entity.warden.roar";
        case SOUL_PRISON->"block.sculk_shrieker.shriek";
        case ARCANE_STEP,RIFT_BLINK,UMBRAL_STEP,PILGRIM_STEP->irons("abyssal_teleport");
        case CINDER_STEP,PHOENIX_RUSH->irons("spell.heat_surge.prepare");
        case STORM_STEP->irons("lightning_woosh_01");case GLACIER_STEP->irons("frost_step");
        case BLOOD_REAP,DUSK_CLEAVE,SPATIAL_SHEAR,RADIANT_SWEEP->irons("entity.generic.swing_blade");
        case THUNDERCLAP->irons("spell.shockwave.cast");
        case BLOOD_NEEDLES,VIPER_FANGS,CRYSTAL_BARRAGE->irons("entity.generic.throw_dagger");
        case CRIMSON_TETHER->irons("cast.blood_step");case SANGUINE_PACT->irons("heartstop_cast");
        case CRIMSON_HARVEST->irons("entity.devour_jaw.bite");
        case VEIL_OF_NIGHT->irons("cast.abyssal_shroud");case NIGHT_BLOOM->irons("spell.blight.begin");
        case DREAD_EFFIGY->"block.soul_soil.place";
        case WISP_LANTERN->"block.lantern.place";
        case SPORE_TOTEM->"block.fungus.place";
        case ORBITAL_BLADES->irons("spell.summon_swords.cast");
        case PRISMATIC_RUIN->irons("spell.soulfire_ray.cast");case GRAVITY_STAMP->irons("spell.gravity_fissure.charge");
        case RESONANT_GUARD->irons("spell.echoing_strikes.cast");case MEMORY_FRACTURE->irons("entity.echoing_strike.echoing_strike");
        case THORN_LASH,BRAMBLE_RING->irons("entity.root.emerge");case TOXIC_MOLT->irons("spell.spider_aspect.cast");
        case GORGON_GAZE->irons("spell.poison_splash.begin");case CORROSIVE_RAIN->irons("spell.blight.begin");
        case LUMINOUS_DART->irons("spell.guiding_bolt.cast");
        case MENDING_LIGHT,ABSOLUTION,RENEWAL_HYMN->irons("spell.cleanse.cast");
        case BLESSING_OF_VIGOR,DAWN_WARD,CONSECRATION->irons("cast.generic.holy");
        case JUDGEMENT_RAY,SERAPHIC_DESCENT->irons("spell.divine_smite.cast");
        case FROST_NEEDLE,CRYO_LANCE->irons("spell.ray_of_frost.cast");
        case ICE_SERPENT,SHATTER,HAILSTORM->irons("entity.ice_spike.emerge");
        case FROZEN_AEGIS->irons("cast.ice_block");case GLACIAL_PRISON,ABSOLUTE_ZERO->irons("spell.frostbite.freeze");
        default->castId(spell.theme);
    };}
    private static float castPitch(Spell spell){return switch(spell.kind){
        case COMET,CANNON,BURST,SMITE,WELL,METEOR,RAIL,COLLAPSE,PIERCING_ORB,PILLAR,DOMAIN->0.7f;
        case BOLT,VOLLEY,WAVE,LANCE->1.15f;
        case SIPHON,CAPTURE,CHOKE,SUSPEND->0.85f;
        default->1.0f;
    };}
    static void charge(ServerPlayer player,Spell spell){
        if(TacticalAudio.handles(spell)||GodSpells.handles(spell)||spell==Spell.ORBITAL_RAY){SpellLoops.sync(player,spell,true,false,0);return;}
        if(spell==Spell.TREMORZILLA_BREATH){SpellLoops.sync(player,spell,true,false,0);return;}
        if(spell==Spell.DOOM){doom(player,player.position(),0,0);return;}
        if(spell==Spell.SOUL_CANNON){cast(player,spell);return;}
        cue(player,player.position(),chargeId(spell),spell==Spell.DOOM||spell.kind==Spell.Kind.CATACLYSM?2.2f:1.5f,1.0f,true);
        cue(player,player.position(),castAccentId(spell.theme),.75f,0.85f,true);
    }
    static void cast(ServerPlayer player,Spell spell){
        if(TacticalAudio.handles(spell)){TacticalAudio.cast(player,spell);return;}
        if(GodSpells.handles(spell)||spell==Spell.ORBITAL_RAY){NativeSoundDesign.release(player,spell,player.position());return;}
        if(spell==Spell.DOOM){doom(player,player.position(),1,0);return;}
        cue(player,player.position(),spellCastId(spell),1.3f,castPitch(spell),true);
        cue(player,player.position(),castAccentId(spell.theme),0.85f,castPitch(spell)+0.12f,true);
    }
    static void impact(ServerPlayer player,Vec3 pos,Spell spell){
        if(TacticalAudio.handles(spell)||GodSpells.handles(spell)||spell==Spell.ORBITAL_RAY){NativeSoundDesign.impact(player,spell,pos);return;}
        if(spell==Spell.DOOM){
            cue(player,pos,"block.respawn_anchor.deplete",2,.6f,true);
            cue(player,pos,"entity.warden.sonic_boom",1.8f,.55f,true);return;
        }
        float weight=switch(spell.kind){case COMET,BURST,PULSE,SMITE,SONIC,MARK,METEOR,RAIL,COLLAPSE->1.15f;default->1.0f;};
        float gain=(float)(weight*ArcanaConfig.IMPACT_VOLUME.get());
        boolean direct=ArcanaConfig.CASTER_IMPACTS.get();
        String primary=switch(spell){
            case WARSCREAM->"entity.warden.step";
            case SONIC_SCREAM->"entity.warden.sonic_boom";
            case JUDGEMENT_RAY,SERAPHIC_DESCENT->irons("entity.sunbeam.impact");
            case PRISMATIC_RUIN->irons("force_impact");case SHATTER->irons("entity.ice_block.impact");
            case MENDING_LIGHT,SANCTUARY->irons("spell.cleanse.cast");
            default->impactId(spell.theme);
        };
        cue(player,pos,primary,1.6f*gain,spell.theme==Spell.Theme.BLOOD?0.7f:0.85f,direct);
        cue(player,pos,(spell.kind==Spell.Kind.METEOR||spell.kind==Spell.Kind.COLLAPSE||spell.kind==Spell.Kind.DOOM)?"entity.generic.explode":impactAccentId(spell.theme),1.05f*gain,0.8f,direct);
    }
    static void scream(ServerPlayer player,Vec3 pos){
        cue(player,pos,"entity.enderman.scream",2.0f,.7f,true);
        cue(player,pos,"entity.warden.sonic_boom",1.8f,.65f,true);
    }
    static void ritualPulse(ServerPlayer player,Spell spell,Vec3 pos,double progress,int elapsed){
        if(spell==Spell.DOOM){doom(player,pos,progress,elapsed);return;}
        if(TacticalAudio.handles(spell)||GodSpells.handles(spell)||RecordedSpells.handles(spell)||elapsed%16!=0)return; // The supplied chant already includes its own buildup.

        String id=switch(spell){
            case DOOM->"entity.warden.heartbeat";case ASTRAL_APOCALYPSE->"block.enchantment_table.use";
            case CRIMSON_ECLIPSE->"block.bubble_column.whirlpool_inside";case WORLD_PYRE->"block.fire.ambient";
            case VOID_CORONATION->"block.respawn_anchor.ambient";case HEAVENS_THUNDER->"block.conduit.ambient.short";
            case RIFT_COLLISION->"block.beacon.power_select";case SOUL_REQUIEM->"block.sculk_sensor.clicking";
            case WORLDROOT_CATASTROPHE->"block.flowering_azalea.place";case FINAL_JUDGEMENT->"block.amethyst_block.resonate";
            case ETERNAL_WINTER->"block.powder_snow.step";case EXPLOSION->"entity.blaze.ambient";
            default->sustainId(spell);
        };
        cue(player,pos,id,1.5f+(float)progress*.8f,(float)(.55+progress*.65),true);
        if(elapsed%32==0)cue(player,pos,chargeId(spell),1.25f+(float)progress*.6f,(float)(.7+progress*.45),true);
    }
    /** Seven independent native layers, staggered so the heartbeat stays intelligible. */
    static void doom(ServerPlayer player,Vec3 pos,double progress,int elapsed){
        int beat=progress<.5?20:12;
        if(elapsed%beat==0)cue(player,pos,"entity.warden.heartbeat",1.65f,(float)(.65+progress*.35),true);
        if(elapsed%60==0)cue(player,pos,"block.portal.ambient",1.25f,.65f,true);
        if(elapsed%40==8)cue(player,pos,"block.respawn_anchor.ambient",.8f,.65f,true);
        if(elapsed%48==16)cue(player,pos,"block.beacon.ambient",.65f,.5f,true);
        if(elapsed%36==12)cue(player,pos,"block.sculk_sensor.clicking",.8f,.6f,true);
        if(elapsed%56==24)cue(player,pos,"block.amethyst_block.resonate",.65f,.5f,true);
        if(elapsed%64==32)cue(player,pos,"entity.enderman.stare",.55f,.6f,true);
    }
    static void charging(ServerPlayer player,Spell spell,double progress,int elapsed){
        if(!TacticalAudio.handles(spell)&&!GodSpells.handles(spell)&&!RecordedSpells.handles(spell)&&elapsed>0&&elapsed%24==0)cue(player,player.position(),chargeId(spell),1.35f,(float)(.8+progress*.35),true);
    }
    static void cannonCharge(ServerPlayer player,Vec3 pos,float progress){
        cue(player,pos,"block.respawn_anchor.charge",0.8f+progress*0.6f,0.55f+progress*0.9f,true);
        cue(player,pos,"entity.warden.heartbeat",1.0f,0.7f+progress*0.5f,true);
    }
    static void cannon(ServerPlayer player,Vec3 pos,String phase){
        float gain=ArcanaConfig.IMPACT_VOLUME.get().floatValue();
        boolean direct=ArcanaConfig.CASTER_IMPACTS.get();
        switch(phase){
            case "release" -> {
                cue(player,pos,"entity.warden.sonic_boom",2.4f*gain,0.65f,true);
                cue(player,pos,"entity.warden.roar",1.5f*gain,0.8f,true);
            }
            case "burst" -> cue(player,pos,"entity.firework_rocket.blast",0.85f*gain,0.75f,direct);
            case "impact" -> {
                cue(player,pos,"entity.generic.explode",2.6f*gain,0.6f,direct);
                cue(player,pos,"entity.warden.sonic_boom",2.2f*gain,0.5f,direct);
                cue(player,pos,"block.amethyst_block.break",1.6f*gain,0.65f,direct);
            }
            case "tail" -> {
                cue(player,pos,"entity.firework_rocket.twinkle_far",1.2f*gain,0.6f,direct);
                cue(player,pos,"block.amethyst_block.resonate",1.4f*gain,0.6f,direct);
            }
            default -> throw new IllegalArgumentException(phase);
        }
    }
    static void cue(ServerPlayer player,Vec3 pos,String id,float base,float pitch,boolean direct){
        float gain=volume(base);if(gain<=0)return;
        SoundEvent sound=event(id);
        // Excluding the caster from world playback prevents hearing both copies at close range.
        if(direct)player.playNotifySound(sound,SoundSource.PLAYERS,gain,pitch);
        player.serverLevel().playSound(direct?player:null,pos.x,pos.y,pos.z,sound,SoundSource.PLAYERS,gain,pitch);
    }
    static void world(ServerLevel level,Vec3 pos,String id,float base,float pitch){
        float gain=volume(base);if(gain>0)level.playSound(null,pos.x,pos.y,pos.z,event(id),SoundSource.PLAYERS,gain,pitch);
    }
}
