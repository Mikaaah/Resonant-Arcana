package nl.townsandkingdoms.resonantarcana;

import net.minecraft.nbt.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.*;

/** Real, temporary display geometry: no placed blocks, item drops or permanent entities. */
final class TacticalProps {
    static void block(SpellEngine.Cast c,BlockState state,Vec3 p,float x,float y,float z){
        var prop=new SpellCentrepieces.Prop(SpellCentrepieces.PROP.get(),c.level);
        var tag=new CompoundTag();tag.put("block_state",NbtUtils.writeBlockState(state));tag.putFloat("view_range",1);tag.putFloat("width",4);tag.putFloat("height",5);tag.putInt("teleport_duration",2);
        var transform=new com.mojang.math.Transformation(new Vector3f(-x/2,0,-z/2),new Quaternionf(),new Vector3f(x,y,z),new Quaternionf());
        tag.put("transformation",com.mojang.math.Transformation.EXTENDED_CODEC.encodeStart(NbtOps.INSTANCE,transform).getOrThrow());
        prop.configure(tag);prop.setPos(p);if(c.level.addFreshEntity(prop))c.centrepieces.add(prop);
    }
    static void magnets(SpellEngine.Cast c,Vec3 a,Vec3 b){
        for(var p:new Vec3[]{a,b}){block(c,Blocks.DEEPSLATE_TILES.defaultBlockState(),p,.8f,.3f,.8f);block(c,Blocks.IRON_BLOCK.defaultBlockState(),p.add(0,.3,0),.5f,1.15f,.5f);block(c,(p==a?Blocks.REDSTONE_BLOCK:Blocks.LAPIS_BLOCK).defaultBlockState(),p.add(0,1.45,0),.7f,.35f,.7f);}
    }
    static void catapult(SpellEngine.Cast c,Vec3 p,Vec3 direction){
        block(c,Blocks.HONEY_BLOCK.defaultBlockState(),p,4.4f,.18f,4.4f);
        block(c,Blocks.HONEY_BLOCK.defaultBlockState(),p.add(0,.2,0),1.6f,.14f,1.6f);
        for(int sign:new int[]{-1,1})block(c,Blocks.BROWN_TERRACOTTA.defaultBlockState(),p.add(sign*1.25,.18,0),.18f,.8f,.65f);
    }
    private TacticalProps(){}
}
