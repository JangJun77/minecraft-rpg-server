package com.rpgserver.listeners;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.RPGPlayer;
import com.rpgserver.utils.MessageUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public class DamageListener implements Listener {
    private final RPGPlugin plugin;

    public DamageListener(RPGPlugin plugin) { this.plugin = plugin; }

    // ─── 데미지 처리 ───────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        RPGPlayer rp = plugin.getPlayerDataManager().getPlayer(player);
        if (rp == null) return;

        // 바닐라 데미지 취소 → RPG 데미지 시스템으로 대체
        event.setCancelled(true);

        double rawDamage = event.getFinalDamage();

        // 방어력 경감 공식: 방어 1당 데미지 0.5 감소, 최소 1
        int defense = rp.getEffectiveDefense();
        double reduced = Math.max(1.0, rawDamage - defense * 0.5);
        int damage = (int) Math.ceil(reduced);

        int newHp = rp.getHp() - damage;

        if (newHp <= 0) {
            // 사망 처리
            handleDeath(player, rp);
        } else {
            rp.setHp(newHp);
            syncMcHealth(player, rp);

            // 피격 효과
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_HURT, 0.8f, 1.0f);

            // 데미지 액션바 순간 표시 (다음 HUD 갱신 전까지)
            String hpColor = newHp > rp.getMaxHp() * 0.5 ? "§a" : newHp > rp.getMaxHp() * 0.2 ? "§e" : "§c";
            player.sendActionBar(Component.text(
                "§c-" + damage + " §8| " + hpColor + "❤ " + newHp + " §7/ " + rp.getMaxHp()
                + "  §b✦ " + rp.getMana() + " §7/ " + rp.getMaxMana()
                + "  §6★ Lv." + rp.getLevel()
            ));
        }
    }

    // ─── 사망 처리 ─────────────────────────────────────────────

    private void handleDeath(Player player, RPGPlayer rp) {
        player.sendTitle("§c§l☠ 사망", "§7HP가 모두 소진되었습니다.", 10, 80, 20);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_DEATH, 1f, 1f);

        // 사망 시 HP 절반으로 복구 (완전 회복 대신 패널티)
        int respawnHp = rp.getMaxHp() / 2;
        rp.setHp(Math.max(respawnHp, 1));

        // 바닐라 킬 처리 (respawn 트리거)
        player.setHealth(0);
        MessageUtil.send(player, "§c사망했습니다. HP가 §e" + rp.getHp() + "§c으로 복구되었습니다.");
    }

    // ─── 리스폰 ────────────────────────────────────────────────

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        RPGPlayer rp  = plugin.getPlayerDataManager().getPlayer(player);
        if (rp == null) return;

        // 리스폰 후 MC 체력 동기화
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            syncMcHealth(player, rp);
        }, 2L);
    }

    // ─── 자연 회복 차단 (RPG 시스템으로 관리) ─────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onHealthRegen(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        // 포션 효과나 흡수는 허용, 자연 회복만 차단
        if (event.getRegainReason() == EntityRegainHealthEvent.RegainReason.SATIATED
            || event.getRegainReason() == EntityRegainHealthEvent.RegainReason.REGEN) {
            event.setCancelled(true);
        }
    }

    // ─── 배고픔 완전 비활성화 ──────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        event.setCancelled(true);
        player.setFoodLevel(20);      // 항상 가득
        player.setSaturation(20f);    // 포만감도 항상 가득
        player.setExhaustion(0f);     // 피로도 0
    }

    // ─── MC 체력 ↔ RPG HP 동기화 ──────────────────────────────

    public static void syncMcHealth(Player player, RPGPlayer rp) {
        if (rp.getMaxHp() <= 0) return;
        double ratio    = (double) rp.getHp() / rp.getMaxHp();
        double mcHealth = Math.max(0.5, ratio * player.getMaxHealth());
        if (player.isOnline() && player.getHealth() > 0) {
            player.setHealth(Math.min(mcHealth, player.getMaxHealth()));
        }
    }
}
