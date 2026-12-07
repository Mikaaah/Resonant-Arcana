package nl.townsandkingdoms.resonantarcana;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

final class NativeSoundDesign {
    private static NativeSoundDesign.Profile p(String a, String b, String c, String d, int cadence, float pitch) {
        return new NativeSoundDesign.Profile("minecraft:" + a, "minecraft:" + b, "minecraft:" + c, "minecraft:" + d, cadence, pitch);
    }

    private static String available(String id) {
        return BuiltInRegistries.SOUND_EVENT.containsKey(ResourceLocation.parse(id)) ? id : "irons_spellbooks:force_impact";
    }

    private static NativeSoundDesign.Profile nativeProfile(String charge, String pulse, String release, String impact, int cadence, float pitch) {
        return new NativeSoundDesign.Profile(available(charge), available(pulse), available(release), available(impact), cadence, pitch);
    }

    static NativeSoundDesign.Profile profile(Spell s) {
        return switch (s) {
            case WARDENS_JUDGEMENT -> nativeProfile(
                "minecraft:entity.warden.sonic_charge",
                "minecraft:entity.warden.heartbeat",
                "minecraft:entity.warden.sonic_boom",
                "minecraft:entity.warden.sonic_boom",
                22,
                0.8F
            );
            case ARCANE_CREATION -> nativeProfile(
                "irons_spellbooks:magic_arrow_charge",
                "irons_spellbooks:cast.generic.evocation",
                "irons_spellbooks:spell.black_hole.cast",
                "irons_spellbooks:force_impact",
                34,
                1.0F
            );
            case CRIMSON_APOTHEOSIS -> nativeProfile(
                "irons_spellbooks:cast.generic.blood",
                "minecraft:entity.warden.heartbeat",
                "irons_spellbooks:spell.sacrifice.blood_explosion",
                "irons_spellbooks:spell.sacrifice.blood_explosion",
                22,
                0.9F
            );
            case SOLAR_SUPERNOVA -> nativeProfile(
                "irons_spellbooks:entity.sunbeam.windup",
                "irons_spellbooks:spell.fire_bomb.charge",
                "irons_spellbooks:cast.fireball",
                "irons_spellbooks:entity.generic.fire_impact",
                52,
                0.85F
            );
            case EVENTIDE_HORIZON -> nativeProfile(
                "irons_spellbooks:spell.black_hole.charge",
                "irons_spellbooks:entity.black_hole.loop",
                "irons_spellbooks:spell.black_hole.cast",
                "irons_spellbooks:force_impact",
                102,
                0.85F
            );
            case THUNDER_OF_THE_HEAVENS -> nativeProfile(
                "irons_spellbooks:lightning_lance_cast",
                "irons_spellbooks:cast.generic.lightning",
                "minecraft:entity.lightning_bolt.thunder",
                "irons_spellbooks:entity.lightning_strike.strike",
                41,
                0.9F
            );
            case ABSOLUTE_GLACIATION -> nativeProfile(
                "irons_spellbooks:spell.frostwave.prepare",
                "irons_spellbooks:cast.generic.ice",
                "irons_spellbooks:cast.ice_block",
                "irons_spellbooks:entity.ice_block.impact",
                28,
                0.9F
            );
            case VERDANT_AWAKENING -> nativeProfile(
                "irons_spellbooks:spell.firefly_swarm.prepare",
                "irons_spellbooks:entity.firefly_swarm.idle",
                "irons_spellbooks:cast.generic.nature",
                "irons_spellbooks:entity.root.emerge",
                17,
                0.9F
            );
            case HEAVENS_COVENANT -> nativeProfile(
                "irons_spellbooks:entity.sunbeam.windup",
                "irons_spellbooks:cast.generic.holy",
                "minecraft:item.totem.use",
                "irons_spellbooks:entity.sunbeam.impact",
                38,
                1.0F
            );
            case SOUL_ASCENDANCY -> nativeProfile(
                "irons_spellbooks:spell.soulfire_ray.charge",
                "minecraft:block.sculk_catalyst.bloom",
                "irons_spellbooks:spell.soulfire_ray.cast",
                "minecraft:entity.warden.sonic_boom",
                24,
                0.9F
            );
            case PLANETARY_POLARITY -> nativeProfile(
                "irons_spellbooks:spell.gravity_fissure.charge",
                "irons_spellbooks:entity.earthquake_aoe.loop",
                "irons_spellbooks:spell.earthquake.cast",
                "irons_spellbooks:entity.earthquake_aoe.impact",
                74,
                0.8F
            );
            case PRIMORDIAL_SOVEREIGN -> nativeProfile(
                "alexscaves:luxtructosaurus_summon", "alexscaves:luxtructosaurus_breathe", "alexscaves:luxtructosaurus_roar", "alexscaves:tephra_hit", 81, 0.9F
            );
            case TREMORZILLA_CATACLYSM -> nativeProfile(
                "alexscaves:tremorzilla_charge_normal",
                "alexscaves:tremorzilla_charge_complete",
                "alexscaves:tremorzilla_beam_start",
                "irons_spellbooks:force_impact",
                28,
                1.0F
            );
            case ABYSSAL_WORLD_TIDE -> nativeProfile(
                "minecraft:block.conduit.activate",
                "minecraft:block.bubble_column.whirlpool_inside",
                "minecraft:entity.elder_guardian.curse",
                "minecraft:entity.player.splash.high_speed",
                22,
                0.8F
            );
            case FORSAKEN_ECLIPSE -> nativeProfile(
                "irons_spellbooks:spell.black_hole.charge",
                "irons_spellbooks:cast.generic.ender",
                "irons_spellbooks:spell.black_hole.cast",
                "minecraft:entity.warden.sonic_boom",
                24,
                0.8F
            );
            case CONFECTION_APOCALYPSE -> nativeProfile(
                "minecraft:block.note_block.xylophone",
                "minecraft:entity.slime.jump",
                "minecraft:entity.slime.squish",
                "minecraft:block.slime_block.break",
                18,
                0.9F
            );
            case HELVAR_FINAL_EDICT -> nativeProfile(
                "block_factorys_bosses:entity.knight.heavy_attack",
                "block_factorys_bosses:item.large_sword_swing",
                "block_factorys_bosses:entity.knight.introduction_attack",
                "block_factorys_bosses:entity.knight.wisp_explode_last",
                18,
                0.85F
            );
            case YETI_WORLD_HEART -> nativeProfile(
                "block_factorys_bosses:entity.yeti.enrage",
                "block_factorys_bosses:entity.yeti.ranged_control_ice_block",
                "block_factorys_bosses:entity.yeti.groundsmash",
                "block_factorys_bosses:entity.yeti.land",
                34,
                0.9F
            );
            case KRAKEN_WORLD_DROWN -> nativeProfile(
                "block_factorys_bosses:item.undying_tentacle.charging",
                "minecraft:block.bubble_column.whirlpool_inside",
                "block_factorys_bosses:item.undying_tentacle.spawn_tentacles",
                "block_factorys_bosses:item.undying_tentacle.smash_ground",
                24,
                0.9F
            );
            case SANDWORM_WORLD_DEVOURER -> nativeProfile(
                "block_factorys_bosses:entity.sandworm.charge",
                "minecraft:block.gravel.fall",
                "block_factorys_bosses:entity.sandworm.emerge",
                "block_factorys_bosses:entity.sandworm.impact",
                22,
                0.85F
            );
            case DRAGON_PRIMORDIAL_INFERNO -> nativeProfile(
                "block_factorys_bosses:entity.dragon.roar",
                "block_factorys_bosses:entity.dragon.firelayer",
                "block_factorys_bosses:entity.dragon.fireballs",
                "minecraft:entity.dragon_fireball.explode",
                126,
                0.9F
            );
            case ARCANE_HAND -> p("block.enchantment_table.use", "block.amethyst_cluster.step", "entity.item.pickup", "entity.experience_orb.pickup", 24, 1.15F);
            case SPELL_PRISM -> p("block.amethyst_block.place", "block.amethyst_cluster.hit", "block.amethyst_block.resonate", "block.glass.hit", 26, 1.2F);
            case BLOOD_PRICE -> p("entity.player.hurt", "entity.warden.heartbeat", "item.totem.use", "entity.player.attack.strong", 32, 0.9F);
            case CINDER_FUSE -> p("item.flintandsteel.use", "block.fire.extinguish", "entity.firework_rocket.launch", "entity.firework_rocket.blast", 28, 1.0F);
            case FOLDED_PASSAGE -> p(
                "block.enchantment_table.use", "block.amethyst_block.chime", "entity.enderman.teleport", "entity.shulker.teleport", 32, 0.9F
            );
            case ORBIT_EXCHANGE -> p(
                "entity.enderman.teleport", "item.chorus_fruit.teleport", "block.respawn_anchor.deplete", "entity.enderman.teleport", 30, 1.15F
            );
            case STORM_RAIL -> p("item.trident.return", "block.copper_bulb.turn_on", "item.trident.riptide_3", "entity.lightning_bolt.impact", 24, 1.1F);
            case ECHO_DECOY -> p("entity.warden.listening", "block.sculk.place", "entity.warden.tendril_clicks", "entity.warden.sonic_boom", 32, 0.9F);
            case CHOIR_OF_THE_LOST -> p(
                "entity.allay.ambient_without_item", "block.sculk_catalyst.bloom", "entity.allay.item_given", "entity.vex.hurt", 36, 0.9F
            );
            case MYCELIAL_RELAY -> p("block.fungus.place", "block.moss.place", "block.sculk_catalyst.bloom", "item.bone_meal.use", 30, 1.1F);
            case MARTYRS_AEGIS -> p("block.bell.use", "block.amethyst_cluster.step", "item.shield.block", "item.totem.use", 38, 0.95F);
            case MIRROR_ICE -> p("block.glass.place", "block.amethyst_cluster.hit", "block.glass.break", "item.shield.block", 28, 1.25F);
            case LODESTONE_SNARE -> p("block.lodestone.place", "block.chain.hit", "block.anvil.place", "item.trident.hit_ground", 26, 0.9F);
            case AMBER_STASIS -> p("block.honey_block.place", "block.honey_block.slide", "block.honey_block.break", "item.shield.block", 32, 0.8F);
            case FALLOUT_BLOOM -> p("block.brewing_stand.brew", "entity.bee.sting", "entity.generic.explode", "block.fire.extinguish", 30, 0.9F);
            case PRESSURE_BELL -> p(
                "block.conduit.activate", "block.bubble_column.upwards_inside", "entity.player.splash.high_speed", "entity.warden.sonic_boom", 38, 0.85F
            );
            case STOLEN_SHADOW -> p("entity.phantom.flap", "entity.phantom.swoop", "entity.phantom.bite", "entity.player.attack.sweep", 34, 0.85F);
            case CARAMEL_CATAPULT -> p("block.honey_block.slide", "block.slime_block.step", "entity.slime.jump", "block.slime_block.fall", 26, 1.1F);
            case OATHBREAKER_CHAINS -> p("block.chain.place", "block.chain.hit", "item.mace.smash_air", "item.trident.hit_ground", 28, 0.85F);
            case WHITEOUT_HUNT -> p("block.powder_snow.step", "block.snow.break", "entity.polar_bear.warning", "entity.player.hurt_freeze", 30, 1.1F);
            case ANGEL_SCREAM -> p("block.bell.resonate", "block.amethyst_cluster.hit", "entity.warden.sonic_boom", "entity.breeze.wind_burst", 36, 1.0F);
            case RHO_AIAS -> p("block.amethyst_block.resonate", "block.amethyst_block.chime", "block.beacon.activate", "item.shield.block", 36, 1.0F);
            case ORBITAL_RAY -> p("block.amethyst_block.resonate", "block.amethyst_cluster.hit", "entity.warden.sonic_boom", "entity.generic.explode", 36, 0.9F);
            default -> throw new IllegalArgumentException("No native redesign for " + s);
        };
    }

