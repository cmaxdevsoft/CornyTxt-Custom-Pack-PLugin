/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Keyed
 *  org.bukkit.Material
 *  org.bukkit.NamespacedKey
 *  org.bukkit.Particle
 *  org.bukkit.Registry
 *  org.bukkit.Sound
 *  org.bukkit.configuration.ConfigurationSection
 *  org.bukkit.configuration.file.YamlConfiguration
 *  org.bukkit.enchantments.Enchantment
 *  org.bukkit.potion.PotionEffectType
 */
package com.cornytxt;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.potion.PotionEffectType;

final class WeaponConfigService {
    private final CornyTxtPlugin plugin;
    private Map<String, WeaponDefinition> weapons = Map.of();

    WeaponConfigService(CornyTxtPlugin plugin) {
        this.plugin = plugin;
    }

    void load() {
        File file = new File(this.plugin.getDataFolder(), "vukhi.yml");
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration((File)file);
        ConfigurationSection section = configuration.getConfigurationSection("weapons");
        if (section == null) {
            throw new IllegalArgumentException("vukhi.yml must contain a 'weapons' section");
        }
        LinkedHashMap<String, WeaponDefinition> loaded = new LinkedHashMap<String, WeaponDefinition>();
        for (String id : section.getKeys(false)) {
            if (!id.matches("[a-z0-9._-]{1,48}")) {
                throw new IllegalArgumentException("Invalid weapon ID '" + id + "'");
            }
            ConfigurationSection weapon = section.getConfigurationSection(id);
            if (weapon == null) {
                throw new IllegalArgumentException("Invalid weapon definition: " + id);
            }
            if (loaded.putIfAbsent(id, this.parseWeapon(id, weapon)) == null) continue;
            throw new IllegalArgumentException("Duplicate weapon ID '" + id + "'");
        }
        this.weapons = Map.copyOf(loaded);
    }

    Map<String, WeaponDefinition> getWeapons() {
        return this.weapons;
    }

    void restore(Map<String, WeaponDefinition> previous) {
        this.weapons = previous;
    }

