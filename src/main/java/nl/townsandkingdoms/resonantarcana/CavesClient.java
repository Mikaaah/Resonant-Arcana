package nl.townsandkingdoms.resonantarcana;

import com.github.alexmodguy.alexscaves.server.entity.item.DinosaurSpiritEntity;
import com.github.alexmodguy.alexscaves.server.entity.item.SpinningPeppermintEntity;
import com.github.alexmodguy.alexscaves.server.entity.item.SugarStaffHexEntity;
import com.github.alexmodguy.alexscaves.server.entity.item.WaveEntity;
import com.github.alexmodguy.alexscaves.server.entity.item.DinosaurSpiritEntity.DinosaurType;
import com.github.alexmodguy.alexscaves.server.entity.living.ForsakenEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.HullbreakerEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.LuxtructosaurusEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.TremorzillaEntity;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.redspace.ironsspellbooks.render.SpellRenderingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class CavesClient {
    static void register(IEventBus bus) {
        bus.addListener(CavesClient::renderers);
    }

    private static void renderers(RegisterRenderers event) {
        event.registerEntityRenderer(CaveVisual.TYPE.get(), CavesClient.Renderer::new);
    }

    private static ResourceLocation asset(String path) {
        return ResourceLocation.fromNamespaceAndPath("alexscaves", path);
    }

    private static Entity proxy(CaveVisual marker) {
        int model = marker.model();
        if (model >= 0 && model <= 17 && model != 15 && model != 16 && model != 18) {
            String name = model == 17 ? "dinosaur_spirit" : CaveVisual.MODELS[model];
            ResourceLocation id = asset(name);
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
                return null;
            } else {
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);

                Entity entity = (Entity)(switch (name) {
                    case "dinosaur_spirit" -> new CavesClient.Spirit(type, marker.level(), model == 17);
                    case "spinning_peppermint" -> new CavesClient.Peppermint(type, marker.level());
                    case "sugar_staff_hex" -> new CavesClient.Hex(type, marker.level());
                    default -> type.create(marker.level());
                });
                if (entity instanceof DinosaurSpiritEntity spirit) {
                    Entity owner = marker.level().getEntity(marker.owner());
                    if (owner != null) {
                        spirit.setPlayerUUID(owner.getUUID());
                    }
                }

                if (entity instanceof IAnimatedEntity animated) {
                    if (entity instanceof ForsakenEntity) {
                        animated.setAnimation(model == 5 ? ForsakenEntity.ANIMATION_SONIC_BLAST : ForsakenEntity.ANIMATION_SONIC_ATTACK);
                    } else if (entity instanceof LuxtructosaurusEntity) {
                        animated.setAnimation(LuxtructosaurusEntity.ANIMATION_SPEW_FLAMES);
                    } else if (entity instanceof TremorzillaEntity) {
                        animated.setAnimation(TremorzillaEntity.ANIMATION_PREPARE_BREATH);
                    } else if (entity instanceof HullbreakerEntity) {
                        animated.setAnimation(HullbreakerEntity.ANIMATION_BITE);
                    }
                }

                return entity;
            }
        } else {
            return null;
        }
    }

    private CavesClient() {
    }

    private static final class Hex extends SugarStaffHexEntity {
        Hex(EntityType<?> type, Level level) {
            super(type, level);
        }

        public float getDespawnTime(float partial) {
            return 40.0F;
        }
    }

    private static final class Peppermint extends SpinningPeppermintEntity {
        Peppermint(EntityType<?> type, Level level) {
            super(type, level);
        }

        public float getDespawnTime(float partial) {
            return 40.0F;
        }
    }

    private static final class Renderer extends EntityRenderer<CaveVisual> {
        Renderer(Context context) {
            super(context);
            this.shadowRadius = 0.0F;
        }

        public boolean shouldRender(CaveVisual marker, Frustum frustum, double x, double y, double z) {
            if (marker.model() != 15 && marker.model() != 16 && marker.model() != 18) {
                return frustum.isVisible(
                    marker.getBoundingBox()
                        .inflate(
                            marker.model() == 13
                                ? 24.0
                                : (marker.model() != 1 && marker.model() != 17 ? (marker.model() != 3 && marker.model() != 2 ? 4.0 : 12.0) : 20.0)
                        )
                );
            } else {
                Entity owner = marker.level().getEntity(marker.owner());
                if (owner == null) {
                    return false;
                } else {
                    Vec3 start = owner.getEyePosition();
                    Vec3 end = start.add(owner.getLookAngle().scale(marker.model() == 16 ? 48.0 : 64.0));
                    return frustum.isVisible(new AABB(start, end).inflate(4.0));
                }
            }
        }

        public ResourceLocation getTextureLocation(CaveVisual marker) {
            return CavesClient.asset("textures/entity/tremorzilla/tremorzilla_beam_inner.png");
        }

        public void render(CaveVisual marker, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            if (marker.model() == 19) {
                ItemStack candy = BuiltInRegistries.ITEM.get(CavesClient.asset("large_peppermint")).getDefaultInstance();
                pose.pushPose();
                pose.scale(marker.scale(), marker.scale(), marker.scale());
                pose.mulPose(Axis.YP.rotationDegrees((marker.tickCount + partial) * 3.0F));
                pose.mulPose(Axis.XP.rotationDegrees(70.0F));
                Minecraft.getInstance()
                    .getItemRenderer()
                    .renderStatic(candy, ItemDisplayContext.FIXED, 15728880, OverlayTexture.NO_OVERLAY, pose, buffers, marker.level(), marker.getId());
                pose.popPose();
            } else {
                if (marker.model() != 15 && marker.model() != 16 && marker.model() != 18) {
                    if (marker.renderProxy == null) {
                        marker.renderProxy = CavesClient.proxy(marker);
                    }

                    Entity entity = marker.renderProxy;
                    if (entity != null) {
                        entity.setPos(marker.position());
                        entity.xo = marker.xo;
                        entity.yo = marker.yo;
                        entity.zo = marker.zo;
                        entity.setYRot(marker.getYRot());
                        entity.yRotO = marker.yRotO;
                        entity.tickCount = marker.tickCount;
                        if (entity instanceof LivingEntity living) {
                            living.yBodyRot = living.yBodyRotO = marker.getYRot();
                            living.yHeadRot = living.yHeadRotO = marker.getYRot();
                        }

                        if (entity instanceof WaveEntity wave) {
                            wave.setWaveScale(1.0F);
                            wave.setLifespan(100);
                            wave.activeWaveTicks = marker.tickCount;
                        }

                        if (entity instanceof IAnimatedEntity animated && animated.getAnimation() != null) {
                            int duration = animated.getAnimation().getDuration();
                            animated.setAnimationTick(duration <= 1 ? 0 : marker.tickCount % (duration - 1) + 1);
                        }

                        pose.pushPose();
                        pose.scale(marker.scale(), marker.scale(), marker.scale());
                        EntityRenderer renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
                        renderer.render(entity, yaw, partial, pose, buffers, light);
                        pose.popPose();
                    }
                } else {
                    this.beam(marker, partial, pose, buffers);
                }
            }
        }

        private void beam(CaveVisual marker, float partial, PoseStack pose, MultiBufferSource buffers) {
            Entity caster = marker.level().getEntity(marker.owner());
            if (caster != null && caster.isAlive()) {
                Vec3 eye = BeamRitual.body(caster, partial);
                Vec3 dir = caster.getViewVector(partial).normalize();
                Vec3 start = marker.level().clip(new ClipContext(eye, eye.add(dir.scale(0.18)), Block.COLLIDER, Fluid.NONE, caster)).getLocation();
                double range = marker.model() == 16 ? Spell.TREMORZILLA_BREATH.range : 64.0;
                Vec3 end = marker.level().clip(new ClipContext(start, start.add(dir.scale(range)), Block.COLLIDER, Fluid.NONE, caster)).getLocation();
                if (marker.model() == 18) {
                    end = GodSpells.tremorEnd(caster, start);
                    start = BeamRenderer.presentationStart(caster, start, end);
                } else {
                    start = BeamRenderer.presentationStart(caster, start, end);
                }

                float localScale = BeamRenderer.firstPerson(caster) ? 0.3F : 1.0F;
                float length = (float)start.distanceTo(end);
                float near = BeamRenderer.near(caster, start, end);
                if (!(length <= Math.max(0.05F, near))) {
                    Vec3 offset = start.subtract(marker.getPosition(partial));
                    pose.pushPose();
                    pose.translate(offset.x, offset.y, offset.z);
                    pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 0.0F, 1.0F), end.subtract(start).normalize().toVector3f()));
                    if (marker.model() != 16 && marker.model() != 18) {
                        float scroll = -(marker.tickCount + partial) * 0.06F;
                        VertexConsumer core = buffers.getBuffer(
                            RenderType.entityTranslucentCull(CavesClient.asset("textures/entity/raygun/raygun_blue_ray.png"))
                        );
                        BeamRenderer.square(pose, core, 0.65F * localScale, near, length, 255, 255, 255, 255, scroll, 0.2F);
                        VertexConsumer halo = buffers.getBuffer(RenderType.entityTranslucentCull(SpellRenderingHelper.BEACON));
                        BeamRenderer.square(pose, halo, 2.8F * localScale, near, length, 100, 170, 255, 120, scroll * 0.6F, 0.14285715F);
                        pose.popPose();
                    } else {
                        TremorBeamRenderer.render(marker, partial, length, near, localScale, pose, buffers);
                        if (marker.lastBeamFrame != marker.level().getGameTime()) {
                            marker.lastBeamFrame = marker.level().getGameTime();
                            CavesClientEffects.tremor(
                                (ClientLevel)marker.level(), BeamRenderer.particleStart(caster, start, end), end, marker.variant(), marker.model() == 18
                            );
                        }

                        pose.popPose();
                    }
                }
            }
        }
    }

    private static final class Spirit extends DinosaurSpiritEntity {
        Spirit(EntityType<?> type, Level level, boolean large) {
            super(type, level);
            this.setDinosaurType(large ? DinosaurType.TREMORSAURUS : DinosaurType.SUBTERRANODON);
        }

        public float getFadeIn(float partial) {
            return Math.clamp((this.tickCount + partial) / 5.0F, 0.0F, 1.0F);
        }

        public float getAbilityProgress(float partial) {
            return 0.75F;
        }
    }
}
