package com.example.modrpg.networking;

import com.example.modrpg.skills.PlayerSkills;
import com.example.modrpg.skills.PlayerSkillsProvider;
import com.example.modrpg.skills.SkillEconomy;
import com.example.modrpg.skills.data.SkillRegistry;
import com.example.modrpg.skills.magic.modular.CraftedSpell;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketSaveCraftedSpell {

    private static final int MAX_SPELL_NAME_LENGTH = 32;
    private static final ResourceLocation[] SLOT_NODES = {
            SkillRegistry.NODE_CUSTOM_SPELL_1,
            SkillRegistry.NODE_CUSTOM_SPELL_2,
            SkillRegistry.NODE_CUSTOM_SPELL_3,
            SkillRegistry.NODE_CUSTOM_SPELL_4
    };

    private final int slotIndex;
    private final CraftedSpell spell;

    public PacketSaveCraftedSpell(int slotIndex, CraftedSpell spell) {
        this.slotIndex = slotIndex;
        this.spell = spell;
    }

    public static void encode(PacketSaveCraftedSpell msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.slotIndex);
        buf.writeNbt(msg.spell.toNBT());
    }

    public static PacketSaveCraftedSpell decode(FriendlyByteBuf buf) {
        int slot = buf.readInt();
        CompoundTag tag = buf.readNbt();
        CraftedSpell spell = (tag != null) ? CraftedSpell.fromNBT(tag) : null;
        return new PacketSaveCraftedSpell(slot, spell);
    }

    public static void handle(PacketSaveCraftedSpell msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !player.isAlive() || player.isSpectator() || msg.spell == null) return;
            if (msg.slotIndex < 0 || msg.slotIndex >= PlayerSkills.MAX_SPELL_MEMORY) return;

            player.getCapability(PlayerSkillsProvider.PLAYER_SKILLS).ifPresent(skills -> {
                if (!skills.isNodeUnlocked(SLOT_NODES[msg.slotIndex])) {
                    player.displayClientMessage(
                            Component.literal("§c🔒 [RPG] Aún no has desbloqueado la Ranura Mágica " + (msg.slotIndex + 1) + "."),
                            true
                    );
                    return;
                }

                String safeName = msg.spell.getName().trim();
                if (safeName.isEmpty()) safeName = "Hechizo Arcano";
                if (safeName.length() > MAX_SPELL_NAME_LENGTH) {
                    safeName = safeName.substring(0, MAX_SPELL_NAME_LENGTH);
                }

                // El servidor fija el nivel de poder legítimo (evita exploits de powerLevel = 9999)
                CraftedSpell sanitized = new CraftedSpell(
                        safeName,
                        msg.spell.getElement(),
                        msg.spell.getShape(),
                        msg.spell.getTiming(),
                        1
                );

                skills.setSpell(msg.slotIndex, sanitized);

                player.displayClientMessage(
                        Component.literal("§a§l✔ [RPG] ¡Hechizo §f§l" + sanitized.getName() + "§a guardado en la Ranura " + (msg.slotIndex + 1) + "!"),
                        true
                );
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8f, 1.4f);

                SkillEconomy.syncSkills(player);
            });
        });
        ctx.get().setPacketHandled(true);
    }
}