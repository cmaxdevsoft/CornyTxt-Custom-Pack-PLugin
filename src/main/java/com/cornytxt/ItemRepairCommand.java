/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.kyori.adventure.text.Component
 *  net.kyori.adventure.text.format.NamedTextColor
 *  net.kyori.adventure.text.format.TextColor
 *  org.bukkit.command.Command
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.CommandSender
 *  org.bukkit.entity.Player
 *  org.bukkit.inventory.ItemStack
 *  org.bukkit.inventory.meta.Damageable
 *  org.bukkit.inventory.meta.ItemMeta
 */
package com.cornytxt;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

final class ItemRepairCommand
implements CommandExecutor {
    ItemRepairCommand() {
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        ItemMeta itemMeta;
        if (!(sender instanceof Player)) {
            PluginMessages.send(sender, (Component)Component.text((String)"L\u1ec7nh n\u00e0y ch\u1ec9 d\u00f9ng trong tr\u00f2 ch\u01a1i.", (TextColor)NamedTextColor.RED));
            return true;
        }
        Player player = (Player)sender;
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir() || item.getType().getMaxDurability() <= 0 || !((itemMeta = item.getItemMeta()) instanceof Damageable)) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"V\u1eadt ph\u1ea9m \u0111ang c\u1ea7m kh\u00f4ng th\u1ec3 s\u1eeda.", (TextColor)NamedTextColor.RED));
            return true;
        }
        Damageable damageable = (Damageable)itemMeta;
        if (damageable.getDamage() == 0) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"V\u1eadt ph\u1ea9m n\u00e0y \u0111\u00e3 s\u1eeda ho\u00e0n to\u00e0n.", (TextColor)NamedTextColor.YELLOW));
            return true;
        }
        damageable.setDamage(0);
        item.setItemMeta((ItemMeta)damageable);
        PluginMessages.send((CommandSender)player, (Component)Component.text((String)"\u0110\u00e3 s\u1eeda v\u1eadt ph\u1ea9m \u0111ang c\u1ea7m mi\u1ec5n ph\u00ed.", (TextColor)NamedTextColor.GREEN));
        return true;
    }
}

