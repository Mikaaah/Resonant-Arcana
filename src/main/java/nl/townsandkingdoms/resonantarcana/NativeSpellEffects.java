package nl.townsandkingdoms.resonantarcana;

import io.redspace.ironsspellbooks.registries.ParticleRegistry;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

final class NativeSpellEffects {
    private static final ArrayList<NativeSpellEffects.Ripple> RIPPLES = new ArrayList<>();
    private static ClientLevel world;
    private static int detail;
    private static int outline;
    private static final ParticleOptions MOSS = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState());
    private static final ParticleOptions[][] DUST = new ParticleOptions[Spell.Theme.values().length][2];

    private NativeSpellEffects() {
    }

    static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != world) {
            RIPPLES.clear();
            world = level;
        }

        if (level != null && ArcanaConfig.CLIENT.isLoaded()) {
            detail = (int)Math.min(20000.0, ArcanaConfig.CLIENT_NATIVE_BUDGET.get().intValue() * ArcanaConfig.CINEMATIC_DENSITY.get());
            outline = detail / 3;
            if (!Minecraft.getInstance().isPaused()) {
                for (int i = RIPPLES.size() - 1; i >= 0; i--) {
                    NativeSpellEffects.Ripple r = RIPPLES.get(i);
                    if (r.level() == level && r.age() < 12) {
                        FirstPersonEffects.forSpell(r.spell(), () -> ring(level, r.spell(), r.center(), r.radius() * (r.age() + 1) / 12.0, true, 0.0, 1.0));
                        RIPPLES.set(i, new NativeSpellEffects.Ripple(level, r.spell(), r.center(), r.radius(), r.age() + 1));
                    } else {
                        RIPPLES.remove(i);
                    }
                }
            }
        } else {
            RIPPLES.clear();
            detail = 0;
            outline = 0;
        }
    }

    static void visual(WandNetwork.Visual msg) {
        if (msg.valid()) {
            FirstPersonEffects.forSpell(Spell.values()[msg.spell()], () -> renderVisual(msg));
        }
    }

    private static void renderVisual(WandNetwork.Visual msg) {
        if (msg.valid() && (detail > 0 || outline > 0)) {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            if (level != null && mc.player != null) {
                Vec3 p = new Vec3(msg.x(), msg.y(), msg.z());
                Vec3 end = new Vec3(msg.endX(), msg.endY(), msg.endZ());
                if (!(mc.player.position().distanceToSqr(p.lerp(end, 0.5)) > 9216.0)) {
                    Spell spell = Spell.values()[msg.spell()];
                    SpellVisuals.Stage stage = SpellVisuals.Stage.values()[msg.stage()];
                    double size = msg.size();
                    double time = level.getGameTime() * 0.14;
                    SpellSpectacle.visual(level, spell, stage, p, end, size);
                    int count = (int)Math.clamp(48.0 - Math.sqrt(mc.player.distanceToSqr(p)) * 0.4, 16.0, 48.0);
                    if (spell == Spell.RHO_AIAS) {
                        RhoAiasEffects.visual(level, stage, p, end, size);
                    } else if (ExpansionSpells.handles(spell)) {
                        ExpansionEffects.visual(level, spell, stage, p, end, size);
                    } else if (spell == Spell.ANGEL_SCREAM) {
                        AngelScreamEffects.visual(level, stage, p, end, size);
                    } else if (spell == Spell.SERAPH_ASCENDANT && stage == SpellVisuals.Stage.AREA) {
                        seraph(level, p, end, time);
                    } else if (spell == Spell.ORBITAL_RAY) {
                        OrbitalEffects.visual(level, stage, p, end, size);
                    } else if (GodSpells.handles(spell)) {
                        GodEffects.visual(level, spell, stage, p, end, size);
                    } else if (HelvarEffects.handles(spell)) {
                        HelvarEffects.visual(level, spell, stage, p, end, size);
                    } else if (CavesCompat.optional(spell)) {
                        if (CavesCompat.available()) {
                            CavesClientEffects.visual(level, spell, stage, p, end, size);
                        }
                    } else if (spell == Spell.VOID_DOMAIN) {
                        VoidDomainEffects.visual(level, stage, p, end, size);
                    } else if (spell == Spell.VOID_EXILE) {
                        VoidExileEffects.visual(level, stage, p, end, size);
                    } else if (spell == Spell.I_AM_ATOMIC) {
                        AtomicEffects.visual(level, stage, p, end, size);
                    } else if (spell == Spell.DOOM_BEAM || spell == Spell.ARCANE_DEVASTATOR) {
                        DoomBeamEffects.visual(level, spell, stage, p, end, size);
                    } else if (!CataclysmEffects.visual(level, spell, stage, p, end, size)) {
                        switch (stage) {
                            case RITUAL_TARGET:
                                ring(level, spell, p, size * 0.7, true, time * 0.1, 1.0);
                            case RITUAL_END:
                            default:
                                break;
                            case AREA:
                                area(level, spell, p, end, size, time, count);
                                break;
                            case LINK:
                            case STRIKE:
                                beam(level, spell, p, end, size, time, count);
                                break;
                            case FLIGHT:
                                flight(level, spell, p, end, size, time, count);
                                break;
                            case CAST:
                            case CHARGE:
                                charge(level, spell, p, end, size, time, count);
                                break;
                            case HIT:
                            case IMPACT:
                            case TRAIL_BURST:
                                impact(level, spell, p, size, stage == SpellVisuals.Stage.IMPACT, count);
                        }
                    }
                }
            }
        }
    }

    private static void seraph(ClientLevel level, Vec3 p, Vec3 end, double time) {
        Vec3 forward = end.subtract(p).multiply(1.0, 0.0, 1.0).normalize();
        if (forward.lengthSqr() < 0.01) {
            forward = new Vec3(0.0, 0.0, 1.0);
        }

        Vec3 side = new Vec3(-forward.z, 0.0, forward.x);
        Vec3 shoulder = p.subtract(forward.scale(0.45)).add(0.0, 1.35, 0.0);

        for (int sign : new int[]{-1, 1}) {
            for (int feather = 0; feather < 10; feather++) {
                double f = feather / 9.0;
                double spread = 0.8 + f * 2.3;
                double height = 1.7 - f * 0.9;
                Vec3 tip = shoulder.add(side.scale(sign * spread)).add(forward.scale(-0.35 - f * 0.25 + Math.sin(time) * 0.15)).add(0.0, height, 0.0);
                Vec3 base = shoulder.add(side.scale(sign * (0.15 + f * 0.35))).add(0.0, 0.4 - f * 0.4, 0.0);

                for (int i = 0; i < 9; i++) {
                    point(
                        level,
                        (ParticleOptions)(i % 4 == 0 ? ParticleTypes.END_ROD : new DustParticleOptions(new Vector3f(1.0F, 0.9F, 0.58F), 0.8F)),
                        base.lerp(tip, i / 8.0),
                        Vec3.ZERO,
                        11,
                        false
                    );
                }
            }
        }
    }

    private static void area(ClientLevel level, Spell s, Vec3 p, Vec3 end, double radius, double time, int count) {
        SpellVisuals.Shape shape = SpellVisuals.shape(s, SpellVisuals.Stage.AREA);
        switch (shape) {
            case SLASH:
                Vec3 dir = end.subtract(p).multiply(1.0, 0.0, 1.0).normalize();
                if (dir.lengthSqr() < 0.01) {
                    dir = new Vec3(0.0, 0.0, 1.0);
                }

                Vec3 side = new Vec3(-dir.z, 0.0, dir.x);

                for (int i = 0; i < count * 2; i++) {
                    double a = (-Math.PI / 3) + (Math.PI * 2.0 / 3.0) * i / (count * 2 - 1);
                    Vec3 q = p.add(dir.scale(Math.cos(a) * radius)).add(side.scale(Math.sin(a) * radius));
                    point(level, primary(s), q, new Vec3(0.0, 0.015, 0.0), 12, false);
                    if (i % 3 == 0) {
                        point(level, accent(s), q.add(0.0, 0.12, 0.0), dir.scale(0.03), 10, false);
                    }
                }
                break;
            case CAGE:
            case CURSE:
                for (int arm = 0; arm < 3; arm++) {
                    for (int i = 0; i < count / 2; i++) {
                        double a = time + arm * Math.PI * 2.0 / 3.0 + i * 0.15;
                        double y = i * 2.5 / (count / 2);
                        Vec3 q = p.add(Math.cos(a) * 0.85, y - 0.7, Math.sin(a) * 0.85);
                        point(level, i % 4 == 0 ? accent(s) : primary(s), q, Vec3.ZERO, 12, false);
                    }
                }

                ring(level, s, p.add(0.0, -0.65, 0.0), Math.min(radius, 1.2), false, time, 1.0);
                break;
            case ORBIT:
            case CHARGE:
                flight(level, s, p, end, Math.min(radius, 1.0), time, count);
                break;
            case PULSE:
                ring(level, s, p, radius, true, time, 1.0);
                if (s == Spell.WARSCREAM && RIPPLES.size() < 32) {
                    RIPPLES.add(new NativeSpellEffects.Ripple(level, s, p, radius, 0));
                }
                break;
            case RAIN:
                ring(level, s, p, radius, true, time, 1.0);

                for (int i = 0; i < count; i++) {
                    double a = i * 2.39996 + time;
                    double r = radius * Math.sqrt((i + 0.5) / count);
                    Vec3 q = p.add(Math.cos(a) * r, 3.2 + i % 4 * 0.22, Math.sin(a) * r);
                    point(level, (ParticleOptions)(i % 3 == 0 ? ParticleTypes.CLOUD : accent(s)), q, new Vec3(0.0, -0.025, 0.0), 16, false);
                    point(level, primary(s), q.add(0.0, -0.6, 0.0), new Vec3(0.0, -0.32, 0.0), 14, false);
                }
                break;
            case FLAME:
                for (int i = 0; i < count; i++) {
                    double a = i * 2.39996 + time;
                    double r = radius * 0.6 * Math.sqrt((i + 0.5) / count);
                    point(level, i % 3 == 0 ? accent(s) : primary(s), p.add(Math.cos(a) * r, i % 6 * 0.2, Math.sin(a) * r), new Vec3(0.0, 0.07, 0.0), 14, false);
                }
                break;
            default:
                ring(level, s, p, radius, true, time, 1.0);
                boolean inward = shape == SpellVisuals.Shape.VORTEX || shape == SpellVisuals.Shape.HORIZON_WELL || shape == SpellVisuals.Shape.DOOM_WELL;

                for (int i = 0; i < count; i++) {
                    double t = (i + 0.5) / count;
                    double a = i * 2.39996 + time;
                    double r = radius * (inward ? 1.0 - t * 0.8 : Math.sqrt(t) * 0.8);
                    double height = inward ? t * 2.1 : (s.kind == Spell.Kind.TOTEM ? t * 1.8 : 0.15 + Math.sin(a * 3.0) * 0.08);
                    Vec3 radial = new Vec3(Math.cos(a) * r, 0.0, Math.sin(a) * r);
                    Vec3 v = inward ? radial.normalize().scale(-0.075).add(0.0, 0.012, 0.0) : new Vec3(-Math.sin(a) * 0.025, 0.02, Math.cos(a) * 0.025);
                    point(level, i % 3 == 0 ? accent(s) : primary(s), p.add(radial).add(0.0, height, 0.0), v, 14, false);
                }

                if (s == Spell.LAST_STAND || s == Spell.CONSECRATION || s == Spell.SANCTUARY) {
                    for (int arm = 0; arm < 4; arm++) {
                        for (int i = 1; i <= 6; i++) {
                            double a = arm * Math.PI / 2.0;
                            point(
                                level,
                                ParticleTypes.END_ROD,
                                p.add(Math.cos(a) * radius * i / 7.0, 0.12, Math.sin(a) * radius * i / 7.0),
                                new Vec3(0.0, 0.02, 0.0),
                                15,
                                false
                            );
                        }
                    }
                }

                if (s == Spell.ABSOLUTE_ZERO) {
                    for (int arm = 0; arm < 6; arm++) {
                        for (int i = 1; i <= 5; i++) {
                            double a = arm * Math.PI / 3.0;
                            Vec3 q = p.add(Math.cos(a) * radius * i / 6.0, 0.1, Math.sin(a) * radius * i / 6.0);
                            point(level, ParticleTypes.SNOWFLAKE, q, Vec3.ZERO, 16, false);
                        }
                    }
                }

                if (s == Spell.WISP_LANTERN) {
                    for (int arm = 0; arm < 3; arm++) {
                        for (int i = 0; i < 8; i++) {
                            double a = time + arm * Math.PI * 2.0 / 3.0 + i * 0.3;
                            point(
                                level,
                                ParticleTypes.SOUL_FIRE_FLAME,
                                p.add(Math.cos(a) * 1.1, 0.7 + i * 0.14, Math.sin(a) * 1.1),
                                new Vec3(0.0, 0.018, 0.0),
                                16,
                                false
                            );
                        }
                    }
                }
        }
    }

    private static void ring(ClientLevel level, Spell s, Vec3 p, double radius, boolean ground, double angle, double scale) {
        int n = (int)Math.clamp(radius * 15.0, 32.0, 128.0);
        if (!RIPPLES.isEmpty()) {
            n = Math.min(n, Math.max(16, ArcanaConfig.CLIENT_NATIVE_BUDGET.get() / 3 / (RIPPLES.size() + 2)));
        }

        ParticleOptions dust = dust(s, 0.9F);

        for (int i = 0; i < n; i++) {
            double a = angle + i * Math.PI * 2.0 / n;
            Vec3 q = p.add(Math.cos(a) * radius, 0.0, Math.sin(a) * radius);
            if (ground) {
                q = surface(level, q, p.y);
            }

            point(level, i % 5 == 0 ? accent(s) : dust, q, Vec3.ZERO, ground ? 11 : 9, true);
        }
    }

    private static Vec3 surface(ClientLevel level, Vec3 q, double centerY) {
        BlockPos pos = BlockPos.containing(q.x, centerY + 0.5, q.z);
        if (!level.hasChunkAt(pos)) {
            return q.add(0.0, 0.08, 0.0);
        } else {
            for (int i = 0; i < 7; pos = pos.below()) {
                BlockState state = level.getBlockState(pos);
                VoxelShape shape = state.getCollisionShape(level, pos);
                if (!shape.isEmpty()) {
                    double top = pos.getY() + shape.max(Axis.Y);
                    if (top <= centerY + 0.75) {
                        return new Vec3(q.x, top + 0.06, q.z);
                    }
                }

                i++;
            }

            return q.add(0.0, 0.08, 0.0);
        }
    }

    private static void beam(ClientLevel level, Spell s, Vec3 p, Vec3 end, double size, double time, int count) {
        if (s != Spell.ARCANE_DEVASTATOR) {
            Vec3 dir = end.subtract(p).normalize();
            if (!(dir.lengthSqr() < 0.001)) {
                Vec3 side = side(dir);
                Vec3 up = side.cross(dir).normalize();
                int n = (int)Math.clamp(p.distanceTo(end) * 7.0, 20.0, 160.0);
                boolean lightning = s.theme == Spell.Theme.THUNDER;

                for (int i = 0; i < n; i++) {
                    double t = (i + 0.5) / n;
                    double a = time + t * 18.0;
                    double r = lightning ? Math.sin(i * 1.7 + time) * 0.25 : Math.min(0.5, size * 0.16);
                    Vec3 q = p.lerp(end, t).add(side.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
                    point(level, primary(s), q, dir.scale(0.02), 10, false);
                    if (i % 3 == 0) {
                        point(level, accent(s), p.lerp(end, t), dir.scale(0.04), 9, false);
                    }

                    if (i % 6 == 0) {
                        tinted(level, ParticleRegistry.WISP_PARTICLE.get(), q, dir.scale(0.045), 10, s.theme.color, 0.55F);
                    }
                }
            }
        } else {
            Vec3 d = end.subtract(p).normalize();
            Vec3 x = side(d);
            Vec3 y = x.cross(d).normalize();

            for (int i = 0; i < 140; i++) {
                double tx = i / 139.0;
                double ax = time + tx * 22.0;
                Vec3 center = p.lerp(end, tx);
                point(level, new DustParticleOptions(new Vector3f(0.85F, 0.55F, 1.0F), 1.7F), center, Vec3.ZERO, 9, false);

                for (int arm = 0; arm < 3; arm++) {
                    double angle = ax + arm * Math.PI * 2.0 / 3.0;
                    Vec3 qx = center.add(x.scale(Math.cos(angle) * 1.7)).add(y.scale(Math.sin(angle) * 1.7));
                    point(level, (ParticleOptions)(arm == 0 ? ParticleTypes.END_ROD : SpellParticles.particle(Spell.Theme.MAGIC)), qx, d.scale(0.03), 9, false);
                }
            }
        }
    }

    private static void flight(ClientLevel level, Spell s, Vec3 p, Vec3 end, double size, double time, int count) {
        Vec3 dir = end.subtract(p).normalize();
        if (dir.lengthSqr() < 0.01) {
            dir = new Vec3(0.0, 0.0, 1.0);
        }

        Vec3 side = side(dir);
        Vec3 up = side.cross(dir).normalize();
        double radius = Math.min(2.0, size * 0.55);
        if (s != Spell.FROST_NEEDLE && s != Spell.LUMINOUS_DART && s.kind != Spell.Kind.FAN) {
            boolean wave = s.kind == Spell.Kind.WAVE || s.kind == Spell.Kind.FROSTFRONT;

            for (int i = 0; i < count; i++) {
                double t = (i + 0.5) / count;
                double a = time + t * Math.PI * 2.0;

                double ridge = switch (s.theme) {
                    case BLOOD -> i % 3 == 0 ? 0.55 : 0.08;
                    case FIRE -> 0.25 + Math.sin(a * 3.0) * 0.35;
                    case POISON -> 0.1 + Math.sin(a * 2.0) * 0.08;
                    case THUNDER -> i % 2 == 0 ? 0.45 : -0.15;
                    case SOUL -> Math.sin(t * Math.PI * 4.0 + time) * 0.4;
                    case DARK -> 0.2 + Math.sin(t * Math.PI) * 0.9;
                    default -> Math.sin(t * Math.PI) * 0.7;
                };
                Vec3 q = wave
                    ? p.add(side.scale((t * 2.0 - 1.0) * size)).add(0.0, ridge, 0.0)
                    : p.add(side.scale(Math.cos(a) * radius)).add(up.scale(Math.sin(a) * radius));
                point(level, i % 4 == 0 ? accent(s) : primary(s), q, dir.scale(0.035), 10, false);
                if (i % 2 == 0) {
                    point(level, dust(s, 1.1F), p.subtract(dir.scale(t * 1.9)), dir.scale(-0.02), 12, false);
                }
            }

            if (s == Spell.PRISMATIC_RUIN) {
                for (int arm = 0; arm < 2; arm++) {
                    for (int i = 0; i < 20; i++) {
                        double a = time + i * Math.PI / 10.0 + arm * Math.PI;
                        SimpleParticleType particle = arm == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.WITCH;
                        point(level, particle, p.add(side.scale(Math.cos(a) * 1.4)).add(up.scale(Math.sin(a) * 1.4)), dir.scale(-0.02), 13, false);
                    }
                }
            }

            if (s == Spell.ICE_SERPENT) {
                for (int i = 0; i < 8; i++) {
                    Vec3 q = p.subtract(dir.scale(i * 0.22)).add(side.scale(Math.sin(time - i * 0.5) * 0.3));
                    point(level, ParticleTypes.SNOWFLAKE, q, Vec3.ZERO, 13, false);
                }
            }
        } else {
            for (int i = 0; i < 16; i++) {
                Vec3 q = p.subtract(dir.scale(i * 0.075));
                point(level, i % 4 == 0 ? accent(s) : primary(s), q, dir.scale(0.025), 8, false);
                if (i % 4 == 0) {
                    point(level, dust(s, 1.1F), q.add(side.scale(Math.sin(time + i) * 0.08)), Vec3.ZERO, 9, false);
                }
            }
        }
    }

    private static void charge(ClientLevel level, Spell s, Vec3 p, Vec3 end, double size, double time, int count) {
        Vec3 dir = end.subtract(p).normalize();
        if (dir.lengthSqr() < 0.01) {
            dir = new Vec3(0.0, 0.0, 1.0);
        }

        Vec3 side = side(dir);
        Vec3 up = side.cross(dir).normalize();
        double r = Math.clamp(size * 0.5, 0.3, 1.8);
        count = Math.clamp((long)((int)(size * 14.0)), 8, 24);

        for (int i = 0; i < count; i++) {
            double t = (i + 0.5) / count;
            double a = time + t * Math.PI * 4.0;
            Vec3 off = side.scale(Math.cos(a) * r * (1.0 - t * 0.6)).add(up.scale(Math.sin(a) * r * (1.0 - t * 0.6))).subtract(dir.scale(t * 0.7));
            point(level, i % 3 == 0 ? accent(s) : primary(s), p.add(off), off.scale(-0.04), 12, false);
            if (i % 4 == 0) {
                Vec3 opposite = side.scale(-Math.cos(a) * r * 0.8).add(up.scale(-Math.sin(a) * r * 0.8)).add(dir.scale(0.15));
                tinted(level, ParticleRegistry.WISP_PARTICLE.get(), p.add(opposite), opposite.scale(-0.05), 10, s.theme.color, 0.45F);
            }
        }
    }

    private static void impact(ClientLevel level, Spell s, Vec3 p, double size, boolean major, int count) {
        if (s.category() == SpellCategory.MOBILITY && !major) {
            size = Math.min(size, 0.8);
        }

        int n = major ? count * 3 : count / 2;

        for (int i = 0; i < n; i++) {
            double y = 1.0 - 2.0 * (i + 0.5) / n;
            double r = Math.sqrt(1.0 - y * y);
            double a = i * 2.399963;
            Vec3 v = new Vec3(Math.cos(a) * r, y * 0.65, Math.sin(a) * r).scale((major ? 0.13 : 0.06) * Math.min(size, 4.0));
            point(level, i % 3 == 0 ? accent(s) : primary(s), p.add(v.scale(0.5)), v, 18 + i % 9, false);
        }

        if (major && RIPPLES.size() < 32) {
            RIPPLES.add(new NativeSpellEffects.Ripple(level, s, p, Math.min(12.0, size), 0));
        }
    }

    private static Vec3 side(Vec3 dir) {
        Vec3 v = dir.cross(new Vec3(0.0, 1.0, 0.0));
        return v.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : v.normalize();
    }

    private static ParticleOptions dust(Spell s, float scale) {
        return DUST[s.theme.ordinal()][scale <= 1.0F ? 0 : 1];
    }

    private static ParticleOptions primary(Spell s) {
        return (ParticleOptions)(switch (s) {
            case WARSCREAM -> ParticleTypes.POOF;
            case WISP_LANTERN, SOUL_CANNON -> ParticleTypes.SOUL_FIRE_FLAME;
            case DREAD_EFFIGY, NIGHT_BLOOM -> ParticleTypes.WITCH;
            case SPORE_TOTEM, VIPER_FANGS -> ParticleTypes.SPORE_BLOSSOM_AIR;
            case THORN_LASH, BRAMBLE_RING -> MOSS;
            case CORROSIVE_RAIN -> SpellParticles.particle(Spell.Theme.POISON);
            case HAILSTORM, ICE_SERPENT, CRYSTAL_BARRAGE -> ParticleTypes.SNOWFLAKE;
            default -> SpellParticles.particle(s.theme);
        });
    }

    private static ParticleOptions accent(Spell s) {
        return switch (s) {
            case WARSCREAM -> ParticleTypes.CRIT;
            case WISP_LANTERN, SOUL_CANNON -> ParticleTypes.SCULK_CHARGE_POP;
            case DREAD_EFFIGY, SHADOW_CAGE, SOUL_PRISON -> ParticleTypes.SMOKE;
            case NIGHT_BLOOM, VEIL_OF_NIGHT, UMBRAL_STEP -> ParticleTypes.WITCH;
            case SPORE_TOTEM, TOXIC_MOLT -> ParticleTypes.HAPPY_VILLAGER;
            default -> {
                switch (s.theme) {
                    case BLOOD:
                        yield ParticleTypes.CRIMSON_SPORE;
                    case FIRE:
                        yield ParticleTypes.SMALL_FLAME;
                    case POISON:
                        yield ParticleTypes.SPORE_BLOSSOM_AIR;
                    case THUNDER:
                        yield ParticleTypes.ELECTRIC_SPARK;
                    case SOUL:
                        yield ParticleTypes.SCULK_SOUL;
                    case DARK:
                        yield ParticleTypes.REVERSE_PORTAL;
                    case HOLY:
                        yield ParticleTypes.HAPPY_VILLAGER;
                    case ICE:
                        yield ParticleTypes.SNOWFLAKE;
                    case GRAVITY:
                        yield ParticleTypes.PORTAL;
                    case MAGIC:
                        yield ParticleTypes.ENCHANT;
                    default:
                        throw new MatchException(null, null);
                }
            }
            case THORN_LASH, BRAMBLE_RING -> ParticleTypes.SPORE_BLOSSOM_AIR;
            case HAILSTORM, GLACIAL_RUPTURE, ABSOLUTE_ZERO -> ParticleTypes.SNOWFLAKE;
            case LAST_STAND, CONSECRATION, SANCTUARY, ABSOLUTION, RENEWAL_HYMN -> ParticleTypes.END_ROD;
            case PHANTOM_FORMATION, ORBITAL_BLADES, RIFT_DRAW, SPELLBREAKER -> ParticleTypes.ENCHANT;
            case DRAGON_BREATH, PHOENIX_RUSH, ASHEN_REBIRTH -> ParticleTypes.FLAME;
            case SONIC_SCREAM, FUNERAL_BELL, SHRIEKING_PULSE -> ParticleTypes.SCULK_SOUL;
        };
    }

    private static boolean cameraClear(Vec3 p) {
        return FirstPersonEffects.cameraClear(p);
    }

    static void tinted(ClientLevel level, ParticleOptions particle, Vec3 p, Vec3 v, int life, int rgb, float scale) {
        if (cameraClear(p) && detail-- > 0) {
            Particle result = FirstPersonEffects.create(particle, p, v);
            if (result != null) {
                result.setColor((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);
                result.setLifetime(life);
                result.scale(scale);
            }
        }
    }

    static Particle nativeParticle(ParticleOptions particle, Vec3 p, Vec3 parameters, boolean boundary) {
        if (!cameraClear(p)) {
            return null;
        } else {
            if (boundary) {
                if (outline-- <= 0) {
                    return null;
                }
            } else if (detail-- <= 0) {
                return null;
            }

            return FirstPersonEffects.create(particle, p, parameters);
        }
    }

    static void point(ClientLevel level, ParticleOptions particle, Vec3 p, Vec3 v, int life, boolean boundary) {
        if (cameraClear(p)) {
            if (boundary) {
                if (outline-- <= 0) {
                    return;
                }
            } else if (detail-- <= 0) {
                return;
            }

            Particle result = FirstPersonEffects.create(particle, p, v);
            if (result != null) {
                result.setLifetime(life);
            }
        }
    }

    static {
        for (Spell.Theme theme : Spell.Theme.values()) {
            for (int i = 0; i < 2; i++) {
                int c = theme.color;
                DUST[theme.ordinal()][i] = new DustParticleOptions(
                    new Vector3f((c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F), i == 0 ? 0.9F : 1.1F
                );
            }
        }
    }

    private record Ripple(ClientLevel level, Spell spell, Vec3 center, double radius, int age) {
    }
}
