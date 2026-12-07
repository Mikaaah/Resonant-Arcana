package nl.townsandkingdoms.resonantarcana;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

/** Vanilla/NeoForge performs font-aware wrapping after resolving translations and GUI scale. */
@EventBusSubscriber(modid=ResonantArcana.ID,value=Dist.CLIENT)
final class SpellTooltipLayout {
    @SubscribeEvent public static void gather(RenderTooltipEvent.GatherComponents event){
        var stack=event.getItemStack();
        if(!(stack.getItem() instanceof WandItem)&&!(stack.getItem() instanceof LegendarySpellBook)&&SpellIndex.spell(stack)==null)return;
        int width=Math.max(32,Math.min(300,event.getScreenWidth()-24));
        if(event.getMaxWidth()>0)width=Math.min(width,event.getMaxWidth());
        event.setMaxWidth(width);
    }
    private SpellTooltipLayout(){}
}
