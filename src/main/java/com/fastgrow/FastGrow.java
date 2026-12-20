package com.fastgrow;

import net.fabricmc.api.ModInitializer;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FastGrow implements ModInitializer {
    public static final String MOD_ID = "fastgrow";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /**
     * 1.5x growth speed is achieved by running one extra vanilla random tick
     * with 50% probability: expected ticks = 1 + 0.5 = 1.5.
     */
    public static final float EXTRA_TICK_CHANCE = 0.5F;

    private static final ThreadLocal<Boolean> EXTRA_TICK = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Override
    public void onInitialize() {
        LOGGER.info("Fast Grow initialized: crops grow {}x faster (server-side only)", 1.0F + EXTRA_TICK_CHANCE);
    }

    public static boolean isExtraTick() {
        return EXTRA_TICK.get();
    }

    public static void setExtraTick(boolean value) {
        EXTRA_TICK.set(value);
    }

    /**
     * Every bonemealable plant (crops, stems, nether wart, cocoa, berries, sugar cane,
     * bamboo, kelp, saplings, mushrooms) plus cactus.
     */
    public static boolean isGrowable(BlockState state) {
        return state.getBlock() instanceof BonemealableBlock || state.getBlock() instanceof CactusBlock;
    }
}
