package com.rpgserver.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

// 메시지 전송 유틸리티
public class MessageUtil {

    private static final String PREFIX = "§8[§6RPG§8] §r";

    public static void send(Player player, String message) {
        player.sendMessage(PREFIX + message);
    }

    public static void sendSuccess(Player player, String message) {
        player.sendMessage(PREFIX + "§a" + message);
    }

    public static void sendError(Player player, String message) {
        player.sendMessage(PREFIX + "§c" + message);
    }

    public static void sendInfo(Player player, String message) {
        player.sendMessage(PREFIX + "§e" + message);
    }

    public static void sendTitle(Player player, String title, String subtitle) {
        player.sendTitle(title, subtitle, 10, 70, 20);
    }

    // 레벨업 메시지
    public static void sendLevelUp(Player player, int newLevel) {
        sendTitle(player, "§6§l레벨 업!", "§e레벨 " + newLevel + " 달성!");
        send(player, "§6★ 레벨 " + newLevel + " 달성! §7스탯 포인트 3개를 획득했습니다.");
        player.playSound(player.getLocation(),
            org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
    }

    // 구분선
    public static void sendDivider(Player player) {
        player.sendMessage("§8§m────────────────────────────");
    }

    // 헤더
    public static void sendHeader(Player player, String title) {
        sendDivider(player);
        player.sendMessage("§6§l  " + title);
        sendDivider(player);
    }
}
