package nl.townsandkingdoms.resonantarcana;

import java.util.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/** A travelling spherical wavefront. Hits and visible waves share their origin and speed. */
final class AngelScream {
    static final double SPEED=.85;
    private record Held(LivingEntity target,Vec3 anchor,int until){}
    static final class State {
        final ArrayList<Held> held=new ArrayList<>();final Set<UUID> touched=new HashSet<>();
        Vec3 origin,direction;
    }
    static boolean begin(SpellEngine.Cast c){
        c.scream=new State();c.scream.origin=c.caster.getEyePosition();c.scream.direction=c.dir;
        c.duration=SpellActions.supportDuration(c,c.spell.duration())+(int)Math.ceil(c.spell.range/SPEED)+2;
        return true;
    }
    static boolean tick(SpellEngine.Cast c){
        State s=c.scream;double distance=Math.min(c.spell.range,c.age*SPEED),previous=Math.max(0,(c.age-1)*SPEED);
        if(previous<c.spell.range){
            for(var target:SpellEngine.near(c.caster,s.origin,c.spell.range)){
                Vec3 delta=target.getBoundingBox().getCenter().subtract(s.origin);double length=delta.length();
                if(length>distance+.5||length<previous-.7||s.touched.contains(target.getUUID())||delta.normalize().dot(s.direction)<.5||!SpellEngine.visible(c,s.origin,target.getBoundingBox().getCenter()))continue;
                s.touched.add(target.getUUID());s.held.add(new Held(target,target.position(),c.age+SpellActions.supportDuration(c,c.spell.duration())));
                SpellEngine.effect(target,MobEffects.WEAKNESS,SpellActions.supportDuration(c,100),1);
                SpellVisuals.send(c.level,c.spell,SpellVisuals.Stage.IMPACT,target.getBoundingBox().getCenter(),s.origin,1.2);
            }
            if(c.age%2==1)SpellVisuals.send(c.level,c.spell,SpellVisuals.Stage.FLIGHT,s.origin,s.origin.add(s.direction),distance);
        }
        s.held.removeIf(held->{
            var target=held.target();Vec3 anchor=held.anchor();
            if(c.age>=held.until()||target.level()!=c.level||!SpellEngine.allowed(c.caster,target)||target.position().distanceToSqr(anchor)>16||!c.level.noCollision(target,target.getBoundingBox().move(anchor.subtract(target.position()))))return true;
            if(target instanceof Mob mob)mob.getNavigation().stop();target.setDeltaMovement(Vec3.ZERO);target.hurtMarked=true;
            if(target.position().distanceToSqr(anchor)>.0001)target.teleportTo(anchor.x,anchor.y,anchor.z);
            SpellEngine.effect(target,MobEffects.MOVEMENT_SLOWDOWN,3,10);
            if(c.age%6==1)SpellVisuals.send(c.level,c.spell,SpellVisuals.Stage.AREA,target.position(),target.getBoundingBox().getCenter(),1);
            return false;
        });
        return previous<c.spell.range||!s.held.isEmpty();
    }
    private AngelScream(){}
}
