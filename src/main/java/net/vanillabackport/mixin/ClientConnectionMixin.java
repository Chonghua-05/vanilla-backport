package net.vanillabackport.mixin;

import io.netty.channel.Channel;
import net.minecraft.network.ClientConnection;
import net.vanillabackport.network.ClientConnectionDuck;
import net.vanillabackport.network.VanillaBackportHandshake;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.concurrent.TimeUnit;

@Mixin(ClientConnection.class)
public abstract class ClientConnectionMixin implements ClientConnectionDuck {
    @Unique
    private static final long vanillaBackport$LATE_RESPONSE_FILTER_SECONDS = 2L;

    @Shadow
    private Channel channel;

    @Unique
    private volatile boolean vanillaBackport$hasClientMod;

    @Override
    public boolean vanillaBackport$hasClientMod() {
        return this.vanillaBackport$hasClientMod;
    }

    @Override
    public void vanillaBackport$setHasClientMod(boolean hasClientMod) {
        this.vanillaBackport$hasClientMod = hasClientMod;
        Channel currentChannel = this.channel;
        if (currentChannel != null) {
            currentChannel.attr(VanillaBackportHandshake.HAS_CLIENT_MOD).set(hasClientMod);
        }
    }

    @Override
    public void vanillaBackport$expectLateLoginResponse(int queryId) {
        Channel currentChannel = this.channel;
        if (currentChannel == null) {
            return;
        }
        currentChannel.attr(VanillaBackportHandshake.LATE_LOGIN_QUERY_ID).set(queryId);
        // Self-expiring grace window: after this, the attribute is cleared and
        // normal decoding resumes (any further packets are ordinary play packets).
        currentChannel.eventLoop().schedule(() -> {
            if (Integer.valueOf(queryId).equals(currentChannel.attr(VanillaBackportHandshake.LATE_LOGIN_QUERY_ID).get())) {
                currentChannel.attr(VanillaBackportHandshake.LATE_LOGIN_QUERY_ID).set(null);
            }
        }, vanillaBackport$LATE_RESPONSE_FILTER_SECONDS, TimeUnit.SECONDS);
    }
}
