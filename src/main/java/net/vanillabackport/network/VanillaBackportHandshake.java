package net.vanillabackport.network;

import io.netty.channel.Channel;
import io.netty.util.AttributeKey;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.ClientConnection;
import net.minecraft.util.Identifier;
import net.vanillabackport.VanillaBackport;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Login-phase handshake constants and channel attribute helpers.
 * Uses only the vanilla LoginQueryRequest/Response mechanism.
 */
public final class VanillaBackportHandshake {
    public static final Identifier CHANNEL = new Identifier("vanilla_backport", "handshake");
    public static final int PROTOCOL_VERSION = 1;
    public static final String MOD_VERSION = FabricLoader.getInstance()
            .getModContainer(VanillaBackport.MOD_ID)
            .map(container -> container.getMetadata().getVersion().getFriendlyString())
            .orElse("0.1.0");

    /**
     * High-distinctiveness query id base ("VBP" + 0x01): query ids are
     * {@code 0x56425001 | (random 11 bits << 1)}, i.e. always odd and in the
     * range 0x56425001..0x56425FFF. This avoids collisions with proxy plugins
     * that hardcode small ids such as 0, 1 or 2.
     */
    public static final int QUERY_ID_MAGIC = 0x56425001;

    /** How many server ticks we wait for a login query response before assuming vanilla. */
    public static final int RESPONSE_TIMEOUT_TICKS = 20;

    /**
     * Mirror of the ClientConnection duck flag, stored as a Netty channel attribute
     * so the encoder (which only sees a ChannelHandlerContext) can read it.
     * Missing attribute == false == non-mod client.
     */
    public static final AttributeKey<Boolean> HAS_CLIENT_MOD = AttributeKey.valueOf("vanilla_backport:has_client_mod");

    /**
     * When set to our query id, DecoderHandler drops any incoming SERVERBOUND/PLAY
     * frame that is actually a late LoginQueryResponse (packet id 0x02 followed by
     * this exact query id) for a short grace period after login completes.
     */
    public static final AttributeKey<Integer> LATE_LOGIN_QUERY_ID = AttributeKey.valueOf("vanilla_backport:late_login_query_id");

    private VanillaBackportHandshake() {
    }

    public static int createQueryId() {
        return QUERY_ID_MAGIC | (ThreadLocalRandom.current().nextInt(0x800) << 1);
    }

    public static boolean hasClientMod(ClientConnection connection) {
        return ((ClientConnectionDuck) connection).vanillaBackport$hasClientMod();
    }

    public static void markClientMod(ClientConnection connection, boolean hasClientMod) {
        ((ClientConnectionDuck) connection).vanillaBackport$setHasClientMod(hasClientMod);
    }

    public static boolean hasClientMod(Channel channel) {
        return Boolean.TRUE.equals(channel.attr(HAS_CLIENT_MOD).get());
    }

    public static void expectLateLoginResponse(ClientConnection connection, int queryId) {
        ((ClientConnectionDuck) connection).vanillaBackport$expectLateLoginResponse(queryId);
    }
}
