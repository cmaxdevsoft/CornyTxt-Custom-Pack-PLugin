/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Bukkit
 *  org.bukkit.attribute.Attribute
 *  org.bukkit.attribute.AttributeInstance
 *  org.bukkit.entity.Enemy
 *  org.bukkit.entity.Entity
 *  org.bukkit.entity.LivingEntity
 *  org.bukkit.entity.Projectile
 *  org.bukkit.event.EventHandler
 *  org.bukkit.event.EventPriority
 *  org.bukkit.event.Listener
 *  org.bukkit.event.entity.CreatureSpawnEvent
 *  org.bukkit.event.entity.EntityDamageByEntityEvent
 */
package com.cornytxt;

import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

final class MobDifficultyService
implements Listener {
    private static final double HOSTILE_MOB_HEALTH = 80.0;
    private static final double HOSTILE_MOB_DAMAGE_MULTIPLIER = 2.0;

    MobDifficultyService() {
        Bukkit.getWorlds().forEach(world -> world.getLivingEntities().forEach(this::strengthen));
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        this.strengthen(event.getEntity());
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onHostileDamage(EntityDamageByEntityEvent event) {
        if (this.isHostile(event.getDamager())) {
            event.setDamage(event.getDamage() * HOSTILE_MOB_DAMAGE_MULTIPLIER);
        }
    }

    private void strengthen(LivingEntity entity) {
        if (!(entity instanceof Enemy)) {
            return;
        }
        AttributeInstance maxHealth = entity.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }
        maxHealth.setBaseValue(HOSTILE_MOB_HEALTH);
        entity.setHealth(HOSTILE_MOB_HEALTH);
    }

    private boolean isHostile(Entity entity) {
        if (entity instanceof Enemy) {
            return true;
        }
        return entity instanceof Projectile projectile && projectile.getShooter() instanceof Enemy;
    }
}