    static int chargeTicks(Spell s) {
        int ticks = switch (s) {
            case ARCANE_CREATION -> 65;
            case CRIMSON_APOTHEOSIS -> 34;
            case SOLAR_SUPERNOVA, HEAVENS_COVENANT -> 30;
            case EVENTIDE_HORIZON, FORSAKEN_ECLIPSE -> 102;
            case THUNDER_OF_THE_HEAVENS -> 58;
            case ABSOLUTE_GLACIATION -> 43;
            case VERDANT_AWAKENING -> 55;
            case SOUL_ASCENDANCY -> 27;
            case PLANETARY_POLARITY -> 33;
            case PRIMORDIAL_SOVEREIGN -> 182;
            default -> profile(s).cadence();
            case HELVAR_FINAL_EDICT -> 106;
            case YETI_WORLD_HEART -> 213;
            case KRAKEN_WORLD_DROWN -> 34;
            case SANDWORM_WORLD_DEVOURER, DRAGON_PRIMORDIAL_INFERNO -> 44;
        };
        return (int)Math.ceil(ticks / profile(s).pitch());
    }

    static int pulseTicks(Spell s) {
        NativeSoundDesign.Profile p = profile(s);
        return (int)Math.ceil(p.cadence() / (p.pitch() * 0.95));
    }

    static void release(ServerPlayer player, Spell s, Vec3 pos) {
        String id = s == Spell.ANGEL_SCREAM ? "resonant_arcana:angel_scream_voice" : profile(s).release();
        if (GodSpells.handles(s)) {
            SpellAudio.cue(player, pos, id, 1.2F, profile(s).pitch(), true);
        } else {
            SpellAudio.world(player.serverLevel(), pos, id, s == Spell.ANGEL_SCREAM ? 1.15F : 0.9F, s == Spell.ANGEL_SCREAM ? 1.0F : profile(s).pitch());
        }
    }

    static void impact(ServerPlayer player, Spell s, Vec3 pos) {
        SpellAudio.world(player.serverLevel(), pos, profile(s).impact(), (float)(0.65 * ArcanaConfig.IMPACT_VOLUME.get()), profile(s).pitch());
    }

    private NativeSoundDesign() {
    }

    record Profile(String charge, String pulse, String release, String impact, int cadence, float pitch) {
    }
}
