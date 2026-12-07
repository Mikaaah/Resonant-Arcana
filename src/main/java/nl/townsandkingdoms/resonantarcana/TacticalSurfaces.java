package nl.townsandkingdoms.resonantarcana;

import java.util.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Filled apertures, refractive pressure shell and moving shout fronts, independent of particles. */
@EventBusSubscriber(modid=ResonantArcana.ID,value=Dist.CLIENT)
final class TacticalSurfaces {
    private record Surface(ClientLevel level,Spell spell,Vec3 p,Vec3 axis,double radius,long born,long until){}
    private static final List<Surface> ACTIVE=new ArrayList<>();
    static void update(ClientLevel level,Spell spell,SpellVisuals.Stage stage,Vec3 p,Vec3 end,double radius){
        if(stage==SpellVisuals.Stage.RITUAL_END){ACTIVE.removeIf(s->s.level()!=level||s.spell()==spell&&(s.p().distanceToSqr(p)<.3||s.p().distanceToSqr(end)<.3));return;}
        if(!(spell==Spell.FOLDED_PASSAGE&&stage==SpellVisuals.Stage.AREA||spell==Spell.PRESSURE_BELL&&stage==SpellVisuals.Stage.AREA||spell==Spell.ANGEL_SCREAM&&stage==SpellVisuals.Stage.FLIGHT||spell==Spell.WHITEOUT_HUNT&&stage==SpellVisuals.Stage.AREA))return;
        add(level,spell,p,end.subtract(p).normalize(),radius);
        if(spell==Spell.FOLDED_PASSAGE)add(level,spell,end,p.subtract(end).normalize(),radius);
    }
    private static void add(ClientLevel level,Spell s,Vec3 p,Vec3 axis,double size){
        ACTIVE.removeIf(x->x.level()!=level||x.until()<level.getGameTime()||x.spell()==s&&x.p().distanceToSqr(p)<.1);
        if(ACTIVE.size()<64)ACTIVE.add(new Surface(level,s,p,axis,size,level.getGameTime(),level.getGameTime()+8));
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        var mc=Minecraft.getInstance();ACTIVE.removeIf(s->s.level()!=mc.level||s.until()<(mc.level==null?Long.MAX_VALUE:mc.level.getGameTime()));if(ACTIVE.isEmpty())return;
        var buffers=mc.renderBuffers().bufferSource();var type=RenderType.debugStructureQuads();var v=buffers.getBuffer(type);var camera=event.getCamera().getPosition();var pose=new PoseStack();
        double partial=event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for(var s:ACTIVE){
            pose.pushPose();pose.translate(s.p().x-camera.x,s.p().y-camera.y,s.p().z-camera.z);var m=pose.last().pose();double time=s.level().getGameTime()+partial;
            if(s.spell()==Spell.FOLDED_PASSAGE){
                Vec3 axis=s.axis().multiply(1,0,1).normalize();if(axis.lengthSqr()<.01)axis=new Vec3(0,0,1);Vec3 side=new Vec3(-axis.z,0,axis.x);
                for(int band=0;band<7;band++)for(int i=0;i<48;i++){
                    double r1=band/7.0,r2=(band+1)/7.0,a=i*Math.PI/24,b=(i+1)*Math.PI/24;
                    Vec3[] points={oval(side,a,r1),oval(side,b,r1),oval(side,b,r2),oval(side,a,r2)};
                    int glow=(int)(35+25*Math.sin(time*.12+band));quad(v,m,points,60+glow,20,130+glow,band==6?150:65,true);
                }
            }else if(s.spell()==Spell.ANGEL_SCREAM){
                double radius=Math.min(12,s.radius()+Math.max(0,time-s.born())*AngelScream.SPEED);
                Vec3 axis=s.axis(),side=axis.cross(new Vec3(0,1,0)).normalize();if(side.lengthSqr()<.01)side=new Vec3(1,0,0);Vec3 up=side.cross(axis).normalize();
                for(int layer=0;layer<3;layer++)for(int band=0;band<6;band++)for(int i=0;i<40;i++){
                    double r=Math.max(.1,radius-layer*.5),a=i*Math.PI/20,b=(i+1)*Math.PI/20,lo=band*Math.PI/18,hi=(band+1)*Math.PI/18;
                    Vec3[] points={cap(axis,side,up,r,lo,a),cap(axis,side,up,r,lo,b),cap(axis,side,up,r,hi,b),cap(axis,side,up,r,hi,a)};
                    quad(v,m,points,255,band==5?229:205,band==5?170:90,(band==5?110:27)/(layer+1),true);
                }
            }else if(s.spell()==Spell.PRESSURE_BELL){
                for(int lat=0;lat<12;lat++)for(int lon=0;lon<36;lon++){
                    double a=-Math.PI/2+lat*Math.PI/12,b=a+Math.PI/12,c=lon*Math.PI/18,d=c+Math.PI/18;
                    Vec3[] points={sphere(a,c,s.radius()),sphere(a,d,s.radius()),sphere(b,d,s.radius()),sphere(b,c,s.radius())};
                    int alpha=14;quad(v,m,points,35,180,230,alpha,true);
                }
            }else{
                // Broad, translucent wind ribbons make the blizzard readable between snowflakes.
                for(int band=0;band<5;band++)for(int i=0;i<48;i++){
                    double a=i*Math.PI/24+time*(.015+band*.004),b=a+Math.PI/24,r=7-band*.6,y=.5+band*.65;
                    Vec3[] points={new Vec3(Math.cos(a)*r,y+Math.sin(a*3)*.4,Math.sin(a)*r),new Vec3(Math.cos(b)*r,y+Math.sin(b*3)*.4,Math.sin(b)*r),new Vec3(Math.cos(b)*r,y+.2+Math.sin(b*3)*.4,Math.sin(b)*r),new Vec3(Math.cos(a)*r,y+.2+Math.sin(a*3)*.4,Math.sin(a)*r)};
                    quad(v,m,points,190,225,255,24,true);
                }
            }
            pose.popPose();
        }buffers.endBatch(type);
    }
    private static Vec3 oval(Vec3 side,double a,double r){return side.scale(Math.cos(a)*r*.95).add(0,1.25+Math.sin(a)*r*1.25,0);}
    private static Vec3 sphere(double a,double b,double r){return new Vec3(Math.cos(a)*Math.cos(b)*r,1+Math.sin(a)*r,Math.cos(a)*Math.sin(b)*r);}
    private static Vec3 cap(Vec3 axis,Vec3 side,Vec3 up,double r,double theta,double phi){return axis.scale(Math.cos(theta)*r).add(side.scale(Math.cos(phi)*Math.sin(theta)*r)).add(up.scale(Math.sin(phi)*Math.sin(theta)*r));}
    private static void quad(VertexConsumer v,org.joml.Matrix4f m,Vec3[] points,int r,int g,int b,int a,boolean both){for(var p:points)v.addVertex(m,(float)p.x,(float)p.y,(float)p.z).setColor(r,g,b,a);if(both)for(int i=points.length-1;i>=0;i--){var p=points[i];v.addVertex(m,(float)p.x,(float)p.y,(float)p.z).setColor(r,g,b,a);}}
    private TacticalSurfaces(){}
}
