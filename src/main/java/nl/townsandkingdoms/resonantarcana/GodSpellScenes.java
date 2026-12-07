package nl.townsandkingdoms.resonantarcana;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = "resonant_arcana", value = Dist.CLIENT)
final class GodSpellScenes {
    private static final Map<GodSpellScenes.Key, GodSpellScenes.Scene> SCENES = new LinkedHashMap<>();
    private static ClientLevel world;
    private static final Vec3 X = v(1.0, 0.0, 0.0);
    private static final Vec3 Y = v(0.0, 1.0, 0.0);
    private static final Vec3 Z = v(0.0, 0.0, 1.0);

    private static GodSpellScenes.Key key(Spell s, Vec3 p, boolean charge) {
        return new GodSpellScenes.Key(s, (int)Math.round(p.x / 2.0), (int)Math.round(p.y / 2.0), (int)Math.round(p.z / 2.0), charge);
    }

    static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (world != level) {
            SCENES.clear();
            world = level;
        }

        if (level != null && !Minecraft.getInstance().isPaused()) {
            SCENES.values().removeIf(s -> level.getGameTime() - s.seen > (s.ending ? 16 : 14));
            if (level.getGameTime() % 2L == 0L) {
                for (GodSpellScenes.Scene scene : SCENES.values()) {
                    double age = level.getGameTime() - scene.born;
                    FirstPersonEffects.forSpell(
                        scene.spell, () -> GodParticleChoreography.sustain(level, scene.spell, scene.center, scene.progress, scene.size, scene.charge, age)
                    );
                }
            }
        }
    }

    static boolean visual(ClientLevel l, Spell s, SpellVisuals.Stage stage, Vec3 p, Vec3 end, double size) {
        if (l != world) {
            SCENES.clear();
            world = l;
        }

        if (stage == SpellVisuals.Stage.RITUAL_END) {
            SCENES.values().removeIf(f -> f.spell == s && f.center.distanceToSqr(p) < 64.0);
            return true;
        } else if (stage != SpellVisuals.Stage.CHARGE && stage != SpellVisuals.Stage.AREA && stage != SpellVisuals.Stage.IMPACT) {
            return false;
        } else {
            boolean charge = stage == SpellVisuals.Stage.CHARGE;
            if (stage == SpellVisuals.Stage.IMPACT) {
                for (GodSpellScenes.Scene f : SCENES.values()) {
                    if (f.spell == s && !f.charge && f.center.distanceToSqr(p) < 64.0) {
                        f.ending = true;
                        f.seen = l.getGameTime();
                    }
                }

                return false;
            } else {
                GodSpellScenes.Key k = key(s, p, charge);
                GodSpellScenes.Scene scene = SCENES.get(k);
                if (scene == null) {
                    if (SCENES.size() >= 24) {
                        return true;
                    }

                    scene = new GodSpellScenes.Scene(s, p, charge, l.getGameTime());
                    SCENES.put(k, scene);
                }

                scene.center = p;
                scene.size = size;
                scene.seen = l.getGameTime();
                scene.ending = false;
                scene.progress = charge ? Math.clamp((size - 5.0) / 3.0, 0.0, 1.0) : Math.clamp(end.y - p.y, 0.0, 1.0);
                return true;
            }
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() == Stage.AFTER_PARTICLES) {
            Minecraft mc = Minecraft.getInstance();
            if (world != null && mc.level == world && !SCENES.isEmpty()) {
                BufferSource buffer = mc.renderBuffers().bufferSource();
                RenderType type = RenderType.debugStructureQuads();
                PoseStack pose = new PoseStack();
                double now = (float)world.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
                Vec3 camera = event.getCamera().getPosition();

                for (GodSpellScenes.Scene s : SCENES.values()) {
                    if (!(camera.distanceToSqr(s.center) > 16384.0)) {
                        double age = now - s.born;
                        double fade = Math.clamp((14.0 - (now - s.seen)) / 5.0, 0.0, 1.0);
                        double unfold = ease(age / 14.0);
                        if (s.ending) {
                            fade = Math.clamp(1.0 - (now - s.seen) / 16.0, 0.0, 1.0);
                        }

                        double scale = (s.charge ? 0.38 + s.progress * 0.32 : 1.0) * unfold;
                        pose.pushPose();
                        pose.translate(s.center.x - camera.x, s.center.y - camera.y, s.center.z - camera.z);
                        GodWorldModels.render(s.spell, s.progress, s.charge, age, scale, fade, pose, buffer);
                        GodSpellScenes.Mesh m = new GodSpellScenes.Mesh(
                            buffer.getBuffer(type),
                            pose.last().pose(),
                            camera.subtract(s.center),
                            fade * (s.spell == Spell.SOUL_ASCENDANCY ? 0.16 : 0.42),
                            scale
                        );
                        draw(m, s.spell, now * 0.035, s.progress, s.charge, age);
                        pose.popPose();
                    }
                }

                buffer.endBatch(type);
            }
        }
    }

    private static double ease(double t) {
        t = Math.clamp(t, 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private static Vec3 v(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    private static Vec3 polar(double a, double r, double y) {
        return v(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    private static int shade(int rgb, double factor) {
        return (int)Math.min(255.0, (rgb >> 16 & 0xFF) * factor) << 16
            | (int)Math.min(255.0, (rgb >> 8 & 0xFF) * factor) << 8
            | (int)Math.min(255.0, (rgb & 0xFF) * factor);
    }

    private static void draw(GodSpellScenes.Mesh m, Spell spell, double time, double progress, boolean charge, double age) {
        double pulse = 0.5 + 0.5 * Math.sin(time * 3.0);
        double rise = charge ? progress : 1.0;
        Vec3 heart = v(0.0, 6.0, 0.0);
        switch (spell) {
            case ARCANE_CREATION:
                for (int orbit = 0; orbit < 3; orbit++) {
                    double a = time * (orbit % 2 == 0 ? 1 : -1) + orbit * 2.1;
                    Vec3 u = v(Math.cos(a), 0.3, Math.sin(a)).normalize();
                    Vec3 w = u.cross(Y).normalize();
                    m.ring(heart, u, w, 3.8 + orbit * 0.5, 0.045, orbit == 1 ? 15777279 : 9985279, 210);
                }

                m.crystal(heart, 1.7, 3.0, 11623935, 110, time * 0.3);

                for (int i = 0; i < 6; i++) {
                    Vec3 c = heart.add(polar(i * Math.PI / 3.0 + time * 0.2, 8.0, Math.sin(time + i) * 1.3));
                    m.crystal(c, 0.75, 1.5, 14269695, 115, -time);
                    m.line(c, heart, 0.025, 11772159, 135);
                    m.ring(c, X, Z, 1.5, 0.025, 15916543, 160);
                }
                break;
            case EVENTIDE_HORIZON:
                if (charge) {
                    Vec3 c = Vec3.ZERO;
                    double radius = 0.6 + progress * 0.45;
                    m.ring(c, X, Y, radius, 0.035, 11103476, 200);
                    m.ring(c, X, Z, radius * 1.25, 0.025, 13740287, 170);
                    m.ring(c, Y, Z, radius * 0.85, 0.025, 7616437, 190);
                } else {
                    Vec3 u = v(1.0, 0.1, 0.0);
                    Vec3 w = v(0.0, 0.35, 1.0);
                    m.disc(heart, X, Y, 3.6, 524822, 210);
                    m.ring(heart, X, Y, 3.7, 0.11, 14257151, 230);

                    for (int i = 0; i < 4; i++) {
                        m.arc(heart, u, w, 5.0 + i * 0.7, 0.06, i % 2 == 0 ? 9652714 : 14723839, 180, time + i, Math.PI * 3.0 / 2.0);
                    }

                    for (int i = 0; i < 12; i++) {
                        double a = i * 2.39996 + time * 0.15;
                        double r = 5.0 + i % 4 * 1.7;
                        Vec3 q = heart.add(polar(a, r, Math.sin(i + time) * 3.0));
                        m.crystal(q, 0.3, 0.65, 12221951, 100, a);
                        m.line(q, heart, 0.018, 10701794, 70);
                    }
                }
                break;
            case HEAVENS_COVENANT:
                for (int arch = 0; arch < 6; arch++) {
                    double a = arch * Math.PI / 3.0;
                    Vec3 radial = polar(a, 1.0, 0.0);
                    Vec3 c = radial.scale(7.0).add(0.0, 6.0, 0.0);
                    m.arc(c, radial, Y, 5.0, 0.075, 16771498, 210, 0.0, Math.PI);
                    m.line(c.add(radial.scale(5.0)), c.add(radial.scale(5.0)).add(0.0, -6.0, 0.0), 0.06, 16766845, 160);
                }

                for (int sign : new int[]{-1, 1}) {
                    for (int wing = 0; wing < 7; wing++) {
                        m.petal(
                            v(sign * 0.8, 7.0, 0.0),
                            X,
                            Y,
                            Z,
                            sign == 1 ? 0.15 + wing * 0.13 : 2.991592653589793 - wing * 0.13,
                            8.0 - wing * 0.5,
                            0.55,
                            1.0,
                            16771509
                        );
                    }
                }

                m.ring(v(0.0, 13.0, 0.0), X, Z, 3.6, 0.12, 16773577, 240);
                m.line(v(0.0, 8.0, 0.0), v(0.0, 15.0, 0.0), 0.07, 16777215, 235);
                m.line(v(-2.0, 12.0, 0.0), v(2.0, 12.0, 0.0), 0.07, 16777215, 235);
                break;
            case SOUL_ASCENDANCY:
                for (int ribbon = 0; ribbon < 4; ribbon++) {
                    Vec3 previous = polar(ribbon * Math.PI / 2.0, 5.0, 0.2);

                    for (int i = 1; i <= 32; i++) {
                        double t = i / 32.0;
                        double a = ribbon * Math.PI / 2.0 + time * 0.4 + t * 5.0;
                        Vec3 q = polar(a, 5.0 * (1.0 - t * 0.65), t * 11.0);
                        m.line(previous, q, 0.035, 8057053, 140);
                        previous = q;
                    }
                }
                break;
            case HELVAR_FINAL_EDICT:
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4.0;
                    Vec3 floor = polar(a, 10.0, 0.1);
                    m.line(Vec3.ZERO, floor, 0.12, 5795839, 180);
                    m.line(floor, floor.add(0.0, 4 + i % 2 * 2, 0.0), 0.08, 11635199, 180);
                    m.petal(v(0.0, 0.15, 0.0), X, Z, Y, a, 11.0, 0.5, 0.5, 5323428);
                }

                m.ring(v(0.0, 11.0, 0.0), X, Z, 5.0, 0.14, 11983103, 170);

                for (int i = 0; i < 8; i++) {
                    Vec3 c = polar(i * Math.PI / 4.0, 5.0, 11.0);
                    m.crystal(c, 0.2, 1.4, 9922815, 150, i);
                }
        }
    }

    private GodSpellScenes() {
    }

    private record Key(Spell spell, int x, int y, int z, boolean charge) {
    }

    private static final class Mesh {
        final VertexConsumer out;
        final Matrix4f matrix;
        final Vec3 eye;
        final double fade;
        final double scale;

        Mesh(VertexConsumer out, Matrix4f matrix, Vec3 eye, double fade, double scale) {
            this.out = out;
            this.matrix = matrix;
            this.eye = eye;
            this.fade = fade;
            this.scale = scale;
        }

        void vertex(Vec3 p, int rgb, int alpha) {
            this.out
                .addVertex(this.matrix, (float)(p.x * this.scale), (float)(p.y * this.scale), (float)(p.z * this.scale))
                .setColor(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, (int)Math.clamp(alpha * this.fade, 0.0, 255.0));
        }

        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb, int alpha) {
            this.vertex(a, rgb, alpha);
            this.vertex(b, rgb, alpha);
            this.vertex(c, rgb, alpha);
            this.vertex(d, rgb, alpha);
        }

        void tri(Vec3 a, Vec3 b, Vec3 c, int rgb, int alpha) {
            this.quad(a, b, c, a, rgb, alpha);
        }

        void line(Vec3 a, Vec3 b, double width, int rgb, int alpha) {
            Vec3 axis = b.subtract(a);
            Vec3 side = axis.cross(this.eye.scale(1.0 / Math.max(0.01, this.scale)).subtract(a.lerp(b, 0.5))).normalize().scale(width);
            if (side.lengthSqr() < 1.0E-8) {
                side = GodSpellScenes.X.scale(width);
            }

            if (alpha >= 130 && width <= 0.2) {
                Vec3 glow = side.scale(3.2);
                this.quad(a.add(glow), b.add(glow), b.subtract(glow), a.subtract(glow), rgb, alpha / 7);
                glow = side.scale(1.8);
                this.quad(a.add(glow), b.add(glow), b.subtract(glow), a.subtract(glow), rgb, alpha / 4);
            }

            this.quad(a.add(side), b.add(side), b.subtract(side), a.subtract(side), rgb, alpha);
        }

        void arc(Vec3 c, Vec3 u, Vec3 w, double radius, double width, int rgb, int alpha, double start, double sweep) {
            int n = 64;
            Vec3 prev = c.add(u.scale(Math.cos(start) * radius)).add(w.scale(Math.sin(start) * radius));

            for (int i = 1; i <= n; i++) {
                double a = start + sweep * i / n;
                Vec3 next = c.add(u.scale(Math.cos(a) * radius)).add(w.scale(Math.sin(a) * radius));
                this.line(prev, next, width, rgb, alpha);
                prev = next;
            }
        }

        void ring(Vec3 c, Vec3 u, Vec3 w, double radius, double width, int rgb, int alpha) {
            this.arc(c, u, w, radius, width, rgb, alpha, 0.0, Math.PI * 2);
        }

        void disc(Vec3 c, Vec3 u, Vec3 w, double radius, int rgb, int alpha) {
            for (int i = 0; i < 64; i++) {
                double a = i * Math.PI / 32.0;
                double b = (i + 1) * Math.PI / 32.0;
                this.tri(
                    c,
                    c.add(u.scale(Math.cos(a) * radius)).add(w.scale(Math.sin(a) * radius)),
                    c.add(u.scale(Math.cos(b) * radius)).add(w.scale(Math.sin(b) * radius)),
                    rgb,
                    alpha
                );
            }
        }

        void crystal(Vec3 c, double r, double h, int rgb, int alpha, double turn) {
            Vec3 top = c.add(0.0, h, 0.0);
            Vec3 bottom = c.add(0.0, -h * 0.55, 0.0);

            for (int i = 0; i < 6; i++) {
                Vec3 a = c.add(GodSpellScenes.polar(turn + i * Math.PI / 3.0, r, 0.0));
                Vec3 b = c.add(GodSpellScenes.polar(turn + (i + 1) * Math.PI / 3.0, r, 0.0));
                this.tri(top, a, b, i % 2 == 0 ? rgb : GodSpellScenes.shade(rgb, 0.65), alpha);
                this.tri(bottom, b, a, GodSpellScenes.shade(rgb, 0.48), alpha);
                this.line(top, a, 0.018, GodSpellScenes.shade(rgb, 1.3), 190);
            }
        }

        void petal(Vec3 c, Vec3 u, Vec3 w, Vec3 normal, double angle, double length, double width, double bend, int rgb) {
            Vec3 dir = u.scale(Math.cos(angle)).add(w.scale(Math.sin(angle)));
            Vec3 side = u.scale(-Math.sin(angle)).add(w.scale(Math.cos(angle)));
            Vec3 previousL = c;
            Vec3 previousR = c;

            for (int i = 1; i <= 16; i++) {
                double t = i / 16.0;
                double bulge = Math.pow(Math.sin(t * Math.PI), 0.8) * width;
                Vec3 heart = c.add(dir.scale(t * length)).add(normal.scale(Math.sin(t * Math.PI) * bend));
                Vec3 a = heart.add(side.scale(bulge));
                Vec3 b = heart.subtract(side.scale(bulge));
                this.quad(previousL, a, b, previousR, GodSpellScenes.shade(rgb, 0.7 + t * 0.35), 112);
                this.line(previousL, a, 0.024, GodSpellScenes.shade(rgb, 1.3), 180);
                this.line(previousR, b, 0.024, GodSpellScenes.shade(rgb, 1.3), 180);
                if (i % 4 == 0) {
                    this.line(a, b, 0.014, GodSpellScenes.shade(rgb, 1.2), 90);
                }

                previousL = a;
                previousR = b;
            }

            this.line(c, c.add(dir.scale(length)), 0.024, GodSpellScenes.shade(rgb, 1.4), 180);
        }

        void bolt(Vec3 from, Vec3 to, int seed, int rgb) {
            Random random = new Random(seed);
            Vec3 previous = from;

            for (int i = 1; i <= 9; i++) {
                double t = i / 9.0;
                Vec3 next = from.lerp(to, t)
                    .add(
                        i == 9 ? 0.0 : (random.nextDouble() - 0.5) * 1.2,
                        i == 9 ? 0.0 : (random.nextDouble() - 0.5) * 0.7,
                        i == 9 ? 0.0 : (random.nextDouble() - 0.5) * 1.2
                    );
                this.line(previous, next, 0.12, rgb, 40);
                this.line(previous, next, 0.035, 15657215, 230);
                previous = next;
            }
        }
    }

    private static final class Scene {
        final Spell spell;
        final boolean charge;
        final long born;
        Vec3 center;
        double progress;
        double size;
        long seen;
        boolean ending;

        Scene(Spell spell, Vec3 p, boolean charge, long now) {
            this.spell = spell;
            this.center = p;
            this.charge = charge;
            this.born = this.seen = now;
        }
    }
}
