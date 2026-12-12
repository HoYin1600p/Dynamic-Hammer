package dev.hoyin1600p.dynamichammer;

import dev.hoyin1600p.dynamichammer.network.ModNetwork;
import net.minecraftforge.fml.common.Mod;

@Mod(DynamicHammer.MOD_ID)
public final class DynamicHammer {
    public static final String MOD_ID = "dynamichammer";

    public DynamicHammer() {
        ModNetwork.register(MOD_ID);
    }
}
