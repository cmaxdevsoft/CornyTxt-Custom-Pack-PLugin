/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.kyori.adventure.text.Component
 *  net.kyori.adventure.text.format.NamedTextColor
 *  net.kyori.adventure.text.format.TextColor
 *  org.bukkit.Bukkit
 *  org.bukkit.FluidCollisionMode
 *  org.bukkit.Location
 *  org.bukkit.NamespacedKey
 *  org.bukkit.Particle
 *  org.bukkit.attribute.Attribute
 *  org.bukkit.attribute.AttributeInstance
 *  org.bukkit.block.data.BlockData
 *  org.bukkit.enchantments.Enchantment
 *  org.bukkit.entity.ArmorStand
 *  org.bukkit.entity.Entity
 *  org.bukkit.entity.LivingEntity
 *  org.bukkit.entity.Player
 *  org.bukkit.event.EventHandler
 *  org.bukkit.event.EventPriority
 *  org.bukkit.event.Listener
 *  org.bukkit.event.block.Action
 *  org.bukkit.event.entity.EntityDamageByEntityEvent
 *  org.bukkit.event.player.PlayerInteractEvent
 *  org.bukkit.event.player.PlayerItemHeldEvent
 *  org.bukkit.event.player.PlayerJoinEvent
 *  org.bukkit.event.player.PlayerQuitEvent
 *  org.bukkit.inventory.EquipmentSlot
 *  org.bukkit.inventory.ItemStack
 *  org.bukkit.inventory.Recipe
 *  org.bukkit.inventory.ShapedRecipe
 *  org.bukkit.inventory.meta.ItemMeta
 *  org.bukkit.plugin.Plugin
 *  org.bukkit.potion.PotionEffect
 *  org.bukkit.scheduler.BukkitTask
 *  org.bukkit.util.RayTraceResult
 *  org.bukkit.util.Vector
 */
package com.cornytxt;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.data.BlockData;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

