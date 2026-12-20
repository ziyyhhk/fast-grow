package com.fastgrow;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FastGrow implements ModInitializer {
    public static final String MOD_ID = "fastgrow";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Fast Grow initialized");
    }
}
