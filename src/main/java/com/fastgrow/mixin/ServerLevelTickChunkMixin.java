package com.fastgrow.mixin;

import com.fastgrow.FastGrow;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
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
 * Cost is tiny: a palette check per section, and a few block lookups only in
 * sections that actually contain crops.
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
        RandomSource random = level.getRandom();
        LevelChunkSection[] sections = chunk.getSections();
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        for (int index = 0; index < sections.length; index++) {
            LevelChunkSection section = sections[index];
            if (section == null || section.hasOnlyAir() || !section.maybeHas(FastGrow::isFarmPlant)) {
                continue;
            }
            int minY = chunk.getSectionYFromSectionIndex(index) << 4;
            for (int i = 0; i < picks; i++) {
                BlockPos pos = new BlockPos(minX + random.nextInt(16), minY + random.nextInt(16), minZ + random.nextInt(16));
                BlockState state = chunk.getBlockState(pos);
                if (!FastGrow.isFarmPlant(state)) {
                    continue;
                }
                // Not guarded: the BlockState mixin adds the configured multiplier on top.
                state.randomTick(level, pos, random);
            }
        }
    }
}
