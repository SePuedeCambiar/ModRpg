package com.example.modrpg.networking;

import com.example.modrpg.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketSyncEntityState {

    public final int entityId;
    public final boolean isNemesis;
    public final boolean isChampion;
    public final boolean isCaster;
    public final boolean isStaggered;
    public final String nemesisTrait;

    public PacketSyncEntityState(int entityId, boolean isNemesis, boolean isChampion,
                                 boolean isCaster, boolean isStaggered, String nemesisTrait) {
        this.entityId = entityId;
        this.isNemesis = isNemesis;
        this.isChampion = isChampion;
        this.isCaster = isCaster;
        this.isStaggered = isStaggered;
        this.nemesisTrait = (nemesisTrait != null) ? nemesisTrait : "";
    }

    public static void encode(PacketSyncEntityState msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeBoolean(msg.isNemesis);
        buf.writeBoolean(msg.isChampion);
        buf.writeBoolean(msg.isCaster);
        buf.writeBoolean(msg.isStaggered);
        buf.writeUtf(msg.nemesisTrait, 64);
    }

    public static PacketSyncEntityState decode(FriendlyByteBuf buf) {
        return new PacketSyncEntityState(
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readUtf(64)
        );
    }

    public static void handle(PacketSyncEntityState msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleEntityState(msg));
        });
        ctx.get().setPacketHandled(true);
    }
}