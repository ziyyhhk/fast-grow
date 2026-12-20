package com.fastgrow;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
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
    public static final String EXTRA_TICKS_KEY = "extra-random-ticks";
    public static final String PLAYER_RADIUS_KEY = "player-radius";

    public static final float DEFAULT_MULTIPLIER = 1.5F;
    public static final float MIN_MULTIPLIER = 1.0F;
    public static final float MAX_MULTIPLIER = 100.0F;
    public static final int DEFAULT_EXTRA_TICKS = 32;
    public static final int MIN_EXTRA_TICKS = 0;
    public static final int MAX_EXTRA_TICKS = 512;
    public static final int DEFAULT_PLAYER_RADIUS = 128;
    public static final int MIN_PLAYER_RADIUS = 0;
    public static final int MAX_PLAYER_RADIUS = 1024;

    private static final long CONFIG_CHECK_INTERVAL_MS = 2000L;

    private static Path configPath;
    private static long configLastModified = -1L;
    private static long lastConfigCheck;
    private static float multiplier = DEFAULT_MULTIPLIER;
    private static int extraRandomTicks = DEFAULT_EXTRA_TICKS;
    private static int playerRadius = DEFAULT_PLAYER_RADIUS;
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
        LOGGER.info("Fast Grow initialized: growth multiplier {}x, {} extra farm ticks, player radius {} (server-side only)", multiplier, extraRandomTicks, playerRadius);
        LOGGER.info("Fast Grow config: {} (changes apply live, no restart needed)", configPath);
    }

    /**
     * Current multiplier. Re-reads the config file when it changed on disk
     * (checked at most every 2 seconds), so edits apply without a restart.
     */
    public static float multiplier() {
        checkConfigForChanges();
        return multiplier;
    }

    /** Extra targeted growth attempts per farm section per tick. */
    public static int extraRandomTicks() {
        checkConfigForChanges();
        return extraRandomTicks;
    }

    /** Blocks around a player where targeted growth runs. 0 = everywhere. */
    public static int playerRadius() {
        checkConfigForChanges();
        return playerRadius;
    }

    private static void checkConfigForChanges() {
        long now = System.currentTimeMillis();
        if (configPath == null || now - lastConfigCheck < CONFIG_CHECK_INTERVAL_MS) {
            return;
        }
        lastConfigCheck = now;
        try {
            long modified = Files.getLastModifiedTime(configPath).toMillis();
            if (modified != configLastModified) {
                readConfig();
                configLastModified = modified;
                LOGGER.info("Fast Grow config reloaded: growth multiplier {}x, {} extra farm ticks, player radius {}", multiplier, extraRandomTicks, playerRadius);
            }
        } catch (IOException ignored) {
            // Config temporarily unreadable (e.g. mid-save); keep the current values.
        }
    }

    private static void readConfig() {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(configPath)) {
            properties.load(reader);
        } catch (IOException e) {
            LOGGER.warn("Could not read config {}, keeping {}x / {} ticks", configPath, multiplier, extraRandomTicks, e);
            return;
        }
        multiplier = clamp(parseMultiplier(properties.getProperty(CONFIG_KEY)), MIN_MULTIPLIER, MAX_MULTIPLIER, DEFAULT_MULTIPLIER, CONFIG_KEY);
        extraRandomTicks = (int) clamp(parseInt(properties.getProperty(EXTRA_TICKS_KEY), DEFAULT_EXTRA_TICKS), MIN_EXTRA_TICKS, MAX_EXTRA_TICKS, DEFAULT_EXTRA_TICKS, EXTRA_TICKS_KEY);
        playerRadius = (int) clamp(parseInt(properties.getProperty(PLAYER_RADIUS_KEY), DEFAULT_PLAYER_RADIUS), MIN_PLAYER_RADIUS, MAX_PLAYER_RADIUS, DEFAULT_PLAYER_RADIUS, PLAYER_RADIUS_KEY);
    }

    private static void writeDefaultConfig() {
        Properties properties = new Properties();
        properties.setProperty(CONFIG_KEY, Float.toString(DEFAULT_MULTIPLIER));
        properties.setProperty(EXTRA_TICKS_KEY, Integer.toString(DEFAULT_EXTRA_TICKS));
        properties.setProperty(PLAYER_RADIUS_KEY, Integer.toString(DEFAULT_PLAYER_RADIUS));
        try {
            Files.createDirectories(configPath.getParent());
            try (Writer writer = Files.newBufferedWriter(configPath)) {
                properties.store(writer, "Fast Grow - " + CONFIG_KEY + ": how many times faster plants grow (1.0 = vanilla, default 1.5). "
                        + EXTRA_TICKS_KEY + ": extra targeted growth attempts in farm areas per tick (default 32, 0 disables). "
                        + PLAYER_RADIUS_KEY + ": only do that within this many blocks of a player (default 128, 0 = everywhere). Applies live.");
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

    private static int parseInt(String raw, int fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            LOGGER.warn("Invalid value '{}', using {}", raw, fallback);
            return fallback;
        }
    }

    private static float clamp(float value, float min, float max, float fallback, String key) {
        if (Float.isNaN(value)) {
            return fallback;
        }
        float clamped = Math.max(min, Math.min(max, value));
        if (clamped != value) {
            LOGGER.warn("{} {} is out of range, using {}", key, value, clamped);
        }
        return clamped;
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

    /**
     * Farm plants that the targeted extra ticks focus on. Deliberately narrow:
     * these are what players farm, and unlike kelp or bamboo they are not
     * everywhere in the world, so the extra work stays small.
     */
    public static boolean isFarmPlant(BlockState state) {
        return state.getBlock() instanceof CropBlock
                || state.getBlock() instanceof StemBlock
                || state.getBlock() instanceof NetherWartBlock
                || state.getBlock() instanceof CocoaBlock
                || state.getBlock() instanceof SweetBerryBushBlock;
    }

    /** Cached method reference so palette checks don't allocate a lambda per call. */
    public static final java.util.function.Predicate<BlockState> FARM_PLANT = FastGrow::isFarmPlant;
}
