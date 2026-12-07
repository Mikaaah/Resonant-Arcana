package nl.townsandkingdoms.resonantarcana;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Transient listener attenuation. Never changes or saves the player's sound settings. */
@EventBusSubscriber(modid=ResonantArcana.ID,value=Dist.CLIENT)
final class DeafenedAudio {
    private static float attenuation=1;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        boolean affected=mc.player!=null&&mc.level!=null&&mc.player.hasEffect(ArcanaEffects.DEAFENED);
        if(!affected&&attenuation==1)return;
        float target=affected?.22f:1;
        attenuation+=Math.clamp(target-attenuation,-.18f,.08f);
        if(Math.abs(attenuation-target)<.001f)attenuation=target;
        mc.getSoundManager().updateSourceVolume(SoundSource.MASTER,mc.options.getSoundSourceVolume(SoundSource.MASTER)*attenuation);
    }
    private DeafenedAudio(){}
}
