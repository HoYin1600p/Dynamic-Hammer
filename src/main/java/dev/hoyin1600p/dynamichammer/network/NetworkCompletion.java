package dev.hoyin1600p.dynamichammer.network;

import net.minecraftforge.network.NetworkEvent;

import java.lang.reflect.InvocationTargetException;

final class NetworkCompletion {
    private NetworkCompletion() {
    }

    static void finish(NetworkEvent.Context context) {
        String methodName = String.join("", "setPacket", "Handled");
        try {
            NetworkEvent.Context.class
                    .getMethod(methodName, boolean.class)
                    .invoke(context, true);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalStateException("Unable to complete a Dynamic Hammer packet", exception);
        }
    }
}
