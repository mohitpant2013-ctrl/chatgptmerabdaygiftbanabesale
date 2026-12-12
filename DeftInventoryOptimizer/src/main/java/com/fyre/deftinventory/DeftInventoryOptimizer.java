package com.fyre.deftinventory;

import com.fyre.deftinventory.config.DeftInventoryConfig;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(DeftInventoryOptimizer.MOD_ID)
public final class DeftInventoryOptimizer {
    public static final String MOD_ID = "deftinventory";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public DeftInventoryOptimizer() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, DeftInventoryConfig.SPEC);
        LOGGER.info("DeftInventory Optimizer 1.3.0 initialized. Static model cache is enabled; experimental GPU GUI-icon cache is opt-in.");
    }
}
