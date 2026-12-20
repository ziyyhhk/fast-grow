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

    private static final long CONFIG_CHECK_INTERVAL_MS = 2000L;

    private static Path configPath;
    private static long configLastModified = -1L;
    private static long lastConfigCheck;
    private static float multiplier = DEFAULT_MULTIPLIER;
    private static boolean activeLogged;

    private static final ThreadLocal<Boolean> EXTRA_TICK = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Override
    public void onInitialize() {
        configPath = FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE);
        if (!Files.exists(configPath)) {
            writeDefaultConfig();
        }
        readConfig();
        rememberConfigTimestamp();
        LOGGER.info("Fast Grow initialized: growth multiplier {}x (server-side only)", multiplier);
        LOGGER.info("Fast Grow config: {} (changes apply live, no restart needed)", configPath);
    }

    /**
     * Current multiplier. Re-reads the config file when it changed on disk
     * (checked at most every 2 seconds), so edits apply without a restart.
     */
    public static float multiplier() {
        long now = System.currentTimeMillis();
        if (configPath != null && now - lastConfigCheck >= CONFIG_CHECK_INTERVAL_MS) {
            lastConfigCheck = now;
            try {
                long modified = Files.getLastModifiedTime(configPath).toMillis();
                if (modified != configLastModified) {
                    readConfig();
                    configLastModified = modified;
                    LOGGER.info("Fast Grow config reloaded: growth multiplier {}x", multiplier);
                }
            } catch (IOException ignored) {
                // Config temporarily unreadable (e.g. mid-save); keep the current value.
            }
        }
        return multiplier;
    }

    private static void readConfig() {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(configPath)) {
            properties.load(reader);
        } catch (IOException e) {
            LOGGER.warn("Could not read config {}, keeping {}x", configPath, multiplier, e);
            return;
        }
        multiplier = clamp(parseMultiplier(properties.getProperty(CONFIG_KEY)));
    }

    private static void writeDefaultConfig() {
        Properties properties = new Properties();
        properties.setProperty(CONFIG_KEY, Float.toString(DEFAULT_MULTIPLIER));
        try {
            Files.createDirectories(configPath.getParent());
            try (Writer writer = Files.newBufferedWriter(configPath)) {
                properties.store(writer, "Fast Grow - " + CONFIG_KEY + ": how many times faster crops grow (1.0 = vanilla, default 1.5). Applies live.");
            }
        } catch (IOException e) {
            LOGGER.warn("Could not write config {}", configPath, e);
        }
    }

    private static void rememberConfigTimestamp() {
        try {
            configLastModified = Files.getLastModifiedTime(configPath).toMillis();
        } catch (IOException ignored) {
            configLastModified = -1L;
        }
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
        return (int) multiplier() - 1;
    }

    /** Chance of one more extra tick, e.g. 0.5 for a 1.5x multiplier. */
    public static float partialExtraTickChance() {
        float current = multiplier();
        return current - (float) (int) current;
    }

    /** Logs once that the mixin is really granting extra ticks. */
    public static void noteExtraGrowthTick() {
        if (!activeLogged) {
            activeLogged = true;
            LOGGER.info("Fast Grow is active: extra growth ticks are being applied");
        }
    }

    /**
     * Every bonemealable plant (crops, stems, nether wart, cocoa, berries, sugar cane,
     * bamboo, kelp, saplings, mushrooms) plus cactus.
     */
    public static boolean isGrowable(BlockState state) {
        return state.getBlock() instanceof BonemealableBlock || state.getBlock() instanceof CactusBlock;
    }
}
