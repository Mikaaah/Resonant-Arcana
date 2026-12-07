package nl.townsandkingdoms.resonantarcana;

import static nl.townsandkingdoms.resonantarcana.SpellEngine.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.*;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;

/** Twenty bounded tactical mechanics; optional integrations provide presentation, not uncontrolled AI. */
final class ExpansionSpells {
    static final class State {
        final Cast c;final List<LivingEntity> marked=new ArrayList<>();final Map<UUID,Integer> touches=new HashMap<>();
        final List<StoredShot> shots=new ArrayList<>();final Map<UUID,ProjectilePath> paths=new HashMap<>();
        final Map<UUID,LivingEntity> taunted=new HashMap<>();final Set<UUID> launched=new HashSet<>();
        Vec3 first,second;final Map<UUID,Vec3> winds=new HashMap<>();LivingEntity target;ExpansionConstruct construct;float stored,spent;int souls,releaseAge;boolean done,releasing,support,used;
        State(Cast c){this.c=c;}
    }
    record StoredShot(net.minecraft.nbt.CompoundTag data,float speed){}
    static final class ProjectilePath {final Projectile shot;final Vec3 second;final LivingEntity target;ProjectilePath(Projectile shot,Vec3 second,LivingEntity target){this.shot=shot;this.second=second;this.target=target;}}
    static final class PrismRoute {final Vec3 second;final LivingEntity target;boolean turned;PrismRoute(Vec3 second,LivingEntity target){this.second=second;this.target=target;}}
    private static final Set<State> ACTIVE=new LinkedHashSet<>();private static int depth;
    static boolean handles(Spell s){return s.kind==Spell.Kind.EXPANSION;}
    static boolean recastable(Spell s){return s==Spell.STORM_RAIL||s==Spell.MIRROR_ICE||s==Spell.PRESSURE_BELL||s==Spell.CHOIR_OF_THE_LOST;}
    static void register(IEventBus bus){
        ExpansionConstruct.register(bus);NeoForge.EVENT_BUS.addListener(ExpansionSpells::projectileImpact);NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,ExpansionSpells::incoming);NeoForge.EVENT_BUS.addListener(ExpansionSpells::afterDamage);
        NeoForge.EVENT_BUS.addListener(ExpansionSpells::death);NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,ExpansionSpells::healing);
        NeoForge.EVENT_BUS.addListener((SpellPreCastEvent event)->{if(inStasis(event.getEntity()))event.setCanceled(true);});
    }
    static State active(ServerPlayer p,Spell s){return ACTIVE.stream().filter(x->x.c.owner.equals(p.getUUID())&&x.c.spell==s&&valid(x)).findFirst().orElse(null);}
    private static boolean valid(State s){return !s.done&&s.c.caster.isAlive()&&s.c.caster.serverLevel()==s.c.level&&s.c.age<s.c.duration;}
    static boolean inStasis(LivingEntity p){return ACTIVE.stream().anyMatch(s->valid(s)&&s.c.spell==Spell.AMBER_STASIS&&s.c.caster==p);}
    static boolean canRecast(ServerPlayer p,Spell spell){var s=active(p,spell);return s!=null&&!s.releasing&&!inStasis(p);}
    static int recastDuration(ServerPlayer p,Spell spell){var s=active(p,spell);return s==null?1:Math.max(1,s.c.duration-s.c.age);}
    static boolean canStart(ServerPlayer p,Spell spell){
        if(inStasis(p)||active(p,spell)!=null)return false;
        if(spell==Spell.BLOOD_PRICE)return p.getHealth()>1&&ally(p,spell.range)!=null;
        if(spell==Spell.MARTYRS_AEGIS)return ally(p,spell.range)!=null;
        Vec3 eye=p.getEyePosition(),end=clipLoaded(p.serverLevel(),eye,p.getLookAngle(),spell.range,p);var victim=target(p,eye,end,.5);
        if(spell==Spell.ORBIT_EXCHANGE)return victim!=null&&exchangeable(victim)&&near(p,victim.position(),8).stream().anyMatch(v->v!=victim&&exchangeable(v)&&clear(p,victim.getBoundingBox().getCenter(),v.getBoundingBox().getCenter()));
        if(spell==Spell.STOLEN_SHADOW)return victim!=null;
        if(spell==Spell.FOLDED_PASSAGE||spell==Spell.STORM_RAIL)return destination(p,spell)!=null;
        if(Set.of(Spell.PRESSURE_BELL,Spell.MYCELIAL_RELAY,Spell.LODESTONE_SNARE,Spell.CARAMEL_CATAPULT,Spell.OATHBREAKER_CHAINS,Spell.WHITEOUT_HUNT,Spell.ECHO_DECOY).contains(spell))return ground(p,victim==null?end:victim.position())!=null;
        return true;
    }
    private static LivingEntity ally(ServerPlayer p,double range){
        Vec3 eye=p.getEyePosition(),end=clipLoaded(p.serverLevel(),eye,p.getLookAngle(),range,p);
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class,new AABB(eye,end).inflate(1),v->v!=p&&healingAlly(p,v)&&v.getBoundingBox().inflate(.6).clip(eye,end).isPresent()&&clear(p,eye,v.getBoundingBox().getCenter())).stream().min(Comparator.comparingDouble(v->v.distanceToSqr(p))).orElse(null);
    }
    private static Vec3 ground(ServerPlayer p,Vec3 point){var g=BossesRiseCompat.ground(p.serverLevel(),point);return g!=null&&clear(p,p.getEyePosition(),g.add(0,.4,0))?g:null;}
    private static boolean clear(ServerPlayer p,Vec3 a,Vec3 b){return p.serverLevel().hasChunkAt(BlockPos.containing(a))&&p.serverLevel().hasChunkAt(BlockPos.containing(b))&&clipLoaded(p.serverLevel(),a,b.subtract(a).normalize(),a.distanceTo(b),p).distanceToSqr(b)<.01;}
    static boolean begin(Cast c){
        State s=new State(c);c.expansion=s;c.duration=c.spell.duration();s.first=c.caster.position();s.second=c.anchor;s.target=c.target;
        if(Set.of(Spell.ECHO_DECOY,Spell.MYCELIAL_RELAY,Spell.LODESTONE_SNARE,Spell.PRESSURE_BELL,Spell.CARAMEL_CATAPULT,Spell.OATHBREAKER_CHAINS,Spell.WHITEOUT_HUNT).contains(c.spell)){c.pos=ground(c.caster,c.target==null?c.anchor:c.target.position());if(c.pos==null)return false;}
        switch(c.spell){
            case ARCANE_HAND,CHOIR_OF_THE_LOST,AMBER_STASIS,FALLOUT_BLOOM -> c.pos=c.caster.position();
            case SPELL_PRISM -> {s.first=clipLoaded(c.level,c.caster.getEyePosition(),c.dir,2,c.caster);Vec3 goal=c.target==null?c.anchor:c.target.getBoundingBox().getCenter();Vec3 side=c.dir.cross(new Vec3(0,1,0)).normalize();Vec3 wanted=s.first.lerp(goal,.5).add(side.scale(1.5));s.second=clipLoaded(c.level,s.first,wanted.subtract(s.first).normalize(),s.first.distanceTo(wanted),c.caster);c.pos=s.first;}
            case BLOOD_PRICE -> {s.target=ally(c.caster,c.spell.range);if(s.target==null)return false;float donated=Math.min(4,c.caster.getHealth()-1);c.caster.setHealth(c.caster.getHealth()-donated);shield(s.target,donated*1.5f*SpellActions.power(c),SpellActions.supportDuration(c,120));link(c,c.caster.getEyePosition(),s.target.getBoundingBox().getCenter(),1);return false;}
            case MARTYRS_AEGIS -> {s.target=ally(c.caster,c.spell.range);if(s.target==null)return false;c.pos=c.caster.position();}
            case CINDER_FUSE -> {c.pos=c.target==null?c.anchor:c.target.getBoundingBox().getCenter();s.marked.addAll(near(c.caster,c.pos,6).stream().filter(v->visible(c,c.caster.getEyePosition(),v.getBoundingBox().getCenter())).sorted(Comparator.comparingDouble(v->v.distanceToSqr(c.pos))).limit(3).toList());}
            case FOLDED_PASSAGE,STORM_RAIL -> {s.second=destination(c.caster,c.spell);if(s.second==null)return false;c.pos=s.first;}
            case ORBIT_EXCHANGE -> {if(c.target==null)return false;s.target=c.target;s.marked.add(c.target);near(c.caster,c.target.position(),8).stream().filter(v->v!=c.target&&exchangeable(v)&&visible(c,c.target.getBoundingBox().getCenter(),v.getBoundingBox().getCenter())).min(Comparator.comparingDouble(v->v.distanceToSqr(c.target))).ifPresent(s.marked::add);if(s.marked.size()!=2)return false;c.pos=c.target.position();}
            case MIRROR_ICE -> {c.pos=clipLoaded(c.level,c.caster.getEyePosition(),c.dir,2,c.caster);s.first=c.pos;}
            case STOLEN_SHADOW -> {if(c.target==null)return false;s.target=c.target;c.pos=c.target.position();}
            default -> {}
        }
        if(c.spell==Spell.ECHO_DECOY||c.spell==Spell.OATHBREAKER_CHAINS){
            var prop=new ExpansionConstruct(ExpansionConstruct.TYPE.get(),c.level);prop.controller=s;prop.appearance(c.caster.getId(),c.spell==Spell.ECHO_DECOY);prop.setYRot(c.caster.getYRot());prop.setYBodyRot(c.caster.getYRot());prop.setYHeadRot(c.caster.getYRot());prop.setPos(c.pos);s.construct=prop;if(c.level.addFreshEntity(prop))c.centrepieces.add(prop);
            if(c.spell==Spell.OATHBREAKER_CHAINS){s.marked.addAll(near(c.caster,c.pos,10).stream().filter(v->visible(c,c.pos.add(0,1,0),v.getBoundingBox().getCenter())).limit(3).toList());c.bossVisuals.add(BossesRiseBridge.sword(c,c.pos.add(0,BossesRiseBridge.OATH_SWORD_TIP_OFFSET,0)));}
        }
        if(c.spell==Spell.MYCELIAL_RELAY){s.first=c.caster.position();s.second=c.pos;SpellCentrepieces.model(c,Blocks.RED_MUSHROOM.defaultBlockState(),s.first);SpellCentrepieces.model(c,Blocks.BROWN_MUSHROOM.defaultBlockState(),s.second);}
        if(c.spell==Spell.LODESTONE_SNARE){Vec3 side=c.dir.cross(new Vec3(0,1,0)).normalize();if(side.lengthSqr()<.01)side=new Vec3(1,0,0);s.first=c.pos.add(side.scale(-4));s.second=c.pos.add(side.scale(4));}
        if(c.spell==Spell.FALLOUT_BLOOM)for(var friend:SpellActions.allies(c,c.pos,c.spell.radius))for(var effect:List.of(MobEffects.POISON,MobEffects.WITHER))if(s.souls<8&&friend.removeEffect(effect))s.souls++;

        if(c.spell==Spell.LODESTONE_SNARE)TacticalProps.magnets(c,s.first,s.second);
        if(c.spell==Spell.CARAMEL_CATAPULT)TacticalProps.catapult(c,c.pos,c.dir);
        if(c.spell==Spell.STOLEN_SHADOW){
            s.first=c.target.position();var ghost=new ExpansionConstruct(ExpansionConstruct.TYPE.get(),c.level);ghost.controller=s;ghost.shadowOf(c.target.getId());ghost.setPos(c.target.position().add(c.dir.multiply(-.9,0,-.9)));s.construct=ghost;if(c.level.addFreshEntity(ghost))c.centrepieces.add(ghost);
        }
        ACTIVE.add(s);visual(c,s);return true;
    }
    static boolean tick(Cast c){
        State s=c.expansion;if(s==null||s.done)return false;
        if(c.age%5==1){visual(c,s);if(c.spell==Spell.OATHBREAKER_CHAINS)for(var v:s.marked)if(eligible(c,v))link(c,c.pos.add(0,1.1,0),v.getBoundingBox().getCenter(),1);}
        switch(c.spell){
            case ARCANE_HAND -> {c.pos=c.caster.position();if(c.age%4==1){int n=0;for(var item:c.level.getEntitiesOfClass(ItemEntity.class,c.caster.getBoundingBox().inflate(c.spell.radius),e->!e.hasPickUpDelay()&&(e.getTarget()==null||e.getTarget().equals(c.owner))))if(n<32&&item.distanceToSqr(c.caster)<=c.spell.radius*c.spell.radius&&visible(c,c.caster.getEyePosition(),item.position())){Vec3 d=c.caster.position().add(0,.6,0).subtract(item.position());item.setDeltaMovement(d.normalize().scale(Math.min(.5,d.length()*.15)));item.hurtMarked=true;n++;}}}
            case SPELL_PRISM -> prismTick(s);
            case CINDER_FUSE -> {s.marked.removeIf(v->!eligible(c,v));if(c.age%5==1)for(var v:s.marked)if(eligible(c,v))link(c,c.caster.getEyePosition(),v.getBoundingBox().getCenter(),.5);if(c.age==40){for(var v:s.marked)if(eligible(c,v)){c.hit.clear();area(c,v.getBoundingBox().getCenter(),c.spell.radius,true);burst(c,v.getBoundingBox().getCenter());}return false;}}
            case FOLDED_PASSAGE -> passage(s);
            case ORBIT_EXCHANGE -> {if(c.age==20){swap(s);return false;}}
            case STORM_RAIL -> lineTrap(s);
            case LODESTONE_SNARE -> magnet(s);
            case ECHO_DECOY -> {if(c.age%10==1)for(var e:near(c.caster,c.pos,8))if(e instanceof Mob mob&&!boss(e)&&visible(c,c.pos.add(0,1,0),e.getBoundingBox().getCenter())&&s.construct!=null){if(!s.taunted.containsKey(e.getUUID()))s.taunted.put(e.getUUID(),mob.getTarget());mob.setTarget(s.construct);}if(c.age==c.duration){pulse(c,c.pos.add(0,1,0),c.spell.radius,c.spell.damage+s.stored*.5f);TacticalAudio.release(c);return false;}}
            case CHOIR_OF_THE_LOST -> {c.pos=c.caster.position();if(s.releasing&&c.age>=s.releaseAge){if(s.souls<=0)return false;s.souls--;s.releaseAge=c.age+10;if(s.support){var friend=SpellActions.allies(c,c.pos,c.spell.radius).stream().min(Comparator.comparingDouble(v->v.getHealth()/v.getMaxHealth())).orElse(c.caster);SpellActions.heal(c,friend,2);link(c,c.caster.getEyePosition(),friend.getBoundingBox().getCenter(),1);}else{if(!eligible(c,s.target))s.target=near(c.caster,c.pos,c.spell.range).stream().filter(v->visible(c,c.caster.getEyePosition(),v.getBoundingBox().getCenter())).findFirst().orElse(null);if(s.target!=null){c.hit.clear();hit(c,s.target,c.caster.position(),true);link(c,c.caster.getEyePosition(),s.target.getBoundingBox().getCenter(),1);}}}}
            case MARTYRS_AEGIS -> {if(!supportLink(s))return false;}
            case MIRROR_ICE -> mirror(s);
            case AMBER_STASIS -> {Vec3 anchor=s.first;if(c.caster.position().distanceToSqr(anchor)>16)return false;c.caster.setDeltaMovement(Vec3.ZERO);if(c.caster.position().distanceToSqr(anchor)>.0001)c.caster.teleportTo(anchor.x,anchor.y,anchor.z);if(c.age==c.duration){for(var v:near(c.caster,c.pos,4))if(visible(c,c.pos.add(0,1,0),v.getBoundingBox().getCenter()))shove(c,v,c.pos,.8);return false;}}
            case FALLOUT_BLOOM -> {if(c.age==20){pulse(c,c.pos.add(0,1,0),c.spell.radius,c.spell.damage+s.souls*4);return false;}}
            case PRESSURE_BELL -> bell(s);
            case STOLEN_SHADOW -> {
                if(!eligible(c,s.target))return false;c.pos=s.target.position();if(s.construct!=null){s.construct.setPos(s.target.position().add(c.dir.multiply(-.9,0,-.9)));s.construct.setYRot(s.target.getYRot());}
                if(c.age%20==1){effect(s.target,MobEffects.WEAKNESS,30,0);effect(s.target,MobEffects.MOVEMENT_SLOWDOWN,30,1);}
                if(!s.releasing&&c.age>=60){s.releasing=true;s.stored=16;s.releaseAge=c.age+10;}
                if(s.releasing&&c.age>=s.releaseAge){damage(c,s.target,c.pos,s.stored);SpellVisuals.send(c.level,c.spell,SpellVisuals.Stage.IMPACT,c.pos,s.first,3);TacticalAudio.release(c);return false;}
            }
            case CARAMEL_CATAPULT -> catapult(s);
            case WHITEOUT_HUNT -> whiteout(s);
            default -> {}
        }
        return true;
    }
    private static boolean eligible(Cast c,LivingEntity v){return v!=null&&v.level()==c.level&&allowed(c.caster,v)&&v.distanceToSqr(c.caster)<=Math.max(32,c.spell.range)*Math.max(32,c.spell.range)&&visible(c,c.caster.getEyePosition(),v.getBoundingBox().getCenter());}
    private static boolean boss(LivingEntity v){return v instanceof net.minecraft.world.entity.boss.wither.WitherBoss||v instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon||v.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES);}
    private static boolean exchangeable(LivingEntity v){return !boss(v)&&!v.isPassenger()&&!v.isVehicle()&&!(v instanceof Leashable l&&l.isLeashed());}
    private static Vec3 destination(ServerPlayer p,Spell spell){
        Vec3 direction=p.getLookAngle().normalize();double length=p.getEyePosition().distanceTo(clipLoaded(p.serverLevel(),p.getEyePosition(),direction,spell.range,p));
        // Aim chooses the horizontal endpoint; scan real support rather than requiring
        // the eye ray and a floor to happen to have identical elevations.
        for(double d=length-.35;d>=2;d-=.5){
            Vec3 wanted=p.getEyePosition().add(direction.scale(d));
            Vec3 pos=BossesRiseCompat.ground(p.serverLevel(),wanted);
            if(pos!=null&&pos.distanceToSqr(p.position())<=spell.range*spell.range&&landing(p,p,pos)&&clear(p,p.getEyePosition(),pos.add(0,p.getEyeHeight(),0)))return pos;
        }
        return null;
    }
    private static boolean landing(Cast c,LivingEntity v,Vec3 pos){return landing(c.caster,v,pos);}
    private static boolean landing(ServerPlayer caster,LivingEntity v,Vec3 pos){
        var level=caster.serverLevel();var box=v.getBoundingBox().move(pos.subtract(v.position()));
        if(pos.y<level.getMinBuildHeight()||box.maxY>=level.getMaxBuildHeight()||!level.getWorldBorder().isWithinBounds(box))return false;
        for(BlockPos block:BlockPos.betweenClosed(BlockPos.containing(box.minX,box.minY-.25,box.minZ),BlockPos.containing(box.maxX,box.maxY,box.maxZ)))if(!level.hasChunkAt(block)||!level.mayInteract(caster,block))return false;
        return level.noCollision(v,box)&&!level.noCollision(v,box.move(0,-.25,0))&&!VoidExile.hazard(level,v,box)&&level.getFluidState(BlockPos.containing(pos)).isEmpty();
    }
    private static void passage(State s){Cast c=s.c;if(c.age%2!=1)return;s.winds.entrySet().removeIf(e->{var v=e.getKey().equals(c.owner)?c.caster:c.level.getEntity(e.getKey());return v==null||v.position().distanceToSqr(e.getValue())>2.56;});if(!landing(c,c.caster,s.first)||!landing(c,c.caster,s.second)||!clear(c.caster,s.first.add(0,1,0),s.second.add(0,1,0)))return;for(var v:SpellActions.allies(c,s.first,2))teleport(s,v,s.first,s.second);for(var v:SpellActions.allies(c,s.second,2))teleport(s,v,s.second,s.first);}
    private static void teleport(State s,LivingEntity v,Vec3 from,Vec3 to){if(s.winds.containsKey(v.getUUID())||v.position().distanceToSqr(from)>2.56||v.isPassenger()||v.isVehicle()||!landing(s.c,v,to)||!touch(s,v,40))return;v.teleportTo(to.x,to.y,to.z);s.winds.put(v.getUUID(),to);v.fallDistance=0;SpellAudio.world(s.c.level,to,TacticalAudio.id(s.c.spell,"release"),.75f,1);link(s.c,from.add(0,1,0),to.add(0,1,0),1);}
    private static void swap(State s){Cast c=s.c;if(s.marked.size()!=2)return;var a=s.marked.get(0);var b=s.marked.get(1);Vec3 pa=a.position(),pb=b.position();if(!eligible(c,a)||!eligible(c,b)||!exchangeable(a)||!exchangeable(b)||!landing(c,a,pb)||!landing(c,b,pa)||!visible(c,pa.add(0,1,0),pb.add(0,1,0)))return;a.teleportTo(pb.x,pb.y,pb.z);b.teleportTo(pa.x,pa.y,pa.z);a.fallDistance=b.fallDistance=0;link(c,pa.add(0,1,0),pb.add(0,1,0),1);}
    private static boolean touch(State s,Entity entity,int interval){int last=s.touches.getOrDefault(entity.getUUID(),-10000);if(s.c.age-last<interval)return false;s.touches.put(entity.getUUID(),s.c.age);return true;}
    private static void lineTrap(State s){Cast c=s.c;Vec3 a=s.first.add(0,1,0),b=s.second.add(0,1,0);for(var v:lineTargets(c,a,b,1))if(visible(c,a,v.getBoundingBox().getCenter())&&touch(s,v,c.spell==Spell.STORM_RAIL?1000:20)){if(c.spell==Spell.STORM_RAIL)hit(c,v,a,true);else{effect(v,MobEffects.MOVEMENT_SLOWDOWN,30,2);if(!boss(v))pull(c,v,(c.age/20)%2==0?s.first:s.second,.4);}}}
    private static void pull(Cast c,LivingEntity v,Vec3 to,double strength){double resist=1-Math.clamp(v.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE),0,1);Vec3 d=to.subtract(v.position()).multiply(1,0,1).normalize().scale(strength*resist);v.push(d.x,0,d.z);v.hurtMarked=true;}
    private static void shove(Cast c,LivingEntity v,Vec3 from,double strength){double resist=1-Math.clamp(v.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE),0,1);Vec3 d=v.position().subtract(from).multiply(1,0,1).normalize().scale(strength*resist);v.push(d.x,.15*resist,d.z);v.hurtMarked=true;}
    static void shield(LivingEntity target,float amount,int duration){float before=target.getAbsorptionAmount();effect(target,MobEffects.ABSORPTION,duration,Math.max(0,(int)Math.ceil(amount/4)-1));target.setAbsorptionAmount(Math.max(before,amount));}
    private static boolean supportLink(State s){return s.target!=null&&s.target.isAlive()&&s.target.level()==s.c.level&&healingAlly(s.c.caster,s.target)&&s.target.distanceToSqr(s.c.caster)<=s.c.spell.range*s.c.spell.range&&visible(s.c,s.c.caster.getEyePosition(),s.target.getBoundingBox().getCenter());}
    static boolean supported(Projectile p){return p instanceof Arrow||p instanceof SpectralArrow||p instanceof Snowball;}
    private static boolean hostile(State s,Projectile p){return !(p instanceof BossSpellVisual)&&(p.getOwner()==null||allowed(s.c.caster,p.getOwner()));}
    private static boolean capture(State s,Projectile shot){if(!supported(shot)||!hostile(s,shot))return false;var tag=new net.minecraft.nbt.CompoundTag();if(!shot.save(tag))return false;s.shots.add(new StoredShot(tag,(float)Math.clamp(shot.getDeltaMovement().length(),.5,3)));shot.discard();return true;}
    private static void mirror(State s){Cast c=s.c;for(var p:c.level.getEntitiesOfClass(Projectile.class,new AABB(c.pos,c.pos).inflate(3)))if(s.shots.size()<4&&supported(p)&&hostile(s,p)&&p.position().subtract(c.pos).dot(c.dir)>-.2&&p.getDeltaMovement().dot(c.dir)<0&&visible(c,c.pos,p.position()))capture(s,p);}
    private static void magnet(State s){
        Cast c=s.c;Vec3 center=s.first.lerp(s.second,.5).add(0,1,0);
        for(var v:lineTargets(c,s.first.add(0,1,0),s.second.add(0,1,0),2.5)){
            if(!visible(c,center,v.getBoundingBox().getCenter()))continue;
            if(c.age%4==1&&!boss(v))pull(c,v,center,.34);
            if(touch(s,v,20)){effect(v,MobEffects.MOVEMENT_SLOWDOWN,35,3);Vec3 velocity=v.getDeltaMovement();damage(c,v,center,5);if(boss(v)){v.setDeltaMovement(velocity);v.hurtMarked=true;}link(c,v.getBoundingBox().getCenter(),center,1);}
        }
        if(c.age%40==1)TacticalAudio.release(c);
    }
    private static void catapult(State s){
        Cast c=s.c;Vec3 direction=c.dir.multiply(1,0,1).normalize();if(direction.lengthSqr()<.01)direction=new Vec3(0,0,1);
        s.touches.entrySet().removeIf(e->{var v=e.getKey().equals(c.owner)?c.caster:c.level.getEntity(e.getKey());return !s.launched.contains(e.getKey())&&(v==null||v.position().distanceToSqr(c.pos)>c.spell.radius*c.spell.radius);});
        for(var v:c.level.getEntitiesOfClass(LivingEntity.class,new AABB(c.pos,c.pos).inflate(c.spell.radius),e->e.isAlive()&&!e.isSpectator())){
            if(v.position().distanceToSqr(c.pos)>c.spell.radius*c.spell.radius||!visible(c,c.pos.add(0,.5,0),v.getBoundingBox().getCenter()))continue;
            if(!healingAlly(c.caster,v)){if(allowed(c.caster,v))effect(v,MobEffects.MOVEMENT_SLOWDOWN,40,3);continue;}
            if(s.launched.contains(v.getUUID()))continue;Integer armed=s.touches.get(v.getUUID());
            if(armed==null){s.touches.put(v.getUUID(),c.age);link(c,c.pos,v.getBoundingBox().getCenter(),1);continue;}
            if(c.age-armed<8)continue;
            // Clear the first head-height section before committing the launch velocity.
            Vec3 head=v.getEyePosition();Vec3 launch=direction.scale(1.45).add(0,1.5,0);
            Vec3 safe=clipLoaded(c.level,head,launch.normalize(),2,c.caster);
            if(safe.distanceToSqr(head)>2){s.launched.add(v.getUUID());v.setDeltaMovement(launch);v.fallDistance=0;v.hurtMarked=true;effect(v,MobEffects.SLOW_FALLING,120,0);SpellVisuals.send(c.level,c.spell,SpellVisuals.Stage.STRIKE,c.pos,c.pos.add(direction.scale(7)).add(0,8,0),3);TacticalAudio.release(c);}
        }
    }
    private static void whiteout(State s){
        Cast c=s.c;if(c.age%10!=1)return;
        for(var friend:SpellActions.allies(c,c.pos,c.spell.radius)){effect(friend,MobEffects.MOVEMENT_SPEED,25,1);effect(friend,MobEffects.DAMAGE_RESISTANCE,25,0);}
        for(var v:near(c.caster,c.pos,c.spell.radius))if(visible(c,c.pos.add(0,1,0),v.getBoundingBox().getCenter())){
            effect(v,MobEffects.GLOWING,25,0);effect(v,MobEffects.MOVEMENT_SLOWDOWN,25,2);
            if(v instanceof Mob mob&&!boss(v)&&mob.getTarget()!=null&&healingAlly(c.caster,mob.getTarget())&&mob.getTarget().position().distanceToSqr(c.pos)<=c.spell.radius*c.spell.radius)mob.setTarget(null);
            if(c.age%30==1){damage(c,v,c.pos,4);link(c,c.pos.add(0,2.8,0),v.getBoundingBox().getCenter(),1);}
        }
        if(c.age%40==1)TacticalAudio.release(c);
    }
    private static void bell(State s){
        Cast c=s.c;Vec3 center=c.pos.add(0,1,0);
        if(c.age%10==1)for(var ally:SpellActions.allies(c,c.pos,c.spell.radius)){ally.setAirSupply(ally.getMaxAirSupply());effect(ally,MobEffects.WATER_BREATHING,30,0);effect(ally,MobEffects.DAMAGE_RESISTANCE,30,1);}
        if(c.age%20==1)for(var v:near(c.caster,c.pos,c.spell.radius))if(visible(c,center,v.getBoundingBox().getCenter())){effect(v,MobEffects.MOVEMENT_SLOWDOWN,30,1);if(!boss(v))shove(c,v,center,.55);}
        for(var p:c.level.getEntitiesOfClass(Projectile.class,new AABB(c.pos,c.pos).inflate(c.spell.radius+2))){
            double radius=p.position().distanceTo(center);
            // Test the swept segment too: fast arrows must not skip a thin shell.
            Vec3 next=p.position().add(p.getDeltaMovement());
            if(!(p instanceof BossSpellVisual)&&s.souls<12&&hostile(s,p)&&p.getDeltaMovement().dot(center.subtract(p.position()))>0&&Math.min(radius,next.distanceTo(center))<=c.spell.radius+1&&radius>=c.spell.radius-1&&visible(c,center,p.position())){p.discard();s.souls++;link(c,p.position(),center,.5);}
        }
        if(c.age>=c.duration-1){collapseBell(s);s.done=true;}
    }
    private static void collapseBell(State s){Cast c=s.c;pulse(c,c.pos.add(0,1,0),c.spell.radius,c.spell.damage+s.souls*2);for(var v:near(c.caster,c.pos,c.spell.radius))if(visible(c,c.pos.add(0,1,0),v.getBoundingBox().getCenter())&&!boss(v))shove(c,v,c.pos,1.2);TacticalAudio.release(c);SpellVisuals.send(c.level,c.spell,SpellVisuals.Stage.STRIKE,c.pos,c.pos.add(0,1,0),c.spell.radius);}
    static boolean recast(ServerPlayer p,Spell spell){State s=active(p,spell);if(s==null||s.releasing)return false;Cast c=s.c;
        switch(spell){
            case STORM_RAIL -> {if(landing(c,p,s.second)&&clear(p,p.getEyePosition(),s.second.add(0,p.getEyeHeight(),0))){p.teleportTo(s.second.x,s.second.y,s.second.z);p.fallDistance=0;effect(p,MobEffects.SLOW_FALLING,40,0);link(c,s.first.add(0,1,0),s.second.add(0,1,0),1);}s.done=true;}
            case MIRROR_ICE -> {Vec3 origin=BeamRitual.origin(p);for(var stored:s.shots){var data=stored.data().copy();data.putBoolean("LeftOwner",false);Entity e=EntityType.loadEntityRecursive(data,c.level,java.util.function.Function.identity());if(e instanceof Projectile shot){shot.setUUID(UUID.randomUUID());shot.setOwner(p);shot.setPos(origin);shot.setDeltaMovement(p.getLookAngle().scale(stored.speed()));shot.getPersistentData().putBoolean("resonant_arcana_redirected",true);if(shot instanceof AbstractArrow arrow)arrow.pickup=AbstractArrow.Pickup.DISALLOWED;c.level.addFreshEntity(shot);}}s.shots.clear();s.done=true;}
            case PRESSURE_BELL -> {collapseBell(s);s.done=true;}
            case CHOIR_OF_THE_LOST -> {s.releasing=true;s.support=p.isShiftKeyDown();s.target=target(p,p.getEyePosition(),clipLoaded(c.level,p.getEyePosition(),p.getLookAngle(),c.spell.range,p),.5);s.releaseAge=c.age+1;c.duration=Math.max(c.duration,c.age+s.souls*10+2);}
            default -> {return false;}
        }return true;
    }
    private static void damage(Cast c,LivingEntity v,Vec3 from,float amount){
        if(amount<=0||!allowed(c.caster,v))return;
        var source=c.book==null?c.level.damageSources().indirectMagic(c.caster,c.caster):c.book.source();
        v.hurt(source,(float)(amount*SpellActions.power(c)*ArcanaConfig.DAMAGE.get()));
        SpellVisuals.send(c.level,c.spell,SpellVisuals.Stage.HIT,v.getBoundingBox().getCenter(),from,1);
    }
    private static void pulse(Cast c,Vec3 point,double radius,float amount){c.hit.clear();float old=c.weaponBonus;c.weaponBonus=amount-c.spell.damage;try{area(c,point,radius,true);burst(c,point);}finally{c.weaponBonus=old;}}
    private static void projectileImpact(net.neoforged.neoforge.event.entity.ProjectileImpactEvent event){
        var shot=event.getProjectile();
        if(shot.getPersistentData().getBoolean("resonant_arcana_redirected")&&shot.getOwner() instanceof ServerPlayer caster&&event.getRayTraceResult() instanceof EntityHitResult hit&&!allowed(caster,hit.getEntity()))event.setCanceled(true);
    }
    private static void incoming(LivingIncomingDamageEvent event){
        if(event.isCanceled()||event.getAmount()<=0||depth>0)return;
        LivingEntity victim=event.getEntity();var source=event.getSource();Entity attacker=source.getEntity();
        if(victim instanceof ExpansionConstruct construct&&construct.controller!=null){State s=construct.controller;event.setCanceled(true);if(!valid(s))return;
            if(s.c.spell==Spell.ECHO_DECOY&&(attacker!=null?allowed(s.c.caster,attacker):source.getDirectEntity() instanceof Projectile))s.stored=Math.min(48,s.stored+event.getAmount());
            else if(s.c.spell==Spell.OATHBREAKER_CHAINS&&attacker instanceof ServerPlayer friend&&source.is(DamageTypes.PLAYER_ATTACK)&&healingAlly(s.c.caster,friend)&&touch(s,friend,10)){
                float budget=Math.max(0,60*SpellActions.power(s.c)-s.spent);depth++;try{for(var target:s.marked)if(eligible(s.c,target)&&allowed(friend,target)&&budget>0){float factor=(float)(SpellActions.power(s.c)*ArcanaConfig.DAMAGE.get());if(factor<=0)break;float amount=Math.min(budget/factor,Math.min(20,event.getAmount()*.75f));damage(s.c,target,s.c.pos,amount);float spent=amount*factor;s.spent+=spent;budget-=spent;link(s.c,s.c.pos.add(0,1,0),target.getBoundingBox().getCenter(),1);}}finally{depth--;}}
            return;
        }
        for(State s:new ArrayList<>(ACTIVE))if(valid(s)){
            if(s.c.spell==Spell.AMBER_STASIS&&victim==s.c.caster&&!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)){event.setCanceled(true);return;}
            if(s.c.spell==Spell.MARTYRS_AEGIS&&victim==s.target&&supportLink(s)&&!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)){
                float amount=Math.min(event.getAmount()*.35f,Math.min(Math.max(0,20*SpellActions.power(s.c)-s.spent),Math.max(0,s.c.caster.getHealth()-1)));if(amount<=0)continue;
                s.spent+=amount;event.setAmount(event.getAmount()-amount);depth++;try{s.c.caster.setHealth(Math.max(1,s.c.caster.getHealth()-amount));}finally{depth--;}break;
            }
        }
    }
    private static void afterDamage(LivingDamageEvent.Post event){if(depth>0||event.getNewDamage()<=0)return;for(State s:ACTIVE)if(valid(s)&&s.c.spell==Spell.STOLEN_SHADOW&&!s.releasing&&event.getSource().getEntity()==s.target&&event.getEntity()!=s.target&&eligible(s.c,s.target)&&healingAlly(s.c.caster,event.getEntity())){s.stored=(12+Math.min(24,event.getNewDamage())*.75f)*(boss(s.target)?.5f:1);s.releasing=true;s.releaseAge=s.c.age+10;}}
    private static void death(LivingDeathEvent event){for(State s:ACTIVE)if(valid(s)&&s.c.spell==Spell.CHOIR_OF_THE_LOST&&!s.releasing&&s.souls<8&&event.getSource().getEntity()==s.c.caster&&allegianceAllows(s.c.caster,event.getEntity())&&event.getEntity().distanceToSqr(s.c.caster)<=s.c.spell.radius*s.c.spell.radius&&visible(s.c,s.c.caster.getEyePosition(),event.getEntity().getBoundingBox().getCenter()))s.souls++;}
    private static void healing(LivingHealEvent event){if(event.isCanceled()||depth>0||event.getAmount()<=0)return;LivingEntity healed=event.getEntity();float actual=Math.min(event.getAmount(),healed.getMaxHealth()-healed.getHealth());if(actual<=0)return;for(State s:ACTIVE)if(valid(s)&&s.c.spell==Spell.MYCELIAL_RELAY&&healed.level()==s.c.level&&healingAlly(s.c.caster,healed)){
        Vec3 near=healed.position().distanceToSqr(s.first)<9?s.first:healed.position().distanceToSqr(s.second)<9?s.second:null;if(near==null||!visible(s.c,near.add(0,.5,0),healed.getBoundingBox().getCenter()))continue;Vec3 far=near==s.first?s.second:s.first;
        for(var friend:SpellActions.allies(s.c,far,3))if(friend!=healed){float amount=(float)Math.min(actual*.5f,Math.max(0,12*SpellActions.power(s.c)*ArcanaConfig.HEALING.get()-s.spent));if(amount<=0)break;float before=friend.getHealth();depth++;try{friend.heal(amount);}finally{depth--;}s.spent+=Math.max(0,friend.getHealth()-before);}
    }}
    static void focus(Cast shot){if(shot.spell.kind!=Spell.Kind.BOLT&&shot.spell.kind!=Spell.Kind.COMET)return;State s=active(shot.caster,Spell.SPELL_PRISM);if(s==null||s.used||!clear(shot.caster,shot.pos,s.first))return;s.used=true;shot.pos=s.first;shot.travel=s.second.subtract(s.first).normalize();shot.prism=new PrismRoute(s.second,s.target);link(s.c,s.first,s.second,.5);}
    static void route(Cast shot){if(shot.prism==null||shot.prism.turned)return;var path=shot.prism;if(shot.pos.distanceToSqr(path.second)<=1.5){path.turned=true;Vec3 destination=path.target!=null&&allowed(shot.caster,path.target)&&path.target.level()==shot.level?path.target.getBoundingBox().getCenter():shot.anchor;shot.travel=destination.subtract(shot.pos).normalize();}}
    private static void prismTick(State s){Cast c=s.c;for(var it=s.paths.values().iterator();it.hasNext();){var path=it.next();if(path.shot.isRemoved()){it.remove();continue;}double speed=Math.max(.5,path.shot.getDeltaMovement().length());if(path.shot.position().distanceToSqr(path.second)<2){if(path.target!=null&&eligible(c,path.target))path.shot.setDeltaMovement(path.target.getBoundingBox().getCenter().subtract(path.shot.position()).normalize().scale(speed));it.remove();}else path.shot.setDeltaMovement(path.second.subtract(path.shot.position()).normalize().scale(speed));}
        if(s.used)return;for(var shot:c.level.getEntitiesOfClass(Projectile.class,new AABB(s.first,s.first).inflate(2)))if(supported(shot)&&shot.getOwner()==c.caster&&!shot.getPersistentData().getBoolean("resonant_arcana_redirected")&&visible(c,shot.position(),s.first)){s.used=true;shot.getPersistentData().putBoolean("resonant_arcana_redirected",true);s.paths.put(shot.getUUID(),new ProjectilePath(shot,s.second,s.target));shot.setDeltaMovement(s.second.subtract(shot.position()).normalize().scale(Math.max(.5,shot.getDeltaMovement().length())));break;}}
    private static void visual(Cast c,State s){Vec3 p=c.pos,end=p.add(0,1,0);if(Set.of(Spell.SPELL_PRISM,Spell.FOLDED_PASSAGE,Spell.STORM_RAIL,Spell.MYCELIAL_RELAY,Spell.LODESTONE_SNARE).contains(c.spell)){p=s.first;end=s.second;}else if(c.spell==Spell.MIRROR_ICE||c.spell==Spell.ECHO_DECOY||c.spell==Spell.CARAMEL_CATAPULT){end=p.add(c.dir);}else if(c.spell==Spell.MARTYRS_AEGIS&&s.target!=null){p=c.caster.getEyePosition();end=s.target.getBoundingBox().getCenter();}SpellVisuals.send(c.level,c.spell,SpellVisuals.Stage.AREA,p,end,c.spell==Spell.CHOIR_OF_THE_LOST?s.souls:Math.max(.5,c.spell.radius));}
    private static void link(Cast c,Vec3 a,Vec3 b,double size){SpellVisuals.send(c.level,c.spell,SpellVisuals.Stage.LINK,a,b,size);}
    static void cleanup(Cast c){State s=c.expansion;if(s==null)return;s.done=true;ACTIVE.remove(s);SpellVisuals.send(c.level,c.spell,SpellVisuals.Stage.RITUAL_END,c.pos,c.pos,1);if(c.spell==Spell.FOLDED_PASSAGE){SpellVisuals.send(c.level,c.spell,SpellVisuals.Stage.RITUAL_END,s.first,s.second,1);}s.shots.clear();for(var entry:s.taunted.entrySet()){Entity entity=c.level.getEntity(entry.getKey());if(entity instanceof Mob mob&&mob.getTarget()==s.construct){LivingEntity previous=entry.getValue();mob.setTarget(previous!=null&&previous!=s.construct&&previous.isAlive()&&previous.level()==c.level?previous:null);}}s.paths.clear();}
    static void clear(){for(var s:new ArrayList<>(ACTIVE))cleanup(s.c);ACTIVE.clear();depth=0;}
    private ExpansionSpells(){}
}
