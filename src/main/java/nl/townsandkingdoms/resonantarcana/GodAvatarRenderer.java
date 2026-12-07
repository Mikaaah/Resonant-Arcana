package nl.townsandkingdoms.resonantarcana;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;

/** Model resources stay in their owning addons; no original boss tick/AI is invoked. */
final class GodAvatarRenderer extends EntityRenderer<GodAvatar> {
    GodAvatarRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public ResourceLocation getTextureLocation(GodAvatar entity){return ResourceLocation.withDefaultNamespace("textures/misc/white.png");}
    @Override public boolean shouldRender(GodAvatar e,Frustum f,double x,double y,double z){return f.isVisible(e.getBoundingBox().inflate(64));}
    @Override public void render(GodAvatar e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(180-yaw));
        if(e.kind()==GodAvatar.TREMOR_HEAD){if(CavesCompat.available())TremorHeadRenderer.render(e,partial,pose,buffers);}
        else if(BossesRiseCompat.available())BossGodModelRenderer.render(e,partial,pose,buffers);
        pose.popPose();
    }
}
