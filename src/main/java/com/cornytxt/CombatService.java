/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.kyori.adventure.key.Key
 *  org.bukkit.Bukkit
 *  org.bukkit.Material
 *  org.bukkit.NamespacedKey
 *  org.bukkit.attribute.Attribute
 *  org.bukkit.attribute.AttributeInstance
 *  org.bukkit.attribute.AttributeModifier
 *  org.bukkit.attribute.AttributeModifier$Operation
 *  org.bukkit.entity.Entity
 *  org.bukkit.entity.Player
 *  org.bukkit.event.EventHandler
 *  org.bukkit.event.EventPriority
 *  org.bukkit.event.Listener
 *  org.bukkit.event.entity.EntityDamageByEntityEvent
 *  org.bukkit.event.player.PlayerJoinEvent
 *  org.bukkit.event.player.PlayerQuitEvent
 *  org.bukkit.inventory.ItemStack
 *  org.bukkit.plugin.Plugin
 *  org.bukkit.plugin.java.JavaPlugin
 */
package com.cornytxt;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

final class CombatService
implements Listener {
    private static final double ATTACK_SPEED_BONUS = 40.0;
    private static final int SPEAR_COOLDOWN_TICKS = 20;
    private final CustomItemService itemService;
    private final NamespacedKey attackSpeedKey;
    private final Map<UUID, Long> spearAttackReadyAt = new HashMap<UUID, Long>();

    CombatService(JavaPlugin plugin, CustomItemService itemService) {
        this.itemService = itemService;
        this.attackSpeedKey = new NamespacedKey((Plugin)plugin, "pvp_attack_speed");
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.applyAttackSpeed(player);
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        this.applyAttackSpeed(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        this.removeAttackSpeed(event.getPlayer());
        this.spearAttackReadyAt.remove(event.getPlayer().getUniqueId());
    }

    void shutdown() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.removeAttackSpeed(player);
        }
        this.spearAttackReadyAt.clear();
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onSpearAttack(EntityDamageByEntityEvent event) {
        Entity entity = event.getDamager();
        if (!(entity instanceof Player)) {
            return;
        }
        Player attacker = (Player)entity;
        ItemStack heldItem = attacker.getInventory().getItemInMainHand();
        Material material = heldItem.getType();
        if (!this.isSpear(material) && !"bamboo_spear".equals(this.itemService.getCustomItemId(heldItem))) {
            return;
        }
        long currentTick = Bukkit.getCurrentTick();
        if (currentTick < this.spearAttackReadyAt.getOrDefault(attacker.getUniqueId(), 0L).longValue()) {
            event.setCancelled(true);
            return;
        }
        this.spearAttackReadyAt.put(attacker.getUniqueId(), currentTick + SPEAR_COOLDOWN_TICKS);
        attacker.setCooldown(material, SPEAR_COOLDOWN_TICKS);
    }

    private void applyAttackSpeed(Player player) {
        AttributeInstance attackSpeed = player.getAttribute(Attribute.ATTACK_SPEED);
        if (attackSpeed == null || attackSpeed.getModifier((Key)this.attackSpeedKey) != null) {
            return;
        }
        attackSpeed.addTransientModifier(new AttributeModifier(this.attackSpeedKey, ATTACK_SPEED_BONUS, AttributeModifier.Operation.ADD_NUMBER));
    }

    private void removeAttackSpeed(Player player) {
        AttributeInstance attackSpeed = player.getAttribute(Attribute.ATTACK_SPEED);
        if (attackSpeed != null) {
            attackSpeed.removeModifier((Key)this.attackSpeedKey);
        }
    }

    private boolean isSpear(Material material) {
        return material.name().endsWith("_SPEAR");
    }
}

