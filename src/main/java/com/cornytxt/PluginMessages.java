/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.kyori.adventure.text.Component
 *  net.kyori.adventure.text.TextComponent
 *  net.kyori.adventure.text.format.NamedTextColor
 *  net.kyori.adventure.text.format.TextColor
 *  net.kyori.adventure.text.format.TextDecoration
 *  net.kyori.adventure.text.minimessage.MiniMessage
 *  org.bukkit.command.CommandSender
 *  org.bukkit.entity.Player
 */
package com.cornytxt;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

final class PluginMessages {
    private static final Component PREFIX = MiniMessage.miniMessage().deserialize("<#FF005D>ᴄ<#FF004E>ᴏ<#FF003E>ʀ<#FF002F>ɴ<#FF001F>ʏ<#FF0010>ᴛ<#FF0000>ᴅ <#A5A5A5>»");

    private PluginMessages() {
    }

    static Component withPrefix(Component message) {
        return PREFIX.append((Component)Component.space()).append(PluginMessages.stylize(message).colorIfAbsent((TextColor)NamedTextColor.WHITE));
    }

    static void send(CommandSender recipient, Component message) {
        recipient.sendMessage(PluginMessages.withPrefix(message));
    }

    static void sendActionBar(Player recipient, Component message) {
        recipient.sendActionBar(PluginMessages.withPrefix(message));
    }

    private static Component stylize(Component component) {
        Component result = component;
        if (result instanceof TextComponent) {
            TextComponent text = (TextComponent)result;
            result = text.content(PluginMessages.stylizeText(text.content()));
        }
        if (!(result = result.decoration(TextDecoration.BOLD, false)).children().isEmpty()) {
            result = result.children(result.children().stream().map(PluginMessages::stylize).toList());
        }
        return result;
    }

    private static String stylizeText(String text) {
        return PluginMessages.smallCapsMiniMessage(text);
    }

    static String smallCapsMiniMessage(String text) {
        StringBuilder result = new StringBuilder(text.length());
        boolean inTag = false;
        for (int index = 0; index < text.length(); ++index) {
            char character = text.charAt(index);
            if (character == '<') {
                inTag = true;
            } else if (character == '>') {
                inTag = false;
            }
            if (inTag || character == '>') {
                result.append(character);
                continue;
            }
            result.append(switch (character) {
                case 'A', 'a' -> '\u1d00';
                case 'B', 'b' -> '\u0299';
                case 'C', 'c' -> '\u1d04';
                case 'D', 'd' -> '\u1d05';
                case 'E', 'e' -> '\u1d07';
                case 'G', 'g' -> '\u0262';
                case 'H', 'h' -> '\u029c';
                case 'I', 'i' -> '\u026a';
                case 'K', 'k' -> '\u1d0b';
                case 'L', 'l' -> '\u029f';
                case 'M', 'm' -> '\u1d0d';
                case 'N', 'n' -> '\u0274';
                case 'O', 'o' -> '\u1d0f';
                case 'P', 'p' -> '\u1d18';
                case 'Q', 'q' -> '\u01eb';
                case 'R', 'r' -> '\u0280';
                case 'T', 't' -> '\u1d1b';
                case 'U', 'u' -> '\u1d1c';
                case 'V', 'v' -> '\u1d20';
                case 'Y', 'y' -> '\u028f';
                default -> character;
            });
        }
        return result.toString();
    }
}

