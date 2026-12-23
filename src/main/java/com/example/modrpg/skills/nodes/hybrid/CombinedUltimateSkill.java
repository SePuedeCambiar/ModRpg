package com.example.modrpg.skills.nodes.hybrid;

import com.example.modrpg.skills.data.SkillNode;
import com.example.modrpg.skills.data.SkillRegistry;
import com.example.modrpg.skills.nodes.magic.MinionHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class CombinedUltimateSkill extends SkillNode {

    public CombinedUltimateSkill() {
        super(
                SkillRegistry.NODE_COMBINED_ULTIMATE,
                SkillRegistry.BRANCH_MELEE,
                Component.literal("Definitiva Combinada: Lluvia de Espadas del Vacío"),
                Component.literal("El Ultracorte Final libera además una tormenta de espadas etéreas que caen del cielo bombardeando la zona."),
                NodeType.ULTIMATE,
                0
        );
    }

    public static void triggerRain(ServerPlayer player, LivingEntity target, float ultracutDamage) {
        if (player == null || target == null || player.level().isClientSide()) return;

        ServerLevel level = (ServerLevel) player.level();

        // 1. Partículas de espadas etéreas cayendo del cielo
        for (int i = 0; i < 12; i++) {
            double offsetX = (Math.random() - 0.5) * 8.0;
            double offsetZ = (Math.random() - 0.5) * 8.0;
            level.sendParticles(ParticleTypes.SONIC_BOOM, target.getX() + offsetX, target.getY() + 3.5, target.getZ() + offsetZ, 1, 0, -0.8, 0, 0);
        }

        // 2. Búsqueda de objetivos excluyendo al lanzador y esbirros propios
        AABB zone = target.getBoundingBox().inflate(7.0);
        List<LivingEntity> enemies = level.getEntitiesOfClass(
                LivingEntity.class,
                zone,
                e -> e != player && e.isAlive() && !MinionHelper.areAllies(player, e)
        );

        // 3. Daño mágico basado en el daño completo del Ultracorte (40%)
        float splashDamage = ultracutDamage * 0.40f;
        for (LivingEntity enemy : enemies) {
            enemy.hurt(player.damageSources().indirectMagic(player, player), splashDamage);
        }

        // 4. Audio épico y aviso en pantalla
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.4f, 1.4f);

        player.displayClientMessage(
                Component.literal("§d§l⚡ ¡LLUVIA DE ESPADAS DEL VACÍO! §fEnemigos alcanzados: §e" + enemies.size()),
                true
        );
    }
}