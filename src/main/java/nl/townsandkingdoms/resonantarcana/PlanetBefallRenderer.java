package nl.townsandkingdoms.resonantarcana;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

@EventBusSubscriber(modid = "resonant_arcana", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
final class PlanetBefallRenderer extends DisplayRenderer.BlockDisplayRenderer {
    private static final int FULL_BRIGHT = 0xf000f0;

    PlanetBefallRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SpellCentrepieces.PROP.get(), PlanetBefallRenderer::new);
    }

    @Override
    public void renderInner(Display.BlockDisplay display, Display.BlockDisplay.BlockRenderState state,
                            PoseStack pose, MultiBufferSource buffers, int light, float progress) {
        if (!state.blockState().is(PlanetBefallModel.block())) {
            super.renderInner(display, state, pose, buffers, light, progress);
            return;
        }

        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state.blockState());
        List<BakedQuad> quads = model.getQuads(state.blockState(), null, RandomSource.create(42L), ModelData.EMPTY, null);
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
        for (BakedQuad quad : quads) {
            if (!emissive(quad)) {
                solid.putBulkData(pose.last(), quad, 1f, 1f, 1f, 1f, light, OverlayTexture.NO_OVERLAY);
            }
        }

        VertexConsumer glow = buffers.getBuffer(Emissive.TYPE);
        for (BakedQuad quad : quads) {
            if (emissive(quad)) {
                glow.putBulkData(pose.last(), quad, 1f, 1f, 1f, 1f, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        }
    }

    private static boolean emissive(BakedQuad quad) {
        return (quad.getVertices()[6] & FULL_BRIGHT) == FULL_BRIGHT;
    }

    private static final class Emissive extends RenderType {
        static final RenderType TYPE = create(
            "planet_befall_glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false,
            CompositeState.builder()
                .setShaderState(RENDERTYPE_EYES_SHADER)
                .setTextureState(new TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, false))
                .setTransparencyState(NO_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setWriteMaskState(COLOR_DEPTH_WRITE)
                .createCompositeState(false)
        );

        private Emissive() {
            super("planet_befall_glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
                1536, false, false, () -> {}, () -> {});
        }
    }
}
