package nl.townsandkingdoms.resonantarcana;

import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.particle.ShockwaveParticleOptions;
import io.redspace.ironsspellbooks.registries.ParticleRegistry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Vector3f;

final class GodParticleChoreography {
    private static final List<GodParticleChoreography.Wake> WAKES = new ArrayList<>();
    private static final Map<GodParticleChoreography.Stamp, Long> LAST = new HashMap<>();
    private static ClientLevel world;
    private static final double TAU = Math.PI * 2;
    private static final ParticleOptions ICE_CHIPS = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState());
    private static final ParticleOptions LEAVES = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState());
    private static final ParticleOptions SAND = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());

    private static Vec3 at(double a, double r, double y) {
        return new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    private static int color(Spell s) {
        return switch (s) {
            case THUNDER_OF_THE_HEAVENS -> 12838143;
            case HELVAR_FINAL_EDICT -> 9078015;
            case DRAGON_PRIMORDIAL_INFERNO, SOLAR_SUPERNOVA -> 16753707;
            case PRIMORDIAL_SOVEREIGN -> 16747320;
            case SANDWORM_WORLD_DEVOURER -> 15844732;
            case ABYSSAL_WORLD_TIDE, KRAKEN_WORLD_DROWN -> 6545386;
            case CONFECTION_APOCALYPSE -> 16753883;
            case TREMORZILLA_CATACLYSM -> 13538815;
            case WARDENS_JUDGEMENT -> 7792879;
            default -> s.theme.color;
        };
    }

    private static ParticleOptions nativeType(Spell s) {
        return (ParticleOptions)(switch (s) {
            case THUNDER_OF_THE_HEAVENS, PLANETARY_POLARITY -> ParticleTypes.ELECTRIC_SPARK;
            case HELVAR_FINAL_EDICT -> ParticleTypes.SOUL_FIRE_FLAME;
            case DRAGON_PRIMORDIAL_INFERNO, SOLAR_SUPERNOVA -> ParticleTypes.FLAME;
            case PRIMORDIAL_SOVEREIGN -> ParticleTypes.FLAME;
            case SANDWORM_WORLD_DEVOURER -> SAND;
            case ABYSSAL_WORLD_TIDE, KRAKEN_WORLD_DROWN -> ParticleTypes.SPLASH;
            default -> ParticleTypes.END_ROD;
            case WARDENS_JUDGEMENT, SOUL_ASCENDANCY -> ParticleTypes.SCULK_SOUL;
            case ABSOLUTE_GLACIATION, YETI_WORLD_HEART -> ParticleTypes.SNOWFLAKE;
            case VERDANT_AWAKENING -> ParticleTypes.SPORE_BLOSSOM_AIR;
            case EVENTIDE_HORIZON, FORSAKEN_ECLIPSE -> ParticleTypes.REVERSE_PORTAL;
            case CRIMSON_APOTHEOSIS -> ParticleTypes.CHERRY_LEAVES;
        });
    }

    private static ParticleOptions ironType(Spell s) {
        return switch (s) {
            case THUNDER_OF_THE_HEAVENS, HELVAR_FINAL_EDICT, TREMORZILLA_CATACLYSM, PLANETARY_POLARITY -> (SimpleParticleType)ParticleRegistry.ELECTRICITY_PARTICLE
                .get();
            case DRAGON_PRIMORDIAL_INFERNO, SOLAR_SUPERNOVA -> (SimpleParticleType)ParticleRegistry.EMBER_PARTICLE.get();
            case PRIMORDIAL_SOVEREIGN -> (SimpleParticleType)ParticleRegistry.EMBER_PARTICLE.get();
            default -> (SimpleParticleType)ParticleRegistry.FALLING_SPARKLE_PARTICLE.get();
            case WARDENS_JUDGEMENT, SOUL_ASCENDANCY -> (SimpleParticleType)ParticleRegistry.SOUL_FIRE_PARTICLE.get();
            case ABSOLUTE_GLACIATION, YETI_WORLD_HEART -> (SimpleParticleType)ParticleRegistry.SNOWFLAKE_PARTICLE.get();
            case EVENTIDE_HORIZON, FORSAKEN_ECLIPSE -> (SimpleParticleType)ParticleRegistry.UNSTABLE_ENDER_PARTICLE.get();
            case CRIMSON_APOTHEOSIS -> (SimpleParticleType)ParticleRegistry.BLOOD_PARTICLE.get();
            case HEAVENS_COVENANT -> (SimpleParticleType)ParticleRegistry.CLEANSE_PARTICLE.get();
        };
    }

    static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != world) {
            WAKES.clear();
            LAST.clear();
            world = level;
        }

        if (level != null && !Minecraft.getInstance().isPaused()) {
            long now = level.getGameTime();
            WAKES.removeIf(w -> now - w.born() > 18L);
            if (now % 40L == 0L) {
                LAST.values().removeIf(t -> now - t > 80L);
            }

            if (now % 2L == 0L) {
                for (int i = WAKES.size() - 1; i >= 0; i--) {
                    GodParticleChoreography.Wake wake = WAKES.get(i);
                    FirstPersonEffects.forSpell(wake.spell(), () -> impactFrame(level, wake, now - wake.born()));
                }
            }
        }
    }

    static void impact(ClientLevel l, Spell s, Vec3 p, double size, boolean finalHit) {
        if (l != world) {
            WAKES.clear();
            LAST.clear();
            world = l;
        }

        GodParticleChoreography.Brush b = new GodParticleChoreography.Brush(l, s, finalHit ? 220 : 80);
        if (!(size <= 1.0) && s != Spell.THUNDER_OF_THE_HEAVENS) {
            long now = l.getGameTime();
            GodParticleChoreography.Stamp stamp = new GodParticleChoreography.Stamp(
                s, (int)Math.round(p.x / 3.0), (int)Math.round(p.y / 3.0), (int)Math.round(p.z / 3.0), finalHit
            );
            if (now - LAST.getOrDefault(stamp, -100L) >= 8L) {
                if (finalHit) {
                    WAKES.removeIf(w -> w.spell() == s && w.center().distanceToSqr(p) < 9.0);
                }

                if (WAKES.size() >= 24) {
                    if (!finalHit) {
                        return;
                    }

                    WAKES.removeFirst();
                }

                if (LAST.size() >= 256) {
                    LAST.clear();
                }

                LAST.put(stamp, now);
                WAKES.add(new GodParticleChoreography.Wake(s, p, Math.clamp(size, 1.0, 28.0), now, finalHit));
                if (finalHit) {
                    int c = color(s);
                    Vector3f rgb = new Vector3f((c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F);
                    b.dot(ParticleTypes.FLASH, p.add(0.0, 0.7, 0.0), Vec3.ZERO, 3);
                    b.dot(new ShockwaveParticleOptions(rgb, 2.2F, true), p.add(0.0, 0.2, 0.0), Vec3.ZERO, 18);
                    b.dot(new BlastwaveParticleOptions(rgb, 1.8F), p.add(0.0, 0.7, 0.0), Vec3.ZERO, 14);
                }

                for (int i = 0; i < (finalHit ? 110 : 42); i++) {
                    double a = i * 2.39996;
                    double y = 1.0 - 2.0 * (i + 0.5) / (finalHit ? 110 : 42);
                    double r = Math.sqrt(1.0 - y * y);
                    Vec3 v = new Vec3(Math.cos(a) * r, y * 0.7, Math.sin(a) * r).scale(finalHit ? 0.8 : 0.2);
                    if (s == Spell.CONFECTION_APOCALYPSE) {
                        b.candy(p.add(0.0, 1.0, 0.0), v, i);
                    } else {
                        b.dot(nativeType(s), p.add(0.0, 0.7, 0.0), v, 28);
                    }
                }

                if (finalHit && (s == Spell.ABYSSAL_WORLD_TIDE || s == Spell.KRAKEN_WORLD_DROWN)) {
                    b.cave("big_splash", p, Vec3.ZERO);
                }

                if (finalHit && s == Spell.WARDENS_JUDGEMENT) {
                    for (int ix = 0; ix < 9; ix++) {
                        b.dot(ParticleTypes.SONIC_BOOM, p.add(0.0, ix * 2, 0.0), Vec3.ZERO, 18);
                    }
                }
            }
        } else {
            for (int ix = 0; ix < 18; ix++) {
                double a = ix * 2.39996;
                Vec3 v = at(a, 0.15, 0.03 + ix % 5 * 0.04);
                b.glint(p.add(at(a, 0.25, 0.4)), v, ix, 14);
            }
        }
    }

    private static void impactFrame(ClientLevel l, GodParticleChoreography.Wake wake, double age) {
        Spell s = wake.spell();
        Vec3 p = wake.center();
        double t = age / 18.0;
        double r = wake.radius() * (0.08 + 0.92 * t);
        GodParticleChoreography.Brush b = new GodParticleChoreography.Brush(l, s, wake.finalHit() ? 300 : 100);
        int count = wake.finalHit() ? 110 : 54;

        for (int i = 0; i < count; i++) {
            double a = i * (Math.PI * 2) / count;
            Vec3 q = p.add(at(a, r, 0.2 + Math.sin(t * Math.PI) * (s == Spell.KRAKEN_WORLD_DROWN ? 3 : 1)));
            if (s == Spell.CONFECTION_APOCALYPSE) {
                if (i % 3 == 0) {
                    b.candy(q, at(a, 0.12, 0.2), i);
                } else {
                    b.cave("sugar_flake", q, at(a, 0.08, 0.12));
                }
            } else if (s == Spell.ABYSSAL_WORLD_TIDE || s == Spell.KRAKEN_WORLD_DROWN) {
                b.cave("water_foam", q, at(a, 0.18, 0.1));
                if (i % 2 == 0) {
                    b.dot(ParticleTypes.SPLASH, q, at(a, 0.2, 0.25), 22);
                }
            } else if (s == Spell.ABSOLUTE_GLACIATION || s == Spell.YETI_WORLD_HEART) {
                b.dot(i % 3 == 0 ? ParticleTypes.ITEM_SNOWBALL : ParticleTypes.SNOWFLAKE, q, at(a, 0.2, 0.16), 30);
            } else if (s != Spell.SANDWORM_WORLD_DEVOURER && s != Spell.PLANETARY_POLARITY) {
                if (s == Spell.PRIMORDIAL_SOVEREIGN) {
                    b.dot(
                        (ParticleOptions)(i % 3 == 0 ? new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState()) : ParticleTypes.FLAME),
                        q,
                        at(a, 0.2, 0.18),
                        24
                    );
                    if (i % 5 == 0) {
                        b.cave("luxtructosaurus_ash", q, at(a, 0.04, 0.06));
                    }
                } else if (s == Spell.HELVAR_FINAL_EDICT) {
                    b.tint(ParticleRegistry.ELECTRICITY_PARTICLE.get(), q, at(a, 0.1, 0.04), i % 2 == 0 ? 7060991 : 11302399, 0.9F, 18);
                    if (i % 3 == 0) {
                        b.dot(ParticleTypes.SOUL_FIRE_FLAME, q, at(a, 0.08, 0.1), 20);
                    }
                } else {
                    b.glint(q, at(a, 0.09, 0.035), i, 18);
                }
            } else {
                b.dot(
                    (ParticleOptions)(s == Spell.SANDWORM_WORLD_DEVOURER ? SAND : new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState())),
                    q,
                    at(a, 0.22, 0.1),
                    26
                );
            }
        }

        if (s == Spell.HELVAR_FINAL_EDICT && wake.finalHit()) {
            for (int arm = 0; arm < 12; arm++) {
                for (int j = 0; j < 5; j++) {
                    double a = arm * (Math.PI * 2) / 12.0 + 0.12 * Math.sin(arm * 7);
                    double d = Math.max(0.0, r - j * 0.4);
                    Vec3 q = p.add(at(a + 0.025 * Math.sin(d * 2.0 + arm), d, 0.15));
                    b.tint(ParticleRegistry.FALLING_SPARKLE_PARTICLE.get(), q, at(a, 0.12, 0.08), j % 2 == 0 ? 5611007 : 11762687, 0.8F, 18);
                }
            }
        }

        if (s == Spell.SOUL_ASCENDANCY) {
            for (int ix = 0; ix < 28; ix++) {
                double a = ix * 2.39996;
                Vec3 q = p.add(at(a, wake.radius() * 0.18 * (1.0 - t), ix % 7 * 0.6 + t * 5.0));
                b.dot(ix % 2 == 0 ? ParticleTypes.SOUL : ParticleTypes.SCULK_SOUL, q, new Vec3(0.0, 0.08, 0.0), 22);
            }
        }
    }

    static void sustain(ClientLevel l, Spell s, Vec3 p, double progress, double size, boolean charge, double age) {
        GodParticleChoreography.Brush b = new GodParticleChoreography.Brush(l, s, 620);
        double clock = l.getGameTime() * 0.055;
        double scale = charge ? 0.32 + 0.28 * progress : 1.0;
        double radius = Math.min(24.0, Math.max(6.0, size * 0.9)) * scale;
        double ticks = charge ? age : progress * s.duration();
        RandomSource random = l.random;
        switch (s) {
            case THUNDER_OF_THE_HEAVENS -> {
                for (int ixxxxxxxx = 0; ixxxxxxxx < 30; ixxxxxxxx++) {
                    double a = random.nextDouble() * (Math.PI * 2);
                    double r = Math.sqrt(random.nextDouble()) * radius;
                    Vec3 q = p.add(at(a, r, (charge ? 12 : 32) + random.nextDouble() * 5.0));
                    b.tint(ParticleTypes.CLOUD, q, new Vec3(0.06, -0.005, 0.0), ixxxxxxxx % 4 == 0 ? 8490910 : 3753811, 3.5F, 65);
                }

                for (int ixxxxxxxx = 0; ixxxxxxxx < 110; ixxxxxxxx++) {
                    double a = random.nextDouble() * (Math.PI * 2);
                    double r = Math.sqrt(random.nextDouble()) * radius;
                    Vec3 q = p.add(at(a, r, random.nextDouble() * 30.0));
                    b.dot(ParticleTypes.RAIN, q, new Vec3(0.025, -0.8, 0.01), 30);
                }

                for (int ixxxxxxxx = 0; ixxxxxxxx < 12; ixxxxxxxx++) {
                    Vec3 q = p.add(at(random.nextDouble() * (Math.PI * 2), random.nextDouble() * radius, 31.0 + random.nextDouble() * 4.0));
                    b.tint(ParticleRegistry.ELECTRICITY_PARTICLE.get(), q, Vec3.ZERO, 13888767, 1.4F, 12);
                }
            }
            case HELVAR_FINAL_EDICT -> {
                for (int crack = 0; crack < 8; crack++) {
                    for (int ix = 0; ix < 20; ix++) {
                        double t = ix / 19.0;
                        double a = crack * Math.PI / 4.0 + Math.sin(t * 5.0 + clock * 0.3) * 0.07;
                        Vec3 q = p.add(at(a, t * radius, 0.16));
                        if (ix % 3 == 0) {
                            b.dot(ParticleTypes.SOUL_FIRE_FLAME, q, new Vec3(0.0, 0.035, 0.0), 18);
                        } else {
                            b.tint(ParticleRegistry.ELECTRICITY_PARTICLE.get(), q, new Vec3(0.0, 0.025, 0.0), ix % 2 == 0 ? 6597887 : 10844415, 0.8F, 18);
                        }
                    }
                }

                double drop = charge ? 0.0 : Math.clamp((ticks - 88.0) / 24.0, 0.0, 1.0);
                double h = (12.0 - 10.0 * drop) * scale;

                for (int ixx = 0; ixx < 68; ixx++) {
                    double t = ixx / 67.0;
                    double a = ixx * 2.39996 + clock;
                    Vec3 q = p.add(at(a, 0.35 * scale, h + t * 3.0 * scale));
                    b.tint(ParticleRegistry.FALLING_SPARKLE_PARTICLE.get(), q, new Vec3(0.0, -0.08, 0.0), ixx % 2 == 0 ? 9227007 : 12227327, 0.7F, 16);
                }
            }
            case DRAGON_PRIMORDIAL_INFERNO -> {
                if (charge || !(ticks >= 90.0)) {
                    for (int i = 0; i < 95; i++) {
                        double a = random.nextDouble() * (Math.PI * 2);
                        double r = 2.0 + random.nextDouble() * 4.0;
                        Vec3 q = p.add(at(a, r, 1.0 + random.nextDouble() * 7.0));
                        b.dot(
                            i % 3 == 0 ? ParticleRegistry.DRAGON_FIRE_PARTICLE.get() : ParticleRegistry.EMBEROUS_ASH_PARTICLE.get(),
                            q,
                            p.add(0.0, 3.0, 0.0).subtract(q).normalize().scale(0.08),
                            28
                        );
                    }

                    for (int i = 0; i < 8; i++) {
                        b.mod("block_factorys_bosses", "blazing_flame", p.add(at(i * 2.39996, 3.0, 1.5)), new Vec3(0.0, 0.04, 0.0));
                    }
                }
            }
            case SOLAR_SUPERNOVA -> {
                if (charge || !(ticks >= 105.0)) {
                    double side = charge ? 3.0 : 4.0 + Math.min(4.0, ticks * 0.04);
                    Vec3 heart = p.add(0.0, charge ? 11.0 : 18.0, 0.0);

                    for (int ixxxxxxx = 0; ixxxxxxx < 140; ixxxxxxx++) {
                        int face = ixxxxxxx % 6;
                        double u = (random.nextDouble() * 2.0 - 1.0) * side;
                        double v = (random.nextDouble() * 2.0 - 1.0) * side;

                        Vec3 off = switch (face) {
                            case 0 -> new Vec3(side, u, v);
                            case 1 -> new Vec3(-side, u, v);
                            case 2 -> new Vec3(u, side, v);
                            case 3 -> new Vec3(u, -side, v);
                            case 4 -> new Vec3(u, v, side);
                            default -> new Vec3(u, v, -side);
                        };
                        b.dot(
                            (ParticleOptions)(ixxxxxxx % 4 == 0 ? ParticleRegistry.EMBER_PARTICLE.get() : ParticleTypes.FLAME),
                            heart.add(off),
                            off.normalize().scale(0.09),
                            28
                        );
                    }

                    for (int ixxxxxxx = 0; ixxxxxxx < 30; ixxxxxxx++) {
                        Vec3 q = p.add(at(random.nextDouble() * (Math.PI * 2), random.nextDouble() * radius, 0.5));
                        b.dot(ParticleRegistry.EMBEROUS_ASH_PARTICLE.get(), q, new Vec3(0.0, 0.09, 0.0), 30);
                    }
                }
            }
            case PRIMORDIAL_SOVEREIGN -> {
                Vec3 vent = p.add(0.0, 5.0 * (charge ? 0.3 + 0.35 * progress : 1.0), 0.0);
                double phase = ticks % 30.0 / 30.0;

                for (int ixxxxx = 0; ixxxxx < 70; ixxxxx++) {
                    double a = ixxxxx * 2.39996;
                    double r = 0.4 + random.nextDouble() * 1.8;
                    Vec3 q = vent.add(at(a, r, random.nextDouble() * 2.0));
                    b.tint(
                        ParticleRegistry.EMBER_PARTICLE.get(),
                        q,
                        at(a, 0.06, 0.15 + random.nextDouble() * 0.3),
                        ixxxxx % 4 == 0 ? 16765292 : 16737819,
                        0.7F,
                        26
                    );
                    if (ixxxxx % 6 == 0) {
                        b.cave("luxtructosaurus_ash", q.add(0.0, 1.0 + phase * 9.0, 0.0), new Vec3(0.0, 0.05, 0.0));
                    }
                }

                for (int arm = 0; arm < 8; arm++) {
                    for (int ixxxxxx = 0; ixxxxxx < 12; ixxxxxx++) {
                        double t = ixxxxxx / 11.0;
                        double a = arm * (Math.PI * 2) / 8.0 + ticks * 0.006;
                        Vec3 q = vent.add(at(a, t * 15.0, Math.sin(t * Math.PI) * 10.0 - t * 4.0));
                        b.tint(ParticleRegistry.EMBER_PARTICLE.get(), q, at(a, 0.1, -0.05), ixxxxxx % 3 == 0 ? 16762467 : 15947032, 0.9F, 18);
                    }
                }

                if (!charge && (int)age % 6 == 0) {
                    for (int ixxxxxx = 0; ixxxxxx < 12; ixxxxxx++) {
                        b.dot(ParticleTypes.LAVA, vent.add(at(ixxxxxx * (Math.PI * 2) / 12.0, 1.0, 0.4)), Vec3.ZERO, 18);
                    }
                }
            }
            case SANDWORM_WORLD_DEVOURER -> {
                double phase = Math.max(0.0, ticks - 1.0) % 40.0 / 32.0;
                double r = Math.min(1.0, phase) * radius;
                if (charge) {
                    r = radius * 0.6;
                }

                for (int i = 0; i < 190; i++) {
                    double a = random.nextDouble() * (Math.PI * 2);
                    Vec3 q = p.add(at(a, r + (random.nextDouble() - 0.5) * 2.0, 0.15 + Math.sin(Math.min(1.0, phase) * Math.PI) * 2.0));
                    b.dot(SAND, q, at(a, 0.25, 0.15 + random.nextDouble() * 0.2), 30);
                    if (i % 5 == 0) {
                        b.mod("block_factorys_bosses", "ground_dust", q, at(a, 0.1, 0.05));
                    }
                }

                for (int ix = 0; ix < 18; ix++) {
                    Vec3 q = p.add(at(random.nextDouble() * (Math.PI * 2), 2.0 + random.nextDouble() * 5.0, 0.4));
                    b.tint(ParticleTypes.CLOUD, q, new Vec3(0.0, 0.12, 0.0), 14794631, 2.0F, 36);
                }
            }
            case ABYSSAL_WORLD_TIDE -> {
                double cycle = ticks % 64.0 / 64.0;
                double dist = charge ? radius : radius * (1.0 - cycle);

                for (int side = 0; side < 4; side++) {
                    for (int ixxxx = 0; ixxxx < 55; ixxxx++) {
                        double a = side * Math.PI / 2.0;
                        Vec3 inward = at(a + Math.PI, 1.0, 0.0);
                        Vec3 cross = at(a + (Math.PI / 2), (random.nextDouble() - 0.5) * radius * 1.7, 0.0);
                        Vec3 q = p.add(at(a, dist, 0.5 + Math.sin(cycle * Math.PI) * 6.0)).add(cross);
                        b.cave("water_foam", q, inward.scale(0.2).add(0.0, 0.16, 0.0));
                        if (ixxxx % 2 == 0) {
                            b.dot(ParticleTypes.SPLASH, q, inward.scale(0.2).add(0.0, 0.2, 0.0), 28);
                        }
                    }
                }

                if (!charge && (int)ticks % 32 < 3) {
                    for (int ixxxxx = 0; ixxxxx < 4; ixxxxx++) {
                        b.cave("big_splash", p.add(at(ixxxxx * Math.PI / 2.0, Math.max(2.0, dist), 0.1)), Vec3.ZERO);
                    }
                }
            }
            case KRAKEN_WORLD_DROWN -> {
                for (int ixx = 0; ixx < 150; ixx++) {
                    double a = random.nextDouble() * (Math.PI * 2) - clock * 0.2;
                    double r = Math.sqrt(random.nextDouble()) * radius;
                    Vec3 q = p.add(at(a, r, 0.15 + random.nextDouble() * 1.4));
                    Vec3 v = at(a + Math.PI, 0.12, 0.0).add(at(a + (Math.PI / 2), 0.16, 0.0));
                    b.cave("water_foam", q, v);
                    if (ixx % 3 == 0) {
                        b.dot(ParticleTypes.BUBBLE_POP, q, v.add(0.0, 0.05, 0.0), 25);
                    }
                }

                double phase = ticks % 40.0;
                if (phase > 33.0 || phase < 4.0) {
                    for (int ixxx = 0; ixxx < 8; ixxx++) {
                        double a = ixxx * Math.PI / 4.0;
                        Vec3 q = p.add(at(a, 7.0, 0.2));
                        b.cave("big_splash", q, Vec3.ZERO);

                        for (int j = 0; j < 8; j++) {
                            b.dot(ParticleTypes.SPLASH, q, at(a + Math.PI, 0.25, 0.4), 24);
                        }
                    }
                }
            }
            case CONFECTION_APOCALYPSE -> {
                for (int ixxx = 0; ixxx < 90; ixxx++) {
                    double a = random.nextDouble() * (Math.PI * 2);
                    double r = Math.sqrt(random.nextDouble()) * radius;
                    Vec3 q = p.add(at(a, r, 2.0 + random.nextDouble() * 13.0));
                    if (ixxx % 3 == 0) {
                        b.candy(q, new Vec3(0.015, -0.2, 0.015), ixxx);
                    } else {
                        b.cave("sugar_flake", q, new Vec3(0.03, -0.04, 0.0));
                    }
                }

                for (int ixxxx = 0; ixxxx < 16; ixxxx++) {
                    Vec3 q = p.add(at(random.nextDouble() * (Math.PI * 2), random.nextDouble() * radius, 0.2));
                    b.cave("ice_cream_splash", q, new Vec3(0.0, 0.2, 0.0));
                }
            }
            case TREMORZILLA_CATACLYSM -> {
                if (charge) {
                    Vec3 focus = p;

                    for (int ixxxxx = 0; ixxxxx < 55; ixxxxx++) {
                        double a = ixxxxx * 2.39996;
                        double r = 0.2 + (1.0 - progress) * 0.65;
                        Vec3 q = focus.add(at(a, r, (ixxxxx % 7 - 3) * 0.08));
                        b.tint(
                            ParticleRegistry.ELECTRICITY_PARTICLE.get(),
                            q,
                            focus.subtract(q).normalize().scale(0.1),
                            ixxxxx % 3 == 0 ? 15782655 : 12087295,
                            0.55F,
                            12
                        );
                    }
                }
            }
            case WARDENS_JUDGEMENT -> {
                if (charge || !(ticks >= 120.0)) {
                    Vec3 top = l.clip(new ClipContext(p.add(0.0, 1.0, 0.0), p.add(0.0, 43.0, 0.0), Block.COLLIDER, Fluid.NONE, CollisionContext.empty()))
                        .getLocation()
                        .add(0.0, -2.0, 0.0);
                    double fall = charge ? 0.0 : Math.pow(Math.clamp((ticks - 80.0) / 40.0, 0.0, 1.0), 2.0);
                    Vec3 head = top.lerp(p, fall);
                    if ((int)age % 8 == 0) {
                        b.tint(ParticleTypes.SONIC_BOOM, head, Vec3.ZERO, 13107193, charge ? 2.8F : 3.4F, 18);
                    }

                    double sphere = charge ? 2.0 + progress * 3.0 : 5.0 + Math.sin(Math.min(ticks, 80.0) / 80.0 * Math.PI) * 2.0;

                    for (int i = 0; i < 150; i++) {
                        double a = i * 2.39996;
                        double y = 1.0 - 2.0 * (i + 0.5) / 150.0;
                        double r = Math.sqrt(1.0 - y * y);
                        Vec3 off = new Vec3(Math.cos(a) * r, y, Math.sin(a) * r).scale(sphere);
                        Vec3 q = head.add(off);
                        b.dot(
                            (ParticleOptions)(i % 3 == 0 ? ParticleRegistry.SOUL_FIRE_PARTICLE.get() : ParticleTypes.SCULK_SOUL),
                            q,
                            off.normalize().scale(fall > 0.0 ? 0.12 : -0.045),
                            22
                        );
                    }

                    if (!charge && ticks >= 80.0) {
                        for (int i = 0; i < 7; i++) {
                            b.dot(ParticleTypes.SONIC_BOOM, head.add(0.0, i * 2.3, 0.0), new Vec3(0.0, -1.0, 0.0), 18);
                        }

                        for (int i = 0; i < 85; i++) {
                            double a = i * 2.39996;
                            double r = i % 9 * 0.65;
                            Vec3 q = head.add(at(a, r, random.nextDouble() * 11.0));
                            b.tint(ParticleRegistry.ELECTRICITY_PARTICLE.get(), q, new Vec3(0.0, -0.7, 0.0), i % 3 == 0 ? 12845050 : 5425631, 1.5F, 18);
                        }
                    }
                }
            }
            case SOUL_ASCENDANCY -> {
                for (int soul = 0; soul < 7; soul++) {
                    double a = soul * (Math.PI * 2) / 7.0 + clock * 0.55;
                    double cycle = (age * 0.025 + soul / 7.0) % 1.0;
                    double r = (charge ? 3.0 : radius * 0.65) * (1.0 - cycle * 0.45);
                    double h = (1.0 + cycle * 8.0) * scale;
                    Vec3 headx = p.add(at(a, r, h));

                    for (int ixxxxxxxx = 0; ixxxxxxxx < 12; ixxxxxxxx++) {
                        double b0 = ixxxxxxxx * (Math.PI * 2) / 12.0;
                        Vec3 q = headx.add(Math.cos(b0) * 0.38 * scale, Math.sin(b0) * 0.5 * scale, 0.0);
                        b.dot(ixxxxxxxx % 3 == 0 ? ParticleTypes.SOUL : ParticleTypes.SCULK_SOUL, q, new Vec3(0.0, 0.04, 0.0), 20);
                    }

                    for (int ixxxxxxxx = 0; ixxxxxxxx < 22; ixxxxxxxx++) {
                        double t = ixxxxxxxx / 21.0;
                        Vec3 q = headx.add(
                            Math.sin(t * 6.0 + clock + soul) * t * 0.65 * scale, -t * 3.0 * scale, Math.cos(t * 6.0 + clock + soul) * t * 0.65 * scale
                        );
                        b.dot(
                            (ParticleOptions)(ixxxxxxxx % 3 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleRegistry.SOUL_FIRE_PARTICLE.get()),
                            q,
                            new Vec3(0.0, 0.065, 0.0),
                            20
                        );
                    }
                }

                for (int ixxxxxxxx = 0; ixxxxxxxx < 36; ixxxxxxxx++) {
                    double t = ixxxxxxxx / 35.0;
                    double a = clock + t * (Math.PI * 2) * 2.0;
                    Vec3 q = p.add(at(a, (1.4 - 0.8 * t) * scale, t * 11.0 * scale));
                    b.tint(ParticleRegistry.SOUL_FIRE_PARTICLE.get(), q, new Vec3(0.0, 0.06, 0.0), ixxxxxxxx % 4 == 0 ? 14483443 : 6547935, 0.8F, 22);
                }
            }
            case ABSOLUTE_GLACIATION -> {
                Vec3 wind = new Vec3(0.14 + 0.08 * Math.sin(clock * 0.3), -0.13, 0.05 * Math.cos(clock * 0.2));

                for (int ixxxxxx = 0; ixxxxxx < 340; ixxxxxx++) {
                    double a = random.nextDouble() * (Math.PI * 2);
                    double r = Math.sqrt(random.nextDouble()) * radius;
                    Vec3 q = p.add(at(a, r, 0.3 + random.nextDouble() * 17.0 * scale));
                    b.tint(
                        (ParticleOptions)(ixxxxxx % 3 == 0 ? ParticleRegistry.SNOWFLAKE_PARTICLE.get() : ParticleTypes.SNOWFLAKE),
                        q,
                        wind.scale(0.7 + random.nextDouble()),
                        15203327,
                        1.55F,
                        38 + ixxxxxx % 14
                    );
                    if (ixxxxxx % 6 == 0) {
                        b.dot(ParticleTypes.ITEM_SNOWBALL, q, wind.scale(1.5), 32);
                    }
                }

                for (int ixxxxxxx = 0; ixxxxxxx < 8; ixxxxxxx++) {
                    Vec3 q = p.add(at(random.nextDouble() * (Math.PI * 2), random.nextDouble() * radius, 0.6));
                    b.tint(ParticleTypes.CLOUD, q, wind.scale(0.3), 15201791, 0.8F, 26);
                }
            }
            case YETI_WORLD_HEART -> {
                for (int ixx = 0; ixx < 170; ixx++) {
                    double a = random.nextDouble() * (Math.PI * 2);
                    double r = Math.sqrt(random.nextDouble()) * radius;
                    Vec3 q = p.add(at(a, r, 0.3 + random.nextDouble() * 12.0));
                    b.dot(
                        (ParticleOptions)(ixx % 3 == 0 ? ParticleRegistry.SNOWFLAKE_PARTICLE.get() : ParticleTypes.SNOWFLAKE),
                        q,
                        new Vec3(0.08, -0.13, 0.0),
                        40
                    );
                }

                double phase = ticks % 40.0;
                if (!charge && (phase > 33.0 || phase < 2.0)) {
                    for (int ixx = 0; ixx < 90; ixx++) {
                        double a = ixx * 2.39996;
                        Vec3 q = p.add(at(a, 3.0 + random.nextDouble() * 7.0, 0.3));
                        b.dot((ParticleOptions)(ixx % 3 == 0 ? ParticleTypes.ITEM_SNOWBALL : ICE_CHIPS), q, at(a, 0.32, 0.35), 30);
                    }
                }

                for (int ixx = 0; ixx < 5; ixx++) {
                    b.mod("block_factorys_bosses", "snow_cloud", p.add(at(ixx * 2.39996, 6.0, 0.5)), new Vec3(0.02, 0.03, 0.0));
                }
            }
            case VERDANT_AWAKENING -> {
                for (int ixxxxxx = 0; ixxxxxx < 110; ixxxxxx++) {
                    double a = random.nextDouble() * (Math.PI * 2);
                    double r = Math.sqrt(random.nextDouble()) * radius;
                    Vec3 q = p.add(at(a, r, 0.4 + random.nextDouble() * 6.0));
                    b.dot(
                        (ParticleOptions)(ixxxxxx % 4 == 0 ? ParticleRegistry.FIREFLY_PARTICLE.get() : ParticleTypes.SPORE_BLOSSOM_AIR),
                        q,
                        at(a + Math.PI, 0.035, 0.04),
                        50
                    );
                }

                for (int ixxxxxx = 0; ixxxxxx < 40; ixxxxxx++) {
                    double a = ixxxxxx * 2.39996 + clock * 0.05;
                    Vec3 q = p.add(at(a, 3.0 + random.nextDouble() * 5.0, 3.0 + random.nextDouble() * 2.0));
                    b.dot((ParticleOptions)(ixxxxxx % 3 == 0 ? ParticleTypes.HAPPY_VILLAGER : LEAVES), q, new Vec3(0.0, 0.07, 0.0), 26);
                }
            }
            case EVENTIDE_HORIZON -> {
                if (charge) {
                    double r = 0.35 + progress * 0.5;

                    for (int orbit = 0; orbit < 3; orbit++) {
                        for (int ixxxxxxxx = 0; ixxxxxxxx < 28; ixxxxxxxx++) {
                            double a = ixxxxxxxx * (Math.PI * 2) / 28.0 + clock * (orbit % 2 == 0 ? 1 : -1) * 0.18;
                            Vec3 q = p.add(Math.cos(a) * r, Math.sin(a) * r * (orbit == 1 ? 0.25 : 1.0), Math.sin(a) * r * (orbit == 1 ? 1.0 : 0.25));
                            b.tint(
                                ParticleRegistry.UNSTABLE_ENDER_PARTICLE.get(),
                                q,
                                p.subtract(q).normalize().scale(0.012),
                                ixxxxxxxx % 5 == 0 ? 14334207 : 8929745,
                                0.3F,
                                14
                            );
                        }
                    }
                } else {
                    Vec3 heart = p.add(0.0, 5.0 * scale, 0.0);

                    for (int arm = 0; arm < 5; arm++) {
                        for (int ixxxxxxxx = 0; ixxxxxxxx < 40; ixxxxxxxx++) {
                            double t = ixxxxxxxx / 39.0;
                            double a = arm * (Math.PI * 2) / 5.0 + clock + t * 5.0;
                            double r = (1.0 - t) * radius + 0.3;
                            Vec3 q = heart.add(at(a, r, Math.sin(a * 2.0) * scale));
                            b.dot(
                                (ParticleOptions)(ixxxxxxxx % 4 == 0 ? ParticleTypes.PORTAL : ParticleRegistry.UNSTABLE_ENDER_PARTICLE.get()),
                                q,
                                heart.subtract(q).normalize().scale(0.08),
                                16
                            );
                        }
                    }

                    for (int ixxxxxxxx = 0; ixxxxxxxx < 42; ixxxxxxxx++) {
                        double a = ixxxxxxxx * (Math.PI * 2) / 42.0;
                        Vec3 q = heart.add(Math.cos(a) * 3.0 * scale, Math.sin(a) * 3.0 * scale, 0.0);
                        b.tint(ParticleTypes.END_ROD, q, Vec3.ZERO, 12751615, 0.4F, 14);
                    }
                }
            }
            case FORSAKEN_ECLIPSE -> {
                if (charge || !(ticks >= 120.0)) {
                    double t = charge ? progress * 0.25 : Math.clamp(ticks / 120.0, 0.0, 1.0);
                    double apart = 17.0 * (1.0 - t * t);
                    Vec3 sun = p.add(-apart, 18.0 + Math.sin(t * Math.PI) * 4.0, 0.0);
                    Vec3 moon = p.add(apart, 18.0 - Math.sin(t * Math.PI) * 4.0, 0.0);

                    for (int ixxxx = 0; ixxxx < 95; ixxxx++) {
                        double a = ixxxx * 2.39996;
                        double y = (ixxxx % 13 - 6) * 0.6;
                        Vec3 off = at(a, 4.7, y);
                        b.dot(
                            (ParticleOptions)(ixxxx % 4 == 0 ? ParticleRegistry.EMBER_PARTICLE.get() : ParticleTypes.FLAME),
                            sun.add(off),
                            off.normalize().scale(0.06),
                            20
                        );
                        b.dot(ixxxx % 3 == 0 ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.SCULK_SOUL, moon.add(off), off.normalize().scale(-0.04), 22);
                    }

                    if (t > 0.6) {
                        for (int ixxxx = 0; ixxxx < 30; ixxxx++) {
                            double along = ixxxx / 29.0;
                            Vec3 q = sun.lerp(moon, along).add(0.0, Math.sin(along * Math.PI) * 2.0, 0.0);
                            b.tint(ParticleRegistry.ELECTRICITY_PARTICLE.get(), q, Vec3.ZERO, 14854911, 1.2F, 14);
                        }
                    }
                }
            }
            case PLANETARY_POLARITY -> {
                if (charge || !(ticks >= 120.0)) {
                    double fallx = Math.clamp((ticks - 60.0) / 60.0, 0.0, 1.0);
                    double height = charge ? 15.0 : 42.0 - 35.0 * fallx * fallx;
                    Vec3 moon = p.add(0.0, height, 0.0);

                    for (int ixxxxxx = 0; ixxxxxx < 20; ixxxxxx++) {
                        double a = ixxxxxx * (Math.PI * 2) / 20.0 + clock * 0.18;
                        Vec3 start = p.add(at(a, radius, 1 + ixxxxxx % 3));
                        b.cave(ixxxxxx % 2 == 0 ? "azure_magnetic_flow" : "scarlet_magnetic_flow", start, moon.add(at(a + 1.0, 4.0, 0.0)));
                    }

                    for (int ixxxxxx = 0; ixxxxxx < 6; ixxxxxx++) {
                        double a = ixxxxxx * (Math.PI * 2) / 6.0 + clock;
                        Vec3 q = moon.add(at(a, 7.0, Math.sin(a * 2.0) * 4.0));
                        b.cave(ixxxxxx % 2 == 0 ? "azure_magnetic_orbit" : "scarlet_magnetic_orbit", q, moon);
                    }

                    for (int ixxxxxx = 0; ixxxxxx < 80; ixxxxxx++) {
                        double a = ixxxxxx * 2.39996 + clock;
                        Vec3 q = moon.add(at(a, 6.5, ixxxxxx % 11 - 5));
                        b.dot(ParticleTypes.ELECTRIC_SPARK, q, q.subtract(moon).normalize().scale(0.07), 16);
                    }

                    if ((int)age % 8 == 0) {
                        b.cave("magnet_lightning", moon, Vec3.ZERO);
                    }
                }
            }
            case CRIMSON_APOTHEOSIS -> {
                for (int ixxxxxxx = 0; ixxxxxxx < 100; ixxxxxxx++) {
                    double a = random.nextDouble() * (Math.PI * 2);
                    double r = Math.sqrt(random.nextDouble()) * radius;
                    double y = 2.0 + random.nextDouble() * 14.0 * scale;
                    Vec3 q = p.add(at(a, r, y));
                    Vec3 v = at(a + (Math.PI / 2), 0.06, -0.035);
                    b.tint(ParticleTypes.CHERRY_LEAVES, q, v, ixxxxxxx % 3 == 0 ? 16755130 : 15348061, 0.8F + ixxxxxxx % 4 * 0.13F, 70);
                    if (ixxxxxxx % 5 == 0) {
                        b.dot(ParticleRegistry.BLOOD_PARTICLE.get(), q, at(a + Math.PI, 0.08, 0.02), 24);
                    }
                }

                for (int ixxxxxxxx = 0; ixxxxxxxx < 38; ixxxxxxxx++) {
                    double a = ixxxxxxxx * 2.39996 + clock;
                    double r = radius * (1.0 - ixxxxxxxx % 19 / 24.0);
                    Vec3 q = p.add(at(a, r, 0.4 + ixxxxxxxx % 7 * 0.4));
                    b.dot(ParticleRegistry.SIPHON_PARTICLE.get(), q, p.add(0.0, 2.0, 0.0).subtract(q).normalize().scale(0.12), 24);
                }
            }
            case HEAVENS_COVENANT -> {
                for (int side : new int[]{-1, 1}) {
                    for (int feather = 0; feather < 7; feather++) {
                        Vec3 root = p.add(side * 0.6 * scale, 5.0 * scale, 0.0);
                        Vec3 tip = p.add(side * (4.0 + feather * 0.65) * scale, (10.0 - feather * 0.7) * scale, -feather * 0.25 * scale);

                        for (int ixxxxxxxx = 0; ixxxxxxxx < 15; ixxxxxxxx++) {
                            Vec3 q = root.lerp(tip, ixxxxxxxx / 14.0);
                            b.dot(
                                (ParticleOptions)(ixxxxxxxx % 4 == 0 ? ParticleRegistry.CLEANSE_PARTICLE.get() : ParticleTypes.END_ROD),
                                q,
                                new Vec3(0.0, 0.018, 0.0),
                                20
                            );
                        }
                    }
                }

                for (int beam = 0; beam < 4; beam++) {
                    for (int ixxxxxxxx = 0; ixxxxxxxx < 16; ixxxxxxxx++) {
                        double a = beam * Math.PI / 2.0;
                        Vec3 q = p.add(at(a, 5.0 * scale, ixxxxxxxx * 0.7 * scale));
                        b.tint(ParticleRegistry.FALLING_SPARKLE_PARTICLE.get(), q, new Vec3(0.0, -0.03, 0.0), 16772531, 0.55F, 20);
                    }
                }

                b.circle(p, 5.0 * scale, 10.0 * scale, 42, -clock * 0.12, 0);
            }
            case ARCANE_CREATION -> {
                Vec3 heart = p.add(0.0, 6.0 * scale, 0.0);

                for (int orbit = 0; orbit < 3; orbit++) {
                    for (int ixxxxxxxx = 0; ixxxxxxxx < 40; ixxxxxxxx++) {
                        double a = ixxxxxxxx * (Math.PI * 2) / 40.0 + clock * (orbit % 2 == 0 ? 1 : -1);
                        double r = (3.0 + orbit * 0.6) * scale;
                        Vec3 q = heart.add(Math.cos(a) * r, Math.sin(a) * (orbit == 1 ? 2 : 1) * scale, Math.sin(a) * r * (orbit == 2 ? 0.3 : 1.0));
                        b.glint(q, at(a + 0.7, 0.02, 0.006), ixxxxxxxx + orbit, 18);
                    }
                }

                for (int star = 0; star < 6; star++) {
                    double a = star * Math.PI / 3.0 + clock * 0.12;
                    Vec3 satellite = p.add(at(a, radius, 4.0 * scale));

                    for (int arm = 0; arm < 4; arm++) {
                        double angle = arm * Math.PI / 2.0;
                        Vec3 tip = satellite.add(Math.cos(angle) * scale, Math.sin(angle) * scale, 0.0);
                        b.stroke(satellite, tip, 7, arm);
                    }

                    if (!charge) {
                        b.stroke(satellite, heart, 8, star);
                    }
                }
            }
            default -> {}
        }
    }

    static void line(ClientLevel l, Spell s, Vec3 p, Vec3 end) {
        GodParticleChoreography.Brush b = new GodParticleChoreography.Brush(l, s, s == Spell.DRAGON_PRIMORDIAL_INFERNO ? 950 : 190);
        Vec3 direction = end.subtract(p).normalize();
        if (s != Spell.THUNDER_OF_THE_HEAVENS) {
            if (s != Spell.WARDENS_JUDGEMENT) {
                if (s == Spell.DRAGON_PRIMORDIAL_INFERNO) {
                    Vec3 side = direction.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
                    if (side.lengthSqr() < 0.01) {
                        side = new Vec3(1.0, 0.0, 0.0);
                    }

                    Vec3 up = side.cross(direction);

                    for (int i = 0; i < 680; i++) {
                        double t = l.random.nextDouble();
                        double r = Math.sqrt(l.random.nextDouble()) * (2.0 + t * 12.0);
                        double a = l.random.nextDouble() * (Math.PI * 2);
                        Vec3 q = p.lerp(end, t).add(side.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
                        if (i % 6 == 0) {
                            b.mod("block_factorys_bosses", "blazing_flame", q, direction.scale(0.6));
                        } else {
                            b.dot(
                                i % 4 == 0 ? ParticleRegistry.FIERY_SMOKE_PARTICLE.get() : ParticleRegistry.DRAGON_FIRE_PARTICLE.get(),
                                q,
                                direction.scale(0.55),
                                26
                            );
                        }
                    }
                } else {
                    for (int ix = 0; ix < 90; ix++) {
                        double t = ix / 89.0;
                        Vec3 q = p.lerp(end, t);
                        b.glint(q, direction.scale(0.025), ix, 14);
                        if (ix % 3 == 0) {
                            b.dot(nativeType(s), q, at(ix * 0.8, 0.035, 0.01), 18);
                        }
                    }
                }
            } else {
                for (int ixx = 0; ixx < 10; ixx++) {
                    b.dot(ParticleTypes.SONIC_BOOM, p.add(0.0, ixx * 1.7, 0.0), new Vec3(0.0, -0.5, 0.0), 18);
                }
            }
        }
    }

    private GodParticleChoreography() {
    }

    private static final class Brush {
        final ClientLevel level;
        final Spell spell;
        int left;

        Brush(ClientLevel l, Spell s, int cap) {
            this.level = l;
            this.spell = s;
            this.left = cap;
        }

        void dot(ParticleOptions type, Vec3 p, Vec3 velocity, int life) {
            if (this.left-- > 0) {
                NativeSpellEffects.point(this.level, type, p, velocity, life, false);
            }
        }

        void tint(ParticleOptions type, Vec3 p, Vec3 velocity, int rgb, float scale, int life) {
            if (this.left-- > 0) {
                if (type == ParticleRegistry.FALLING_SPARKLE_PARTICLE.get()) {
                    scale *= 1.8F;
                }

                NativeSpellEffects.tinted(this.level, type, p, velocity, life, rgb, scale);
            }
        }

        void mod(String namespace, String name, Vec3 p, Vec3 parameters) {
            if (this.left-- > 0) {
                ParticleType<?> type = BuiltInRegistries.PARTICLE_TYPE.get(ResourceLocation.fromNamespaceAndPath(namespace, name));
                if (type instanceof SimpleParticleType simple) {
                    NativeSpellEffects.nativeParticle(simple, p, parameters, false);
                }
            }
        }

        void cave(String name, Vec3 p, Vec3 parameters) {
            this.mod("alexscaves", name, p, parameters);
        }

        void candy(Vec3 p, Vec3 v, int i) {
            String[] names = new String[]{"jelly_bean", "gumball_pile", "peppermint_powder", "sharpened_candy_cane"};
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("alexscaves", names[Math.floorMod(i, 4)]));
            if (item != Items.AIR) {
                this.dot(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(item)), p, v, 32);
            }
        }

        void glint(Vec3 p, Vec3 velocity, int i, int life) {
            if (i % 4 == 0) {
                this.dot(GodParticleChoreography.nativeType(this.spell), p, velocity, life);
            } else {
                this.tint(
                    GodParticleChoreography.ironType(this.spell),
                    p,
                    velocity,
                    i % 7 == 0 ? 15922687 : GodParticleChoreography.color(this.spell),
                    i % 7 == 0 ? 0.45F : 0.7F,
                    life
                );
            }
        }

        void stroke(Vec3 a, Vec3 b, int steps, int phase) {
            for (int i = 0; i < steps; i++) {
                this.glint(a.lerp(b, (double)i / Math.max(1, steps - 1)), b.subtract(a).normalize().scale(0.012), i + phase, 16);
            }
        }

        void circle(Vec3 c, double radius, double y, int count, double spin, int phase) {
            for (int i = 0; i < count; i++) {
                double a = i * (Math.PI * 2) / count + spin;
                this.glint(c.add(GodParticleChoreography.at(a, radius, y)), GodParticleChoreography.at(a, 0.015, 0.005), i + phase, 18);
            }
        }
    }

    private record Stamp(Spell spell, int x, int y, int z, boolean finalHit) {
    }

    private record Wake(Spell spell, Vec3 center, double radius, long born, boolean finalHit) {
    }
}
