package com.rpgserver.managers;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.Party;
import com.rpgserver.models.RPGPlayer;
import com.rpgserver.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

// 파티 관리자
public class PartyManager {
    private final RPGPlugin plugin;
    private final Map<String, Party> parties;           // partyId → Party
    private final Map<UUID, String> playerPartyMap;     // playerUUID → partyId

    public PartyManager(RPGPlugin plugin) {
        this.plugin = plugin;
        this.parties = new HashMap<>();
        this.playerPartyMap = new HashMap<>();
    }

    // 파티 생성
    public Party createParty(Player leader) {
        if (playerPartyMap.containsKey(leader.getUniqueId())) {
            MessageUtil.sendError(leader, "이미 파티에 속해있습니다. /party leave 로 나가세요.");
            return null;
        }

        String partyId = UUID.randomUUID().toString().substring(0, 8);
        Party party = new Party(partyId, leader.getUniqueId());
        parties.put(partyId, party);
        playerPartyMap.put(leader.getUniqueId(), partyId);

        RPGPlayer rpgLeader = plugin.getPlayerDataManager().getPlayer(leader);
        if (rpgLeader != null) rpgLeader.setPartyId(partyId);

        MessageUtil.sendSuccess(leader, "파티를 생성했습니다. ID: §b" + partyId);
        MessageUtil.sendInfo(leader, "/party invite <플레이어> 로 친구를 초대하세요.");
        return party;
    }

    // 파티 초대
    public void invitePlayer(Player leader, Player target) {
        String partyId = playerPartyMap.get(leader.getUniqueId());
        if (partyId == null) {
            MessageUtil.sendError(leader, "파티장만 초대할 수 있습니다.");
            return;
        }

        Party party = parties.get(partyId);
        if (!party.getLeader().equals(leader.getUniqueId())) {
            MessageUtil.sendError(leader, "파티장만 초대할 수 있습니다.");
            return;
        }
        if (party.isFull()) {
            MessageUtil.sendError(leader, "파티가 가득 찼습니다. (최대 " + Party.getMaxSize() + "명)");
            return;
        }
        if (playerPartyMap.containsKey(target.getUniqueId())) {
            MessageUtil.sendError(leader, target.getName() + "님은 이미 다른 파티에 속해있습니다.");
            return;
        }

        party.getPendingInvites().add(target.getUniqueId());
        MessageUtil.sendInfo(leader, target.getName() + "님에게 초대를 보냈습니다.");
        MessageUtil.sendInfo(target, "§6" + leader.getName() + "§e님의 파티 초대를 받았습니다.");
        MessageUtil.sendInfo(target, "/party accept §7로 수락, §e/party deny §7로 거절하세요.");
    }

    // 파티 초대 수락
    public void acceptInvite(Player player) {
        // 대기 중인 초대 탐색
        Party targetParty = null;
        for (Party party : parties.values()) {
            if (party.getPendingInvites().contains(player.getUniqueId())) {
                targetParty = party;
                break;
            }
        }

        if (targetParty == null) {
            MessageUtil.sendError(player, "수락할 파티 초대가 없습니다.");
            return;
        }
        if (playerPartyMap.containsKey(player.getUniqueId())) {
            MessageUtil.sendError(player, "이미 파티에 속해있습니다.");
            return;
        }

        targetParty.addMember(player.getUniqueId());
        playerPartyMap.put(player.getUniqueId(), targetParty.getId());

        RPGPlayer rpgPlayer = plugin.getPlayerDataManager().getPlayer(player);
        if (rpgPlayer != null) rpgPlayer.setPartyId(targetParty.getId());

        // 파티원 전체에게 알림
        broadcastToParty(targetParty, "§a" + player.getName() + "님이 파티에 참가했습니다!");
    }

    // 파티 거절
    public void denyInvite(Player player) {
        for (Party party : parties.values()) {
            if (party.getPendingInvites().remove(player.getUniqueId())) {
                Player leader = Bukkit.getPlayer(party.getLeader());
                MessageUtil.sendInfo(player, "파티 초대를 거절했습니다.");
                if (leader != null) {
                    MessageUtil.sendInfo(leader, player.getName() + "님이 초대를 거절했습니다.");
                }
                return;
            }
        }
        MessageUtil.sendError(player, "거절할 파티 초대가 없습니다.");
    }

    // 파티 나가기
    public void leaveParty(Player player) {
        String partyId = playerPartyMap.get(player.getUniqueId());
        if (partyId == null) {
            MessageUtil.sendError(player, "파티에 속해있지 않습니다.");
            return;
        }

        Party party = parties.get(partyId);
        party.removeMember(player.getUniqueId());
        playerPartyMap.remove(player.getUniqueId());

        RPGPlayer rpgPlayer = plugin.getPlayerDataManager().getPlayer(player);
        if (rpgPlayer != null) rpgPlayer.setPartyId(null);

        MessageUtil.sendInfo(player, "파티를 나갔습니다.");

        if (party.getSize() == 0) {
            // 파티 해산
            parties.remove(partyId);
        } else {
            broadcastToParty(party, "§e" + player.getName() + "님이 파티를 나갔습니다.");
        }
    }

    // 파티원 전체에게 메시지
    public void broadcastToParty(Party party, String message) {
        for (UUID uuid : party.getMembers()) {
            Player member = Bukkit.getPlayer(uuid);
            if (member != null) {
                MessageUtil.send(member, "§8[파티] §r" + message);
            }
        }
    }

    // 파티 정보 표시
    public void showPartyInfo(Player player) {
        String partyId = playerPartyMap.get(player.getUniqueId());
        if (partyId == null) {
            MessageUtil.sendError(player, "파티에 속해있지 않습니다.");
            return;
        }

        Party party = parties.get(partyId);
        MessageUtil.sendHeader(player, "파티 정보");
        MessageUtil.send(player, "§7파티 ID: §b" + partyId);
        MessageUtil.send(player, "§7인원: §e" + party.getSize() + "/" + Party.getMaxSize());

        for (UUID uuid : party.getMembers()) {
            Player member = Bukkit.getPlayer(uuid);
            String leaderTag = uuid.equals(party.getLeader()) ? " §6[파티장]" : "";
            String status = (member != null) ? "§a온라인" : "§7오프라인";
            RPGPlayer rpgMember = plugin.getPlayerDataManager().getPlayer(uuid);
            String classInfo = (rpgMember != null) ?
                " §7[" + rpgMember.getPlayerClass().getDisplayName() + " " + rpgMember.getLevel() + "레벨]" : "";
            String name = (member != null) ? member.getName() : uuid.toString().substring(0, 8);
            MessageUtil.send(player, "  " + status + " §f" + name + classInfo + leaderTag);
        }
        MessageUtil.sendDivider(player);
    }

    public Party getParty(String partyId) { return parties.get(partyId); }
    public Party getPlayerParty(UUID uuid) {
        String partyId = playerPartyMap.get(uuid);
        return partyId != null ? parties.get(partyId) : null;
    }
}