final class LegendaryWeaponService
implements Listener {
    static final Set<String> REMOVED_WEAPON_IDS = Set.of("amethyst_axe", "bamboo_spear", "bee_dagger", "cactus_club", "creaking_scythe", "guardian_trident", "magma_blade", "nether_star_sword", "soul_binder", "thunder_sword");
    private final CornyTxtPlugin plugin;
    private final CustomItemService itemService;
    private final WeaponConfigService weaponConfigService;
    private final PvpService pvpService;
    private final Map<String, Long> skillReadyAt = new HashMap<String, Long>();
    private final Map<String, Long> lifestealReadyAt = new HashMap<String, Long>();
    private final Set<NamespacedKey> recipeKeys = new LinkedHashSet<NamespacedKey>();
    private final Map<UUID, Set<BukkitTask>> skillTasksByPlayer = new HashMap<UUID, Set<BukkitTask>>();
    private final BukkitTask auraTask;

    LegendaryWeaponService(CornyTxtPlugin plugin, CustomItemService itemService, WeaponConfigService weaponConfigService, PvpService pvpService) {
        this.plugin = plugin;
        this.itemService = itemService;
        this.weaponConfigService = weaponConfigService;
        this.pvpService = pvpService;
        this.reloadRecipes();
        this.auraTask = Bukkit.getScheduler().runTaskTimer((Plugin)plugin, this::updateHeldWeaponEffects, 1L, 4L);
    }

    void reloadRecipes() {
        for (NamespacedKey key : this.recipeKeys) {
            Bukkit.removeRecipe((NamespacedKey)key);
        }
        this.recipeKeys.clear();
        for (WeaponConfigService.WeaponDefinition definition : this.weaponConfigService.getWeapons().values()) {
            WeaponConfigService.RecipeDefinition recipeDefinition = definition.recipe();
            if (recipeDefinition == null) continue;
            ItemStack result = this.itemService.createItem(definition.id(), 1);
            if (result == null) {
                throw new IllegalStateException("Missing configured weapon: " + definition.id());
            }
            NamespacedKey key = new NamespacedKey((Plugin)this.plugin, "weapon_" + definition.id());
            ShapedRecipe recipe = new ShapedRecipe(key, result);
            recipe.shape(recipeDefinition.shape());
            recipe.setGroup("cornytxt_weapons");
            recipeDefinition.ingredients().forEach((arg_0, arg_1) -> ((ShapedRecipe)recipe).setIngredient(arg_0, arg_1));
            if (!Bukkit.addRecipe((Recipe)recipe)) {
                throw new IllegalStateException("Could not register crafting recipe for " + definition.id());
            }
            this.recipeKeys.add(key);
        }
        this.skillReadyAt.clear();
        this.lifestealReadyAt.clear();
    }

    void shutdown() {
        for (NamespacedKey key : this.recipeKeys) {
            Bukkit.removeRecipe((NamespacedKey)key);
        }
        this.recipeKeys.clear();
        this.auraTask.cancel();
        this.skillReadyAt.clear();
        this.lifestealReadyAt.clear();
        this.skillTasksByPlayer.values().forEach(tasks -> tasks.forEach(task -> task.cancel()));
        this.skillTasksByPlayer.clear();
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onWeaponSkill(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        String itemId = this.itemService.getCustomItemId(event.getItem());
        WeaponConfigService.WeaponDefinition weapon = itemId == null ? null : this.weaponConfigService.getWeapons().get(itemId);
        if (weapon == null) {
            return;
        }
        if (this.itemService.refreshAppearance(event.getItem())) {
            player.getInventory().setItemInMainHand(event.getItem());
        }
        event.setCancelled(true);
        if (!player.isSneaking()) {
            return;
        }
        String cooldownKey = String.valueOf(player.getUniqueId()) + ":" + itemId;
        long currentTick = Bukkit.getCurrentTick();
        long readyAt = this.skillReadyAt.getOrDefault(cooldownKey, 0L);
        if (currentTick < readyAt) {
            long secondsLeft = (readyAt - currentTick + 19L) / 20L;
            PluginMessages.sendActionBar(player, (Component)Component.text((String)("K\u1ef9 n\u0103ng h\u1ed3i trong " + secondsLeft + " gi\u00e2y."), (TextColor)NamedTextColor.YELLOW));
            return;
        }
        this.skillReadyAt.put(cooldownKey, currentTick + (long)weapon.skill().cooldownTicks());
        this.useSkill(player, weapon);
        PluginMessages.sendActionBar(player, (Component)Component.text((String)"K\u1ef9 n\u0103ng \u0111\u00e3 tung ra t\u1ee9c th\u00ec!", (TextColor)NamedTextColor.GOLD));
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onWeaponHit(EntityDamageByEntityEvent event) {
        Entity entity2 = event.getDamager();
        if (!(entity2 instanceof Player)) {
            return;
        }
        Player attacker = (Player)entity2;
        ItemStack weaponItem = attacker.getInventory().getItemInMainHand();
        String itemId = this.itemService.getCustomItemId(weaponItem);
        WeaponConfigService.WeaponDefinition weapon = itemId == null ? null : this.weaponConfigService.getWeapons().get(itemId);
        if (weapon == null) {
            return;
        }
        boolean changed = this.itemService.refreshAppearance(weaponItem);
        if (this.removeKnockback(weaponItem)) {
            changed = true;
        }
        if (changed) {
            attacker.getInventory().setItemInMainHand(weaponItem);
        }
        if (event.getEntity() instanceof Player victim && !this.pvpService.canDamage(attacker, victim)) {
            return;
        }
        if (event.getEntity() instanceof LivingEntity target) {
            if (weapon.hitPassive().sweepAttack()) {
                Location hitEffect = target.getLocation().add(0.0, target.getHeight() * 0.55, 0.0);
                target.getWorld().spawnParticle(Particle.SWEEP_ATTACK, hitEffect, 1, 0.0, 0.0, 0.0, 0.0);
            }
            this.applyLifesteal(attacker, itemId, weapon.hitPassive().lifesteal(), event.getFinalDamage());
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; ++slot) {
            ItemStack item = contents[slot];
            String itemId = this.itemService.getCustomItemId(item);
            if (itemId != null && REMOVED_WEAPON_IDS.contains(itemId)) {
                player.getInventory().setItem(slot, null);
                continue;
            }
            boolean changed = this.itemService.refreshAppearance(item);
            if (this.removeKnockback(item)) {
                changed = true;
            }
            if (!changed) continue;
            player.getInventory().setItem(slot, item);
        }
    }

    @EventHandler
    public void onHeldSlotChange(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        ItemStack newItem = player.getInventory().getItem(event.getNewSlot());
        String itemId = this.itemService.getCustomItemId(newItem);
        if (itemId != null && REMOVED_WEAPON_IDS.contains(itemId)) {
            player.getInventory().setItem(event.getNewSlot(), null);
            return;
        }
        boolean changed = this.itemService.refreshAppearance(newItem);
        if (this.removeKnockback(newItem)) {
            changed = true;
        }
        if (changed) {
            player.getInventory().setItem(event.getNewSlot(), newItem);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        String prefix = String.valueOf(playerId) + ":";
        this.skillReadyAt.keySet().removeIf(key -> key.startsWith(prefix));
        this.lifestealReadyAt.keySet().removeIf(key -> key.startsWith(prefix));
        this.cancelParticleFlights(playerId);
    }

    private void updateHeldWeaponEffects() {
        long tick = Bukkit.getCurrentTick();
        for (Player player : Bukkit.getOnlinePlayers()) {
            ItemStack heldItem = player.getInventory().getItemInMainHand();
            String itemId = this.itemService.getCustomItemId(heldItem);
            WeaponConfigService.WeaponDefinition weapon = itemId == null ? null : this.weaponConfigService.getWeapons().get(itemId);
            if (weapon == null) continue;
            if (this.removeKnockback(heldItem)) {
                player.getInventory().setItemInMainHand(heldItem);
            }
            if (tick % 20L == 0L) {
                for (WeaponConfigService.HoldEffect effect : weapon.hold().effects()) {
                    this.refreshHeldEffect(player, effect);
                }
            }
            this.spawnHeldAura(player, weapon.hold().aura(), tick);
        }
    }

    private boolean removeKnockback(ItemStack item) {
        if (item == null) {
            return false;
        }
        String itemId = this.itemService.getCustomItemId(item);
        if (!(itemId != null && this.weaponConfigService.getWeapons().containsKey(itemId) && item.hasItemMeta() && item.getItemMeta().hasEnchant(Enchantment.KNOCKBACK))) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        meta.removeEnchant(Enchantment.KNOCKBACK);
        item.setItemMeta(meta);
        return true;
    }

    private void refreshHeldEffect(Player player, WeaponConfigService.HoldEffect effect) {
        PotionEffect current = player.getPotionEffect(effect.effect());
        if (current == null || current.getAmplifier() < effect.amplifier() || current.getAmplifier() == effect.amplifier() && current.getDuration() < 30) {
            player.addPotionEffect(new PotionEffect(effect.effect(), effect.durationTicks(), effect.amplifier(), true, false, false));
        }
    }

    private void spawnHeldAura(Player player, WeaponConfigService.AuraDefinition aura, long tick) {
        if (aura == null) {
            return;
        }
        Location center = player.getLocation().add(0.0, 0.92, 0.0);
        BlockData block = aura.block().createBlockData();
        double phase = (double)tick * 0.08 + (double)(player.getUniqueId().hashCode() & 0xFF) * 0.01;
        for (int index = 0; index < aura.points(); ++index) {
            double angle = phase + (double)index * Math.PI * 2.0 / (double)aura.points();
            Location orbit = center.clone().add(Math.cos(angle) * aura.radius(), Math.sin(angle * 2.0 + phase) * aura.height(), Math.sin(angle) * aura.radius());
            player.getWorld().spawnParticle(Particle.BLOCK, orbit, 1, 0.015, 0.015, 0.015, 0.005, (Object)block);
            if (index % 2 != 0) continue;
            player.getWorld().spawnParticle(aura.particle(), orbit, 1, 0.015, 0.025, 0.015, 0.01);
        }
    }

    private void applyLifesteal(Player attacker, String itemId, WeaponConfigService.LifestealDefinition lifesteal, double damage) {
        if (lifesteal == null) {
            return;
        }
        String cooldownKey = String.valueOf(attacker.getUniqueId()) + ":" + itemId;
        long currentTick = Bukkit.getCurrentTick();
        long readyAt = this.lifestealReadyAt.getOrDefault(cooldownKey, 0L);
        if (currentTick < readyAt) {
            return;
        }
        this.lifestealReadyAt.put(cooldownKey, currentTick + (long)lifesteal.cooldownTicks());
        AttributeInstance maxHealth = attacker.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }
        double healing = Math.min(lifesteal.maximum(), Math.max(lifesteal.minimum(), damage * lifesteal.percent()));
        double healedTo = Math.min(maxHealth.getValue(), attacker.getHealth() + healing);
        if (healedTo <= attacker.getHealth()) {
            return;
        }
        attacker.setHealth(healedTo);
        attacker.getWorld().spawnParticle(Particle.HEART, attacker.getLocation().add(0.0, 1.1, 0.0), 8, 0.3, 0.35, 0.3, 0.0);
        attacker.getWorld().spawnParticle(Particle.ENCHANT, attacker.getLocation().add(0.0, 1.0, 0.0), 14, 0.45, 0.45, 0.45, 0.1);
    }

    private void useSkill(Player player, WeaponConfigService.WeaponDefinition weapon) {
        WeaponConfigService.SkillDefinition skill = weapon.skill();
        Vector direction = player.getEyeLocation().getDirection().normalize();
        Location origin = player.getLocation().add(0.0, player.getHeight() * 0.62, 0.0).add(direction.clone().multiply(0.45));
        Location center = this.aimPoint(player, origin, direction, skill.range());
        List<LivingEntity> targets = this.radiusTargets(player, center, skill.targetRadius(), skill.maxTargets());
        int travelTicks = 0;
        for (WeaponConfigService.SkillAction action : skill.actions()) {
            if (action instanceof WeaponConfigService.ParticleAction particle && particle.travels()) {
                travelTicks = Math.max(travelTicks, particle.travelTicks());
            }
        }
        if (travelTicks == 0) {
            for (WeaponConfigService.SkillAction action2 : skill.actions()) {
                this.executeAction(player, center, targets, action2, origin, direction);
            }
            return;
        }
        List<WeaponConfigService.SkillAction> impactActions = skill.actions().stream().filter(action -> !(action instanceof WeaponConfigService.ParticleAction particle) || !particle.travels()).toList();
        for (WeaponConfigService.SkillAction action3 : skill.actions()) {
            if (!(action3 instanceof WeaponConfigService.ParticleAction particle) || !particle.travels()) continue;
            this.executeAction(player, center, targets, action3, origin, direction);
        }
        if (!impactActions.isEmpty()) {
            this.scheduleImpact(player, center, targets, impactActions, travelTicks, origin, direction);
        }
    }

    private void scheduleImpact(Player player, Location center, List<LivingEntity> targets, List<WeaponConfigService.SkillAction> actions, int delayTicks, Location origin, Vector direction) {
        BukkitTask[] impact = new BukkitTask[1];
        UUID playerId = player.getUniqueId();
        impact[0] = Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> {
            try {
                if (!player.isOnline() || !player.getWorld().equals((Object)center.getWorld())) {
                    return;
                }
                List<LivingEntity> impactTargets = targets.stream().filter(target -> target.isValid() && !target.isDead()).filter(target -> target.getWorld().equals((Object)center.getWorld())).filter(target -> this.canTarget(player, (LivingEntity)target)).toList();
                for (WeaponConfigService.SkillAction action : actions) {
                    this.executeAction(player, center, impactTargets, action, origin, direction);
                }
            }
            finally {
                this.finishSkillTask(playerId, impact[0]);
            }
        }, (long)delayTicks);
        this.skillTasksByPlayer.computeIfAbsent(playerId, ignored -> new LinkedHashSet<BukkitTask>()).add(impact[0]);
    }

    private void executeAction(Player player, Location center, List<LivingEntity> targets, WeaponConfigService.SkillAction action, Location origin, Vector direction) {
        if (action instanceof WeaponConfigService.DamageAction) {
            WeaponConfigService.DamageAction damage = (WeaponConfigService.DamageAction)action;
            targets.forEach(target -> target.damage(damage.amount(), (Entity)player));
        } else if (action instanceof WeaponConfigService.EffectAction) {
            WeaponConfigService.EffectAction effect = (WeaponConfigService.EffectAction)action;
            targets.forEach(target -> target.addPotionEffect(new PotionEffect(effect.effect(), effect.durationTicks(), effect.amplifier(), true, true, true)));
        } else if (action instanceof WeaponConfigService.KnockbackAction) {
            WeaponConfigService.KnockbackAction knockback = (WeaponConfigService.KnockbackAction)action;
            targets.forEach(target -> this.moveTarget((LivingEntity)target, center, knockback.strength(), knockback.lift(), knockback.toward()));
        } else if (action instanceof WeaponConfigService.FireAction) {
            WeaponConfigService.FireAction fire = (WeaponConfigService.FireAction)action;
            targets.forEach(target -> target.setFireTicks(Math.max(target.getFireTicks(), fire.durationTicks())));
        } else if (action instanceof WeaponConfigService.HealAction) {
            WeaponConfigService.HealAction heal = (WeaponConfigService.HealAction)action;
            this.healPlayer(player, heal.amount());
        } else if (action instanceof WeaponConfigService.DashAction) {
            WeaponConfigService.DashAction dash = (WeaponConfigService.DashAction)action;
            Vector dashDirection = player.getEyeLocation().getDirection().normalize();
            player.setVelocity(dashDirection.multiply(dash.strength()).setY(dash.lift()));
        } else if (action instanceof WeaponConfigService.ParticleAction) {
            WeaponConfigService.ParticleAction particle = (WeaponConfigService.ParticleAction)action;
            if (particle.travels()) {
                this.launchParticle(player, origin, direction, center, particle);
            } else if (particle.onTargets()) {
                for (LivingEntity target2 : targets) {
                    Location point = target2.getLocation().add(0.0, target2.getHeight() * 0.5, 0.0);
                    this.spawnParticles(point, particle);
                }
            } else {
                this.spawnParticles(center, particle);
            }
        } else if (action instanceof WeaponConfigService.BlockParticleAction) {
            WeaponConfigService.BlockParticleAction particles = (WeaponConfigService.BlockParticleAction)action;
            center.getWorld().spawnParticle(Particle.BLOCK, center, particles.count(), particles.spreadX(), particles.spreadY(), particles.spreadZ(), particles.speed(), (Object)particles.material().createBlockData());
        } else if (action instanceof WeaponConfigService.LightningAction) {
            WeaponConfigService.LightningAction lightning = (WeaponConfigService.LightningAction)action;
            for (int index = 0; index < lightning.count(); ++index) {
                double angle = Math.PI * 2 * (double)index / (double)lightning.count();
                Location impact = center.clone().add(Math.cos(angle) * lightning.radius(), 0.0, Math.sin(angle) * lightning.radius());
                center.getWorld().strikeLightningEffect(impact);
            }
        } else if (action instanceof WeaponConfigService.SoundAction) {
            WeaponConfigService.SoundAction sound = (WeaponConfigService.SoundAction)action;
            center.getWorld().playSound(center, sound.sound(), sound.volume(), sound.pitch());
        }
    }

    private void launchParticle(Player player, Location origin, Vector direction, Location destination, WeaponConfigService.ParticleAction particle) {
        BukkitTask[] flight = new BukkitTask[1];
        double distance = destination.toVector().subtract(origin.toVector()).length();
        if (distance < 0.1) {
            this.spawnParticles(destination, particle);
            return;
        }
        Vector travelDirection = direction.clone().normalize();
        int points = particle.count();
        int durationTicks = particle.travelTicks();
        int[] currentPoint = new int[]{0};
        int[] elapsedTicks = new int[]{0};
        UUID playerId = player.getUniqueId();
        flight[0] = Bukkit.getScheduler().runTaskTimer((Plugin)this.plugin, () -> {
            if (!player.isOnline() || !player.getWorld().equals(destination.getWorld())) {
                this.finishParticleFlight(playerId, flight[0]);
                return;
            }
            elapsedTicks[0]++;
            int pointsToEmit = (int)Math.ceil((double)(points * elapsedTicks[0]) / (double)durationTicks);
            while (currentPoint[0] < pointsToEmit) {
                double progress = (double)currentPoint[0] / (double)(points - 1);
                Location point = origin.clone().add(travelDirection.clone().multiply(distance * progress));
                point.getWorld().spawnParticle(particle.particle(), point, 1, particle.spreadX(), particle.spreadY(), particle.spreadZ(), particle.speed());
                currentPoint[0]++;
            }
            if (elapsedTicks[0] >= durationTicks) {
                this.finishParticleFlight(playerId, flight[0]);
            }
        }, 1L, 1L);
        this.skillTasksByPlayer.computeIfAbsent(playerId, ignored -> new LinkedHashSet<BukkitTask>()).add(flight[0]);
    }

    private void finishParticleFlight(UUID playerId, BukkitTask flight) {
        this.finishSkillTask(playerId, flight);
    }

    private void finishSkillTask(UUID playerId, BukkitTask flight) {
        flight.cancel();
        Set<BukkitTask> tasks = this.skillTasksByPlayer.get(playerId);
        if (tasks != null) {
            tasks.remove(flight);
            if (tasks.isEmpty()) {
                this.skillTasksByPlayer.remove(playerId);
            }
        }
    }

    private void cancelParticleFlights(UUID playerId) {
        Set<BukkitTask> tasks = this.skillTasksByPlayer.remove(playerId);
        if (tasks != null) {
            tasks.forEach(task -> task.cancel());
        }
    }

    private void spawnParticles(Location location, WeaponConfigService.ParticleAction particles) {
        location.getWorld().spawnParticle(particles.particle(), location, particles.count(), particles.spreadX(), particles.spreadY(), particles.spreadZ(), particles.speed());
    }

    private void healPlayer(Player player, double amount) {
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            player.setHealth(Math.min(maxHealth.getValue(), player.getHealth() + amount));
        }
    }

    private Location aimPoint(Player player, Location origin, Vector direction, double range) {
        RayTraceResult ray = player.getWorld().rayTrace(origin, direction, range, FluidCollisionMode.NEVER, true, 0.45, entity -> entity instanceof LivingEntity living && this.canTarget(player, living));
        if (ray != null && ray.getHitPosition() != null) {
            return ray.getHitPosition().toLocation(player.getWorld());
        }
        return origin.clone().add(direction.clone().multiply(range));
    }

    private List<LivingEntity> radiusTargets(Player player, Location center, double radius, int limit) {
        return player.getWorld().getNearbyEntities(center, radius, radius, radius).stream().filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).filter(target -> this.canTarget(player, (LivingEntity)target)).filter(target -> target.getLocation().distanceSquared(center) <= radius * radius).sorted(Comparator.comparingDouble(target -> target.getLocation().distanceSquared(center))).limit(limit).toList();
    }

    private boolean canTarget(Player attacker, LivingEntity target) {
        if (target.equals(attacker) || target instanceof ArmorStand || target.isDead() || target.isInvulnerable()) {
            return false;
        }
        return !(target instanceof Player victim) || this.pvpService.canDamage(attacker, victim);
    }

    private void moveTarget(LivingEntity target, Location center, double strength, double lift, boolean toward) {
        Vector direction = toward ? center.toVector().subtract(target.getLocation().toVector()) : target.getLocation().toVector().subtract(center.toVector());
        if (direction.lengthSquared() < 0.01) {
            direction = new Vector(0, 0, 1);
        }
        target.setVelocity(direction.normalize().multiply(strength).setY(lift));
    }
}

