package net.vanillabackport.network;

/**
 * Duck interface injected into {@code ClientConnection} to remember whether
 * the remote client completed the vanilla_backport handshake.
 * Defaults to false for vanilla 1.17.1 clients, resource-pack-only clients,
 * and every client/proxy (ViaVersion) that does not answer our login query.
 */
public interface ClientConnectionDuck {
    boolean vanillaBackport$hasClientMod();

    void vanillaBackport$setHasClientMod(boolean hasClientMod);

    /**
     * Installs a short-lived inbound filter on the channel so late/duplicate
     * LoginQueryResponse packets arriving after we switched to PLAY are dropped
     * instead of being decoded as unrelated play packets.
     */
    void vanillaBackport$expectLateLoginResponse(int queryId);
}
