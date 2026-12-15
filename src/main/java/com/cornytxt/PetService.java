/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.destroystokyo.paper.entity.Pathfinder
 *  com.destroystokyo.paper.entity.Pathfinder$PathResult
 *  net.kyori.adventure.text.Component
 *  net.kyori.adventure.text.TextComponent
 *  net.kyori.adventure.text.format.NamedTextColor
 *  net.kyori.adventure.text.format.TextColor
 *  net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
 *  net.milkbowl.vault.economy.Economy
 *  net.milkbowl.vault.economy.EconomyResponse
 *  org.bukkit.Bukkit
 *  org.bukkit.Location
 *  org.bukkit.Material
 *  org.bukkit.NamespacedKey
 *  org.bukkit.OfflinePlayer
 *  org.bukkit.World
 *  org.bukkit.attribute.Attribute
 *  org.bukkit.attribute.AttributeInstance
 *  org.bukkit.command.Command
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.CommandSender
 *  org.bukkit.command.TabCompleter
 *  org.bukkit.configuration.ConfigurationSection
 *  org.bukkit.configuration.file.YamlConfiguration
 *  org.bukkit.entity.Ageable
 *  org.bukkit.entity.AnimalTamer
 *  org.bukkit.entity.Entity
 *  org.bukkit.entity.EntityType
 *  org.bukkit.entity.HumanEntity
 *  org.bukkit.entity.LivingEntity
 *  org.bukkit.entity.Mob
 *  org.bukkit.entity.Player
 *  org.bukkit.entity.Projectile
 *  org.bukkit.entity.Tameable
 *  org.bukkit.event.EventHandler
 *  org.bukkit.event.EventPriority
 *  org.bukkit.event.Listener
 *  org.bukkit.event.entity.EntityDamageByEntityEvent
 *  org.bukkit.event.entity.EntityDamageEvent
 *  org.bukkit.event.inventory.InventoryClickEvent
 *  org.bukkit.event.inventory.InventoryDragEvent
 *  org.bukkit.event.player.PlayerInteractEntityEvent
 *  org.bukkit.event.player.PlayerJoinEvent
 *  org.bukkit.event.player.PlayerQuitEvent
 *  org.bukkit.inventory.EquipmentSlot
 *  org.bukkit.inventory.Inventory
 *  org.bukkit.inventory.InventoryHolder
 *  org.bukkit.inventory.ItemStack
 *  org.bukkit.inventory.meta.ItemMeta
 *  org.bukkit.persistence.PersistentDataType
 *  org.bukkit.plugin.Plugin
 *  org.bukkit.plugin.RegisteredServiceProvider
 *  org.bukkit.plugin.java.JavaPlugin
 *  org.bukkit.projectiles.ProjectileSource
 *  org.bukkit.scheduler.BukkitTask
 */
package com.cornytxt;

import com.destroystokyo.paper.entity.Pathfinder;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.AnimalTamer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.scheduler.BukkitTask;

