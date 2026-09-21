package dev.hoyin1600p.dynamichammer.client;

import dev.hoyin1600p.dynamichammer.client.update.UpdateNoticeFilter;
import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

/** Client-only preferences for Dynamic Hammer's optional update notices. */
public final class DynamicHammerClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final Values VALUES;

    static {
        Pair<Values, ForgeConfigSpec> pair = new ForgeConfigSpec.Builder()
                .configure(Values::new);
        VALUES = pair.getLeft();
        SPEC = pair.getRight();
    }

    private DynamicHammerClientConfig() {
    }

    public static boolean updateChecksEnabled() {
        return VALUES.checkForUpdates.get();
    }

    public static UpdateNoticeFilter updateNoticeFilter() {
        return VALUES.updateNoticeFilter.get();
    }

    public static void setUpdateChecksEnabled(boolean enabled) {
        VALUES.checkForUpdates.set(enabled);
        VALUES.checkForUpdates.save();
    }

    public static void setUpdateNoticeFilter(UpdateNoticeFilter filter) {
        VALUES.updateNoticeFilter.set(filter);
        VALUES.updateNoticeFilter.save();
    }

    public static final class Values {
        public final ForgeConfigSpec.BooleanValue checkForUpdates;
        public final ForgeConfigSpec.EnumValue<UpdateNoticeFilter>
                updateNoticeFilter;

        private Values(ForgeConfigSpec.Builder builder) {
            builder.push("updates");
            checkForUpdates = builder
                    .comment(
                            "Enable asynchronous client update checks and notices.",
                            "Checks fail closed when the manifest cannot be fetched."
                    )
                    .define("checkForUpdates", true);
            updateNoticeFilter = builder
                    .comment(
                            "CRITICAL shows only critical notices (the default).",
                            "ALL also shows normal update notices."
                    )
                    .defineEnum("updateTypes", UpdateNoticeFilter.CRITICAL);
            builder.pop();
        }
    }
}
