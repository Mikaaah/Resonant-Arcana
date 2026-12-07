package nl.townsandkingdoms.resonantarcana;

import java.util.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

/** God-tier dispatch: native choreography owns the effect; translucent geometry supports its silhouette. */
@EventBusSubscriber(modid=ResonantArcana.ID,value=Dist.CLIENT)
final class GodEffects {
    private record Lightning(Vec3 ground,Vec3 top,long seed,long end){}
    private static final List<Lightning> LIGHTNING=new ArrayList<>();
    private static ClientLevel world;
    static void tick(){
        var level=Minecraft.getInstance().level;
        if(level!=world){LIGHTNING.clear();world=level;}
        if(level!=null)LIGHTNING.removeIf(b->b.end()<level.getGameTime());
        GodParticleChoreography.tick();
    }
    static void visual(ClientLevel l,Spell s,SpellVisuals.Stage stage,Vec3 p,Vec3 end,double size){
        // Register/fade mesh leases independently. CHARGE/AREA particles continue through the scene tick;
        // the previous early return discarded their entire authored native-particle path.
        GodSpellScenes.visual(l,s,stage,p,end,size);
        if(stage==SpellVisuals.Stage.RITUAL_END)return;
        if(stage==SpellVisuals.Stage.RITUAL_TARGET){
            int rgb=s.theme.color;var dust=new DustParticleOptions(new Vector3f((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f),.8f);
            int count=(int)Math.clamp(size*4,40,112);
            for(int i=0;i<count;i++){double a=i*Math.PI*2/count;NativeSpellEffects.point(l,dust,p.add(Math.cos(a)*size,.06,Math.sin(a)*size),Vec3.ZERO,12,true);}
            return;
        }
        if(stage==SpellVisuals.Stage.CHARGE||stage==SpellVisuals.Stage.AREA)return;
        if(stage==SpellVisuals.Stage.CAST){GodParticleChoreography.sustain(l,s,p,0,size,true,0);return;}
        if(stage==SpellVisuals.Stage.HIT){
            // Ordinary victim feedback uses size .65; only the full-radius landing cue owns the finale.
            GodParticleChoreography.impact(l,s,p,size,size>1);return;
        }
        if(stage==SpellVisuals.Stage.IMPACT){GodParticleChoreography.impact(l,s,p,size,false);return;}
        if(stage==SpellVisuals.Stage.STRIKE&&s==Spell.THUNDER_OF_THE_HEAVENS&&LIGHTNING.size()<32)
            LIGHTNING.add(new Lightning(p,end,Double.doubleToLongBits(p.x+p.z)+l.getGameTime(),l.getGameTime()+6));
        if(stage==SpellVisuals.Stage.STRIKE||stage==SpellVisuals.Stage.LINK)
            GodParticleChoreography.line(l,s,p,end);
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||LIGHTNING.isEmpty())return;var mc=Minecraft.getInstance();if(mc.level!=world)return;var buffers=mc.renderBuffers().bufferSource();var type=RenderType.lightning();var out=buffers.getBuffer(type);Vec3 camera=event.getCamera().getPosition();var pose=new PoseStack();
        for(var bolt:LIGHTNING){var random=new Random(bolt.seed());Vec3 previous=bolt.top().subtract(camera);for(int i=1;i<=12;i++){double t=i/12.0;Vec3 next=bolt.top().lerp(bolt.ground(),t).add(i==12?0:(random.nextDouble()-.5)*3,0,i==12?0:(random.nextDouble()-.5)*3).subtract(camera);
            Vec3 axis=next.subtract(previous).normalize(),side=axis.cross(new Vec3(0,1,0)).normalize();if(side.lengthSqr()<.01)side=new Vec3(1,0,0);Vec3 up=side.cross(axis);
            for(int layer=0;layer<3;layer++){double width=layer==0?.3:layer==1?.12:.035;int alpha=layer==0?65:layer==1?155:255;
                for(int face=0;face<4;face++){double a=face*Math.PI/2,b=(face+1)*Math.PI/2;Vec3 o=side.scale(Math.cos(a)*width).add(up.scale(Math.sin(a)*width)),n=side.scale(Math.cos(b)*width).add(up.scale(Math.sin(b)*width));
                    for(Vec3 v:new Vec3[]{previous.add(o),next.add(o),next.add(n),previous.add(n)})out.addVertex(pose.last().pose(),(float)v.x,(float)v.y,(float)v.z).setColor(layer==2?255:155,layer==2?255:198,255,alpha);
                }
            }
            if(i==4||i==7){
                Vec3 branch=next.add((random.nextDouble()-.5)*10,-6,(random.nextDouble()-.5)*10),mid=next.lerp(branch,.5).add(1,0,-1);
                for(Vec3[] segment:new Vec3[][]{{next,mid},{mid,branch}}){Vec3 edge=new Vec3(.075,0,.075);for(Vec3 v:new Vec3[]{segment[0].add(edge),segment[1].add(edge),segment[1].subtract(edge),segment[0].subtract(edge)})out.addVertex(pose.last().pose(),(float)v.x,(float)v.y,(float)v.z).setColor(225,245,255,220);}
            }
            previous=next;}
        }buffers.endBatch(type);
    }
    private GodEffects(){}
}
