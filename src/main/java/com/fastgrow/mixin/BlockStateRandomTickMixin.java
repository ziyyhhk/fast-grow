package com.fastgrow.mixin;

import com.fastgrow.FastGrow;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs extra vanilla random ticks on growable plants, for configurable faster
 * growth (1.5x by default). Purely server-side: random ticks only happen on the
 * server, and no new blocks/items/packets are added, so vanilla clients can
 * join without installing anything.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateRandomTickMixin {

    @Inject(
            method = "randomTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V",
            at = @At("RETURN")
    )
    private void fastgrow$extraGrowthTick(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (FastGrow.isExtraTick()) {
            return;
        }
        // Read the state fresh: the vanilla tick may have changed or removed the block.
        BlockState state = level.getBlockState(pos);
        if (!FastGrow.isGrowable(state)) {
            return;
        }
        int extraTicks = FastGrow.fullExtraTicks();
        if (random.nextFloat() < FastGrow.partialExtraTickChance()) {
            extraTicks++;
        }
        if (extraTicks <= 0) {
            return;
        }
        FastGrow.noteExtraGrowthTick();
        FastGrow.setExtraTick(true);
        try {
            for (int i = 0; i < extraTicks; i++) {
                BlockState current = level.getBlockState(pos);
                if (!FastGrow.isGrowable(current)) {
                    break;
                }
                current.randomTick(level, pos, random);
            }
        } finally {
            FastGrow.setExtraTick(false);
        }
    }
}
