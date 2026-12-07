package nl.townsandkingdoms.resonantarcana;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Original elemental geometry, using the existing particle budgets and per-spell visibility scope. */
final class BurstClientEffects {
    private BurstClientEffects() {}
    static void visual(WandNetwork.Visual message) {
        if (!message.valid()) return;
        Spell spell = Spell.values()[message.spell()];
        FirstPersonEffects.forSpell(spell, () -> render(message, spell));
    }
    private static void render(WandNetwork.Visual message, Spell spell) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;
        Vec3 point = new Vec3(message.x(), message.y(), message.z());
        Vec3 end = new Vec3(message.endX(), message.endY(), message.endZ());
        if (mc.player.position().distanceToSqr(point.lerp(end, .5)) > 96 * 96) return;
        SpellVisuals.Stage stage = SpellVisuals.Stage.values()[message.stage()];
        double size = message.size(), time = level.getGameTime() * .15;
        if (spell == Spell.PLANET_BEFALL) {
            switch (stage) {
                case CHARGE, RITUAL_TARGET -> planetSeal(level, point, size, time);
                case FLIGHT -> planetFlight(level, point, end, time);
                case IMPACT -> planetImpact(level, point, size);
                case AREA -> planetShockwave(level, point, size);
                default -> {}
            }
            return;
        }
        int color = switch(spell) {
            case PRESERVER_OF_FORTUNE -> 0xc3f3ff;
            case MUSOU_SHINSETSU -> 0xba89ff;
            case WINDS_GRAND_ODE -> 0x64e5bd;
            default -> 0x8ad8ff;
        };
        if (stage == SpellVisuals.Stage.CHARGE || stage == SpellVisuals.Stage.RITUAL_TARGET) {
            ring(level, point, size, color, true);
            if (stage == SpellVisuals.Stage.CHARGE) {
                for (int i = 0; i < 32; i++) {
                    double a = i * Math.PI / 16 + time;
                    dust(level, point.add(Math.cos(a) * 1.6, .3 + (i % 8) * .2, Math.sin(a) * 1.6), color, 1);
                }
            }
            return;
        }
        if (spell == Spell.PRESERVER_OF_FORTUNE && stage == SpellVisuals.Stage.LINK) {
            // A floating fortune seal: diamond frame, central stroke and two crossbars.
            line(level, point.add(-.3, .4, 0), point.add(0, .8, 0), color);
            line(level, point.add(0, .8, 0), point.add(.3, .4, 0), color);
            line(level, point.add(.3, .4, 0), point, color);
            line(level, point, point.add(-.3, .4, 0), color);
            line(level, point.add(0, .15, 0), point.add(0, .65, 0), 0xffe6af);
            line(level, point.add(-.12, .3, 0), point.add(.12, .3, 0), 0xffe6af);
            line(level, point.add(-.12, .5, 0), point.add(.12, .5, 0), 0xffe6af);
            return;
        }
        if (stage == SpellVisuals.Stage.STRIKE) {
            line(level, point, end, color);
            if (spell == Spell.MUSOU_SHINSETSU) {
                line(level, point.add(0, .25, 0), end.add(0, -.25, 0), 0xf2daff);
                for (int i = 0; i < 16; i++) {
                    Vec3 p = point.lerp(end, i / 15.0);
                    NativeSpellEffects.point(level, ParticleTypes.ELECTRIC_SPARK, p,
                        new Vec3(0, .03, 0), 10, false);
                }
            }
        }
        if (stage == SpellVisuals.Stage.IMPACT) {
            ring(level, point, size, color, false);
            for (int i = 0; i < 72; i++) {
                double a = i * 2.399963, r = 1 + (i % 12) * size / 12;
                Vec3 p = point.add(Math.cos(a) * r, .2 + i % 5 * .3, Math.sin(a) * r);
                Vec3 outward = new Vec3(Math.cos(a), .35 + i % 3 * .15, Math.sin(a));
                moving(level, particle(color, 1.6f), p, outward.scale(.08 + i % 4 * .025), 24);
                if (spell == Spell.PRESERVER_OF_FORTUNE || spell == Spell.CELESTIAL_SHOWER)
                    NativeSpellEffects.point(level, ParticleTypes.SNOWFLAKE, p, new Vec3(0, -.03, 0), 25, false);
            }
            if (spell == Spell.PRESERVER_OF_FORTUNE) {
                ring(level, point.add(0, .5, 0), size * .6, 0xffdf9b, false);
            }
            if (spell == Spell.CELESTIAL_SHOWER) {
                for (int i = 0; i < 28; i++) {
                    double angle = i * 2.399963;
                    moving(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()),
                        point.add(Math.cos(angle), .6, Math.sin(angle)),
                        new Vec3(Math.cos(angle) * .28, .15 + i % 4 * .06, Math.sin(angle) * .28), 26);
                }
            }
        }
        if (spell == Spell.WINDS_GRAND_ODE && stage == SpellVisuals.Stage.AREA) {
            for (int i = 0; i < 100; i++) {
                double y = i * .055, a = i * .34 + time, r = 1.2 + y * .55;
                dust(level, point.add(Math.cos(a) * r, y, Math.sin(a) * r), color, 1.2f);
            }
            ring(level, point, size, color, true);
        }
        if (spell == Spell.CELESTIAL_SHOWER && stage == SpellVisuals.Stage.AREA) {
            ring(level, point, size, color, true);
            for (int i = 0; i < 48; i++) {
                double a = i * 2.399963 + time, y = 1 - 2 * (i + .5) / 48, r = Math.sqrt(1 - y * y) * 1.7;
                Vec3 p = end.add(Math.cos(a) * r, y * 1.7, Math.sin(a) * r);
                dust(level, p, color, 1);
            }
        }
    }

    private static void planetSeal(ClientLevel level, Vec3 center, double radius, double time) {
        ring(level, center, radius, 0xeaaa35, true);
        ring(level, center, radius * .64, 0xffd777, true);
        for (int layer = 0; layer < 2; layer++) {
            for (int edge = 0; edge < 4; edge++) {
                double angle = edge * Math.PI / 2 + layer * Math.PI / 4 + time * .045;
                double nextAngle = angle + Math.PI / 2;
                Vec3 from = center.add(Math.cos(angle) * radius * .8, .18, Math.sin(angle) * radius * .8);
                Vec3 to = center.add(Math.cos(nextAngle) * radius * .8, .18, Math.sin(nextAngle) * radius * .8);
                for (int point = 0; point < 12; point++) {
                    dust(level, from.lerp(to, point / 12.0), 0xffce65, 1.2f);
                }
            }
        }
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8 + time * .12;
            Vec3 edge = center.add(Math.cos(angle) * radius, .2, Math.sin(angle) * radius);
            moving(level, ParticleTypes.SMALL_FLAME, edge, new Vec3(0, .025, 0), 16);
        }
    }

    private static void planetFlight(ClientLevel level, Vec3 head, Vec3 end, double time) {
        Vec3 axis = end.subtract(head).normalize();
        if (axis.lengthSqr() < .01) return;
        Vec3 side = axis.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < .01) {
            side = new Vec3(1, 0, 0);
        }
        side = side.normalize();
        Vec3 up = axis.cross(side).normalize();
        var amber = new DustColorTransitionOptions(new Vector3f(1, .68f, .18f),
            new Vector3f(.36f, .12f, .025f), 2.5f);
        for (int i = 0; i < 128; i++) {
            double fraction = i / 127.0;
            double angle = i * 2.399963 + time;
            double radius = (2.7 - fraction * 2.35) * (.7 + i % 3 * .15);
            Vec3 radial = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            Vec3 point = head.add(axis.scale(1 + fraction * 13)).add(radial.scale(radius));
            moving(level, amber, point, axis.scale(.1).add(radial.scale(.035)), 14 + i % 9);
            if (i % 4 == 0) {
                moving(level, ParticleTypes.FLAME, point, axis.scale(.12).add(radial.scale(.015)), 12);
            }
        }
        for (int i = 0; i < 36; i++) {
            double angle = i * Math.PI / 18;
            Vec3 radial = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            Vec3 point = head.add(radial.scale(3.1));
            moving(level, particle(0xffd16b, 2f), point, radial.scale(.04), 12);
            if (i % 3 == 0) {
                moving(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GILDED_BLACKSTONE.defaultBlockState()),
                    point, axis.scale(.2).add(radial.scale(.08)), 18);
            }
        }
    }

    private static void planetImpact(ClientLevel level, Vec3 center, double radius) {
        planetShockwave(level, center, Math.max(1.5, radius * .3));
        for (int ray = 0; ray < 12; ray++) {
            double angle = ray * Math.PI / 6;
            for (int step = 1; step <= 8; step++) {
                double distance = radius * step / 8;
                double bend = Math.sin(step * 2.1 + ray) * .3;
                Vec3 point = center.add(Math.cos(angle) * distance + Math.sin(angle) * bend, .15,
                    Math.sin(angle) * distance - Math.cos(angle) * bend);
                moving(level, particle(step % 2 == 0 ? 0xffdf87 : 0xd78921, 2f),
                    point, new Vec3(0, .012, 0), 24 + step);
            }
        }
        for (int i = 0; i < 128; i++) {
            double angle = i * 2.399963;
            double spread = .5 + i % 9 * .2;
            Vec3 direction = new Vec3(Math.cos(angle), .25 + i % 7 * .11, Math.sin(angle));
            Vec3 point = center.add(Math.cos(angle) * spread, .5, Math.sin(angle) * spread);
            moving(level, particle(i % 3 == 0 ? 0xffde89 : 0xe79c29, 2.8f),
                point, direction.scale(.2 + i % 5 * .045), 20 + i % 15);
            if (i % 3 == 0) {
                moving(level, ParticleTypes.FLAME, point, direction.scale(.22), 18);
            }
            if (i % 4 == 0) {
                moving(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHISELED_DEEPSLATE.defaultBlockState()),
                    point, direction.scale(.3), 28);
            }
        }
        for (int i = 0; i < 48; i++) {
            double angle = i * Math.PI / 24;
            Vec3 outward = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            moving(level, particle(0xffc259, 3f), center.add(outward.scale(2)).add(0, 1.2, 0),
                outward.scale(.08).add(0, .16 + i % 3 * .025, 0), 22);
        }
    }

    private static void planetShockwave(ClientLevel level, Vec3 center, double radius) {
        for (int band = 0; band < 2; band++) {
            double distance = radius * (band == 0 ? 1 : .78);
            for (int i = 0; i < 64; i++) {
                double angle = i * Math.PI / 32;
                Vec3 outward = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                moving(level, particle(band == 0 ? 0xffd379 : 0xc78325, band == 0 ? 2.3f : 1.7f),
                    center.add(outward.scale(distance)).add(0, .18 + band * .22, 0), outward.scale(.12), 12);
                if (band == 0 && i % 4 == 0) {
                    moving(level, ParticleTypes.CRIT, center.add(outward.scale(distance)).add(0, .35, 0),
                        outward.scale(.3).add(0, .05, 0), 14);
                }
            }
        }
    }

    private static void moving(ClientLevel level, ParticleOptions type, Vec3 point, Vec3 velocity, int lifetime) {
        NativeSpellEffects.point(level, type, point, velocity, lifetime, false);
    }

    private static void ring(ClientLevel level, Vec3 center, double radius, int color, boolean boundary) {
        var dust = particle(color, 1);
        for (int i = 0; i < 64; i++) {
            double a = i * Math.PI / 32;
            NativeSpellEffects.point(level, dust, center.add(Math.cos(a) * radius, .12, Math.sin(a) * radius), Vec3.ZERO, 18, boundary);
        }
    }
    private static void line(ClientLevel level, Vec3 from, Vec3 to, int color) {
        for (int i = 0; i <= 48; i++) dust(level, from.lerp(to, i / 48.0), color, 1.1f);
    }
    private static DustParticleOptions particle(int color, float size) {
        return new DustParticleOptions(new Vector3f((color >> 16 & 255) / 255f,
            (color >> 8 & 255) / 255f, (color & 255) / 255f), size);
    }
    private static void dust(ClientLevel level, Vec3 point, int color, float size) {
        NativeSpellEffects.point(level, particle(color, size), point, Vec3.ZERO, 16, false);
    }
}
