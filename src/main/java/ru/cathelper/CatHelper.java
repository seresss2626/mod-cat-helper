package ru.cathelper;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CatHelper implements ModInitializer {
    public static final String MOD_ID = "cathelper";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("CatHelper initialized. Companion systems are being implemented in staged releases.");
    }
}
