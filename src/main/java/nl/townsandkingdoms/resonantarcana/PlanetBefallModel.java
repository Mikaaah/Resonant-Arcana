package nl.townsandkingdoms.resonantarcana;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = "resonant_arcana", bus = EventBusSubscriber.Bus.MOD)
final class PlanetBefallModel {
    private static Block meteor;

    private PlanetBefallModel() {}

    @SubscribeEvent
    static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> {
            meteor = new Block(BlockBehaviour.Properties.of()
                .noCollission().noOcclusion().noLootTable().strength(-1f, 3_600_000f));
            helper.register(ResourceLocation.fromNamespaceAndPath("resonant_arcana", "planet_befall_meteor"), meteor);
        });
    }

    static Block block() {
        if (meteor == null) {
            throw new IllegalStateException("Planet Befall model has not been registered");
        }
        return meteor;
    }
}
