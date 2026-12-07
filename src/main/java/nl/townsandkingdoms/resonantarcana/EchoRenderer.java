package nl.townsandkingdoms.resonantarcana;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** The caster's actual skin, translucent and cyan-lit, with a flickering sculk afterimage. */
final class EchoRenderer extends EntityRenderer<ExpansionConstruct> {
    private final PlayerModel<ExpansionConstruct> wide,slim;
    EchoRenderer(EntityRendererProvider.Context context){super(context);wide=new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER),false);slim=new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM),true);}
    @Override public ResourceLocation getTextureLocation(ExpansionConstruct entity){
        var mc=Minecraft.getInstance();var owner=mc.level==null?null:mc.level.getEntity(entity.owner());
        return owner instanceof net.minecraft.client.player.AbstractClientPlayer player?player.getSkin().texture():net.minecraft.client.resources.DefaultPlayerSkin.getDefaultTexture();
    }
    @SuppressWarnings("unchecked")
    private void shadow(ExpansionConstruct e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers){
        var target=e.level().getEntity(e.owner());if(!(target instanceof net.minecraft.world.entity.LivingEntity victim))return;
        var original=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(victim);
        if(!(original instanceof LivingEntityRenderer<?,?> raw))return;
        var renderer=(LivingEntityRenderer<net.minecraft.world.entity.LivingEntity,net.minecraft.client.model.EntityModel<net.minecraft.world.entity.LivingEntity>>)raw;
        var copy=renderer.getModel();float age=e.tickCount+partial;
        copy.prepareMobModel(victim,0,0,partial);copy.setupAnim(victim,0,0,age,0,0);
        pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(180-yaw));pose.scale(-1,-1,1);pose.translate(0,-1.501,0);
        copy.renderToBuffer(pose,buffers.getBuffer(RenderType.entityTranslucent(renderer.getTextureLocation(victim))),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,0x9c4d206c);
        pose.popPose();
    }

    @Override public void render(ExpansionConstruct e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        if(e.shadow()){shadow(e,yaw,partial,pose,buffers);return;}
        if(!e.echo())return;
        var owner=e.level().getEntity(e.owner());
        var model=owner instanceof net.minecraft.client.player.AbstractClientPlayer p&&p.getSkin().model()==net.minecraft.client.resources.PlayerSkin.Model.SLIM?slim:wide;
        float age=e.tickCount+partial;
        model.setAllVisible(true);model.setupAnim(e,age*.6f,.055f,age,0,0);
        pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(180-yaw));pose.scale(-1,-1,1);pose.translate(0,-1.501,0);
        int alpha=(int)(135+22*Math.sin(age*.7));int tint=(alpha<<24)|0x61dfe9;
        model.renderToBuffer(pose,buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(e))),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,tint);
        pose.translate(Math.sin(age*.2)*.035,0,.035);
        model.renderToBuffer(pose,buffers.getBuffer(RenderType.entityTranslucent(ResourceLocation.withDefaultNamespace("textures/block/sculk.png"))),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,0x2448bfe0);
        pose.popPose();
    }
}
