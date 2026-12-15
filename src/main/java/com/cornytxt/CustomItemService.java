/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.kyori.adventure.text.Component
 *  net.kyori.adventure.text.format.TextDecoration
 *  net.kyori.adventure.text.minimessage.MiniMessage
 *  org.bukkit.Material
 *  org.bukkit.NamespacedKey
 *  org.bukkit.Registry
 *  org.bukkit.configuration.ConfigurationSection
 *  org.bukkit.configuration.file.YamlConfiguration
 *  org.bukkit.enchantments.Enchantment
 *  org.bukkit.inventory.ItemFlag
 *  org.bukkit.inventory.ItemStack
 *  org.bukkit.inventory.meta.ItemMeta
 *  org.bukkit.persistence.PersistentDataType
 *  org.bukkit.plugin.Plugin
 *  org.bukkit.plugin.java.JavaPlugin
 */
package com.cornytxt;

import java.io.File;
import java.lang.invoke.CallSite;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

final class CustomItemService {
    private static final Pattern LEGACY_HEX_COLOR = Pattern.compile("(?i)&x(?:&[0-9a-f]){6}");
    private static final Pattern LEGACY_RGB_COLOR = Pattern.compile("(?i)&#([0-9a-f]{6})");
    private static final Pattern LEGACY_FORMAT_CODE = Pattern.compile("(?i)&([0-9a-fk-or])");
    private final JavaPlugin plugin;
    private final WeaponConfigService weaponConfigService;
    private final NamespacedKey itemIdKey;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final Map<String, ItemDefinition> items = new LinkedHashMap<String, ItemDefinition>();

    CustomItemService(JavaPlugin plugin, WeaponConfigService weaponConfigService) {
        this.plugin = plugin;
        this.weaponConfigService = weaponConfigService;
        this.itemIdKey = new NamespacedKey((Plugin)plugin, "item_id");
    }

