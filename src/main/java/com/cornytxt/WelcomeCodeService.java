/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.kyori.adventure.text.Component
 *  net.kyori.adventure.text.format.NamedTextColor
 *  net.kyori.adventure.text.format.TextColor
 *  net.milkbowl.vault.economy.Economy
 *  net.milkbowl.vault.economy.EconomyResponse
 *  org.bukkit.Bukkit
 *  org.bukkit.Material
 *  org.bukkit.OfflinePlayer
 *  org.bukkit.command.Command
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.CommandSender
 *  org.bukkit.configuration.file.YamlConfiguration
 *  org.bukkit.entity.Player
 *  org.bukkit.inventory.ItemStack
 *  org.bukkit.plugin.RegisteredServiceProvider
 *  org.bukkit.plugin.java.JavaPlugin
 */
package com.cornytxt;

import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Firework;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import net.kyori.adventure.title.Title;
import java.time.Duration;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

final class WelcomeCodeService
implements CommandExecutor {
    private static final double REWARD_MONEY = 20000.0;
    private static final int REWARD_IRON = 64;
    private final JavaPlugin plugin;
    private final Economy economy;
    private final File dataFile;
    private YamlConfiguration data = new YamlConfiguration();
    private final Set<String> redeemedPlayers = new HashSet<String>();
    private final Set<String> redeemedIps = new HashSet<String>();

    WelcomeCodeService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "redeemed-codes.yml");
        RegisteredServiceProvider<Economy> registration = Bukkit.getServicesManager().getRegistration(Economy.class);
        this.economy = registration == null ? null : registration.getProvider();
        if (this.economy == null) {
            plugin.getLogger().severe("M\u00e3 tanthu kh\u00f4ng ho\u1ea1t \u0111\u1ed9ng: ch\u01b0a c\u00f3 h\u1ec7 th\u1ed1ng kinh t\u1ebf Vault.");
        }
        this.load();
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            PluginMessages.send(sender, (Component)Component.text((String)"Ch\u1ec9 ng\u01b0\u1eddi ch\u01a1i m\u1edbi nh\u1eadp \u0111\u01b0\u1ee3c m\u00e3 qu\u00e0.", (TextColor)NamedTextColor.RED));
            return true;
        }
        Player player = (Player)sender;
        if (args.length != 1 || !args[0].equalsIgnoreCase("tanthu")) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"C\u00fa ph\u00e1p: /code tanthu", (TextColor)NamedTextColor.YELLOW));
            return true;
        }
        if (this.economy == null) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"H\u1ec7 th\u1ed1ng ti\u1ec1n \u0111ang l\u1ed7i; ch\u01b0a th\u1ec3 nh\u1eadn m\u00e3 qu\u00e0.", (TextColor)NamedTextColor.RED));
            return true;
        }
        InetSocketAddress socketAddress = player.getAddress();
        if (socketAddress == null || socketAddress.getAddress() == null) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng x\u00e1c \u0111\u1ecbnh \u0111\u01b0\u1ee3c IP \u0111\u1ec3 ki\u1ec3m tra m\u00e3 qu\u00e0.", (TextColor)NamedTextColor.RED));
            return true;
        }
        String playerKey = player.getName().toLowerCase(Locale.ROOT);
        String ipKey = this.sha256(socketAddress.getAddress().getHostAddress().toLowerCase(Locale.ROOT));
        if (this.redeemedPlayers.contains(playerKey)) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"T\u00ean ng\u01b0\u1eddi ch\u01a1i n\u00e0y \u0111\u00e3 nh\u1eadp m\u00e3 tanthu r\u1ed3i.", (TextColor)NamedTextColor.RED));
            return true;
        }
        if (this.redeemedIps.contains(ipKey)) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"IP n\u00e0y \u0111\u00e3 \u0111\u01b0\u1ee3c d\u00f9ng \u0111\u1ec3 nh\u1eadp m\u00e3 tanthu.", (TextColor)NamedTextColor.RED));
            return true;
        }
        if (!this.hasRoomForIron(player)) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"H\u00e3y ch\u1eeba \u00edt nh\u1ea5t m\u1ed9t \u00f4 tr\u1ed1ng trong t\u00fai r\u1ed3i nh\u1eadp l\u1ea1i m\u00e3.", (TextColor)NamedTextColor.RED));
            return true;
        }
        this.redeemedPlayers.add(playerKey);
        this.redeemedIps.add(ipKey);
        try {
            this.save();
        }
        catch (IOException exception) {
            this.redeemedPlayers.remove(playerKey);
            this.redeemedIps.remove(ipKey);
            this.plugin.getLogger().severe("Could not save tanthu redemption before payout: " + exception.getMessage());
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng l\u01b0u \u0111\u01b0\u1ee3c l\u01b0\u1ee3t nh\u1eadn qu\u00e0; ch\u01b0a ph\u00e1t th\u01b0\u1edfng.", (TextColor)NamedTextColor.RED));
            return true;
        }
        EconomyResponse response = this.economy.depositPlayer((OfflinePlayer)player, REWARD_MONEY);
        if (!response.transactionSuccess()) {
            this.redeemedPlayers.remove(playerKey);
            this.redeemedIps.remove(ipKey);
            try {
                this.save();
            }
            catch (IOException exception) {
                this.plugin.getLogger().severe("Could not roll back failed tanthu redemption for " + player.getName() + ": " + exception.getMessage());
            }
            this.plugin.getLogger().warning("Vault rejected tanthu reward for " + player.getName() + ": " + response.errorMessage);
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng ph\u00e1t \u0111\u01b0\u1ee3c ti\u1ec1n; l\u01b0\u1ee3t nh\u1eadp m\u00e3 \u0111\u00e3 \u0111\u01b0\u1ee3c ho\u00e0n l\u1ea1i.", (TextColor)NamedTextColor.RED));
            return true;
        }
        HashMap<Integer, ItemStack> leftovers = player.getInventory().addItem(new ItemStack(Material.IRON_INGOT, REWARD_IRON));
        leftovers.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
        PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Nh\u1eadn th\u00e0nh c\u00f4ng 20.000 ti\u1ec1n v\u00e0 64 th\u1ecfi s\u1eaft!", (TextColor)NamedTextColor.GREEN));
        this.showWelcomeCelebration(player);
        return true;
    }

    private void showWelcomeCelebration(Player player) {
        player.showTitle(Title.title(
            Component.text("CHÀO MỪNG TÂN THỦ", NamedTextColor.GOLD).decorate(TextDecoration.BOLD),
            Component.text("CHÚC BẠN CÓ CHUYẾN PHIÊU LƯU VUI VẺ!", NamedTextColor.AQUA).decorate(TextDecoration.BOLD),
            Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(600))
        ));
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 1.0f, 1.0f);

        Color[] colors = { Color.RED, Color.AQUA, Color.LIME, Color.YELLOW, Color.PURPLE, Color.ORANGE };
        for (int index = 0; index < 6; index++) {
            double angle = index * Math.PI * 2.0 / 6.0;
            org.bukkit.Location location = player.getLocation().add(Math.cos(angle) * 2.5, 1.0, Math.sin(angle) * 2.5);
            Firework firework = player.getWorld().spawn(location, Firework.class);
            FireworkMeta meta = firework.getFireworkMeta();
            meta.setPower(1 + index % 2);
            meta.addEffect(FireworkEffect.builder()
                .with(FireworkEffect.Type.BALL_LARGE)
                .withColor(colors[index])
                .withFade(colors[(index + 2) % colors.length])
                .withFlicker()
                .withTrail()
                .build());
            firework.setFireworkMeta(meta);
            this.plugin.getServer().getScheduler().runTaskLater((org.bukkit.plugin.Plugin)this.plugin, firework::detonate, 8L + index * 3L);
        }
    }

    private void load() {
        if (!this.dataFile.isFile()) {
            return;
        }
        this.data = YamlConfiguration.loadConfiguration((File)this.dataFile);
        this.redeemedPlayers.addAll(this.data.getStringList("tanthu.players"));
        this.redeemedIps.addAll(this.data.getStringList("tanthu.ips"));
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void save() throws IOException {
        this.data.set("tanthu.players", this.redeemedPlayers.stream().sorted().toList());
        this.data.set("tanthu.ips", this.redeemedIps.stream().sorted().toList());
        File parent = this.dataFile.getParentFile();
        if (parent != null) {
            Files.createDirectories(parent.toPath(), new FileAttribute[0]);
        }
        File tempFile = new File(this.dataFile.getParentFile(), this.dataFile.getName() + ".tmp");
        try {
            Files.writeString(tempFile.toPath(), (CharSequence)this.data.saveToString(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            try {
                Files.move(tempFile.toPath(), this.dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            }
            catch (AtomicMoveNotSupportedException exception) {
                Files.move(tempFile.toPath(), this.dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        finally {
            Files.deleteIfExists(tempFile.toPath());
        }
    }

    private boolean hasRoomForIron(Player player) {
        int remaining = 64;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item == null || item.getType().isAir()) {
                remaining -= Material.IRON_INGOT.getMaxStackSize();
            } else if (item.getType() == Material.IRON_INGOT && !item.hasItemMeta()) {
                remaining -= Material.IRON_INGOT.getMaxStackSize() - item.getAmount();
            }
            if (remaining > 0) continue;
            return true;
        }
        return false;
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        }
        catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}

