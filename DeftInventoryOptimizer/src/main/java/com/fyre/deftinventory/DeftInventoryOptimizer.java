package com.fyre.deftinventory;

import com.fyre.deftinventory.config.DeftInventoryConfig;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Single Forge entry point for both client-side features. */
@Mod(DeftInventoryOptimizer.MOD_ID)
public final class DeftInventoryOptimizer {
    public static final String MOD_ID = "deftinventory";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public DeftInventoryOptimizer() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, DeftInventoryConfig.SPEC);
        LOGGER.info("DeftInventory 2.0.0 initialized (model cache + inventory-only Totem highlight).");
    }
}
