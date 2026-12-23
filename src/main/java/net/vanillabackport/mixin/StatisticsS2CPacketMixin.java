package net.vanillabackport.mixin;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.StatisticsS2CPacket;
import net.minecraft.stat.Stat;
import net.minecraft.util.registry.Registry;
import net.vanillabackport.item.ServerVirtualItem;
import net.vanillabackport.virtual.PacketWriteContext;
import net.vanillabackport.virtual.ServerVirtualBlock;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StatisticsS2CPacket.class)
public abstract class StatisticsS2CPacketMixin {
    @Shadow
    @Final
    private Object2IntMap<Stat<?>> stats;

    @Inject(method = "write", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$writeFiltered(PacketByteBuf buf, CallbackInfo ci) {
        if (!PacketWriteContext.isVanillaClient()) {
            return;
        }
        Object2IntMap<Stat<?>> filtered = new Object2IntOpenHashMap<>();
        for (Object2IntMap.Entry<Stat<?>> entry : this.stats.object2IntEntrySet()) {
            if (!isVirtualStat(entry.getKey())) {
                filtered.put(entry.getKey(), entry.getIntValue());
            }
        }
        buf.writeMap(
                filtered,
                (byteBuf, stat) -> writeStatKey(byteBuf, stat),
                (byteBuf, value) -> byteBuf.writeVarInt(value)
        );
        ci.cancel();
    }

    private static boolean isVirtualStat(Stat<?> stat) {
        Object value = stat.getValue();
        return value instanceof ServerVirtualBlock || value instanceof ServerVirtualItem;
    }

    @SuppressWarnings("unchecked")
    private static <T> void writeStatKey(PacketByteBuf buf, Stat<T> stat) {
        buf.writeVarInt(Registry.STAT_TYPE.getRawId(stat.getType()));
        buf.writeVarInt(stat.getType().getRegistry().getRawId(stat.getValue()));
    }
}
