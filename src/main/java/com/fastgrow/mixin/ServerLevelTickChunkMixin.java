package com.fastgrow.mixin;

import com.fastgrow.FastGrow;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * After a chunk is random-ticked, hand out extra growth attempts in sections
 * that contain farm plants. Without this, growth only happens when a vanilla
 * random tick happens to land on a crop, which is rare (about once a minute
 * per crop), so the multiplier feels like it has a cooldown.
 *
 * Optimized: early exits, a palette check per section, direct section block
 * access, and no allocations until a farm plant is actually found. Only runs
 * near players (configurable), and everywhere when nobody is online.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelTickChunkMixin {

    @Inject(method = "tickChunk", at = @At("RETURN"))
    private void fastgrow$extraFarmTicks(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        if (FastGrow.isExtraTick()) {
            return;
        }
        int picks = FastGrow.extraRandomTicks();
        if (picks <= 0) {
            return;
        }
        ServerLevel level = (ServerLevel) (Object) this;
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        if (!hasPlayerNear(level, minX + 8, minZ + 8)) {
            return;
        }
        LevelChunkSection[] sections = chunk.getSections();
        RandomSource random = level.getRandom();
        for (int index = 0; index < sections.length; index++) {
            LevelChunkSection section = sections[index];
            if (section == null || section.hasOnlyAir() || !section.maybeHas(FastGrow.FARM_PLANT)) {
                continue;
            }
            int minY = chunk.getSectionYFromSectionIndex(index) << 4;
            for (int i = 0; i < picks; i++) {
                int x = random.nextInt(16);
                int y = random.nextInt(16);
                int z = random.nextInt(16);
                BlockState state = section.getBlockState(x, y, z);
                if (!FastGrow.isFarmPlant(state)) {
                    continue;
                }
                // Not guarded: the BlockState mixin adds the configured multiplier on top.
                state.randomTick(level, new BlockPos(minX + x, minY + y, minZ + z), random);
            }
        }
    }

    private static boolean hasPlayerNear(ServerLevel level, double x, double z) {
        int radius = FastGrow.playerRadius();
        if (radius <= 0) {
            return true;
        }
        java.util.List<ServerPlayer> players = level.players();
        if (players.isEmpty()) {
            return true;
        }
        double radiusSq = (double) radius * radius;
        for (ServerPlayer player : players) {
            double dx = player.getX() - x;
            double dz = player.getZ() - z;
            if (dx * dx + dz * dz <= radiusSq) {
                return true;
            }
        }
        return false;
    }
}
