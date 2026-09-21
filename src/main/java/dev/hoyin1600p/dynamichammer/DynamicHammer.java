package dev.hoyin1600p.dynamichammer;

import dev.hoyin1600p.dynamichammer.network.ModNetwork;
import dev.hoyin1600p.dynamichammer.client.DynamicHammerClientConfig;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.common.Mod;

@Mod(DynamicHammer.MOD_ID)
public final class DynamicHammer {
    public static final String MOD_ID = "dynamichammer";

    public DynamicHammer() {
        ModNetwork.register();
        ModLoadingContext.get().registerConfig(
                ModConfig.Type.CLIENT,
                DynamicHammerClientConfig.SPEC
        );
    }
}
