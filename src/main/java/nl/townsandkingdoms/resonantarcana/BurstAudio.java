package nl.townsandkingdoms.resonantarcana;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = "resonant_arcana", bus = EventBusSubscriber.Bus.MOD)
public final class BurstAudio {
    private static final String[] EVENTS = {
        "planet_charge", "planet_descent", "planet_impact", "fortune_burst", "musou_cut", "wind_pulse", "ice_shatter"
    };

    private BurstAudio() {}

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.SOUND_EVENT, registry -> {
            for (String name : EVENTS) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath("resonant_arcana", name);
                registry.register(id, SoundEvent.createVariableRangeEvent(id));
            }
        });
    }

    static void play(ServerLevel level, Vec3 point, String name, float volume, float pitch) {
        SpellAudio.world(level, point, "resonant_arcana:" + name, volume, pitch);
    }
}
