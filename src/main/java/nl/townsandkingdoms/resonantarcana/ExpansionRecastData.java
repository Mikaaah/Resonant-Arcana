package nl.townsandkingdoms.resonantarcana;

import io.redspace.ironsspellbooks.api.spells.ICastDataSerializable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/** Recast permission never owns world state; active casts are checked again on every use. */
public final class ExpansionRecastData implements ICastDataSerializable {
    public ExpansionRecastData(){}
    @Override public void reset(){}
    @Override public void writeToBuffer(FriendlyByteBuf buffer){}
    @Override public void readFromBuffer(FriendlyByteBuf buffer){}
    @Override public CompoundTag serializeNBT(HolderLookup.Provider provider){return new CompoundTag();}
    @Override public void deserializeNBT(HolderLookup.Provider provider,CompoundTag tag){}
}
