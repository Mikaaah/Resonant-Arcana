package nl.townsandkingdoms.resonantarcana;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

final class SpellVisibilityChecks {
    static void run(ServerLevel level, BiConsumer<Boolean, String> check) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());

        try {
            for (boolean lightning : new boolean[]{false, true}) {
                buffer.clear();
                ClientboundLevelParticlesPacket packet = new ClientboundLevelParticlesPacket(
                    ParticleTypes.ELECTRIC_SPARK, false, 1.0, 82.0, 3.0, 0.1F, 0.2F, 0.3F, 0.4F, 8
                );
                WandNetwork.Particles.CODEC.encode(buffer, new WandNetwork.Particles(packet, lightning));
                WandNetwork.Particles decoded = WandNetwork.Particles.CODEC.decode(buffer);
                check.accept(
                    decoded.valid()
                        && decoded.lightning() == lightning
                        && decoded.particle().getCount() == 8
                        && decoded.particle().getParticle().getType() == ParticleTypes.ELECTRIC_SPARK,
                    "particle codec preserves explicit lightning provenance: " + lightning
                );
            }
        } finally {
            buffer.release();
        }

        check.accept(AimVisibility.obscures(0.0, 0.0, 2.0, 0.0, 0.0, 1.0, 0.0), "lightning crosshair clearance remains effective");
        check.accept(!AimVisibility.obscures(0.0, 0.0, 8.0, 0.0, 0.0, 1.0, 0.0), "lightning retains distant effects");
        FakePlayer caster = FakePlayerFactory.get(level, new GameProfile(UUID.fromString("0bbe0204-96e1-4f96-9875-ecda90c58c63"), "SightTest"));
        caster.setGameMode(GameType.CREATIVE);
        caster.setPos(0.0, 81.0, 0.0);
        caster.setYRot(0.0F);
        caster.setXRot(0.0F);

        for (Spell spell : List.of(Spell.CRYO_LANCE, Spell.DOOM_BEAM, Spell.ARCANE_DEVASTATOR, Spell.GLACIAL_RUPTURE)) {
            for (int wallHeight : new int[]{1, 3}) {
                SpellEngine.clear();
                caster.removeAllEffects();
                caster.setHealth(caster.getMaxHealth());

                for (int x = -3; x <= 3; x++) {
                    for (int y = 81; y <= 84; y++) {
                        level.setBlock(new BlockPos(x, y, 3), y < 81 + wallHeight ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
                    }
                }

                Zombie target = new Zombie(EntityType.ZOMBIE, level);
                target.setNoAi(true);
                target.setPos(0.0, 81.0, 7.0);
                target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
                target.setHealth(1000.0F);
                level.addFreshEntity(target);

                try {
                    check.accept(SpellEngine.cast(caster, spell), spell + " cover fixture casts");

                    for (int t = 0; t < 240; t++) {
                        SpellEngine.tick();
                        target.invulnerableTime = 0;
                    }

                    check.accept(
                        wallHeight == 1 ? target.getHealth() < 1000.0F : target.getHealth() == 1000.0F,
                        spell + (wallHeight == 1 ? " hits over one-block cover" : " remains blocked by a full-height wall")
                    );
                } finally {
                    target.discard();
                    SpellEngine.clear();
                }
            }
        }

        for (int x = -3; x <= 3; x++) {
            for (int y = 81; y <= 84; y++) {
                level.setBlock(new BlockPos(x, y, 3), Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }
}
