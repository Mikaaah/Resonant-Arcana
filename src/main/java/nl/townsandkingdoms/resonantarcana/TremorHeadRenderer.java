package nl.townsandkingdoms.resonantarcana;

import com.github.alexmodguy.alexscaves.client.model.TremorzillaModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** The native head and jaw only, from the supported Alex's Caves 2.0.10 model. */
final class TremorHeadRenderer {
    private static final TremorzillaModel MODEL=new TremorzillaModel();
    private static final AdvancedModelBox HEAD=part("head"),JAW=part("jaw");
    private static AdvancedModelBox part(String name){
        try{var field=TremorzillaModel.class.getDeclaredField(name);field.setAccessible(true);return (AdvancedModelBox)field.get(MODEL);}
        catch(ReflectiveOperationException ex){throw new IllegalStateException("Supported Tremorzilla head model changed: "+name,ex);}
    }
    static void render(GodAvatar marker,float partial,PoseStack pose,MultiBufferSource buffers){
        MODEL.resetToDefaultPose();HEAD.setRotationPoint(0,0,0);
        JAW.rotateAngleX=marker.charging()?.15f+marker.age()/200f*.45f:.72f;
        pose.pushPose();pose.translate(0,8,0);pose.scale(-3,-3,3);
        ResourceLocation skin=ResourceLocation.fromNamespaceAndPath("alexscaves","textures/entity/tremorzilla/tremorzilla.png");
        HEAD.render(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(skin)),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,-1);
        ResourceLocation glow=ResourceLocation.fromNamespaceAndPath("alexscaves","textures/entity/tremorzilla/tremorzilla_retro_glow_powered.png");
        HEAD.render(pose,buffers.getBuffer(RenderType.eyes(glow)),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,-1);
        pose.popPose();
    }
    private TremorHeadRenderer(){}
}
