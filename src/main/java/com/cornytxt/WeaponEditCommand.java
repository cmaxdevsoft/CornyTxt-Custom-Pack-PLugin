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
 *  org.bukkit.command.TabCompleter
 *  org.bukkit.configuration.ConfigurationSection
 *  org.bukkit.configuration.file.YamlConfiguration
 *  org.bukkit.entity.Player
 *  org.bukkit.inventory.ItemStack
 */
package com.cornytxt;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class WeaponEditCommand
implements CommandExecutor,
TabCompleter {
    private final CornyTxtPlugin plugin;
    private final CustomItemService itemService;
    private final WeaponConfigService weaponConfigService;
    private final LegendaryWeaponService weaponService;
    private final Map<UUID, String> editingWeapons = new HashMap<UUID, String>();

    WeaponEditCommand(CornyTxtPlugin plugin, CustomItemService itemService, WeaponConfigService weaponConfigService, LegendaryWeaponService weaponService) {
        this.plugin = plugin;
        this.itemService = itemService;
        this.weaponConfigService = weaponConfigService;
        this.weaponService = weaponService;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("cornytxt.admin")) {
            this.send(sender, "B\u1ea1n kh\u00f4ng c\u00f3 quy\u1ec1n d\u00f9ng l\u1ec7nh n\u00e0y.", NamedTextColor.RED);
            return true;
        }
        if (command.getName().equalsIgnoreCase("lore")) {
            return this.editLore(sender, args);
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("edit")) {
            return this.beginEdit(sender);
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            return this.reload(sender);
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("done")) {
            return this.endEdit(sender);
        }
        this.send(sender, "D\u00f9ng: /vukhi <edit|reload|done> ho\u1eb7c /lore <d\u00f2ng> <n\u1ed9i dung>", NamedTextColor.YELLOW);
        return true;
    }

    private boolean beginEdit(CommandSender sender) {
        if (!(sender instanceof Player)) {
            this.send(sender, "L\u1ec7nh n\u00e0y ch\u1ec9 d\u00f9ng trong game.", NamedTextColor.RED);
            return true;
        }
        Player player = (Player)sender;
        String itemId = this.heldWeaponId(player);
        if (itemId == null) {
            this.send((CommandSender)player, "H\u00e3y c\u1ea7m v\u0169 kh\u00ed trong vukhi.yml tr\u00ean tay tr\u01b0\u1edbc.", NamedTextColor.RED);
            return true;
        }
        this.editingWeapons.put(player.getUniqueId(), itemId);
        this.send((CommandSender)player, "\u0110ang s\u1eeda " + itemId + ". D\u00f9ng /lore <d\u00f2ng> <n\u1ed9i dung>.", NamedTextColor.GREEN);
        return true;
    }

    private boolean editLore(CommandSender sender, String[] args) {
        ConfigurationSection weapon;
        int line;
        if (!(sender instanceof Player)) {
            this.send(sender, "L\u1ec7nh n\u00e0y ch\u1ec9 d\u00f9ng trong game.", NamedTextColor.RED);
            return true;
        }
        Player player = (Player)sender;
        String editingId = this.editingWeapons.get(player.getUniqueId());
        if (editingId == null) {
            this.send((CommandSender)player, "Tr\u01b0\u1edbc ti\u00ean c\u1ea7m v\u0169 kh\u00ed r\u1ed3i d\u00f9ng /vukhi edit.", NamedTextColor.RED);
            return true;
        }
        if (!editingId.equals(this.heldWeaponId(player))) {
            this.editingWeapons.remove(player.getUniqueId());
            this.send((CommandSender)player, "B\u1ea1n \u0111\u00e3 \u0111\u1ed5i v\u1eadt ph\u1ea9m. C\u1ea7m \u0111\u00fang v\u0169 kh\u00ed r\u1ed3i d\u00f9ng /vukhi edit l\u1ea1i.", NamedTextColor.RED);
            return true;
        }
        if (args.length < 2) {
            this.send((CommandSender)player, "D\u00f9ng: /lore <d\u00f2ng> <n\u1ed9i dung>", NamedTextColor.YELLOW);
            return true;
        }
        try {
            line = Integer.parseInt(args[0]);
        }
        catch (NumberFormatException exception) {
            this.send((CommandSender)player, "S\u1ed1 d\u00f2ng ph\u1ea3i l\u00e0 s\u1ed1 t\u1eeb 1 \u0111\u1ebfn 64.", NamedTextColor.RED);
            return true;
        }
        if (line < 1 || line > 64) {
            this.send((CommandSender)player, "S\u1ed1 d\u00f2ng ph\u1ea3i t\u1eeb 1 \u0111\u1ebfn 64.", NamedTextColor.RED);
            return true;
        }
        String content = String.join((CharSequence)" ", Arrays.copyOfRange(args, 1, args.length));
        if (content.isBlank() || content.length() > 1024) {
            this.send((CommandSender)player, "N\u1ed9i dung lore kh\u00f4ng \u0111\u01b0\u1ee3c \u0111\u1ec3 tr\u1ed1ng ho\u1eb7c d\u00e0i h\u01a1n 1024 k\u00fd t\u1ef1.", NamedTextColor.RED);
            return true;
        }
        File file = new File(this.plugin.getDataFolder(), "vukhi.yml");
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration((File)file);
        ConfigurationSection weapons = configuration.getConfigurationSection("weapons");
        weapon = weapons == null ? null : weapons.getConfigurationSection(editingId);
        if (weapon == null) {
            this.send((CommandSender)player, "Kh\u00f4ng t\u00ecm th\u1ea5y c\u1ea5u h\u00ecnh " + editingId + " trong vukhi.yml.", NamedTextColor.RED);
            return true;
        }
        ArrayList<String> lore = new ArrayList<String>(weapon.getStringList("lore"));
        if (line > lore.size() + 1) {
            this.send((CommandSender)player, "Lore hi\u1ec7n c\u00f3 " + lore.size() + " d\u00f2ng; ch\u1ec9 c\u00f3 th\u1ec3 s\u1eeda d\u00f2ng \u0111\u00e3 c\u00f3 ho\u1eb7c th\u00eam d\u00f2ng " + (lore.size() + 1) + ".", NamedTextColor.RED);
            return true;
        }
        if (line == lore.size() + 1) {
            lore.add(content);
        } else {
            lore.set(line - 1, content);
        }
        weapon.set("lore", lore);
        try {
            configuration.save(file);
        }
        catch (IOException exception) {
            this.plugin.getLogger().severe("Could not save vukhi.yml lore for " + editingId + ": " + exception.getMessage());
            this.send((CommandSender)player, "Kh\u00f4ng l\u01b0u \u0111\u01b0\u1ee3c vukhi.yml: " + exception.getMessage(), NamedTextColor.RED);
            return true;
        }
        ItemStack heldItem = player.getInventory().getItemInMainHand();
        this.reloadAndApply(player, editingId, heldItem, "\u0110\u00e3 c\u1eadp nh\u1eadt lore d\u00f2ng " + line + " cho " + editingId + " v\u00e0 \u00e1p d\u1ee5ng l\u00ean v\u1eadt ph\u1ea9m.");
        return true;
    }

    private boolean reload(CommandSender sender) {
        if (!(sender instanceof Player)) {
            this.send(sender, "V\u00e0o game, c\u1ea7m v\u0169 kh\u00ed c\u1ea7n c\u1eadp nh\u1eadt r\u1ed3i d\u00f9ng /vukhi reload.", NamedTextColor.RED);
            return true;
        }
        Player player = (Player)sender;
        String itemId = this.heldWeaponId(player);
        if (itemId == null) {
            this.send((CommandSender)player, "C\u1ea7m v\u0169 kh\u00ed c\u1ea7n c\u1eadp nh\u1eadt tr\u00ean tay r\u1ed3i m\u1edbi d\u00f9ng /vukhi reload.", NamedTextColor.RED);
            return true;
        }
        ItemStack heldItem = player.getInventory().getItemInMainHand();
        this.reloadAndApply(player, itemId, heldItem, "\u0110\u00e3 n\u1ea1p l\u1ea1i vukhi.yml v\u00e0 c\u1eadp nh\u1eadt " + itemId + " tr\u00ean tay.");
        return true;
    }

    private boolean reloadAndApply(Player player, String itemId, ItemStack heldItem, String successMessage) {
        try {
            this.reloadConfiguration();
        }
        catch (IllegalArgumentException | IllegalStateException exception) {
            this.reportReloadFailure((CommandSender)player, exception);
            return false;
        }
        if (!this.weaponConfigService.getWeapons().containsKey(itemId) || !this.itemService.refreshAppearance(heldItem)) {
            this.send((CommandSender)player, "V\u0169 kh\u00ed " + itemId + " kh\u00f4ng c\u00f2n trong vukhi.yml sau khi n\u1ea1p l\u1ea1i.", NamedTextColor.RED);
            return false;
        }
        player.getInventory().setItemInMainHand(heldItem);
        this.send((CommandSender)player, successMessage, NamedTextColor.GREEN);
        return true;
    }

    private void reloadConfiguration() {
        this.plugin.reloadData();
        this.weaponService.reloadRecipes();
    }

    private boolean endEdit(CommandSender sender) {
        if (!(sender instanceof Player)) {
            this.send(sender, "L\u1ec7nh n\u00e0y ch\u1ec9 d\u00f9ng trong game.", NamedTextColor.RED);
            return true;
        }
        Player player = (Player)sender;
        if (this.editingWeapons.remove(player.getUniqueId()) == null) {
            this.send((CommandSender)player, "B\u1ea1n ch\u01b0a v\u00e0o ch\u1ebf \u0111\u1ed9 s\u1eeda v\u0169 kh\u00ed.", NamedTextColor.YELLOW);
        } else {
            this.send((CommandSender)player, "\u0110\u00e3 tho\u00e1t ch\u1ebf \u0111\u1ed9 s\u1eeda v\u0169 kh\u00ed.", NamedTextColor.GREEN);
        }
        return true;
    }

    private String heldWeaponId(Player player) {
        String itemId = this.itemService.getCustomItemId(player.getInventory().getItemInMainHand());
        return itemId != null && this.weaponConfigService.getWeapons().containsKey(itemId) ? itemId : null;
    }

    private void reportReloadFailure(CommandSender sender, RuntimeException exception) {
        this.plugin.getLogger().severe("Could not reload weapon configuration: " + exception.getMessage());
        this.send(sender, "N\u1ea1p v\u0169 kh\u00ed th\u1ea5t b\u1ea1i: " + exception.getMessage(), NamedTextColor.RED);
    }

    private void send(CommandSender sender, String message, NamedTextColor color) {
        PluginMessages.send(sender, (Component)Component.text((String)message, (TextColor)color));
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("cornytxt.admin")) {
            return List.of();
        }
        if (command.getName().equalsIgnoreCase("vukhi") && args.length == 1) {
            return List.of("edit", "reload", "done").stream().filter(value -> value.regionMatches(true, 0, args[0], 0, args[0].length())).toList();
        }
        if (command.getName().equalsIgnoreCase("lore") && args.length == 1 && sender instanceof Player) {
            Player player = (Player)sender;
            String itemId = this.editingWeapons.get(player.getUniqueId());
            WeaponConfigService.WeaponDefinition weapon = itemId == null ? null : this.weaponConfigService.getWeapons().get(itemId);
            if (weapon != null) {
                int nextLine = weapon.item().lore().size() + 1;
                return List.of("1", Integer.toString(nextLine)).stream().distinct().filter(value -> value.startsWith(args[0])).toList();
            }
        }
        return List.of();
    }
}

