package nl.townsandkingdoms.resonantarcana;

import java.util.*;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.network.SyncManaPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Stationary, mana-sustained flower and three invulnerable shield planes. */
final class RhoAias {
    static final int PETALS=7,SHIELDS=3;
    static final float MANA_PER_SECOND=20;
    static final double REACH=3.5,RADIUS=6,GAP=1.15,MOVEMENT_TOLERANCE=.06;
    static final class State {
        final SpellEngine.Cast c;final Vec3 anchor;Vec3 center,normal,side,up;
        boolean blocked,closed;long lastWorldHit=-100;
        State(SpellEngine.Cast c){this.c=c;anchor=c.caster.position();}
    }
    private record Contact(State s,Vec3 point,double t){}
    private static final Map<UUID,State> ACTIVE=new LinkedHashMap<>();
    static void register(){NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST,RhoAias::incoming);NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST,RhoAias::projectileImpact);}
    static State active(ServerPlayer p){return ACTIVE.get(p.getUUID());}
    static boolean canStart(ServerPlayer p){State s=active(p);return (s==null||!valid(s))&&MagicData.getPlayerMagicData(p).getMana()>=MANA_PER_SECOND/20;}
    static double outline(double angle){return RADIUS*(.72+.28*(.5+.5*Math.cos(PETALS*angle)));}
    static double shieldRadius(int layer){return RADIUS-layer*.35;}
    static boolean begin(SpellEngine.Cast c){
        if(!canStart(c.caster))return false;State s=new State(c);c.duration=Integer.MAX_VALUE;ACTIVE.put(c.owner,s);orient(s);sync(s,SpellVisuals.Stage.AREA,s.center);return true;
    }
    private static boolean valid(State s){return !s.closed&&s.c.caster.isAlive()&&!s.c.caster.isRemoved()&&s.c.caster.level()==s.c.level&&s.anchor.distanceToSqr(s.c.caster.position())<=MOVEMENT_TOLERANCE*MOVEMENT_TOLERANCE&&MagicData.getPlayerMagicData(s.c.caster).getMana()>0;}
    private static void orient(State s){
        var c=s.c;s.normal=c.caster.getLookAngle().normalize();s.side=s.normal.cross(new Vec3(0,1,0)).normalize();if(s.side.lengthSqr()<.01)s.side=new Vec3(1,0,0);s.up=s.side.cross(s.normal).normalize();
        Vec3 origin=c.caster.getEyePosition().add(0,3.55,0),end=SpellEngine.clipLoaded(c.level,origin,s.normal,REACH+SHIELDS*GAP,c.caster);
        // Never compress four shield planes into a wall. Aim into open space to project again.
        s.blocked=origin.distanceToSqr(end)<Math.pow(REACH+SHIELDS*GAP-.1,2);s.center=origin.add(s.normal.scale(REACH));c.pos=s.center;
    }
    static boolean tick(SpellEngine.Cast c){
        State s=ACTIVE.get(c.owner);if(s==null||s.c!=c||!valid(s))return false;
        var data=MagicData.getPlayerMagicData(c.caster);float cost=MANA_PER_SECOND/20;
        if(data.getMana()<cost)return false;data.setMana(Math.max(0,data.getMana()-cost));
        if(c.age%5==1||data.getMana()<=0)PacketDistributor.sendToPlayer(c.caster,new SyncManaPacket(data));
        if(data.getMana()<=0)return false;orient(s);
        if(c.age%2==1)sync(s,s.blocked?SpellVisuals.Stage.RITUAL_END:SpellVisuals.Stage.AREA,s.center);
        if(s.blocked)return true;
        var mid=s.center.add(s.normal.scale(SHIELDS*GAP/2));
        for(var p:c.level.getEntitiesOfClass(Projectile.class,new AABB(mid,mid).inflate(RADIUS+SHIELDS*GAP+4),v->!v.isRemoved()&&hostile(s,v))){
            Vec3 now=p.position(),before=new Vec3(p.xo,p.yo,p.zo);Contact contact=crossing(s,before,now);
            if(contact==null)contact=crossing(s,now,now.add(p.getDeltaMovement()));
            if(contact!=null)intercept(contact,p);
        }
        return true;
    }
    private static boolean hostile(State s,Projectile p){return !(p instanceof BossSpellVisual)&&(p.getOwner()==null||SpellEngine.allowed(s.c.caster,p.getOwner()));}
    private static Contact crossing(State s,Vec3 from,Vec3 to){
        if(!valid(s)||s.blocked)return null;Contact best=null;
        for(int layer=0;layer<=SHIELDS;layer++){
            Vec3 center=s.center.add(s.normal.scale(layer*GAP));double a=from.subtract(center).dot(s.normal),b=to.subtract(center).dot(s.normal);
            if(a<=.001||b>.001||a-b<1e-7)continue;double t=a/(a-b);Vec3 point=from.lerp(to,t),offset=point.subtract(center);
            double x=offset.dot(s.side),y=offset.dot(s.up),limit=layer==0?outline(Math.atan2(y,x)):shieldRadius(layer);
            if(x*x+y*y>limit*limit||!SpellEngine.visible(s.c,s.c.caster.getEyePosition(),point))continue;
            if(best==null||t<best.t)best=new Contact(s,point,t);
        }
        return best;
    }
    private static boolean intercept(Contact hit,Projectile p){impact(hit.s,hit.point);p.discard();return true;}
    private static void projectileImpact(ProjectileImpactEvent event){
        if(event.isCanceled())return;var p=event.getProjectile();Vec3 from=p.position(),to=event.getRayTraceResult().getLocation();
        var contacts=new ArrayList<Contact>();for(var s:ACTIVE.values())if(s.c.level==p.level()&&hostile(s,p)){Contact hit=crossing(s,from,to);if(hit!=null)contacts.add(hit);}
        contacts.sort(Comparator.comparingDouble(Contact::t));for(var hit:contacts)if(intercept(hit,p)){event.setCanceled(true);return;}
    }
    private static void incoming(LivingIncomingDamageEvent event){
        if(event.isCanceled()||event.getAmount()<=0)return;
        LivingEntity victim=event.getEntity();var source=event.getSource();var attacker=source.getEntity();Vec3 from=source.getSourcePosition();
        if(source.getDirectEntity() instanceof Projectile projectile&&projectile.getOwner()!=null)from=projectile.getOwner().getBoundingBox().getCenter();
        if(from==null||(attacker==null&&!(source.getDirectEntity() instanceof Projectile)))return;
        for(var s:ACTIVE.values()){
            if(s.c.level!=victim.level()||!SpellEngine.healingAlly(s.c.caster,victim)||victim.distanceToSqr(s.c.caster)>144)continue;
            if(attacker!=null&&!SpellEngine.allowed(s.c.caster,attacker))continue;
            Contact hit=crossing(s,from,victim.getBoundingBox().getCenter());
            if(hit!=null){impact(s,hit.point);event.setAmount(0);event.setCanceled(true);return;}
        }
    }
    private static void impact(State s,Vec3 at){
        long time=s.c.level.getGameTime();if(time-s.lastWorldHit<3)return;
        SpellAudio.world(s.c.level,at,TacticalAudio.id(Spell.RHO_AIAS,"impact"),.8f,1);s.lastWorldHit=time;sync(s,SpellVisuals.Stage.HIT,at);
    }
    private static void sync(State s,SpellVisuals.Stage stage,Vec3 point){
        Vec3 end=point.add(s.normal);var v=new WandNetwork.Visual(Spell.RHO_AIAS.ordinal(),stage.ordinal(),point.x,point.y,point.z,end.x,end.y,end.z,SHIELDS);
        if(IntegrationChecks.enabled())IntegrationChecks.visual(v);
        PacketDistributor.sendToPlayersNear(s.c.level,null,point.x,point.y,point.z,96,new WandNetwork.RhoFocus(s.c.caster.getId(),SHIELDS,v));
    }
    static void cleanup(SpellEngine.Cast c){if(c.spell!=Spell.RHO_AIAS)return;State s=ACTIVE.get(c.owner);if(s==null||s.c!=c)return;sync(s,SpellVisuals.Stage.RITUAL_END,s.center);s.closed=true;ACTIVE.remove(c.owner);}
    private RhoAias(){}
}