    void load() {
        File file = new File(this.plugin.getDataFolder(), "items.yml");
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration((File)file);
        ConfigurationSection section = configuration.getConfigurationSection("items");
        LinkedHashMap<String, ItemDefinition> loadedItems = new LinkedHashMap<String, ItemDefinition>();
        HashSet<CallSite> customModelDataKeys = new HashSet<CallSite>();
        for (String id : section == null ? Set.<String>of() : section.getKeys(false)) {
            NamespacedKey modelFile;
            NamespacedKey itemModel;
            ConfigurationSection itemSection = section.getConfigurationSection(id);
            if (itemSection == null) {
                throw new IllegalArgumentException("Invalid item definition: " + id);
            }
            if (id.contains("..") || id.startsWith("/") || id.endsWith("/") || !id.matches("[a-z0-9._/-]+")) {
                throw new IllegalArgumentException("Invalid custom item ID '" + id + "'");
            }
            Material material = Material.matchMaterial((String)itemSection.getString("material", ""));
            if (material == null || !material.isItem()) {
                throw new IllegalArgumentException("Invalid item material for '" + id + "'");
            }
            String name = (String)itemSection.getString("name", id);
            List<String> lore = itemSection.getStringList("lore");
            LinkedHashMap<Enchantment, Integer> enchantments = new LinkedHashMap<Enchantment, Integer>();
            ConfigurationSection enchantmentSection = itemSection.getConfigurationSection("enchantments");
            if (enchantmentSection != null) {
                for (String enchantmentName : enchantmentSection.getKeys(false)) {
                    if (!enchantmentSection.isInt(enchantmentName)) {
                        throw new IllegalArgumentException("Invalid enchantment level for '" + id + "': " + enchantmentName);
                    }
                    NamespacedKey enchantmentKey = enchantmentName.contains(":") ? NamespacedKey.fromString((String)enchantmentName) : NamespacedKey.minecraft((String)enchantmentName);
                    Enchantment enchantment = enchantmentKey == null ? null : RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).get(enchantmentKey);
                    int level = enchantmentSection.getInt(enchantmentName);
                    if (enchantment == null || level < 1 || level > 18) {
                        throw new IllegalArgumentException("Invalid enchantment for '" + id + "': " + enchantmentName + " " + level);
                    }
                    enchantments.put(enchantment, level);
                }
            }
            itemModel = itemSection.contains("item-model") ? this.parseKey(itemSection.getString("item-model", ""), id, "item-model") : null;
            NamespacedKey texture = itemSection.contains("texture") ? this.parseKey(itemSection.getString("texture", ""), id, "texture") : (itemModel == null ? null : new NamespacedKey("cornytxt", "item/" + id));
            modelFile = itemSection.contains("model-file") ? this.parseKey(itemSection.getString("model-file", ""), id, "model-file") : null;
            if (itemModel == null && (texture != null || modelFile != null)) {
                throw new IllegalArgumentException("Texture or model-file requires item-model for '" + id + "'");
            }
            if (itemModel != null && modelFile == null && texture == null) {
                throw new IllegalArgumentException("Texture is required when no model-file is set for '" + id + "'");
            }
            Integer customModelData = null;
            if (itemSection.contains("custom-model-data")) {
                if (!itemSection.isInt("custom-model-data")) {
                    throw new IllegalArgumentException("custom-model-data must be an integer for '" + id + "'");
                }
                customModelData = itemSection.getInt("custom-model-data");
                if (customModelData <= 0) {
                    throw new IllegalArgumentException("custom-model-data must be positive for '" + id + "'");
                }
                if (itemModel == null) {
                    throw new IllegalArgumentException("custom-model-data requires item-model for '" + id + "'");
                }
                String customModelDataKey = material.name() + ":" + customModelData;
                if (!customModelDataKeys.add((CallSite)((Object)customModelDataKey))) {
                    throw new IllegalArgumentException("Duplicate custom-model-data for " + String.valueOf(material) + ": " + customModelData);
                }
            }
            ItemDefinition definition = new ItemDefinition(material, name, lore, enchantments, itemModel, texture, customModelData, modelFile);
            if (itemModel != null && loadedItems.values().stream().anyMatch(existing -> itemModel.equals((Object)existing.itemModel()))) {
                throw new IllegalArgumentException("Duplicate item-model key for '" + id + "'");
            }
            loadedItems.put(id, definition);
        }
        for (WeaponConfigService.WeaponDefinition weapon : this.weaponConfigService.getWeapons().values()) {
            if (loadedItems.putIfAbsent(weapon.id(), weapon.item()) == null) continue;
            throw new IllegalArgumentException("Duplicate custom item and weapon ID '" + weapon.id() + "'");
        }
        this.items.clear();
        this.items.putAll(loadedItems);
    }

    ItemStack createItem(String id, int amount) {
        ItemDefinition definition = this.items.get(id);
        if (definition == null) {
            return null;
        }
        ItemStack item = new ItemStack(definition.material(), amount);
        ItemMeta meta = item.getItemMeta();
        definition.enchantments().forEach((enchantment, level) -> meta.addEnchant(enchantment, level.intValue(), true));
        this.applyPresentation(meta, definition);
        meta.getPersistentDataContainer().set(this.itemIdKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    boolean refreshAppearance(ItemStack item) {
        ItemDefinition definition;
        String id = this.getCustomItemId(item);
        definition = id == null ? null : this.items.get(id);
        if (definition == null) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        for (Enchantment enchantment2 : meta.getEnchants().keySet()) {
            meta.removeEnchant(enchantment2);
        }
        definition.enchantments().forEach((enchantment, level) -> meta.addEnchant(enchantment, level.intValue(), true));
        this.applyPresentation(meta, definition);
        item.setItemMeta(meta);
        return true;
    }

    private void applyPresentation(ItemMeta meta, ItemDefinition definition) {
        meta.displayName(this.deserializeText(definition.name()));
        meta.lore(definition.lore().stream().map(this::deserializeText).toList());
        meta.removeItemFlags(new ItemFlag[]{ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES});
        if (!definition.enchantments().isEmpty()) {
            meta.addItemFlags(new ItemFlag[]{ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES});
        }
        meta.setItemModel(definition.itemModel());

    }

    private Component deserializeText(String text) {
        String converted = LEGACY_HEX_COLOR.matcher(text).replaceAll(match -> {
            String hex = match.group().replaceFirst("(?i)&x", "").replace("&", "");
            return "<#" + hex + ">";
        });
        converted = LEGACY_RGB_COLOR.matcher(converted).replaceAll(match -> "<#" + match.group(1) + ">");
        Matcher matcher = LEGACY_FORMAT_CODE.matcher(converted);
        StringBuilder miniMessageText = new StringBuilder();
        while (matcher.find()) {
            String tag = switch (matcher.group(1).toLowerCase(Locale.ROOT)) {
                case "0" -> "black";
                case "1" -> "dark_blue";
                case "2" -> "dark_green";
                case "3" -> "dark_aqua";
                case "4" -> "dark_red";
                case "5" -> "dark_purple";
                case "6" -> "gold";
                case "7" -> "gray";
                case "8" -> "dark_gray";
                case "9" -> "blue";
                case "a" -> "green";
                case "b" -> "aqua";
                case "c" -> "red";
                case "d" -> "light_purple";
                case "e" -> "yellow";
                case "f" -> "white";
                case "k" -> "obfuscated";
                case "l" -> "bold";
                case "m" -> "strikethrough";
                case "n" -> "underlined";
                case "o" -> "italic";
                case "r" -> "reset";
                default -> throw new IllegalStateException("Unexpected legacy formatting code");
            };
            matcher.appendReplacement(miniMessageText, Matcher.quoteReplacement("<" + tag + ">"));
        }
        matcher.appendTail(miniMessageText);
        return this.miniMessage.deserialize("<italic:false>" + miniMessageText).decoration(TextDecoration.ITALIC, false);
    }

    String getCustomItemId(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        return (String)meta.getPersistentDataContainer().get(this.itemIdKey, PersistentDataType.STRING);
    }

    Set<String> getItemIds() {
        return Collections.unmodifiableSet(this.items.keySet());
    }

    Map<String, ItemDefinition> getItems() {
        return Collections.unmodifiableMap(this.items);
    }

    private NamespacedKey parseKey(String value, String itemId, String field) {
        NamespacedKey key = NamespacedKey.fromString((String)value);
        if (key == null || key.getKey().contains("..") || key.getKey().startsWith("/") || key.getKey().endsWith("/")) {
            throw new IllegalArgumentException("Invalid " + field + " for '" + itemId + "': " + value);
        }
        return key;
    }

    record ItemDefinition(Material material, String name, List<String> lore, Map<Enchantment, Integer> enchantments, NamespacedKey itemModel, NamespacedKey texture, Integer customModelData, NamespacedKey modelFile) {
        ItemDefinition {
            lore = List.copyOf(lore);
            enchantments = Map.copyOf(enchantments);
        }
    }
}

