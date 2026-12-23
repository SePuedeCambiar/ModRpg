package com.example.modrpg.networking;

import com.example.modrpg.ModRpg;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModMessages {

    private static SimpleChannel INSTANCE;
    private static final String PROTOCOL_VERSION = "9";
    public static final ResourceLocation NETWORK_ID = new ResourceLocation(ModRpg.MODID, "main");

    public static void register() {
        INSTANCE = NetworkRegistry.newSimpleChannel(
                NETWORK_ID,
                () -> PROTOCOL_VERSION,
                PROTOCOL_VERSION::equals,
                PROTOCOL_VERSION::equals
        );

        INSTANCE.registerMessage(0, PacketCastSkill.class, PacketCastSkill::encode, PacketCastSkill::decode, PacketCastSkill::handle);
        INSTANCE.registerMessage(1, PacketSyncSkillsToClient.class, PacketSyncSkillsToClient::encode, PacketSyncSkillsToClient::decode, PacketSyncSkillsToClient::handle);
        INSTANCE.registerMessage(2, PacketUpgradeSkill.class, PacketUpgradeSkill::encode, PacketUpgradeSkill::decode, PacketUpgradeSkill::handle);
        INSTANCE.registerMessage(3, PacketUnlockNode.class, PacketUnlockNode::encode, PacketUnlockNode::decode, PacketUnlockNode::handle);
        INSTANCE.registerMessage(4, PacketSyncMana.class, PacketSyncMana::encode, PacketSyncMana::decode, PacketSyncMana::handle);
        INSTANCE.registerMessage(5, PacketEquipSkill.class, PacketEquipSkill::encode, PacketEquipSkill::decode, PacketEquipSkill::handle);
        INSTANCE.registerMessage(6, PacketSelectSkill.class, PacketSelectSkill::encode, PacketSelectSkill::decode, PacketSelectSkill::handle);
        INSTANCE.registerMessage(7, PacketTogglePassive.class, PacketTogglePassive::encode, PacketTogglePassive::decode, PacketTogglePassive::handle);
        INSTANCE.registerMessage(8, PacketSaveCraftedSpell.class, PacketSaveCraftedSpell::encode, PacketSaveCraftedSpell::decode, PacketSaveCraftedSpell::handle);
        INSTANCE.registerMessage(9, PacketSyncEntityState.class, PacketSyncEntityState::encode, PacketSyncEntityState::decode, PacketSyncEntityState::handle);
    }

    public static <MSG> void sendToServer(MSG message) {
        INSTANCE.sendToServer(message);
    }

    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}