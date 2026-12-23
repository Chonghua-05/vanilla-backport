package net.vanillabackport.virtual;

/**
 * Thread-local flag describing the connection currently being encoded by
 * {@code PacketEncoder}. It is only ever active inside {@code Packet.write}.
 * The default value is {@code false} (mod-client / server-internal semantics),
 * so code paths outside packet encoding can never accidentally disguise data.
 */
public final class PacketWriteContext {
    private static final ThreadLocal<Boolean> WRITING_TO_VANILLA_CLIENT = new ThreadLocal<>();

    private PacketWriteContext() {
    }

    public static boolean isVanillaClient() {
        return Boolean.TRUE.equals(WRITING_TO_VANILLA_CLIENT.get());
    }

    public static void enter(boolean vanillaClient) {
        WRITING_TO_VANILLA_CLIENT.set(vanillaClient);
    }

    public static void exit() {
        WRITING_TO_VANILLA_CLIENT.remove();
    }
}
