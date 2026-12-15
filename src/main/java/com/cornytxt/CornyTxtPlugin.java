/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.PluginCommand
 *  org.bukkit.command.TabCompleter
 *  org.bukkit.configuration.ConfigurationSection
 *  org.bukkit.configuration.file.YamlConfiguration
 *  org.bukkit.event.Listener
 *  org.bukkit.plugin.Plugin
 *  org.bukkit.plugin.java.JavaPlugin
 */
package com.cornytxt;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class CornyTxtPlugin
extends JavaPlugin {
    private static final Set<String> LEGACY_REMOVED_ITEM_IDS = Set.of("ruby", "sapphire", "corn_money", "atm_screen", "atm_withdraw", "atm_deposit", "atm_clear", "atm_backspace", "atm_key_0", "atm_key_1", "atm_key_2", "atm_key_3", "atm_key_4", "atm_key_5", "atm_key_6", "atm_key_7", "atm_key_8", "atm_key_9");
    private static final Set<String> LEGACY_WEAPON_AND_BUTTON_IDS = Set.of("shop_empty_slot", "shop_back_button", "shop_next_button", "skulk_sword", "amethyst_axe", "bamboo_spear", "bee_dagger", "cactus_club", "creaking_scythe", "guardian_trident", "magma_blade", "nether_star_sword", "soul_binder", "thunder_sword");
    private CustomItemService customItemService;
    private WeaponConfigService weaponConfigService;
    private ResourcePackService resourcePackService;
    private PetService petService;
    private WelcomeCodeService welcomeCodeService;
    private PvpService pvpService;
    private CombatService combatService;
    private LegendaryWeaponService legendaryWeaponService;
    private DeathBackService deathBackService;
    private EconomyTransferService economyTransferService;

    public void onEnable() {
        this.saveDefaultConfig();
        this.removeLegacyConfiguration();
        this.saveResourceIfMissing("items.yml");
        this.saveResourceIfMissing("vukhi.yml");
        this.migrateWeaponConfig();
        this.migrateItems();
        this.removeLegacyAssets();
        this.weaponConfigService = new WeaponConfigService(this);
        this.customItemService = new CustomItemService(this, this.weaponConfigService);
        this.reloadData();
        this.resourcePackService = new ResourcePackService(this, this.customItemService);
        this.petService = new PetService(this);
        this.welcomeCodeService = new WelcomeCodeService(this);
        this.pvpService = new PvpService(this);
        this.combatService = new CombatService(this, this.customItemService);
        this.legendaryWeaponService = new LegendaryWeaponService(this, this.customItemService, this.weaponConfigService, this.pvpService);
        this.deathBackService = new DeathBackService(this);
        this.economyTransferService = new EconomyTransferService(this);
        try {
            this.resourcePackService.generate();
            this.resourcePackService.restartHttpServer();
        }
        catch (IOException exception) {
            throw new IllegalStateException("Could not initialize CornyTxt resource-pack services", exception);
        }
        this.getServer().getPluginManager().registerEvents((Listener)this.resourcePackService, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.petService, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.pvpService, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.combatService, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.legendaryWeaponService, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.deathBackService, (Plugin)this);
        PluginCommand command = this.getCommand("cornytxt");
        if (command == null) {
            throw new IllegalStateException("The cornytxt command is missing from plugin.yml");
        }
        CornyTxtCommand executor = new CornyTxtCommand(this, this.customItemService, this.resourcePackService, this.legendaryWeaponService);
        command.setExecutor((CommandExecutor)executor);
        command.setTabCompleter((TabCompleter)executor);
        WeaponEditCommand weaponEditCommand = new WeaponEditCommand(this, this.customItemService, this.weaponConfigService, this.legendaryWeaponService);
        this.registerCommand("vukhi", weaponEditCommand, weaponEditCommand);
        this.registerCommand("lore", weaponEditCommand, weaponEditCommand);
        this.registerCommand("pet", this.petService, this.petService);
        this.registerCommand("thuanhoa", this.petService, null);
        this.registerCommand("nangcap", this.petService, null);
        this.registerCommand("code", this.welcomeCodeService, null);
        this.registerCommand("pvp", this.pvpService, null);
        this.registerCommand("quaylai", this.deathBackService, null);
        this.registerCommand("ck", this.economyTransferService, null);
        this.registerCommand("fix", new ItemRepairCommand(), null);
        this.getLogger().info("CornyTxt enabled with " + this.customItemService.getItemIds().size() + " custom items.");
    }

    private void registerCommand(String name, CommandExecutor executor, TabCompleter tabCompleter) {
        PluginCommand command = this.getCommand(name);
        if (command == null) {
            throw new IllegalStateException("The " + name + " command is missing from plugin.yml");
        }
        command.setExecutor(executor);
        if (tabCompleter != null) {
            command.setTabCompleter(tabCompleter);
        }
    }

    private void saveResourceIfMissing(String resourcePath) {
        Path target = this.getDataFolder().toPath().resolve(resourcePath);
        if (Files.exists(target, new LinkOption[0])) {
            if (Files.isRegularFile(target, new LinkOption[0])) {
                return;
            }
            throw new IllegalStateException("Resource path exists but is not a file: " + String.valueOf(target));
        }
        this.saveResource(resourcePath, false);
    }

    private void removeLegacyConfiguration() {
        boolean changed = false;
        if (this.getConfig().contains("bank")) {
            this.getConfig().set("bank", null);
            changed = true;
        }
        if (this.getConfig().contains("menu")) {
            this.getConfig().set("menu", null);
            changed = true;
        }
        if (this.getConfig().contains("custom-gui")) {
            this.getConfig().set("custom-gui", null);
            changed = true;
        }
        String oldPackUrl = "https://pikamc.vn/storage/resource_pack/21956_cornytxt-resource-pack-fixed_1796443649.zip";
        String oldPackSha1 = "143988730d9cd53e3e80eac2f95065d6056c331e";
        if (oldPackUrl.equals(this.getConfig().getString("resource-pack.url", "")) && oldPackSha1.equalsIgnoreCase(this.getConfig().getString("resource-pack.sha1", ""))) {
            this.getConfig().set("resource-pack.url", (Object)"https://pikamc.vn/storage/resource_pack/21956_cornytxt-launcher-compatible-logo-rank-icons_1796897379.zip");
            this.getConfig().set("resource-pack.sha1", (Object)"36C1B2DB423D52960E73484D2269B664EE9A0685");
            changed = true;
        }
        if (changed) {
            this.saveConfig();
        }
    }

    private void migrateItems() {
        File file = new File(this.getDataFolder(), "items.yml");
        YamlConfiguration current = YamlConfiguration.loadConfiguration((File)file);
        ConfigurationSection currentItems = current.getConfigurationSection("items");
        Object rawItems = current.get("items");
        if (current.contains("items") && currentItems == null && rawItems != null && !rawItems.equals(Map.of())) {
            throw new IllegalArgumentException("items.yml 'items' must be a section");
        }
        boolean changed = false;
        if (currentItems == null) {
            current.set("items", Map.of());
            changed = true;
        } else {
            for (String id : LEGACY_WEAPON_AND_BUTTON_IDS) {
                if (!currentItems.contains(id)) continue;
                currentItems.set(id, null);
                changed = true;
            }
            for (String id : LEGACY_REMOVED_ITEM_IDS) {
                if (!currentItems.contains(id)) continue;
                currentItems.set(id, null);
                changed = true;
            }
            for (String id : new ArrayList<String>(currentItems.getKeys(false))) {
                if (!id.startsWith("food_")) continue;
                currentItems.set(id, null);
                changed = true;
            }
        }
        if (current.contains("legendary-weapons-version")) {
            current.set("legendary-weapons-version", null);
            changed = true;
        }
        if (changed) {
            try {
                current.save(file);
            }
            catch (IOException exception) {
                throw new IllegalStateException("Could not migrate items.yml", exception);
            }
        }
    }

    private void migrateWeaponConfig() {
        List<?> originalActions;
        ConfigurationSection skill;
        File file = new File(this.getDataFolder(), "vukhi.yml");
        YamlConfiguration current = YamlConfiguration.loadConfiguration(file);
        if (current.getInt("config-version", 0) >= 2) {
            return;
        }
        ConfigurationSection weapon = current.getConfigurationSection("weapons.skulk_sword");
        skill = weapon == null ? null : weapon.getConfigurationSection("skill");
        if (skill != null && (originalActions = skill.getList("actions")) != null) {
            ArrayList<Object> migratedActions = new ArrayList<>();
            for (Object value : originalActions) {
                if (!(value instanceof Map<?, ?> originalAction)) {
                    migratedActions.add(value);
                    continue;
                }
                LinkedHashMap<String, Object> action = new LinkedHashMap<>();
                originalAction.forEach((key, actionValue) -> {
                    if (key instanceof String keyText) {
                        action.put(keyText, actionValue);
                    }
                });
                Object travelTicks = action.get("travel-ticks");
                boolean oldDefaultSpeed = travelTicks == null
                    || travelTicks instanceof Number number && number.doubleValue() == 3.0;
                if ("particle".equalsIgnoreCase(String.valueOf(action.get("type")))
                    && "SONIC_BOOM".equalsIgnoreCase(String.valueOf(action.get("particle")))
                    && Boolean.TRUE.equals(action.get("travel"))
                    && oldDefaultSpeed) {
                    action.put("travel-ticks", 10);
                }
                migratedActions.add(action);
            }
            skill.set("actions", migratedActions);
        }
        current.set("config-version", 2);
        try {
            current.save(file);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not migrate vukhi.yml", exception);
        }
    }

    private void removeLegacyAssets() {
        Path assets = this.getDataFolder().toPath().resolve("pack").resolve("assets");
        Path legacyItems = assets.resolve("cornytxt").resolve("textures").resolve("item");
        ArrayList<Path> obsoletePaths = new ArrayList<Path>(List.of(assets.resolve("cornytxt").resolve("models").resolve("nazgul_weaponry_vol_5"), assets.resolve("cornytxt").resolve("textures").resolve("nazgul_weaponry_vol_5"), assets.resolve("nazgul_weaponry_vol_7"), assets.resolve("nazgul_forge").resolve("models").resolve("nazgul_weaponry_vol_7"), assets.resolve("nazgul_forge").resolve("textures").resolve("nazgul_weaponry_vol_7"), this.getDataFolder().toPath().resolve("generated").resolve("CornyTxt-Nazgul-Fantasy-Weapons-1.21.8.zip"), this.getDataFolder().toPath().resolve("generated").resolve("CornyTxt-Resource-Pack-1.21.8.zip"), legacyItems.resolve("ruby.png"), legacyItems.resolve("sapphire.png"), legacyItems.resolve("corn_money.png"), legacyItems.resolve("corn_money_top.png"), legacyItems.resolve("corn_money_side.png"), legacyItems.resolve("atm_screen.png"), legacyItems.resolve("atm_withdraw.png"), legacyItems.resolve("atm_deposit.png"), legacyItems.resolve("atm_clear.png"), legacyItems.resolve("atm_backspace.png"), assets.resolve("cornytxt").resolve("textures").resolve("shopgui").resolve("empty_slot.png"), assets.resolve("cornytxt").resolve("textures").resolve("shopgui").resolve("shop_back_button.png"), assets.resolve("cornytxt").resolve("textures").resolve("shopgui").resolve("shop_next_button.png")));
        for (int digit = 0; digit <= 9; ++digit) {
            obsoletePaths.add(legacyItems.resolve("atm_key_" + digit + ".png"));
        }
        for (Path obsolete : obsoletePaths) {
            if (!Files.exists(obsolete, new LinkOption[0])) continue;
            try {
                if (Files.isDirectory(obsolete, new LinkOption[0])) {
                    try (Stream<Path> paths = Files.walk(obsolete, new FileVisitOption[0])) {
                        for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                            Files.deleteIfExists(path);
                        }
                    }
                } else {
                    Files.deleteIfExists(obsolete);
                }
            }
            catch (IOException exception) {
                throw new IllegalStateException("Could not remove obsolete content at " + String.valueOf(obsolete), exception);
            }
        }
    }

    public void onDisable() {
        if (this.legendaryWeaponService != null) {
            this.legendaryWeaponService.shutdown();
        }
        if (this.combatService != null) {
            this.combatService.shutdown();
        }
        if (this.petService != null) {
            this.petService.shutdown();
        }
        if (this.resourcePackService != null) {
            this.resourcePackService.stopHttpServer();
        }
    }

    void reloadData() {
        this.reloadConfig();
        if (this.weaponConfigService == null) {
            this.weaponConfigService = new WeaponConfigService(this);
        }
        if (this.customItemService == null) {
            this.customItemService = new CustomItemService(this, this.weaponConfigService);
        }
        Map<String, WeaponConfigService.WeaponDefinition> previousWeapons = this.weaponConfigService.getWeapons();
        try {
            this.weaponConfigService.load();
            this.customItemService.load();
        }
        catch (RuntimeException exception) {
            this.weaponConfigService.restore(previousWeapons);
            throw exception;
        }
    }

    ResourcePackService getResourcePackService() {
        return this.resourcePackService;
    }
}

