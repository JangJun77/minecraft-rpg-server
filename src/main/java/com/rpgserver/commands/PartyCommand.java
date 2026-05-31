package com.rpgserver.commands;

import com.rpgserver.RPGPlugin;
import com.rpgserver.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

// /party 명령어 - 파티 관리
public class PartyCommand implements CommandExecutor {
    private final RPGPlugin plugin;

    public PartyCommand(RPGPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;

        if (args.length == 0) {
            plugin.getPartyManager().showPartyInfo(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create", "생성" -> plugin.getPartyManager().createParty(player);
            case "invite", "초대" -> {
                if (args.length < 2) {
                    MessageUtil.sendError(player, "사용법: /party invite <플레이어>");
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    MessageUtil.sendError(player, "온라인 플레이어를 찾을 수 없습니다.");
                    return true;
                }
                plugin.getPartyManager().invitePlayer(player, target);
            }
            case "accept", "수락" -> plugin.getPartyManager().acceptInvite(player);
            case "deny", "거절" -> plugin.getPartyManager().denyInvite(player);
            case "leave", "나가기" -> plugin.getPartyManager().leaveParty(player);
            case "info", "정보" -> plugin.getPartyManager().showPartyInfo(player);
            default -> {
                MessageUtil.sendHeader(player, "파티 명령어");
                MessageUtil.send(player, "§e/party create §7- 파티 생성");
                MessageUtil.send(player, "§e/party invite <플레이어> §7- 초대");
                MessageUtil.send(player, "§e/party accept §7- 초대 수락");
                MessageUtil.send(player, "§e/party deny §7- 초대 거절");
                MessageUtil.send(player, "§e/party leave §7- 파티 나가기");
                MessageUtil.send(player, "§e/party info §7- 파티 정보");
                MessageUtil.sendDivider(player);
            }
        }
        return true;
    }
}