final class PetService
implements Listener,
CommandExecutor,
TabCompleter {
    private static final LegacyComponentSerializer LEGACY_FORMAT = LegacyComponentSerializer.legacyAmpersand();
    private static final Map<String, EntityType> PET_TYPES = PetService.petTypes();
    private static final int MAX_LEVEL = 30;
    private static final double UPGRADE_COST = 20000.0;
    private static final double BASE_MAX_HEALTH = 20.0;
    private static final double MAX_HEALTH_PER_LEVEL = 2.0;
    private static final double BASE_ATTACK_DAMAGE = 6.0;
    private static final double ATTACK_DAMAGE_PER_LEVEL = 0.5;
    private static final long DEFEND_DURATION_TICKS = 200L;
    private static final double MAX_OWNER_DISTANCE_SQUARED = 400.0;
    private static final int TAMING_PROGRESS_PER_CLICK = 20;
    private static final int MAX_TAMING_CHANCE = 90;
    private final JavaPlugin plugin;
    private final File dataFile;
    private final Economy economy;
    private YamlConfiguration data = new YamlConfiguration();
    private final Map<UUID, Set<String>> ownedPets = new LinkedHashMap<UUID, Set<String>>();
    private final Map<UUID, String> selectedPets = new LinkedHashMap<UUID, String>();
    private final Map<UUID, Map<String, String>> petNames = new LinkedHashMap<UUID, Map<String, String>>();
    private final Map<UUID, Map<String, Integer>> petLevels = new LinkedHashMap<UUID, Map<String, Integer>>();
    private final Map<UUID, ActivePet> activePets = new LinkedHashMap<UUID, ActivePet>();
    private final Map<UUID, TamingAttempt> tamingAttempts = new LinkedHashMap<UUID, TamingAttempt>();
    private final NamespacedKey petOwnerKey;
    private BukkitTask followTask;

    PetService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "pets.yml");
        this.petOwnerKey = new NamespacedKey((Plugin)plugin, "mini_pet_owner");
        RegisteredServiceProvider<Economy> registration = Bukkit.getServicesManager().getRegistration(Economy.class);
        this.economy = registration == null ? null : registration.getProvider();
        if (this.economy == null) {
            plugin.getLogger().warning("Pet upgrades are unavailable: no Vault economy provider is registered.");
        }
        this.loadPets();
        this.removeOrphanedPets();
        this.followTask = Bukkit.getScheduler().runTaskTimer((Plugin)plugin, this::updatePets, 1L, 1L);
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            PluginMessages.send(sender, (Component)Component.text((String)"Ch\u1ec9 ng\u01b0\u1eddi ch\u01a1i m\u1edbi d\u00f9ng \u0111\u01b0\u1ee3c th\u00fa c\u01b0ng.", (TextColor)NamedTextColor.RED));
            return true;
        }
        Player player = (Player)sender;
        if (command.getName().equalsIgnoreCase("nangcap")) {
            this.upgradeActivePet(player);
            return true;
        }
        if (command.getName().equalsIgnoreCase("thuanhoa") || args.length > 0 && args[0].equalsIgnoreCase("tame")) {
            UUID playerId = player.getUniqueId();
            if (!this.tamingAttempts.containsKey(playerId)) {
                this.tamingAttempts.put(playerId, new TamingAttempt());
                PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Chu\u1ed9t ph\u1ea3i nhi\u1ec1u l\u1ea7n v\u00e0o c\u00f9ng m\u1ed9t mob \u0111\u1ec3 t\u0103ng ti\u1ebfn tr\u00ecnh v\u00e0 c\u01a1 h\u1ed9i thu\u1ea7n h\u00f3a.", (TextColor)NamedTextColor.YELLOW));
            } else {
                this.tamingAttempts.remove(playerId);
                PluginMessages.send((CommandSender)player, (Component)Component.text((String)"\u0110\u00e3 h\u1ee7y ch\u1ebc \u0111\u1ed9 thu\u1ea7n h\u00f3a.", (TextColor)NamedTextColor.YELLOW));
            }
            return true;
        }
        if (args.length == 0) {
            this.openPetMenu(player);
            return true;
        }
        if (args[0].equalsIgnoreCase("list")) {
            Set<String> pets = this.ownedPets.getOrDefault(player.getUniqueId(), Set.of());
            if (pets.isEmpty()) {
                PluginMessages.send((CommandSender)player, (Component)Component.text((String)"B\u1ea1n ch\u01b0a c\u00f3 pet n\u00e0o. D\u00f9ng /thuanhoa \u0111\u1ec3 thu\u1ea7n h\u00f3a.", (TextColor)NamedTextColor.YELLOW));
                return true;
            }
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)("Pet \u0111\u00e3 thu\u1ea7n h\u00f3a: " + String.join((CharSequence)", ", pets)), (TextColor)NamedTextColor.YELLOW));
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"/pet m\u1edf menu g\u1ecdi pet; /pet <t\u00ean> g\u1ecdi tr\u1ef1c ti\u1ebfp.", (TextColor)NamedTextColor.GRAY));
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"/pet follow, /pet rename <t\u00ean>; /pet remove \u0111\u1ec3 c\u1ea5t pet.", (TextColor)NamedTextColor.GRAY));
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"/thuanhoa r\u1ed3i chu\u1ed9t ph\u1ea3i nhi\u1ec1u l\u1ea7n v\u00e0o mob \u0111\u1ec3 t\u0103ng c\u01a1 h\u1ed9i thu\u1ea7n h\u00f3a.", (TextColor)NamedTextColor.GRAY));
            return true;
        }
        if (args[0].equalsIgnoreCase("remove")) {
            this.removePet(player.getUniqueId());
            this.selectedPets.remove(player.getUniqueId());
            this.savePets();
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"\u0110\u00e3 c\u1ea5t pet \u0111ang g\u1ecdi. Pet \u0111\u00e3 thu\u1ea7n h\u00f3a v\u1eabn c\u00f2n trong menu.", (TextColor)NamedTextColor.GREEN));
            return true;
        }
        if (args[0].equalsIgnoreCase("follow")) {
            ActivePet pet = this.activePets.get(player.getUniqueId());
            if (pet == null) {
                PluginMessages.send((CommandSender)player, (Component)Component.text((String)"B\u1ea1n ch\u01b0a g\u1ecdi th\u00fa c\u01b0ng n\u00e0o.", (TextColor)NamedTextColor.RED));
                return true;
            }
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Th\u00fa c\u01b0ng \u0111ang \u0111i theo b\u1ea1n.", (TextColor)NamedTextColor.GREEN));
            return true;
        }
        if (args[0].equalsIgnoreCase("rename")) {
            if (args.length < 2) {
                PluginMessages.send((CommandSender)player, (Component)Component.text((String)"D\u00f9ng /pet rename <t\u00ean m\u1edbi>.", (TextColor)NamedTextColor.YELLOW));
                return true;
            }
            this.renameActivePet(player, String.join((CharSequence)" ", Arrays.copyOfRange(args, 1, args.length)));
            return true;
        }
        String type = args[0].toLowerCase(Locale.ROOT);
        if (!PET_TYPES.containsKey(type)) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng bi\u1ebft lo\u00e0i pet \u0111\u00f3. D\u00f9ng /pet \u0111\u1ec3 m\u1edf menu.", (TextColor)NamedTextColor.RED));
            return true;
        }
        this.summonOwnedPet(player, type);
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!command.getName().equalsIgnoreCase("pet") || args.length != 1 || !(sender instanceof Player)) {
            return List.of();
        }
        Player player = (Player)sender;
        ArrayList<String> options = new ArrayList<String>(List.of("list", "follow", "rename", "remove"));
        options.addAll(this.ownedPets.getOrDefault(player.getUniqueId(), Set.of()));
        return options.stream().filter(value -> value.regionMatches(true, 0, args[0], 0, args[0].length())).toList();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        String type = this.selectedPets.get(playerId);
        if (type != null && this.ownedPets.getOrDefault(playerId, Set.of()).contains(type)) {
            Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> {
                if (event.getPlayer().isOnline() && !this.activePets.containsKey(playerId)) {
                    this.spawnPet(event.getPlayer(), type);
                }
            }, 1L);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        this.removePet(playerId);
        this.tamingAttempts.remove(playerId);
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onPetDamage(EntityDamageEvent event) {
        if (event.getEntity().getPersistentDataContainer().has(this.petOwnerKey, PersistentDataType.STRING)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onPetCombat(EntityDamageByEntityEvent event) {
        Entity entity;
        Player owner;
        LivingEntity attacker = this.getAttacker(event.getDamager());
        if (attacker instanceof Player) {
            owner = (Player)attacker;
            Entity entity2 = event.getEntity();
            if (entity2 instanceof LivingEntity) {
                LivingEntity target = (LivingEntity)entity2;
                this.setPetTarget(owner, target);
            }
        }
        if ((entity = event.getEntity()) instanceof Player) {
            owner = (Player)entity;
            if (attacker != null) {
                this.setPetTarget(owner, attacker);
            }
        }
    }

    private void setPetTarget(Player owner, LivingEntity target) {
        if (target == owner || !target.isValid() || target.isDead() || target.getPersistentDataContainer().has(this.petOwnerKey, PersistentDataType.STRING)) {
            return;
        }
        ActivePet pet = this.activePets.get(owner.getUniqueId());
        if (pet == null || !pet.entity.isValid()) {
            return;
        }
        pet.defendTarget = target;
        pet.defendUntilTick = (long)pet.entity.getTicksLived() + DEFEND_DURATION_TICKS;
    }

    @EventHandler(ignoreCancelled=true)
    public void onRightClickLivingEntity(PlayerInteractEntityEvent event) {
        Entity entity;
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        TamingAttempt attempt = this.tamingAttempts.get(playerId);
        if (attempt != null && (entity = event.getRightClicked()) instanceof Mob) {
            Mob mob = (Mob)entity;
            event.setCancelled(true);
            this.advanceTaming(player, mob, attempt);
            return;
        }
        ActivePet pet = this.activePets.get(playerId);
        if (pet != null && pet.entity.getUniqueId().equals(event.getRightClicked().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPetMenuClick(InventoryClickEvent event) {
        Player player;
        PetMenuHolder holder;
        block7: {
            block6: {
                InventoryHolder inventoryHolder = event.getView().getTopInventory().getHolder();
                if (!(inventoryHolder instanceof PetMenuHolder)) {
                    return;
                }
                holder = (PetMenuHolder)inventoryHolder;
                event.setCancelled(true);
                HumanEntity humanEntity = event.getWhoClicked();
                if (!(humanEntity instanceof Player)) break block6;
                player = (Player)humanEntity;
                if (event.getClickedInventory() == event.getView().getTopInventory()) break block7;
            }
            return;
        }
        String type = holder.getPetsBySlot().get(event.getSlot());
        if (type == null) {
            return;
        }
        if (this.summonOwnedPet(player, type)) {
            player.closeInventory();
        }
    }

    @EventHandler
    public void onPetMenuDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof PetMenuHolder) {
            event.setCancelled(true);
        }
    }

    void shutdown() {
        if (this.followTask != null) {
            this.followTask.cancel();
            this.followTask = null;
        }
        this.activePets.values().forEach(pet -> pet.entity.remove());
        this.activePets.clear();
    }

    private void loadPets() {
        if (!this.dataFile.isFile()) {
            return;
        }
        this.data = YamlConfiguration.loadConfiguration((File)this.dataFile);
        ConfigurationSection section = this.data.getConfigurationSection("pets");
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(id);
                LinkedHashSet<String> owned = new LinkedHashSet<String>();
                if (section.isConfigurationSection(id)) {
                    ConfigurationSection levels;
                    String normalizedType;
                    ConfigurationSection names;
                    ConfigurationSection playerSection = section.getConfigurationSection(id);
                    for (String value : playerSection.getStringList("owned")) {
                        this.addOwnedType(owned, value, id);
                    }
                    String selected = playerSection.getString("selected", "").toLowerCase(Locale.ROOT);
                    if (owned.contains(selected)) {
                        this.selectedPets.put(uuid, selected);
                    }
                    if ((names = playerSection.getConfigurationSection("names")) != null) {
                        LinkedHashMap<String, String> savedNames = new LinkedHashMap<String, String>();
                        for (String type : names.getKeys(false)) {
                            String petName = names.getString(type, "").trim();
                            normalizedType = type.toLowerCase(Locale.ROOT);
                            if (!owned.contains(normalizedType) || petName.isEmpty() || petName.length() > 32) continue;
                            savedNames.put(normalizedType, petName);
                        }
                        if (!savedNames.isEmpty()) {
                            this.petNames.put(uuid, savedNames);
                        }
                    }
                    if ((levels = playerSection.getConfigurationSection("levels")) != null) {
                        LinkedHashMap<String, Integer> savedLevels = new LinkedHashMap<String, Integer>();
                        for (String type : levels.getKeys(false)) {
                            normalizedType = type.toLowerCase(Locale.ROOT);
                            int level = levels.getInt(type);
                            if (owned.contains(normalizedType) && level >= 1 && level <= MAX_LEVEL) {
                                savedLevels.put(normalizedType, level);
                                continue;
                            }
                            if (!owned.contains(normalizedType)) continue;
                            this.plugin.getLogger().warning("Ignoring invalid pet level for " + type + " belonging to " + id);
                        }
                        if (!savedLevels.isEmpty()) {
                            this.petLevels.put(uuid, savedLevels);
                        }
                    }
                } else {
                    String legacyType = section.getString(id, "").toLowerCase(Locale.ROOT);
                    this.addOwnedType(owned, legacyType, id);
                    if (PET_TYPES.containsKey(legacyType)) {
                        this.selectedPets.put(uuid, legacyType);
                    }
                }
                if (owned.isEmpty()) continue;
                this.ownedPets.put(uuid, owned);
            }
            catch (IllegalArgumentException exception) {
                this.plugin.getLogger().warning("Ignoring invalid player UUID in pets.yml: " + id);
            }
        }
    }

    private void addOwnedType(Set<String> owned, String value, String playerId) {
        String type = value.toLowerCase(Locale.ROOT);
        if (PET_TYPES.containsKey(type)) {
            owned.add(type);
        } else if (!type.isBlank()) {
            this.plugin.getLogger().warning("Ignoring unknown saved pet type '" + type + "' for " + playerId);
        }
    }

    private void savePets() {
        this.data.set("pets", null);
        this.ownedPets.forEach((uuid, owned) -> {
            if (!owned.isEmpty()) {
                Map<String, String> names;
                this.data.set("pets." + String.valueOf(uuid) + ".owned", new ArrayList<String>(owned));
                String selected = this.selectedPets.get(uuid);
                if (owned.contains(selected)) {
                    this.data.set("pets." + String.valueOf(uuid) + ".selected", (Object)selected);
                }
                if ((names = this.petNames.get(uuid)) != null) {
                    names.forEach((type, petName) -> {
                        if (owned.contains(type)) {
                            this.data.set("pets." + String.valueOf(uuid) + ".names." + type, petName);
                        }
                    });
                }
                for (String type2 : owned) {
                    this.data.set("pets." + String.valueOf(uuid) + ".levels." + type2, (Object)this.getPetLevel((UUID)uuid, type2));
                }
            }
        });
        try {
            this.data.save(this.dataFile);
        }
        catch (IOException exception) {
            throw new IllegalStateException("Could not save pet data to " + String.valueOf(this.dataFile), exception);
        }
    }

    private void removeOrphanedPets() {
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (!entity.getPersistentDataContainer().has(this.petOwnerKey, PersistentDataType.STRING)) continue;
                entity.remove();
            }
        }
    }

    private void advanceTaming(Player player, Mob mob, TamingAttempt attempt) {
        String type = this.getPetType(mob.getType());
        if (type == null) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Mob n\u00e0y kh\u00f4ng thu\u1ed9c lo\u00e0i c\u00f3 th\u1ec3 thu\u1ea7n h\u00f3a.", (TextColor)NamedTextColor.RED));
            return;
        }
        if (mob.getPersistentDataContainer().has(this.petOwnerKey, PersistentDataType.STRING)) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Con v\u1eadt n\u00e0y \u0111\u00e3 l\u00e0 pet, kh\u00f4ng th\u1ec3 thu\u1ea7n h\u00f3a l\u1ea1i.", (TextColor)NamedTextColor.RED));
            return;
        }
        if (mob instanceof Tameable tameable && tameable.isTamed()) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Con v\u1eadt n\u00e0y \u0111\u00e3 \u0111\u01b0\u1ee3c thu\u1ea7n h\u00f3a.", (TextColor)NamedTextColor.RED));
            return;
        }
        if (!mob.getUniqueId().equals(attempt.targetId)) {
            attempt.targetId = mob.getUniqueId();
            attempt.progress = 0;
        }
        attempt.progress = Math.min(100, attempt.progress + TAMING_PROGRESS_PER_CLICK);
        int chance = Math.min(MAX_TAMING_CHANCE, 30 + attempt.progress * 60 / 100);
        String progressBar = "#".repeat(attempt.progress / 10) + "-".repeat((100 - attempt.progress) / 10);
        PluginMessages.sendActionBar(player, (Component)Component.text((String)("Thu\u1ea7n h\u00f3a [" + progressBar + "] " + attempt.progress + "% | C\u01a1 h\u1ed9i " + chance + "%"), (TextColor)NamedTextColor.YELLOW));
        if (ThreadLocalRandom.current().nextInt(100) >= chance) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)("Ch\u01b0a thu\u1ea7n h\u00f3a \u0111\u01b0\u1ee3c (" + chance + "%). Chu\u1ed9t ph\u1ea3i ti\u1ebfp v\u00e0o mob n\u00e0y \u0111\u1ec3 t\u0103ng c\u01a1 h\u1ed9i."), (TextColor)NamedTextColor.YELLOW));
            return;
        }
        if (this.tameTarget(player, mob)) {
            this.tamingAttempts.remove(player.getUniqueId());
        }
    }

    private boolean tameTarget(Player player, Mob mob) {
        String type = this.getPetType(mob.getType());
        if (type == null) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Mob n\u00e0y kh\u00f4ng thu\u1ed9c lo\u00e0i c\u00f3 th\u1ec3 thu\u1ea7n h\u00f3a.", (TextColor)NamedTextColor.RED));
            return false;
        }
        if (mob.getPersistentDataContainer().has(this.petOwnerKey, PersistentDataType.STRING)) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Con v\u1eadt n\u00e0y \u0111\u00e3 l\u00e0 pet, kh\u00f4ng th\u1ec3 thu\u1ea7n h\u00f3a l\u1ea1i.", (TextColor)NamedTextColor.RED));
            return false;
        }
        if (mob instanceof Tameable tameable && tameable.isTamed()) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Con v\u1eadt n\u00e0y \u0111\u00e3 \u0111\u01b0\u1ee3c thu\u1ea7n h\u00f3a.", (TextColor)NamedTextColor.RED));
            return false;
        }
        UUID ownerId = player.getUniqueId();
        Set<String> owned = this.ownedPets.computeIfAbsent(ownerId, ignored -> new LinkedHashSet<String>());
        boolean newlyOwned = owned.add(type);
        String previousSelection = this.selectedPets.put(ownerId, type);
        try {
            this.savePets();
        }
        catch (IllegalStateException exception) {
            if (newlyOwned) {
                owned.remove(type);
                if (owned.isEmpty()) {
                    this.ownedPets.remove(ownerId);
                }
            }
            this.restoreSelectedPet(ownerId, previousSelection);
            this.plugin.getLogger().severe("Could not save tamed pet for " + player.getName() + ": " + exception.getMessage());
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng l\u01b0u \u0111\u01b0\u1ee3c th\u00fa c\u01b0ng; ch\u01b0a thu\u1ea7n h\u00f3a con v\u1eadt.", (TextColor)NamedTextColor.RED));
            return false;
        }
        this.removePet(ownerId);
        this.configurePet(mob, player);
        this.activePets.put(ownerId, new ActivePet(mob));
        PluginMessages.send((CommandSender)player, (Component)Component.text((String)("Thu\u1ea7n h\u00f3a th\u00e0nh c\u00f4ng mini " + type + "! Pet s\u1ebd \u0111i theo b\u1ea1n."), (TextColor)NamedTextColor.GREEN));
        return true;
    }

    private void openPetMenu(Player player) {
        PetMenuHolder holder = new PetMenuHolder();
        Inventory inventory = Bukkit.createInventory((InventoryHolder)holder, (int)27, (Component)Component.text((String)"Th\u00fa c\u01b0ng c\u1ee7a b\u1ea1n"));
        holder.setInventory(inventory);
        Set<String> owned = this.ownedPets.getOrDefault(player.getUniqueId(), Set.of());
        int slot = 10;
        for (String type : PET_TYPES.keySet()) {
            if (!owned.contains(type)) continue;
            inventory.setItem(slot, this.createPetIcon(player.getUniqueId(), type));
            holder.getPetsBySlot().put(slot, type);
            ++slot;
        }
        if (owned.isEmpty()) {
            ItemStack empty = new ItemStack(Material.BARRIER);
            ItemMeta meta = empty.getItemMeta();
            meta.displayName((Component)Component.text((String)"Ch\u01b0a c\u00f3 pet \u0111\u00e3 thu\u1ea7n h\u00f3a", (TextColor)NamedTextColor.RED));
            meta.lore(List.of(Component.text((String)"/thuanhoa r\u1ed3i chu\u1ed9t ph\u1ea3i v\u00e0o mob ph\u00f9 h\u1ee3p", (TextColor)NamedTextColor.GRAY)));
            empty.setItemMeta(meta);
            inventory.setItem(13, empty);
        }
        player.openInventory(inventory);
    }

    private ItemStack createPetIcon(UUID ownerId, String type) {
        EntityType entityType = PET_TYPES.get(type);
        Material iconType = Material.matchMaterial((String)(entityType.name() + "_SPAWN_EGG"));
        if (iconType == null) {
            throw new IllegalStateException("Missing spawn egg icon for pet type: " + type);
        }
        ItemStack icon = new ItemStack(iconType);
        ItemMeta meta = icon.getItemMeta();
        int level = this.getPetLevel(ownerId, type);
        String customName = (String)this.petNames.getOrDefault(ownerId, Map.of()).get(type);
        TextComponent displayName = customName == null ? Component.text((String)this.petName(type), (TextColor)NamedTextColor.GREEN) : LEGACY_FORMAT.deserialize(customName);
        meta.displayName(displayName.append((Component)Component.text((String)(" Lv." + level), (TextColor)NamedTextColor.GRAY)));
        meta.lore(List.of(Component.text((String)("M\u00e1u t\u1ed1i \u0111a: " + this.getMaxHealth(level)), (TextColor)NamedTextColor.RED), Component.text((String)("S\u00e1t th\u01b0\u01a1ng: " + this.getAttackDamage(level)), (TextColor)NamedTextColor.RED), Component.text((String)"Nh\u1ea5p \u0111\u1ec3 g\u1ecdi pet n\u00e0y", (TextColor)NamedTextColor.GRAY)));
        icon.setItemMeta(meta);
        return icon;
    }

    private boolean summonOwnedPet(Player player, String type) {
        UUID ownerId = player.getUniqueId();
        if (!this.ownedPets.getOrDefault(ownerId, Set.of()).contains(type)) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"B\u1ea1n ch\u01b0a thu\u1ea7n h\u00f3a pet n\u00e0y. D\u00f9ng /thuanhoa \u0111\u1ec3 thu\u1ea7n h\u00f3a.", (TextColor)NamedTextColor.RED));
            return false;
        }
        String previousSelection = this.selectedPets.put(ownerId, type);
        try {
            this.savePets();
        }
        catch (IllegalStateException exception) {
            this.restoreSelectedPet(ownerId, previousSelection);
            this.plugin.getLogger().severe("Could not save selected pet for " + player.getName() + ": " + exception.getMessage());
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng l\u01b0u \u0111\u01b0\u1ee3c l\u1ef1a ch\u1ecdn pet; ch\u01b0a g\u1ecdi pet.", (TextColor)NamedTextColor.RED));
            return false;
        }
        this.spawnPet(player, type);
        PluginMessages.send((CommandSender)player, (Component)Component.text((String)("\u0110\u00e3 g\u1ecdi mini " + type + "."), (TextColor)NamedTextColor.GREEN));
        return true;
    }

    private void renameActivePet(Player player, String rawName) {
        String name = rawName.trim();
        if (name.isEmpty() || name.length() > 32) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"T\u00ean pet ph\u1ea3i d\u00e0i t\u1eeb 1 \u0111\u1ebfn 32 k\u00fd t\u1ef1.", (TextColor)NamedTextColor.RED));
            return;
        }
        UUID ownerId = player.getUniqueId();
        ActivePet activePet = this.activePets.get(ownerId);
        if (activePet == null) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"H\u00e3y g\u1ecdi pet tr\u01b0\u1edbc khi \u0111\u1ed5i t\u00ean.", (TextColor)NamedTextColor.RED));
            return;
        }
        String type = this.getPetType(activePet.entity.getType());
        if (type == null || !this.ownedPets.getOrDefault(ownerId, Set.of()).contains(type)) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Không tìm thấy pet đã thuần hóa đang được gọi.", (TextColor)NamedTextColor.RED));
            return;
        }
        Map<String, String> names = this.petNames.computeIfAbsent(ownerId, ignored -> new LinkedHashMap<String, String>());
        String previousName = names.put(type, name);
        try {
            this.savePets();
        }
        catch (IllegalStateException exception) {
            if (previousName == null) {
                names.remove(type);
                if (names.isEmpty()) {
                    this.petNames.remove(ownerId);
                }
            } else {
                names.put(type, previousName);
            }
            this.plugin.getLogger().severe("Could not save pet name for " + player.getName() + ": " + exception.getMessage());
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng l\u01b0u \u0111\u01b0\u1ee3c t\u00ean pet; t\u00ean ch\u01b0a \u0111\u01b0\u1ee3c \u0111\u1ed5i.", (TextColor)NamedTextColor.RED));
            return;
        }
        this.updatePetDisplayName(activePet.entity, ownerId, type);
        PluginMessages.send((CommandSender)player, (Component)Component.text((String)("\u0110\u00e3 \u0111\u1ed5i t\u00ean pet th\u00e0nh " + name + "."), (TextColor)NamedTextColor.GREEN));
    }

    private void restoreSelectedPet(UUID ownerId, String previousSelection) {
        if (previousSelection == null) {
            this.selectedPets.remove(ownerId);
        } else {
            this.selectedPets.put(ownerId, previousSelection);
        }
    }

    private String petName(String type) {
        return switch (type) {
            case "cat" -> "M\u00e8o";
            case "dog" -> "Ch\u00f3 s\u00f3i";
            case "rabbit" -> "Th\u1ecf";
            case "fox" -> "C\u00e1o";
            case "parrot" -> "V\u1eb9t";
            case "bee" -> "Ong";
            case "frog" -> "\u1ebech";
            case "turtle" -> "R\u00f9a";
            case "axolotl" -> "Axolotl";
            case "chicken" -> "G\u00e0";
            case "pig" -> "Heo";
            case "cow" -> "B\u00f2";
            case "sheep" -> "C\u1eebu";
            case "panda" -> "G\u1ea5u tr\u00fac";
            case "ocelot" -> "M\u00e8o r\u1eebng";
            default -> type;
        };
    }

    private void spawnPet(Player owner, String type) {
        this.removePet(owner.getUniqueId());
        Entity entity = owner.getWorld().spawnEntity(owner.getLocation(), PET_TYPES.get(type));
        if (!(entity instanceof Mob)) {
            entity.remove();
            throw new IllegalStateException("Configured pet type is not a mob: " + type);
        }
        Mob pet = (Mob)entity;
        this.configurePet(pet, owner);
        this.activePets.put(owner.getUniqueId(), new ActivePet(pet));
    }

    private void configurePet(Mob pet, Player owner) {
        pet.setAware(true);
        pet.setAI(true);
        pet.setGravity(true);
        pet.setInvulnerable(true);
        pet.setPersistent(false);
        pet.setSilent(true);
        pet.getPersistentDataContainer().set(this.petOwnerKey, PersistentDataType.STRING, owner.getUniqueId().toString());
        String type = this.getPetType(pet.getType());
        if (type != null) {
            this.applyPetLevel(pet, this.getPetLevel(owner.getUniqueId(), type));
            this.updatePetDisplayName(pet, owner.getUniqueId(), type);
        }
        if (pet instanceof Ageable) {
            Ageable ageable = (Ageable)pet;
            ageable.setBaby();

        }
        if (pet instanceof Tameable) {
            Tameable tameable = (Tameable)pet;
            tameable.setTamed(true);
            tameable.setOwner((AnimalTamer)owner);
        }
    }

    private void updatePets() {
        Iterator<Map.Entry<UUID, ActivePet>> iterator = this.activePets.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, ActivePet> entry = iterator.next();
            Player owner = Bukkit.getPlayer((UUID)entry.getKey());
            ActivePet pet = entry.getValue();
            if (owner == null || !owner.isOnline() || !pet.entity.isValid() || pet.entity.isDead()) {
                pet.entity.remove();
                iterator.remove();
                continue;
            }
            if (pet.entity.getWorld() != owner.getWorld() || pet.entity.getLocation().distanceSquared(owner.getLocation()) > MAX_OWNER_DISTANCE_SQUARED) {
                pet.defendTarget = null;
                if (pet.entity.getType() == EntityType.WOLF) {
                    pet.entity.setTarget(null);
                }
                if (pet.entity.teleport(owner.getLocation())) {
                    pet.teleportWarningLogged = false;
                    continue;
                }
                if (!pet.teleportWarningLogged) {
                    this.plugin.getLogger().warning("Could not teleport pet back to " + owner.getName());
                    pet.teleportWarningLogged = true;
                }
                if (pet.entity.getWorld() != owner.getWorld()) continue;
                this.followOwner(owner, pet.entity);
                continue;
            }
            if (this.defendOwner(owner, pet)) continue;
            this.followOwner(owner, pet.entity);
        }
    }

    private void followOwner(Player owner, Mob pet) {
        pet.setAI(true);
        pet.setAware(true);
        Pathfinder pathfinder = pet.getPathfinder();
        if (pet.getLocation().distanceSquared(owner.getLocation()) > 6.25) {
            Pathfinder.PathResult path = pathfinder.getCurrentPath();
            Location destination = path == null ? null : path.getFinalPoint();
            if (!pathfinder.hasPath() || destination == null || destination.distanceSquared(owner.getLocation()) > 4.0) {
                pathfinder.moveTo((LivingEntity)owner, 1.15);
            }
        } else if (pathfinder.hasPath()) {
            pathfinder.stopPathfinding();
        }
    }

    private boolean defendOwner(Player owner, ActivePet activePet) {
        LivingEntity target = activePet.defendTarget;
        Mob pet = activePet.entity;
        if (target == null || !target.isValid() || target.isDead() || target.getWorld() != owner.getWorld() || target.getLocation().distanceSquared(owner.getLocation()) > MAX_OWNER_DISTANCE_SQUARED || (long)pet.getTicksLived() > activePet.defendUntilTick) {
            activePet.defendTarget = null;
            if (pet.getType() == EntityType.WOLF) {
                pet.setTarget(null);
            }
            pet.getPathfinder().stopPathfinding();
            return false;
        }
        pet.setAI(true);
        pet.setAware(true);
        if (pet.getType() == EntityType.WOLF) {
            if (pet.getTarget() != target) {
                pet.setTarget(target);
            }
            return true;
        }
        Pathfinder pathfinder = pet.getPathfinder();
        if (pet.getLocation().distanceSquared(target.getLocation()) > 2.25) {
            Pathfinder.PathResult path = pathfinder.getCurrentPath();
            Location destination = path == null ? null : path.getFinalPoint();
            if (!pathfinder.hasPath() || destination == null || destination.distanceSquared(target.getLocation()) > 4.0) {
                pathfinder.moveTo(target, 1.25);
            }
        } else {
            pathfinder.stopPathfinding();
            int currentTick = pet.getTicksLived();
            if (currentTick - activePet.lastAttackTick >= 20) {
                target.damage(this.getAttackDamage(this.getPetLevel(owner.getUniqueId(), this.getPetType(pet.getType()))), (Entity)pet);
                activePet.lastAttackTick = currentTick;
            }
        }
        return true;
    }

    private LivingEntity getAttacker(Entity damager) {
        ProjectileSource shooter;
        if (damager instanceof LivingEntity) {
            LivingEntity livingEntity = (LivingEntity)damager;
            return livingEntity;
        }
        if (damager instanceof Projectile projectile && (shooter = projectile.getShooter()) instanceof LivingEntity) {
            LivingEntity livingEntity = (LivingEntity)shooter;
            return livingEntity;
        }
        return null;
    }

    private String getPetType(EntityType entityType) {
        return PET_TYPES.entrySet().stream().filter(entry -> entry.getValue() == entityType).map(entry -> entry.getKey()).findFirst().orElse(null);
    }

    private void removePet(UUID owner) {
        ActivePet pet = this.activePets.remove(owner);
        if (pet != null) {
            pet.entity.remove();
        }
    }

    private void upgradeActivePet(Player player) {
        if (this.economy == null) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Không tìm thấy hệ thống tiền Vault.", (TextColor)NamedTextColor.YELLOW));
            return;
        }
        UUID ownerId = player.getUniqueId();
        ActivePet activePet = this.activePets.get(ownerId);
        if (activePet == null || !activePet.entity.isValid()) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"H\u00e3y g\u1ecdi pet b\u1eb1ng /pet tr\u01b0\u1edbc khi n\u00e2ng c\u1ea5p.", (TextColor)NamedTextColor.RED));
            return;
        }
        String type = this.getPetType(activePet.entity.getType());
        if (type == null || !this.ownedPets.getOrDefault(ownerId, Set.of()).contains(type)) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Pet \u0111ang g\u1ecdi kh\u00f4ng n\u1eb1m trong b\u1ed9 s\u01b0u t\u1eadp c\u1ee7a b\u1ea1n.", (TextColor)NamedTextColor.RED));
            return;
        }
        int currentLevel = this.getPetLevel(ownerId, type);
        if (currentLevel >= MAX_LEVEL) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Pet n\u00e0y \u0111\u00e3 \u0111\u1ea1t c\u1ea5p t\u1ed1i \u0111a 30.", (TextColor)NamedTextColor.YELLOW));
            return;
        }
        if (this.economy.getBalance((OfflinePlayer)player) < UPGRADE_COST) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"C\u1ea7n 20.000 ti\u1ec1n \u0111\u1ec3 n\u00e2ng c\u1ea5p pet.", (TextColor)NamedTextColor.RED));
            return;
        }
        EconomyResponse withdrawal = this.economy.withdrawPlayer((OfflinePlayer)player, UPGRADE_COST);
        if (!withdrawal.transactionSuccess()) {
            this.plugin.getLogger().warning("Vault rejected pet upgrade payment for " + player.getName() + ": " + withdrawal.errorMessage);
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Không thể trừ tiền nâng cấp; thử lại sau.", (TextColor)NamedTextColor.RED));
            return;
        }
        Map<String, Integer> levels = this.petLevels.computeIfAbsent(ownerId, ignored -> new LinkedHashMap<String, Integer>());
        Integer previousLevel = levels.put(type, currentLevel + 1);
        try {
            this.savePets();
        }
        catch (IllegalStateException exception) {
            EconomyResponse refund;
            if (previousLevel == null) {
                levels.remove(type);
                if (levels.isEmpty()) {
                    this.petLevels.remove(ownerId);
                }
            } else {
                levels.put(type, previousLevel);
            }
            if (!(refund = this.economy.depositPlayer((OfflinePlayer)player, UPGRADE_COST)).transactionSuccess()) {
                this.plugin.getLogger().severe("Could not refund pet upgrade payment to " + player.getName() + " after saving failed: " + refund.errorMessage);
            }
            this.plugin.getLogger().severe("Could not save pet upgrade for " + player.getName() + ": " + exception.getMessage());
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)(refund.transactionSuccess() ? "Kh\u00f4ng l\u01b0u \u0111\u01b0\u1ee3c c\u1ea5p pet; ti\u1ec1n n\u00e2ng c\u1ea5p \u0111\u00e3 \u0111\u01b0\u1ee3c ho\u00e0n l\u1ea1i." : "Kh\u00f4ng l\u01b0u \u0111\u01b0\u1ee3c c\u1ea5p pet v\u00e0 ho\u00e0n ti\u1ec1n th\u1ea5t b\u1ea1i; h\u00e3y li\u00ean h\u1ec7 qu\u1ea3n tr\u1ecb vi\u00ean."), (TextColor)NamedTextColor.RED));
            return;
        }
        this.applyPetLevel(activePet.entity, currentLevel + 1);
        this.updatePetDisplayName(activePet.entity, ownerId, type);
        PluginMessages.send((CommandSender)player, (Component)Component.text((String)("\u0110\u00e3 n\u00e2ng pet l\u00ean c\u1ea5p " + (currentLevel + 1) + "! M\u00e1u t\u1ed0i \u0111a: " + this.getMaxHealth(currentLevel + 1) + ", s\u00e1t th\u01b0\u01a1ng: " + this.getAttackDamage(currentLevel + 1) + "."), (TextColor)NamedTextColor.GREEN));
    }

    private int getPetLevel(UUID ownerId, String type) {
        return this.petLevels.getOrDefault(ownerId, Map.of()).getOrDefault(type, 1);
    }

    private double getMaxHealth(int level) {
        return BASE_MAX_HEALTH + (double)(level - 1) * MAX_HEALTH_PER_LEVEL;
    }

    private double getAttackDamage(int level) {
        return BASE_ATTACK_DAMAGE + (double)(level - 1) * ATTACK_DAMAGE_PER_LEVEL;
    }

    private void applyPetLevel(Mob pet, int level) {
        AttributeInstance maxHealth = pet.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null) {
            this.plugin.getLogger().warning("Pet type " + String.valueOf(pet.getType()) + " does not expose a maximum-health attribute.");
        } else {
            maxHealth.setBaseValue(this.getMaxHealth(level));
            pet.setHealth(maxHealth.getValue());
        }
        AttributeInstance attackDamage = pet.getAttribute(Attribute.ATTACK_DAMAGE);
        if (attackDamage != null) {
            attackDamage.setBaseValue(this.getAttackDamage(level));
        }
    }

    private void updatePetDisplayName(Mob pet, UUID ownerId, String type) {
        String customName = (String)this.petNames.getOrDefault(ownerId, Map.of()).get(type);
        TextComponent displayName = customName == null ? Component.text((String)this.petName(type)) : LEGACY_FORMAT.deserialize(customName);
        pet.customName(displayName.append((Component)Component.text((String)(" Lv." + this.getPetLevel(ownerId, type)), (TextColor)NamedTextColor.GRAY)));
        pet.setCustomNameVisible(true);
    }

    private static Map<String, EntityType> petTypes() {
        LinkedHashMap<String, EntityType> types = new LinkedHashMap<String, EntityType>();
        types.put("cat", EntityType.CAT);
        types.put("dog", EntityType.WOLF);
        types.put("rabbit", EntityType.RABBIT);
        types.put("fox", EntityType.FOX);
        types.put("parrot", EntityType.PARROT);
        types.put("bee", EntityType.BEE);
        types.put("frog", EntityType.FROG);
        types.put("turtle", EntityType.TURTLE);
        types.put("axolotl", EntityType.AXOLOTL);
        types.put("chicken", EntityType.CHICKEN);
        types.put("pig", EntityType.PIG);
        types.put("cow", EntityType.COW);
        types.put("sheep", EntityType.SHEEP);
        types.put("panda", EntityType.PANDA);
        types.put("ocelot", EntityType.OCELOT);
        return Collections.unmodifiableMap(types);
    }

    private static final class TamingAttempt {
        private UUID targetId;
        private int progress;

        private TamingAttempt() {
        }
    }

    private static final class ActivePet {
        private final Mob entity;
        private LivingEntity defendTarget;
        private long defendUntilTick;
        private int lastAttackTick = -20;
        private boolean teleportWarningLogged;

        private ActivePet(Mob entity) {
            this.entity = entity;
        }
    }

    private static final class PetMenuHolder
    implements InventoryHolder {
        private final Map<Integer, String> petsBySlot = new LinkedHashMap<Integer, String>();
        private Inventory inventory;

        private PetMenuHolder() {
        }

        Map<Integer, String> getPetsBySlot() {
            return this.petsBySlot;
        }

        void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        public Inventory getInventory() {
            return this.inventory;
        }
    }
}

