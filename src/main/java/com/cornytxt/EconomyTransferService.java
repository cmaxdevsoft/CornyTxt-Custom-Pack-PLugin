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
 *  org.bukkit.OfflinePlayer
 *  org.bukkit.command.Command
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.CommandSender
 *  org.bukkit.entity.Player
 *  org.bukkit.plugin.RegisteredServiceProvider
 *  org.bukkit.plugin.java.JavaPlugin
 */
package com.cornytxt;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

final class EconomyTransferService
implements CommandExecutor {
    private static final Pattern AMOUNT_PATTERN = Pattern.compile("^([0-9]+(?:\\.[0-9]+)?)([kKmMtT]?)$");
    private static final BigDecimal MAX_DOUBLE = BigDecimal.valueOf(Double.MAX_VALUE);
    private final JavaPlugin plugin;
    private final Economy economy;

    EconomyTransferService(JavaPlugin plugin) {
        this.plugin = plugin;
        RegisteredServiceProvider<Economy> registration = Bukkit.getServicesManager().getRegistration(Economy.class);
        this.economy = registration == null ? null : registration.getProvider();
        if (this.economy == null) {
            plugin.getLogger().warning("Player transfers are unavailable: no Vault economy provider is registered.");
        }
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        OfflinePlayer recipient;
        if (!(sender instanceof Player)) {
            PluginMessages.send(sender, (Component)Component.text((String)"L\u1ec7nh n\u00e0y ch\u1ec9 d\u00e0nh cho ng\u01b0\u1eddi ch\u01a1i.", (TextColor)NamedTextColor.RED));
            return true;
        }
        Player player = (Player)sender;
        if (args.length != 2) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"C\u00fa ph\u00e1p: /ck <ng\u01b0\u1eddi nh\u1eadn> <s\u1ed1 ti\u1ec1n>, v\u00ed d\u1ee5 /ck Steve 100k", (TextColor)NamedTextColor.YELLOW));
            return true;
        }
        if (this.economy == null) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng t\u00ecm th\u1ea5y h\u1ec7 th\u1ed1ng ti\u1ec1n Vault.", (TextColor)NamedTextColor.RED));
            return true;
        }
        Double amount = this.parseAmount(args[1]);
        if (amount == null) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"S\u1ed1 ti\u1ec1n kh\u00f4ng h\u1ee3p l\u1ec7. V\u00ed d\u1ee5: 1k, 100k, 1M, 20M, 1T.", (TextColor)NamedTextColor.RED));
            return true;
        }
        int fractionalDigits = this.economy.fractionalDigits();
        if (fractionalDigits >= 0 && BigDecimal.valueOf(amount).stripTrailingZeros().scale() > fractionalDigits) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)("H\u1ec7 th\u1ed1ng ti\u1ec1n ch\u1ec9 h\u1ed7 tr\u1ee3 t\u1ed1i \u0111a " + fractionalDigits + " ch\u1eef s\u1ed1 th\u1eadp ph\u00e2n."), (TextColor)NamedTextColor.RED));
            return true;
        }
        Player onlineRecipient = Bukkit.getPlayerExact(args[0]);
        recipient = onlineRecipient != null ? onlineRecipient : Bukkit.getOfflinePlayerIfCached(args[0]);
        if (recipient == null || !recipient.isOnline() && !recipient.hasPlayedBefore()) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng t\u00ecm th\u1ea5y ng\u01b0\u1eddi nh\u1eadn; h\u1ecd c\u1ea7n v\u00e0o server \u00edt nh\u1ea5t m\u1ed9t l\u1ea7n.", (TextColor)NamedTextColor.RED));
            return true;
        }
        if (recipient.getUniqueId().equals(player.getUniqueId())) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"B\u1ea1n kh\u00f4ng th\u1ec3 chuy\u1ec3n ti\u1ec1n cho ch\u00ednh m\u00ecnh.", (TextColor)NamedTextColor.RED));
            return true;
        }
        if (!this.economy.has((OfflinePlayer)player, amount.doubleValue())) {
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"B\u1ea1n kh\u00f4ng \u0111\u1ee7 ti\u1ec1n \u0111\u1ec3 chuy\u1ec3n.", (TextColor)NamedTextColor.RED));
            return true;
        }
        EconomyResponse withdrawal = this.economy.withdrawPlayer((OfflinePlayer)player, amount.doubleValue());
        if (!withdrawal.transactionSuccess()) {
            this.plugin.getLogger().warning("Vault rejected transfer withdrawal for " + player.getName() + ": " + withdrawal.errorMessage);
            PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng th\u1ec3 tr\u1eeb ti\u1ec1n; giao d\u1ecbch \u0111\u00e3 b\u1ecb h\u1ee7y.", (TextColor)NamedTextColor.RED));
            return true;
        }
        EconomyResponse deposit = this.economy.depositPlayer((OfflinePlayer)recipient, amount.doubleValue());
        if (!deposit.transactionSuccess()) {
            EconomyResponse refund = this.economy.depositPlayer((OfflinePlayer)player, amount.doubleValue());
            this.plugin.getLogger().warning("Vault rejected transfer deposit to " + args[0] + ": " + deposit.errorMessage);
            if (!refund.transactionSuccess()) {
                this.plugin.getLogger().severe("Could not refund failed transfer to " + player.getName() + ": " + refund.errorMessage);
                PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Chuy\u1ec3n ti\u1ec1n th\u1ea5t b\u1ea1i v\u00e0 ho\u00e0n ti\u1ec1n c\u0169ng l\u1ed7i. H\u00e3y li\u00ean h\u1ec7 qu\u1ea3n tr\u1ecb vi\u00ean.", (TextColor)NamedTextColor.RED));
            } else {
                PluginMessages.send((CommandSender)player, (Component)Component.text((String)"Kh\u00f4ng th\u1ec3 chuy\u1ec3n cho ng\u01b0\u1eddi nh\u1eadn; ti\u1ec1n \u0111\u00e3 \u0111\u01b0\u1ee3c ho\u00e0n l\u1ea1i.", (TextColor)NamedTextColor.RED));
            }
            return true;
        }
        String formattedAmount = this.economy.format(amount.doubleValue());
        String recipientName = recipient.getName() == null ? args[0] : recipient.getName();
        PluginMessages.send((CommandSender)player, (Component)Component.text((String)("\u0110\u00e3 chuy\u1ec3n " + formattedAmount + " cho " + recipientName + "."), (TextColor)NamedTextColor.GREEN));
        if (onlineRecipient != null) {
            PluginMessages.send((CommandSender)onlineRecipient, (Component)Component.text((String)("B\u1ea1n nh\u1eadn \u0111\u01b0\u1ee3c " + formattedAmount + " t\u1eeb " + player.getName() + "."), (TextColor)NamedTextColor.GREEN));
        }
        return true;
    }

    private Double parseAmount(String input) {
        Matcher matcher = AMOUNT_PATTERN.matcher(input);
        if (!matcher.matches()) {
            return null;
        }
        BigDecimal multiplier = switch (matcher.group(2).toLowerCase(Locale.ROOT)) {
            case "k" -> BigDecimal.valueOf(1000L);
            case "m" -> BigDecimal.valueOf(1000000L);
            case "t" -> BigDecimal.valueOf(1000000000000L);
            default -> BigDecimal.ONE;
        };
        try {
            BigDecimal amount = new BigDecimal(matcher.group(1)).multiply(multiplier);
            if (amount.signum() <= 0 || amount.compareTo(MAX_DOUBLE) > 0) {
                return null;
            }
            double result = amount.doubleValue();
            return Double.isFinite(result) ? Double.valueOf(result) : null;
        }
        catch (NumberFormatException exception) {
            return null;
        }
    }
}

