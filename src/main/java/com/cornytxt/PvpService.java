/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.kyori.adventure.text.Component
 *  net.kyori.adventure.text.format.NamedTextColor
 *  net.kyori.adventure.text.format.TextColor
 *  org.bukkit.Bukkit
 *  org.bukkit.NamespacedKey
 *  org.bukkit.command.Command
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.CommandSender
 *  org.bukkit.configuration.file.YamlConfiguration
 *  org.bukkit.entity.Entity
 *  org.bukkit.entity.Player
 *  org.bukkit.entity.Projectile
 *  org.bukkit.event.EventHandler
 *  org.bukkit.event.EventPriority
 *  org.bukkit.event.Listener
 *  org.bukkit.event.entity.EntityDamageByEntityEvent
 *  org.bukkit.persistence.PersistentDataType
 *  org.bukkit.plugin.Plugin
 *  org.bukkit.plugin.java.JavaPlugin
 *  org.bukkit.projectiles.ProjectileSource
 */
package com.cornytxt;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import java.time.Duration;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.projectiles.ProjectileSource;

final class PvpService
implements Listener,
CommandExecutor {
    private final JavaPlugin plugin;
    private final File dataFile;
    private final NamespacedKey petOwnerKey;
    private final Set<UUID> disabledPlayers = new LinkedHashSet<UUID>();

    PvpService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "pvp.yml");
        this.petOwnerKey = new NamespacedKey((Plugin)plugin, "mini_pet_owner");
        this.load();
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        boolean enabled;
        if (!(sender instanceof Player)) {
            PluginMessages.send(sender, (Component)Component.text((String)"L\u1ec7nh n\u00e0y ch\u1ec9 d\u00e0nh cho ng\u01b0\u1eddi ch\u01a1i.", (TextColor)NamedTextColor.RED));
            return true;
        }
        Player player = (Player)sender;
        if (args.length > 1 || args.length == 1 && !args[0].equalsIgnoreCase("on") && !args[0].equalsIgnoreCase("off")) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"C\u00fa ph\u00e1p: /pvp [on|off]", (TextColor)NamedTextColor.YELLOW));
            return true;
        }
        UUID playerId = player.getUniqueId();
        boolean wasEnabled = this.isEnabled(playerId);
        enabled = args.length == 0 ? !wasEnabled : args[0].equalsIgnoreCase("on");
        if (enabled == wasEnabled) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)("PvP c\u1ee7a b\u1ea1n \u0111\u00e3 " + (enabled ? "b\u1eadt" : "t\u1eaft") + "."), (TextColor)NamedTextColor.YELLOW));
            this.showPvpTitle(player, enabled);
            return true;
        }
        if (enabled) {
            this.disabledPlayers.remove(playerId);
        } else {
            this.disabledPlayers.add(playerId);
        }
        try {
            this.save();
        }
        catch (IOException exception) {
            if (wasEnabled) {
                this.disabledPlayers.remove(playerId);
            } else {
                this.disabledPlayers.add(playerId);
            }
            this.plugin.getLogger().severe("Could not save PvP preference for " + player.getName() + ": " + exception.getMessage());
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng l\u01b0u \u0111\u01b7c c\u00e0i \u0111\u1eb7t PvP; thay \u0111\u1ed5i \u0111\u00e3 b\u1ecb h\u1ee7y.", (TextColor)NamedTextColor.RED));
            return true;
        }
        PluginMessages.send((CommandSender)player, (Component)Component.text((String)("PvP c\u00e1 nh\u00e2n \u0111\u00e3 " + (enabled ? "b\u1eadt" : "t\u1eaft") + "."), (TextColor)(enabled ? NamedTextColor.GREEN : NamedTextColor.YELLOW)));
        this.showPvpTitle(player, enabled);
        return true;
    }

    private void showPvpTitle(Player player, boolean enabled) {
        Component title = Component.text(enabled ? "ĐÃ BẬT PVP" : "ĐÃ TẮT PVP", enabled ? NamedTextColor.GREEN : NamedTextColor.RED)
            .decorate(TextDecoration.BOLD);
        Component subtitle = Component.text(enabled ? "PvP cá nhân đã được kích hoạt" : "PvP cá nhân đã được vô hiệu hóa", NamedTextColor.GRAY)
            .decorate(TextDecoration.BOLD);
        player.showTitle(Title.title(title, subtitle, Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(2), Duration.ofMillis(500))));
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onPlayerCombat(EntityDamageByEntityEvent event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof Player)) {
            return;
        }
        Player victim = (Player)entity;
        Player attacker = this.resolvePlayerAttacker(event.getDamager());
        if (attacker == null || attacker.equals((Object)victim)) {
            return;
        }
        if (!this.canDamage(attacker, victim)) {
            event.setCancelled(true);
            if (attacker.isOnline()) {
                PluginMessages.sendActionBar(attacker, (Component)Component.text((String)"PvP \u0111ang t\u1eaft cho b\u1ea1n ho\u1eb7c m\u1ee5c ti\u00eau.", (TextColor)NamedTextColor.RED));
            }
        }
    }

    boolean canDamage(Player attacker, Player victim) {
        return this.isEnabled(attacker.getUniqueId()) && this.isEnabled(victim.getUniqueId());
    }

    private Player resolvePlayerAttacker(Entity damager) {
        ProjectileSource shooter;
        if (damager instanceof Player) {
            Player player = (Player)damager;
            return player;
        }
        if (damager instanceof Projectile projectile && (shooter = projectile.getShooter()) instanceof Player) {
            Player player = (Player)shooter;
            return player;
        }
        String ownerId = (String)damager.getPersistentDataContainer().get(this.petOwnerKey, PersistentDataType.STRING);
        if (ownerId == null) {
            return null;
        }
        try {
            return Bukkit.getPlayer((UUID)UUID.fromString(ownerId));
        }
        catch (IllegalArgumentException exception) {
            this.plugin.getLogger().warning("Ignoring pet with an invalid owner UUID: " + ownerId);
            return null;
        }
    }

    private boolean isEnabled(UUID playerId) {
        return !this.disabledPlayers.contains(playerId);
    }

    private void load() {
        if (!this.dataFile.isFile()) {
            return;
        }
        YamlConfiguration data = YamlConfiguration.loadConfiguration((File)this.dataFile);
        for (String value : data.getStringList("disabled")) {
            try {
                this.disabledPlayers.add(UUID.fromString(value));
            }
            catch (IllegalArgumentException exception) {
                this.plugin.getLogger().warning("Ignoring invalid UUID in pvp.yml: " + value);
            }
        }
    }

    private void save() throws IOException {
        YamlConfiguration data = new YamlConfiguration();
        data.set("disabled", this.disabledPlayers.stream().map(uuid -> uuid.toString()).sorted().toList());
        data.save(this.dataFile);
    }
}

