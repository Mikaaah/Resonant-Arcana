package nl.townsandkingdoms.resonantarcana;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Native Bosses'Rise geometry, textures and animation clips, rendered without a boss entity. */
final class BossGodModelRenderer {
    private static final GeoObjectRenderer<Actor>[] RENDERERS=new GeoObjectRenderer[3];
    private static ResourceLocation id(String s){return ResourceLocation.fromNamespaceAndPath(BossesRiseCompat.MOD,s);}
    static void render(GodAvatar marker,float partial,PoseStack pose,MultiBufferSource buffers){
        int kind=marker.kind();if(kind<0||kind>2)return;
        if(!(marker.clientActor instanceof Actor))marker.clientActor=new Actor(marker);
        Actor actor=(Actor)marker.clientActor;
        if(RENDERERS[kind]==null)RENDERERS[kind]=new GeoObjectRenderer<>(new Model());
        float rise=Math.clamp((marker.tickCount+partial)/18f,0,1);
        float scale=kind==GodAvatar.SANDWORM?.9f:kind==GodAvatar.YETI?2.2f:.55f;
        pose.pushPose();
        if(kind!=GodAvatar.DRAGON_WINGS)pose.translate(0,-(1-rise)*8,0);
        pose.scale(scale,scale,scale);
        RENDERERS[kind].render(pose,actor,buffers,RenderType.entityCutoutNoCull(RENDERERS[kind].getGeoModel().getTextureResource(actor)),null,LightTexture.FULL_BRIGHT,partial);
        pose.popPose();
    }
    private static final class Actor implements GeoAnimatable {
        final GodAvatar marker;final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
        Actor(GodAvatar marker){this.marker=marker;}
        @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
        @Override public double getTick(Object context){return marker.tickCount;}
        @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
            controllers.add(new AnimationController<>(this,"ritual",0,state->{
                String clip=switch(marker.kind()){
                    case GodAvatar.SANDWORM->"animation.block_factory.bosses_rise.sandworm.emerged_idle";
                    case GodAvatar.YETI->"animation.idle";
                    default->"animation.flying_idle";
                };
                return state.setAndContinue(RawAnimation.begin().thenLoop(clip));
            }));
        }
    }
    private static final class Model extends GeoModel<Actor> {
        private String name(Actor a){return a.marker.kind()==GodAvatar.SANDWORM?"sandworm":a.marker.kind()==GodAvatar.YETI?"yeti_boss":"dragon_phase1";}
        @Override public ResourceLocation getModelResource(Actor a){return id("geo/entity/"+name(a)+".geo.json");}
        @Override public ResourceLocation getTextureResource(Actor a){return id("textures/entity/"+name(a)+".png");}
        @Override public ResourceLocation getAnimationResource(Actor a){return id("anim_bosses_rise/entity/"+name(a)+".animation.json");}
        @Override public software.bernie.geckolib.animation.Animation getAnimation(Actor a,String name){
            return net.unusual.block_factorys_bosses.geckolib.util.CustomDefaultedGeoModel.getAnimationImpl(()->getAnimationResource(a),name,getAnimationResourceFallbacks(a));
        }
        @Override public void setCustomAnimations(Actor a,long instance,AnimationState<Actor> state){
            if(a.marker.kind()==GodAvatar.DRAGON_WINGS){
                for(GeoBone root:getBakedModel(getModelResource(a)).topLevelBones())onlyWings(root,false);
            }else if(a.marker.kind()==GodAvatar.YETI){
                float t=(a.marker.age()%40)/40f;
                float lift=t<.72f?(float)Math.sin(t/.72*Math.PI/2):(float)Math.max(0,1-(t-.72)/.14);
                for(String name:new String[]{"CTR_upperarm_left","CTR_upperarm_right"})getBone(name).ifPresent(b->b.setRotX(b.getInitialSnapshot().getRotX()-lift*1.75f));
                getBone("CTR_chest").ifPresent(b->b.setRotX(b.getInitialSnapshot().getRotX()+lift*.28f));
            }
        }
        private void onlyWings(GeoBone bone,boolean wing){
            boolean keep=wing||bone.getName().equals("wing1_LEFT")||bone.getName().equals("wing1_RIGHT");
            bone.setHidden(!keep);bone.setChildrenHidden(false);
            for(GeoBone child:bone.getChildBones())onlyWings(child,keep);
        }
    }
    private BossGodModelRenderer(){}
}
