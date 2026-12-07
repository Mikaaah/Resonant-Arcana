package nl.townsandkingdoms.resonantarcana;

import io.redspace.ironsspellbooks.registries.ParticleRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Separate choreography for each tactical mechanic. Filled geometry is rendered by TacticalSurfaces. */
final class ExpansionEffects {
    static void visual(ClientLevel l,Spell s,SpellVisuals.Stage stage,Vec3 p,Vec3 end,double size){
        TacticalSurfaces.update(l,s,stage,p,end,size);if(stage==SpellVisuals.Stage.RITUAL_END)return;
        int color=s==Spell.OATHBREAKER_CHAINS?0xff6d35:s==Spell.CARAMEL_CATAPULT?0xffb452:s.theme.color;
        double time=l.getGameTime()*.09;
        if(stage==SpellVisuals.Stage.LINK){
            if(s==Spell.OATHBREAKER_CHAINS){chain(l,s,p,end,color,time);return;}
            if(s==Spell.CARAMEL_CATAPULT){for(int arm=0;arm<3;arm++)for(int i=0;i<18;i++){double t=i/17.0,a=t*10+arm*2.094;point(l,s,p.lerp(end,t).add(Math.cos(a)*.35,0,Math.sin(a)*.35),Vec3.ZERO,color);}return;}
            if(s==Spell.STOLEN_SHADOW){claws(l,s,p,end,color);return;}
            if(s==Spell.WHITEOUT_HUNT){claws(l,s,end.add(0,1.3,0),end,0xd4f4ff);return;}
            line(l,s,p,end,color);return;
        }
        if(stage==SpellVisuals.Stage.STRIKE&&s==Spell.CARAMEL_CATAPULT){
            for(int i=0;i<128;i++){double t=i/127.0;Vec3 q=p.lerp(end,t).add(0,Math.sin(t*Math.PI)*2.5,0);point(l,s,q,new Vec3(0,.04,0),i%3==0?0xffe5a0:color);}return;
        }
        if(stage==SpellVisuals.Stage.STRIKE&&s==Spell.PRESSURE_BELL){for(int ring=0;ring<3;ring++)ring(l,s,p.add(0,.25+ring*.35,0),size,0x8ae8ff,time);return;}
        if(stage==SpellVisuals.Stage.HIT||stage==SpellVisuals.Stage.IMPACT){
            if(s==Spell.STOLEN_SHADOW){claws(l,s,p.add(-1,1,0),p.add(1,-.5,0),0xd59cff);return;}
            for(int i=0;i<48;i++){double a=i*2.39996,y=1-2*(i+.5)/48,r=Math.sqrt(1-y*y);Vec3 v=new Vec3(Math.cos(a)*r,y,Math.sin(a)*r);point(l,s,p.add(v.scale(size*.25)),v.scale(.15),color);}return;
        }
        if(stage==SpellVisuals.Stage.CHARGE||stage==SpellVisuals.Stage.CAST||stage==SpellVisuals.Stage.RITUAL_TARGET){
            // Distinct charges: no common floor circle shared by all twenty spells.
            switch(s){
                case FOLDED_PASSAGE,ORBIT_EXCHANGE -> {Vec3 side=side(end.subtract(p));for(int arm=0;arm<2;arm++)for(int i=0;i<40;i++){double t=i/39.0,a=time+arm*Math.PI+t*7;point(l,s,p.add(side.scale(Math.cos(a)*(.8-t*.6))).add(0,Math.sin(a)*(.8-t*.6),t*.4),Vec3.ZERO,color);}}
                case LODESTONE_SNARE,STORM_RAIL -> {for(int i=0;i<32;i++){double t=i/31.0;point(l,s,p.lerp(end,t).add(Math.sin(i*9+time)*.2,Math.cos(i*7-time)*.2,0),Vec3.ZERO,i%2==0?0xf44055:0x67adff);}}
                case ECHO_DECOY,CHOIR_OF_THE_LOST -> {for(int i=0;i<32;i++){double a=i*Math.PI/16+time;NativeSpellEffects.point(l,ParticleTypes.SCULK_SOUL,p.add(Math.cos(a)*.7,Math.sin(a)*.7,0),new Vec3(0,.03,0),12,false);}}
                case WHITEOUT_HUNT,MIRROR_ICE -> {for(int arm=0;arm<6;arm++)for(int i=0;i<8;i++){double a=arm*Math.PI/3,r=i*.09;point(l,s,p.add(Math.cos(a)*r,Math.sin(a)*r,0),Vec3.ZERO,0xd2f5ff);}}
                case OATHBREAKER_CHAINS -> chain(l,s,p,end,0xff954c,time);
                default -> {for(int arm=0;arm<3;arm++)for(int i=0;i<12;i++){double t=i/11.0,a=arm*Math.PI*2/3+time+t*3;point(l,s,p.add(Math.cos(a)*(.6-t*.4),t-.5,Math.sin(a)*(.6-t*.4)),Vec3.ZERO,color);}}
            }return;
        }
        if(stage!=SpellVisuals.Stage.AREA)return;
        switch(s){
            case SPELL_PRISM -> {diamond(l,s,p,color,time);diamond(l,s,end,color,-time);line(l,s,p,end,color);}
            case FOLDED_PASSAGE -> {portal(l,s,p,end,color,time);portal(l,s,end,p,0xdbc4ff,-time);}
            case STORM_RAIL -> {line(l,s,p.add(0,.3,0),end.add(0,.3,0),color);diamond(l,s,p.add(0,.5,0),color,time);diamond(l,s,end.add(0,.5,0),color,-time);}
            case LODESTONE_SNARE -> {
                Vec3 axis=end.subtract(p).normalize(),side=side(axis);
                for(int arm=0;arm<5;arm++)for(int i=0;i<40;i++){double t=i/39.0,a=arm*Math.PI*2/5+time+t*6;Vec3 q=p.lerp(end,t).add(0,.9,0).add(side.scale(Math.cos(a)*Math.sin(t*Math.PI)*1.3)).add(0,Math.sin(a)*Math.sin(t*Math.PI)*.65,0);point(l,s,q,axis.scale(Math.sin(time)*.035),t<.5?0xf24b64:0x66bdff);}
            }
            case MYCELIAL_RELAY -> {ring(l,s,p,3,color,time);ring(l,s,end,3,color,-time);for(int arm=0;arm<2;arm++)for(int i=0;i<32;i++){double t=i/31.0;point(l,s,p.lerp(end,t).add(Math.sin(t*12+time+arm*Math.PI)*.18,.4+Math.sin(t*Math.PI)*.8,0),Vec3.ZERO,arm==0?0x97eb91:0xf1bd83);}}
            case MIRROR_ICE -> {Vec3 axis=end.subtract(p).normalize(),side=side(axis),up=side.cross(axis);for(int arm=0;arm<6;arm++)for(int i=0;i<16;i++){double a=arm*Math.PI/3,r=i*.1;point(l,s,p.add(side.scale(Math.cos(a)*r)).add(up.scale(Math.sin(a)*r)),Vec3.ZERO,0xb8f1ff);}for(int i=0;i<64;i++){double a=i*Math.PI/32;point(l,s,p.add(side.scale(Math.cos(a)*1.7)).add(up.scale(Math.sin(a)*1.7)),Vec3.ZERO,color);}}
            case AMBER_STASIS -> {for(int i=0;i<80;i++){double y=1-2*(i+.5)/80,a=i*2.39996,r=Math.sqrt(1-y*y);point(l,s,p.add(Math.cos(a)*r*.8,1+y*1.3,Math.sin(a)*r*.8),Vec3.ZERO,0xffbb42);}}
            case PRESSURE_BELL -> {for(int ring=0;ring<4;ring++){double y=ring*1.2,r=Math.sqrt(Math.max(0,25-(y-1)*(y-1)));ring(l,s,p.add(0,y,0),r,ring%2==0?0x52e0e8:0xa3dbff,time*(ring%2==0?1:-1));}for(int i=0;i<24;i++){double a=i*2.39996;NativeSpellEffects.point(l,ParticleTypes.BUBBLE_POP,p.add(Math.cos(a)*4.8,1+(i%4)*.5,Math.sin(a)*4.8),new Vec3(0,.05,0),12,false);}}
            case ECHO_DECOY -> {
                Vec3 forward=end.subtract(p).multiply(1,0,1).normalize(),side=side(forward);
                for(int rib=0;rib<5;rib++)for(int i=0;i<14;i++){double a=-Math.PI+i*Math.PI/13;Vec3 q=p.add(side.scale(Math.cos(a)*(.28+rib*.015))).add(forward.scale(Math.sin(a)*.18)).add(0,.9+rib*.11,0);point(l,s,q,Vec3.ZERO,rib%2==0?0x29d9df:0x8b80f8);}
                for(int sign:new int[]{-1,1})point(l,s,p.add(side.scale(sign*.12)).add(forward.scale(.245)).add(0,1.75,0),Vec3.ZERO,0x9fffff);
                for(int ring=0;ring<2;ring++)for(int i=0;i<40;i++){double a=i*Math.PI/20,r=(time*.4+ring*.7)%2.7;point(l,s,p.add(Math.cos(a)*r,.05,Math.sin(a)*r),Vec3.ZERO,0x126c80);}
            }
            case STOLEN_SHADOW -> {for(int arm=0;arm<3;arm++)for(int i=0;i<20;i++){double t=i/19.0,a=arm*2.094+time+t*5;point(l,s,p.add(Math.cos(a)*(.8-t*.35),t*2,Math.sin(a)*(.8-t*.35)),Vec3.ZERO,i%3==0?0x1a102c:0xb47ad4);}ring(l,s,p,.95,0x352244,time);}
            case CHOIR_OF_THE_LOST -> {int souls=(int)Math.clamp(size,0,8);for(int n=0;n<souls;n++){double a=time+n*Math.PI*2/Math.max(1,souls);Vec3 q=p.add(Math.cos(a)*2,1.8+Math.sin(a*2)*.3,Math.sin(a)*2);NativeSpellEffects.point(l,ParticleTypes.SCULK_SOUL,q,new Vec3(0,.015,0),14,false);for(int i=0;i<8;i++)point(l,s,q.add(Math.cos(a-i*.1)*i*.025,-i*.035,Math.sin(a-i*.1)*i*.025),Vec3.ZERO,0x81c7ec);}}
            case WHITEOUT_HUNT -> {ring(l,s,p,8,0xa9dcf5,time);for(int i=0;i<96;i++){double a=i*2.39996+time,r=8*Math.sqrt((i+.5)/96);NativeSpellEffects.point(l,ParticleTypes.SNOWFLAKE,p.add(Math.cos(a)*r,.4+(i%11)*.4,Math.sin(a)*r),new Vec3(-Math.sin(a)*.2,-.04,Math.cos(a)*.2),16,false);}for(int sign:new int[]{-1,1})for(int i=0;i<20;i++)point(l,s,p.add(sign*.45,.1,i*.35-3),Vec3.ZERO,0xc5efff);}
            case MARTYRS_AEGIS -> {line(l,s,p,end,color);for(int arm=0;arm<4;arm++){double a=arm*Math.PI/2+time*.1;line(l,s,end.add(Math.cos(a)*.8,-1,Math.sin(a)*.8),end.add(Math.cos(a)*.8,1,Math.sin(a)*.8),0xffeaba);}}
            case OATHBREAKER_CHAINS -> {ring(l,s,p,1.5,color,time);for(int i=0;i<12;i++)point(l,s,p.add(Math.sin(time+i)*.18,i*.16,Math.cos(time+i)*.18),new Vec3(0,.02,0),color);}
            case CARAMEL_CATAPULT -> {ring(l,s,p,2.5,0xffd27c,time);for(int arm=0;arm<4;arm++)for(int i=0;i<18;i++){double t=i/17.0,a=arm*Math.PI/2+t*2+time;point(l,s,p.add(Math.cos(a)*(1.4-t),.2+t*.7,Math.sin(a)*(1.4-t)),Vec3.ZERO,i%3==0?0xffe2a0:0xb56a2b);}}
            case CINDER_FUSE -> {for(int i=0;i<26;i++){double a=i*Math.PI/13;point(l,s,p.add(Math.cos(a)*.55,i%2*.15,Math.sin(a)*.55),new Vec3(0,.08,0),0xffa12b);}}
            case ARCANE_HAND -> {for(int finger=0;finger<5;finger++)for(int i=0;i<8;i++){double t=i/7.0;point(l,s,p.add((finger-2)*.15,1.5+t*.65,.6+Math.sin(t*Math.PI)*.2),Vec3.ZERO,0xbdc7ff);}}
            case FALLOUT_BLOOM -> {for(int petal=0;petal<6;petal++)for(int i=0;i<12;i++){double t=i/11.0,a=petal*Math.PI/3;point(l,s,p.add(Math.cos(a)*t*2,Math.sin(t*Math.PI)*.7,Math.sin(a)*t*2),Vec3.ZERO,0x92f853);}}
            default -> ring(l,s,p,Math.max(1,Math.min(8,s.radius)),color,time);
        }
    }
    private static Vec3 side(Vec3 a){Vec3 s=a.cross(new Vec3(0,1,0)).normalize();return s.lengthSqr()<.01?new Vec3(1,0,0):s;}
    private static void claws(ClientLevel l,Spell s,Vec3 a,Vec3 b,int c){for(int claw=0;claw<3;claw++)for(int i=0;i<40;i++){double t=i/39.0;point(l,s,a.lerp(b,t).add((claw-1)*.2,Math.sin(t*Math.PI)*.25,0),Vec3.ZERO,c);}}
    private static void chain(ClientLevel l,Spell s,Vec3 a,Vec3 b,int c,double time){Vec3 axis=b.subtract(a).normalize(),side=side(axis),up=side.cross(axis);int n=(int)Math.clamp(a.distanceTo(b)*3,3,30);for(int link=0;link<n;link++)for(int i=0;i<8;i++){double angle=i*Math.PI/4;Vec3 offset=(link%2==0?side:up).scale(Math.cos(angle)*.11).add(axis.scale(Math.sin(angle)*.18));point(l,s,a.lerp(b,(link+.5)/n).add(offset).add(0,-Math.sin((link+.5)/n*Math.PI)*.25,0),Vec3.ZERO,c);}}
    private static void line(ClientLevel l,Spell s,Vec3 a,Vec3 b,int c){int n=(int)Math.clamp(a.distanceTo(b)*4,8,64);for(int i=0;i<=n;i++)point(l,s,a.lerp(b,i/(double)n),Vec3.ZERO,c);}
    private static void ring(ClientLevel l,Spell s,Vec3 p,double r,int c,double time){for(int i=0;i<48;i++){double a=i*Math.PI/24+time;point(l,s,p.add(Math.cos(a)*r,.08,Math.sin(a)*r),Vec3.ZERO,c);}}
    private static void portal(ClientLevel l,Spell s,Vec3 p,Vec3 end,int c,double time){Vec3 side=side(end.subtract(p));for(int band=0;band<2;band++)for(int i=0;i<64;i++){double a=i*Math.PI/32+time*(band==0?1:-1);Vec3 q=p.add(side.scale(Math.cos(a)*(.98+band*.12))).add(0,1.25+Math.sin(a)*(1.25+band*.15),0);point(l,s,q,side.scale(Math.sin(a)*.02),c);if(i%8==0)NativeSpellEffects.point(l,ParticleTypes.REVERSE_PORTAL,q,Vec3.ZERO,14,false);}}
    private static void diamond(ClientLevel l,Spell s,Vec3 p,int c,double time){for(int i=0;i<32;i++){double t=i/8.0;int edge=i/8;double u=t-edge;Vec3 v=switch(edge){case 0->new Vec3(u*.4,(1-u)*.7,0);case 1->new Vec3((1-u)*.4,-u*.7,0);case 2->new Vec3(-u*.4,-(1-u)*.7,0);default->new Vec3(-(1-u)*.4,u*.7,0);};point(l,s,p.add(v.yRot((float)time)),Vec3.ZERO,c);}}
    private static void point(ClientLevel l,Spell s,Vec3 p,Vec3 velocity,int c){
        var particle=switch(s){case LODESTONE_SNARE -> ParticleTypes.ELECTRIC_SPARK;case STORM_RAIL -> ParticleRegistry.ELECTRICITY_PARTICLE.get();case CINDER_FUSE -> ParticleRegistry.EMBER_PARTICLE.get();case BLOOD_PRICE -> ParticleRegistry.BLOOD_PARTICLE.get();case FALLOUT_BLOOM -> ParticleRegistry.ACID_BUBBLE_PARTICLE.get();case MYCELIAL_RELAY -> ParticleTypes.HAPPY_VILLAGER;case STOLEN_SHADOW -> ParticleTypes.SMOKE;case WHITEOUT_HUNT,MIRROR_ICE -> ParticleRegistry.SNOWFLAKE_PARTICLE.get();case ECHO_DECOY,CHOIR_OF_THE_LOST -> ParticleRegistry.SOUL_FIRE_PARTICLE.get();case AMBER_STASIS,CARAMEL_CATAPULT,OATHBREAKER_CHAINS,MARTYRS_AEGIS -> ParticleRegistry.WISP_PARTICLE.get();default -> ParticleTypes.END_ROD;};
        NativeSpellEffects.tinted(l,particle,p,velocity,18,c,.7f);
    }
    private ExpansionEffects(){}
}
