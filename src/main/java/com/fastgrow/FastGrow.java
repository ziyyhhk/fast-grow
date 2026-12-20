package com.fastgrow;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class FastGrow implements ModInitializer {
    public static final String MOD_ID = "fastgrow";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final String CONFIG_FILE = "fastgrow.properties";
    public static final String CONFIG_KEY = "growth-multiplier";
    public static final float DEFAULT_MULTIPLIER = 1.5F;
    public static final float MIN_MULTIPLIER = 1.0F;
    public static final float MAX_MULTIPLIER = 100.0F;

    private static float multiplier = DEFAULT_MULTIPLIER;
    private static final ThreadLocal<Boolean> EXTRA_TICK = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Override
    public void onInitialize() {
        loadConfig();
        LOGGER.info("Fast Grow initialized: growth multiplier {}x (server-side only)", multiplier);
    }

    private static void loadConfig() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE);
        Properties properties = new Properties();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                properties.load(reader);
            } catch (IOException e) {
                LOGGER.warn("Could not read config {}, using defaults", path, e);
            }
        } else {
            properties.setProperty(CONFIG_KEY, Float.toString(DEFAULT_MULTIPLIER));
            try {
                Files.createDirectories(path.getParent());
                try (Writer writer = Files.newBufferedWriter(path)) {
                    properties.store(writer, "Fast Grow - " + CONFIG_KEY + ": how many times faster crops grow (1.0 = vanilla, default 1.5)");
                }
            } catch (IOException e) {
                LOGGER.warn("Could not write config {}", path, e);
            }
        }
        multiplier = clamp(parseMultiplier(properties.getProperty(CONFIG_KEY)));
    }

    private static float parseMultiplier(String raw) {
        if (raw == null) {
            return DEFAULT_MULTIPLIER;
        }
        try {
            return Float.parseFloat(raw.trim());
        } catch (NumberFormatException e) {
            LOGGER.warn("Invalid {} '{}', using {}", CONFIG_KEY, raw, DEFAULT_MULTIPLIER);
            return DEFAULT_MULTIPLIER;
        }
    }

    private static float clamp(float value) {
        if (Float.isNaN(value)) {
            return DEFAULT_MULTIPLIER;
        }
        return Math.max(MIN_MULTIPLIER, Math.min(MAX_MULTIPLIER, value));
    }

    public static boolean isExtraTick() {
        return EXTRA_TICK.get();
    }

    public static void setExtraTick(boolean value) {
        EXTRA_TICK.set(value);
    }

    /** Whole extra vanilla ticks granted on every growable random tick. */
    public static int fullExtraTicks() {
        return (int) multiplier - 1;
    }

    /** Chance of one more extra tick, e.g. 0.5 for a 1.5x multiplier. */
    public static float partialExtraTickChance() {
        return multiplier - (float) (int) multiplier;
    }

    /**
     * Every bonemealable plant (crops, stems, nether wart, cocoa, berries, sugar cane,
     * bamboo, kelp, saplings, mushrooms) plus cactus.
     */
    public static boolean isGrowable(BlockState state) {
        return state.getBlock() instanceof BonemealableBlock || state.getBlock() instanceof CactusBlock;
    }
}
