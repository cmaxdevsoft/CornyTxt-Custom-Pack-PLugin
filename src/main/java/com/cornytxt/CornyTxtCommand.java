/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.kyori.adventure.text.Component
 *  net.kyori.adventure.text.format.NamedTextColor
 *  net.kyori.adventure.text.format.TextColor
 *  org.bukkit.Bukkit
 *  org.bukkit.command.Command
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.CommandSender
 *  org.bukkit.command.TabCompleter
 *  org.bukkit.entity.Player
 *  org.bukkit.inventory.ItemStack
 */
package com.cornytxt;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class CornyTxtCommand
implements CommandExecutor,
TabCompleter {
    private final CornyTxtPlugin plugin;
    private final CustomItemService customItemService;
    private final ResourcePackService resourcePackService;
    private final LegendaryWeaponService legendaryWeaponService;

    CornyTxtCommand(CornyTxtPlugin plugin, CustomItemService customItemService, ResourcePackService resourcePackService, LegendaryWeaponService legendaryWeaponService) {
        this.plugin = plugin;
        this.customItemService = customItemService;
        this.resourcePackService = resourcePackService;
        this.legendaryWeaponService = legendaryWeaponService;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            this.sendUsage(sender, label);
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("cornytxt.admin")) {
                PluginMessages.send(sender, (Component)Component.text((String)"You do not have permission.", (TextColor)NamedTextColor.RED));
                return true;
            }
            if (args.length > 2 || args.length == 2 && !args[1].equalsIgnoreCase("weapons")) {
                this.sendUsage(sender, label);
                return true;
            }
            return this.reload(sender, args.length == 2);
        }
        if (args[0].equalsIgnoreCase("give")) {
            return this.give(sender, args);
        }
        if (args[0].equalsIgnoreCase("pack")) {
            if (!sender.hasPermission("cornytxt.admin")) {
                PluginMessages.send(sender, (Component)Component.text((String)"You do not have permission.", (TextColor)NamedTextColor.RED));
                return true;
            }
            try {
                this.resourcePackService.generate();
                PluginMessages.send(sender, (Component)Component.text((String)("Resource pack generated: " + String.valueOf(this.resourcePackService.getOutputFile().toAbsolutePath())), (TextColor)NamedTextColor.GREEN));
            }
            catch (IOException | IllegalArgumentException exception) {
                this.plugin.getLogger().severe("Could not generate resource pack: " + exception.getMessage());
                PluginMessages.send(sender, (Component)Component.text((String)("Resource pack generation failed: " + exception.getMessage()), (TextColor)NamedTextColor.RED));
            }
            return true;
        }
        this.sendUsage(sender, label);
        return true;
    }

    private boolean reload(CommandSender sender, boolean weaponsOnly) {
        try {
            this.plugin.reloadData();
            this.legendaryWeaponService.reloadRecipes();
            this.resourcePackService.generate();
            this.resourcePackService.restartHttpServer();
            String message = weaponsOnly ? "Weapon configuration reloaded from vukhi.yml." : "CornyTxt configuration reloaded.";
            PluginMessages.send(sender, (Component)Component.text((String)message, (TextColor)NamedTextColor.GREEN));
        }
        catch (IOException | IllegalArgumentException | IllegalStateException exception) {
            this.plugin.getLogger().severe("Could not reload configuration: " + exception.getMessage());
            PluginMessages.send(sender, (Component)Component.text((String)("Reload failed: " + exception.getMessage()), (TextColor)NamedTextColor.RED));
        }
        return true;
    }

    private boolean give(CommandSender sender, String[] args) {
        if (!sender.hasPermission("cornytxt.admin")) {
            PluginMessages.send(sender, (Component)Component.text((String)"You do not have permission.", (TextColor)NamedTextColor.RED));
            return true;
        }
        if (args.length < 3 || args.length > 4) {
            this.sendUsage(sender, "cornytxt");
            return true;
        }
        Player target = Bukkit.getPlayerExact((String)args[1]);
        if (target == null) {
            PluginMessages.send(sender, (Component)Component.text((String)"That player is not online.", (TextColor)NamedTextColor.RED));
            return true;
        }
        String itemId = args[2];
        int amount = 1;
        if (args.length == 4) {
            try {
                amount = Integer.parseInt(args[3]);
            }
            catch (NumberFormatException exception) {
                PluginMessages.send(sender, (Component)Component.text((String)"Amount must be a number from 1 to 99.", (TextColor)NamedTextColor.RED));
                return true;
            }
        }
        if (amount < 1 || amount > 99) {
            PluginMessages.send(sender, (Component)Component.text((String)"Amount must be between 1 and 99.", (TextColor)NamedTextColor.RED));
            return true;
        }
        ItemStack item = this.customItemService.createItem(itemId, amount);
        if (item == null) {
            PluginMessages.send(sender, (Component)Component.text((String)("Unknown custom item: " + itemId), (TextColor)NamedTextColor.RED));
            return true;
        }
        target.getInventory().addItem(new ItemStack[]{item}).values().forEach(leftover -> target.getWorld().dropItemNaturally(target.getLocation(), leftover));
        PluginMessages.send(sender, (Component)Component.text((String)("Gave " + amount + " " + itemId + " to " + target.getName() + "."), (TextColor)NamedTextColor.GREEN));
        return true;
    }

    private void sendUsage(CommandSender sender, String label) {
        PluginMessages.send(sender, (Component)Component.text((String)("Usage: /" + label + " [reload [weapons]|pack|give <player> <item> [amount]]"), (TextColor)NamedTextColor.YELLOW));
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            ArrayList<String> suggestions = new ArrayList<String>();
            if (sender.hasPermission("cornytxt.admin")) {
                suggestions.add("reload");
                suggestions.add("give");
                suggestions.add("pack");
            }
            return this.filter(suggestions, args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("reload") && sender.hasPermission("cornytxt.admin")) {
            return this.filter(List.of("weapons"), args[1]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give") && sender.hasPermission("cornytxt.admin")) {
            return this.filter(Bukkit.getOnlinePlayers().stream().map(player -> player.getName()).toList(), args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give") && sender.hasPermission("cornytxt.admin")) {
            return this.filter(new ArrayList<String>(this.customItemService.getItemIds()), args[2]);
        }
        return List.of();
    }

    private List<String> filter(List<String> values, String prefix) {
        return values.stream().filter(value -> value.regionMatches(true, 0, prefix, 0, prefix.length())).toList();
    }
}

