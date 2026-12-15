/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.kyori.adventure.text.Component
 *  net.kyori.adventure.text.format.NamedTextColor
 *  net.kyori.adventure.text.format.TextColor
 *  org.bukkit.Location
 *  org.bukkit.command.Command
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.CommandSender
 *  org.bukkit.entity.Player
 *  org.bukkit.event.EventHandler
 *  org.bukkit.event.Listener
 *  org.bukkit.event.entity.PlayerDeathEvent
 *  org.bukkit.event.player.PlayerTeleportEvent$TeleportCause
 *  org.bukkit.plugin.java.JavaPlugin
 */
package com.cornytxt;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.java.JavaPlugin;

final class DeathBackService
implements Listener,
CommandExecutor {
    private static final long RETURN_WINDOW_MILLIS = 30000L;
    private final JavaPlugin plugin;
    private final Map<UUID, DeathLocation> deathLocations = new HashMap<UUID, DeathLocation>();

    DeathBackService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        this.deathLocations.put(event.getEntity().getUniqueId(), new DeathLocation(event.getEntity().getLocation().clone(), System.nanoTime()));
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            PluginMessages.send(sender, (Component)Component.text((String)"L\u1ec7nh n\u00e0y ch\u1ec9 d\u00e0nh cho ng\u01b0\u1eddi ch\u01a1i.", (TextColor)NamedTextColor.RED));
            return true;
        }
        Player player = (Player)sender;
        if (args.length != 0) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"C\u00fa ph\u00e1p: /back", (TextColor)NamedTextColor.YELLOW));
            return true;
        }
        UUID playerId = player.getUniqueId();
        DeathLocation death = this.deathLocations.get(playerId);
        if (death == null) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng c\u00f3 v\u1ecb tr\u00ed ch\u1ebft g\u1ea7n \u0111\u00e2y \u0111\u1ec3 quay l\u1ea1i.", (TextColor)NamedTextColor.RED));
            return true;
        }
        long elapsed = (System.nanoTime() - death.recordedAtNanos()) / 1000000L;
        if (elapsed >= RETURN_WINDOW_MILLIS) {
            this.deathLocations.remove(playerId);
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"\u0110\u00e3 qu\u00e1 30 gi\u00e2y; kh\u00f4ng th\u1ec3 quay l\u1ea1i v\u1ecb tr\u00ed ch\u1ebft.", (TextColor)NamedTextColor.RED));
            return true;
        }
        if (death.location().getWorld() == null) {
            this.deathLocations.remove(playerId);
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Th\u1ebf gi\u1edbi ch\u1ee9a v\u1ecb tr\u00ed ch\u1ebft kh\u00f4ng c\u00f2n kh\u1ea3 d\u1ee5ng.", (TextColor)NamedTextColor.RED));
            return true;
        }
        if (!player.teleport(death.location(), PlayerTeleportEvent.TeleportCause.COMMAND)) {
            this.plugin.getLogger().warning("Could not return " + player.getName() + " to their death location.");
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng th\u1ec3 d\u1ecbch chuy\u1ec3n v\u1ec1 v\u1ecb tr\u00ed ch\u1ebft.", (TextColor)NamedTextColor.RED));
            return true;
        }
        this.deathLocations.remove(playerId);
        PluginMessages.send((CommandSender)player, (Component)Component.text((String)"\u0110\u00e3 quay l\u1ea1i v\u1ecb tr\u00ed b\u1ea1n v\u1eeba ch\u1ebft.", (TextColor)NamedTextColor.GREEN));
        return true;
    }

    private record DeathLocation(Location location, long recordedAtNanos) {
    }
}