    private WeaponDefinition parseWeapon(String id, ConfigurationSection section) {
        Material material = Material.matchMaterial((String)section.getString("material", ""));
        if (material == null || !material.isItem()) {
            throw this.invalid(id, "material");
        }
        String name = section.getString("name", id);
        List<String> lore = section.getStringList("lore");
        if (lore.size() > 64) {
            throw new IllegalArgumentException("Weapon '" + id + "' has more than 64 lore lines");
        }
        LinkedHashMap<Enchantment, Integer> enchantments = new LinkedHashMap<Enchantment, Integer>();
        ConfigurationSection enchantmentSection = section.getConfigurationSection("enchantments");
        if (enchantmentSection != null) {
            for (String keyText : enchantmentSection.getKeys(false)) {
                NamespacedKey key = keyText.contains(":") ? NamespacedKey.fromString((String)keyText.toLowerCase(Locale.ROOT)) : NamespacedKey.minecraft((String)keyText.toLowerCase(Locale.ROOT));
                Enchantment enchantment = key == null ? null : RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).get(key);
                int level = enchantmentSection.getInt(keyText, -1);
                if (enchantment == null || level < 1 || level > 18 || enchantment.equals(Enchantment.KNOCKBACK)) {
                    throw new IllegalArgumentException("Invalid enchantment for '" + id + "': " + keyText + " " + level + "; Knockback is not allowed");
                }
                enchantments.put(enchantment, level);
            }
        }
        CustomItemService.ItemDefinition item = new CustomItemService.ItemDefinition(material, name, lore, enchantments, null, null, null, null);
        return new WeaponDefinition(id, item, this.parseSkill(id, section.getConfigurationSection("skill")), this.parseHitPassive(id, section.getConfigurationSection("on-hit")), this.parseHoldEffects(id, section.getConfigurationSection("on-hold")), this.parseRecipe(id, section.getConfigurationSection("recipe")));
    }

    private SkillDefinition parseSkill(String id, ConfigurationSection section) {
        if (section == null) {
            throw this.invalid(id, "skill");
        }
        int cooldownTicks = this.boundedInt(section, "cooldown-seconds", 6, 0, 3600, id, "skill") * 20;
        double range = this.boundedDouble(section, "range", 30.0, 1.0, 128.0, id, "skill");
        double radius = this.boundedDouble(section, "target-radius", 4.5, 0.0, 32.0, id, "skill");
        int maxTargets = this.boundedInt(section, "max-targets", 20, 1, 100, id, "skill");
        List<Map<?, ?>> rawActions = section.getMapList("actions");
        if (rawActions.isEmpty()) {
            throw new IllegalArgumentException("Weapon '" + id + "' skill.actions must contain at least one action");
        }
        ArrayList<SkillAction> actions = new ArrayList<SkillAction>();
        for (int index = 0; index < rawActions.size(); ++index) {
            actions.add(this.parseAction(id, index + 1, rawActions.get(index)));
        }
        return new SkillDefinition(cooldownTicks, range, radius, maxTargets, List.copyOf(actions));
    }

    private SkillAction parseAction(String id, int index, Map<?, ?> values) {
        String type = this.text(values, "type", "").toLowerCase(Locale.ROOT);
        try {
            return switch (type) {
                case "damage" -> new DamageAction(this.number(values, "amount", 0.0, 0.0, 10000.0, id, index));
                case "effect" -> new EffectAction(this.parseEffect(this.text(values, "effect", ""), id, index), this.integer(values, "duration-ticks", 100, 1, 72000, id, index), this.integer(values, "amplifier", 0, 0, 255, id, index));
                case "knockback" -> this.parseKnockbackAction(id, index, values);
                case "fire" -> new FireAction(this.integer(values, "duration-ticks", 100, 1, 72000, id, index));
                case "heal" -> new HealAction(this.number(values, "amount", 1.0, 0.0, 10000.0, id, index));
                case "dash" -> new DashAction(this.number(values, "strength", 1.0, 0.0, 10.0, id, index), this.number(values, "lift", 0.3, -5.0, 5.0, id, index));
                case "particle" -> this.parseParticleAction(id, index, values);
                case "block-particle" -> this.parseBlockParticleAction(id, index, values);
                case "lightning" -> new LightningAction(this.integer(values, "count", 1, 1, 20, id, index), this.number(values, "radius", 1.5, 0.0, 16.0, id, index));
                case "sound" -> this.parseSoundAction(id, index, values);
                default -> throw new IllegalArgumentException("unknown action type '" + type + "'");
            };
        }
        catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid action " + index + " for weapon '" + id + "': " + exception.getMessage(), exception);
        }
    }

    private ParticleAction parseParticleAction(String id, int index, Map<?, ?> values) {
        Particle particle = this.enumValue(Particle.class, this.text(values, "particle", ""), id, index, "particle");
        this.validateSimpleParticle(particle, id, index);
        boolean travels = this.bool(values, "travel", false, id, index);
        boolean onTargets = this.scope(values, "scope", "center", id, index).equals("targets");
        if (travels && onTargets) {
            throw new IllegalArgumentException("particle travel cannot be combined with scope: targets");
        }
        int travelTicks = this.integer(values, "travel-ticks", 10, 1, 40, id, index);
        int count = this.integer(values, "count", 1, 1, 500, id, index);
        if (travels && count < 2) {
            throw new IllegalArgumentException("particle travel requires count to be at least 2");
        }
        return new ParticleAction(particle, count, this.number(values, "spread-x", 0.0, 0.0, 16.0, id, index), this.number(values, "spread-y", 0.0, 0.0, 16.0, id, index), this.number(values, "spread-z", 0.0, 0.0, 16.0, id, index), this.number(values, "speed", 0.0, 0.0, 10.0, id, index), onTargets, travels, travelTicks);
    }

    private KnockbackAction parseKnockbackAction(String id, int index, Map<?, ?> values) {
        String direction = this.text(values, "direction", "away").toLowerCase(Locale.ROOT);
        if (!direction.equals("away") && !direction.equals("toward")) {
            throw new IllegalArgumentException("invalid direction '" + direction + "' for weapon '" + id + "' action " + index + " (expected away or toward)");
        }
        return new KnockbackAction(this.number(values, "strength", 1.0, 0.0, 10.0, id, index), this.number(values, "lift", 0.3, -5.0, 5.0, id, index), direction.equals("toward"));
    }

    private BlockParticleAction parseBlockParticleAction(String id, int index, Map<?, ?> values) {
        Material block = Material.matchMaterial((String)this.text(values, "material", ""));
        if (block == null || !block.isBlock()) {
            throw new IllegalArgumentException("Invalid block-particle material '" + this.text(values, "material", "") + "' for weapon '" + id + "' action " + index);
        }
        return new BlockParticleAction(block, this.integer(values, "count", 20, 1, 500, id, index), this.number(values, "spread-x", 1.0, 0.0, 16.0, id, index), this.number(values, "spread-y", 1.0, 0.0, 16.0, id, index), this.number(values, "spread-z", 1.0, 0.0, 16.0, id, index), this.number(values, "speed", 0.08, 0.0, 10.0, id, index));
    }

    private SoundAction parseSoundAction(String id, int index, Map<?, ?> values) {
        Sound sound;
        String soundName = this.text(values, "sound", "");
        NamespacedKey soundKey = soundName.contains(":") ? NamespacedKey.fromString((String)soundName.toLowerCase(Locale.ROOT)) : NamespacedKey.minecraft((String)soundName.toLowerCase(Locale.ROOT));
        org.bukkit.Registry<Sound> sounds = RegistryAccess.registryAccess().getRegistry(RegistryKey.SOUND_EVENT);
        sound = soundKey == null ? null : sounds.get(soundKey);
        if (sound == null) {
            String enumName = soundName.replace(':', '_').replace('.', '_');
            sound = sounds.stream().filter(candidate -> sounds.getKey(candidate).getKey().replace('.', '_').equalsIgnoreCase(enumName)).findFirst().orElse(null);
        }
        if (sound == null) {
            throw new IllegalArgumentException("unknown sound '" + soundName + "' for weapon '" + id + "' action " + index);
        }
        double volume = this.number(values, "volume", 1.0, 0.0, 16.0, id, index);
        double pitch = this.number(values, "pitch", 1.0, 0.0, 2.0, id, index);
        return new SoundAction(sound, (float)volume, (float)pitch);
    }

    private HitPassive parseHitPassive(String id, ConfigurationSection section) {
        if (section == null) {
            return new HitPassive(false, null);
        }
        ConfigurationSection lifesteal = section.getConfigurationSection("lifesteal");
        LifestealDefinition definition = null;
        if (lifesteal != null && (definition = new LifestealDefinition(this.boundedDouble(lifesteal, "percent", 0.22, 0.0, 1.0, id, "on-hit.lifesteal"), this.boundedDouble(lifesteal, "minimum", 0.5, 0.0, 40.0, id, "on-hit.lifesteal"), this.boundedDouble(lifesteal, "maximum", 2.5, 0.0, 40.0, id, "on-hit.lifesteal"), this.boundedInt(lifesteal, "cooldown-ticks", 10, 0, 72000, id, "on-hit.lifesteal"))).minimum() > definition.maximum()) {
            throw new IllegalArgumentException("Weapon '" + id + "' on-hit.lifesteal.minimum cannot exceed maximum");
        }
        return new HitPassive(section.getBoolean("sweep-attack", true), definition);
    }

    private HoldDefinition parseHoldEffects(String id, ConfigurationSection section) {
        if (section == null) {
            return new HoldDefinition(List.of(), null);
        }
        ArrayList<HoldEffect> effects = new ArrayList<HoldEffect>();
        List<Map<?, ?>> rawEffects = section.getMapList("effects");
        for (int index = 0; index < rawEffects.size(); ++index) {
            Map<?, ?> values = rawEffects.get(index);
            effects.add(new HoldEffect(this.parseEffect(this.text(values, "effect", ""), id, index + 1), this.integer(values, "duration-ticks", 50, 1, 72000, id, index + 1), this.integer(values, "amplifier", 0, 0, 255, id, index + 1)));
        }
        AuraDefinition aura = null;
        ConfigurationSection auraSection = section.getConfigurationSection("aura");
        if (auraSection != null) {
            Material block = Material.matchMaterial((String)auraSection.getString("block", ""));
            if (block == null || !block.isBlock()) {
                throw this.invalid(id, "on-hold.aura.block");
            }
            Particle particle = this.enumValue(Particle.class, auraSection.getString("particle", "SCULK_SOUL"), id, 0, "on-hold.aura.particle");
            this.validateSimpleParticle(particle, id, 0);
            aura = new AuraDefinition(block, particle, this.boundedInt(auraSection, "points", 8, 1, 64, id, "on-hold.aura"), this.boundedDouble(auraSection, "radius", 0.85, 0.1, 5.0, id, "on-hold.aura"), this.boundedDouble(auraSection, "height", 0.3, 0.0, 3.0, id, "on-hold.aura"));
        }
        return new HoldDefinition(List.copyOf(effects), aura);
    }

    private RecipeDefinition parseRecipe(String id, ConfigurationSection section) {
        if (section == null) {
            return null;
        }
        List<String> shapeLines = section.getStringList("shape");
        if (shapeLines.size() != 3 || shapeLines.stream().anyMatch(line -> line.length() != 3)) {
            throw new IllegalArgumentException("Weapon '" + id + "' recipe.shape must have three rows of three characters");
        }
        ConfigurationSection ingredientsSection = section.getConfigurationSection("ingredients");
        if (ingredientsSection == null) {
            throw this.invalid(id, "recipe.ingredients");
        }
        LinkedHashMap<Character, Material> ingredients = new LinkedHashMap<Character, Material>();
        for (String key : ingredientsSection.getKeys(false)) {
            if (key.length() != 1 || key.charAt(0) < 'A' || key.charAt(0) > 'Z') {
                throw new IllegalArgumentException("Weapon '" + id + "' recipe ingredient keys must be one uppercase letter");
            }
            Material material = Material.matchMaterial((String)ingredientsSection.getString(key, ""));
            if (material == null || !material.isItem()) {
                throw this.invalid(id, "recipe.ingredients." + key);
            }
            ingredients.put(Character.valueOf(key.charAt(0)), material);
        }
        HashSet<Character> usedSymbols = new HashSet<Character>();
        for (String row : shapeLines) {
            for (char symbol : row.toCharArray()) {
                if (symbol == ' ') continue;
                if (symbol < 'A' || symbol > 'Z') {
                    throw new IllegalArgumentException("Weapon '" + id + "' recipe symbols must be uppercase letters or spaces");
                }
                usedSymbols.add(Character.valueOf(symbol));
                if (ingredients.containsKey(Character.valueOf(symbol))) continue;
                throw new IllegalArgumentException("Weapon '" + id + "' recipe has no ingredient for '" + symbol + "'");
            }
        }
        if (usedSymbols.isEmpty()) {
            throw new IllegalArgumentException("Weapon '" + id + "' recipe.shape cannot be empty");
        }
        if (!usedSymbols.equals(ingredients.keySet())) {
            throw new IllegalArgumentException("Weapon '" + id + "' recipe.ingredients must match the symbols used in recipe.shape");
        }
        return new RecipeDefinition((String[])shapeLines.toArray(String[]::new), ingredients);
    }

    private PotionEffectType parseEffect(String value, String id, int actionIndex) {
        PotionEffectType effect = RegistryAccess.registryAccess().getRegistry(RegistryKey.MOB_EFFECT).get(NamespacedKey.minecraft(value.toLowerCase(Locale.ROOT)));
        if (effect == null) {
            throw new IllegalArgumentException("unknown potion effect '" + value + "' in weapon '" + id + "' action " + actionIndex);
        }
        return effect;
    }

    private <T extends Enum<T>> T enumValue(Class<T> type, String value, String id, int index, String field) {
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("unknown " + field + " '" + value + "' for weapon '" + id + "' action " + index, exception);
        }
    }

    private String scope(Map<?, ?> values, String field, String defaultValue, String id, int index) {
        String value = this.text(values, field, defaultValue).toLowerCase(Locale.ROOT);
        if (!value.equals("center") && !value.equals("targets")) {
            throw new IllegalArgumentException("invalid " + field + " '" + value + "' for weapon '" + id + "' action " + index);
        }
        return value;
    }

    private void validateSimpleParticle(Particle particle, String id, int index) {
        if (particle.getDataType() != Void.class) {
            throw new IllegalArgumentException("particle '" + String.valueOf(particle) + "' requires particle data for weapon '" + id + "' action " + index + "; use block-particle for block fragments");
        }
    }

    private String text(Map<?, ?> values, String key, String defaultValue) {
        Object value = values.get(key);
        return value == null ? defaultValue : String.valueOf(value);
    }

    private double number(Map<?, ?> values, String key, double defaultValue, double min, double max, String id, int index) {
        Number number;
        Object value = values.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (!(value instanceof Number) || !Double.isFinite((number = (Number)value).doubleValue()) || number.doubleValue() < min || number.doubleValue() > max) {
            throw new IllegalArgumentException("invalid " + key + " value for weapon '" + id + "' action " + index + " (expected " + min + " to " + max + ")");
        }
        return number.doubleValue();
    }

    private int integer(Map<?, ?> values, String key, int defaultValue, int min, int max, String id, int index) {
        Number number;
        Object value = values.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (!(value instanceof Number) || (number = (Number)value).doubleValue() != (double)number.intValue() || number.intValue() < min || number.intValue() > max) {
            throw new IllegalArgumentException("invalid " + key + " value for weapon '" + id + "' action " + index + " (expected " + min + " to " + max + ")");
        }
        return number.intValue();
    }

    private boolean bool(Map<?, ?> values, String key, boolean defaultValue, String id, int index) {
        Object value = values.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (!(value instanceof Boolean)) {
            throw new IllegalArgumentException("invalid " + key + " value for weapon '" + id + "' action " + index + " (expected true or false)");
        }
        Boolean result = (Boolean)value;
        return result;
    }

    private int boundedInt(ConfigurationSection section, String key, int defaultValue, int min, int max, String id, String path) {
        int value = section.getInt(key, defaultValue);
        if (value < min || value > max || !section.isInt(key) && section.contains(key)) {
            throw new IllegalArgumentException("Invalid " + path + "." + key + " for weapon '" + id + "' (expected " + min + " to " + max + ")");
        }
        return value;
    }

    private double boundedDouble(ConfigurationSection section, String key, double defaultValue, double min, double max, String id, String path) {
        double value = section.getDouble(key, defaultValue);
        if (!Double.isFinite(value) || value < min || value > max || !section.isDouble(key) && !section.isInt(key) && section.contains(key)) {
            throw new IllegalArgumentException("Invalid " + path + "." + key + " for weapon '" + id + "' (expected " + min + " to " + max + ")");
        }
        return value;
    }

    private IllegalArgumentException invalid(String id, String field) {
        return new IllegalArgumentException("Invalid " + field + " for weapon '" + id + "'");
    }

    record WeaponDefinition(String id, CustomItemService.ItemDefinition item, SkillDefinition skill, HitPassive hitPassive, HoldDefinition hold, RecipeDefinition recipe) {
    }

    record SkillDefinition(int cooldownTicks, double range, double targetRadius, int maxTargets, List<SkillAction> actions) {
    }

    record HitPassive(boolean sweepAttack, LifestealDefinition lifesteal) {
    }

    record HoldDefinition(List<HoldEffect> effects, AuraDefinition aura) {
    }

    record RecipeDefinition(String[] shape, Map<Character, Material> ingredients) {
        RecipeDefinition {
            shape = (String[])shape.clone();
            ingredients = Map.copyOf(ingredients);
        }

        public String[] shape() {
            return (String[])this.shape.clone();
        }
    }

    static sealed interface SkillAction
    permits DamageAction, EffectAction, KnockbackAction, FireAction, HealAction, DashAction, ParticleAction, BlockParticleAction, LightningAction, SoundAction {
    }

    record DamageAction(double amount) implements SkillAction
    {
    }

    record EffectAction(PotionEffectType effect, int durationTicks, int amplifier) implements SkillAction
    {
    }

    record KnockbackAction(double strength, double lift, boolean toward) implements SkillAction
    {
    }

    record FireAction(int durationTicks) implements SkillAction
    {
    }

    record HealAction(double amount) implements SkillAction
    {
    }

    record DashAction(double strength, double lift) implements SkillAction
    {
    }

    record ParticleAction(Particle particle, int count, double spreadX, double spreadY, double spreadZ, double speed, boolean onTargets, boolean travels, int travelTicks) implements SkillAction
    {
    }

    record BlockParticleAction(Material material, int count, double spreadX, double spreadY, double spreadZ, double speed) implements SkillAction
    {
    }

    record LightningAction(int count, double radius) implements SkillAction
    {
    }

    record SoundAction(Sound sound, float volume, float pitch) implements SkillAction
    {
    }

    record LifestealDefinition(double percent, double minimum, double maximum, int cooldownTicks) {
    }

    record AuraDefinition(Material block, Particle particle, int points, double radius, double height) {
    }

    record HoldEffect(PotionEffectType effect, int durationTicks, int amplifier) {
    }
}

