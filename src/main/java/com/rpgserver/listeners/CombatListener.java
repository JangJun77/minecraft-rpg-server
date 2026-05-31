package com.rpgserver.listeners;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.Quest;
import com.rpgserver.models.RPGPlayer;
import com.rpgserver.utils.MessageUtil;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

public class CombatListener implements Listener {
    private final RPGPlugin plugin;

    public CombatListener(RPGPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        Player killer = entity.getKiller();
        if (killer == null) return;

        RPGPlayer rpgPlayer = plugin.getPlayerDataManager().getPlayer(killer);
        if (rpgPlayer == null) return;

        // 무기 공격력 적용 (들고 있는 무기 확인)
        plugin.getWeaponManager().applyWeaponStats(killer,
            rpgPlayer, killer.getInventory().getItemInMainHand());

        long expReward = calculateExpReward(entity, rpgPlayer.getLevel());
        boolean leveledUp = rpgPlayer.addExperience(expReward);

        if (leveledUp) {
            handleLevelUp(killer, rpgPlayer);
        } else {
            MessageUtil.sendInfo(killer, "+" + expReward + " EXP  §8("
                + rpgPlayer.getExperience() + "/" + rpgPlayer.getRequiredExperience() + ")");
        }

        plugin.getQuestManager().updateQuestProgress(killer, rpgPlayer,
            Quest.QuestType.KILL, entity.getType().name());
    }

    private void handleLevelUp(Player player, RPGPlayer rpgPlayer) {
        int lv = rpgPlayer.getLevel();
        boolean bonusSkillPoint = (lv % 5 == 0);

        // 타이틀 연출
        player.sendTitle(
            "§6§l✦ LEVEL UP! ✦",
            "§e레벨 §6§l" + lv + " §e달성!",
            10, 80, 20
        );

        // 파티클 & 사운드
        player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation(), 100, 0.5, 1, 0.5, 0.3);
        player.getWorld().playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);

        // 레벨업 시 HP/마나 전체 회복
        rpgPlayer.setHp(rpgPlayer.getMaxHp());
        rpgPlayer.setMana(rpgPlayer.getMaxMana());
        player.setHealth(player.getMaxHealth());

        // 채팅 메시지
        MessageUtil.sendDivider(player);
        player.sendMessage("  §6§l★ 레벨 " + lv + " 달성! ★");
        player.sendMessage("  §7▸ 스탯 포인트 §e+3§7 획득 (총 §e" + rpgPlayer.getStatPoints() + "§7)");
        int gainedSp = bonusSkillPoint ? 2 : 1;
        player.sendMessage("  §7▸ 스킬 포인트 §b+" + gainedSp + "§7 획득 (총 §b" + rpgPlayer.getSkillPoints() + "§7)");
        player.sendMessage("  §7▸ HP/마나 전체 회복!");

        // 새 스킬 해금 알림
        if (lv == 5) {
            player.sendMessage("  §a▸ 슬롯 2 스킬 해금 가능! §e/skill learn§a 으로 배우세요.");
        } else if (lv == 15) {
            player.sendMessage("  §a▸ 슬롯 3 스킬 해금 가능! §e/skill learn§a 으로 배우세요.");
        }

        player.sendMessage("  §7▸ §e/stat§7 스탯 분배 | §e/skill§7 스킬 관리");
        MessageUtil.sendDivider(player);
    }

    private long calculateExpReward(LivingEntity entity, int playerLevel) {
        long baseExp = switch (entity.getType()) {
            case ZOMBIE, SKELETON, SPIDER, CREEPER -> 15;
            case ENDERMAN, WITCH, BLAZE -> 40;
            case WITHER_SKELETON, GUARDIAN -> 60;
            case ELDER_GUARDIAN, WITHER -> 200;
            case ENDER_DRAGON -> 1000;
            default -> 10;
        };
        return Math.max(1, baseExp);
    }
}
