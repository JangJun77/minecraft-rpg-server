package com.rpgserver.ui;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.PlayerClass;
import com.rpgserver.models.RPGPlayer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class HudManager {
    private final RPGPlugin plugin;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();

    public HudManager(RPGPlugin plugin) { this.plugin = plugin; }

    public void start() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    RPGPlayer rp = plugin.getPlayerDataManager().getPlayer(p);
                    if (rp == null) continue;
                    updateActionBar(p, rp);
                    updateScoreboard(p, rp);
                }
            }
        }.runTaskTimer(plugin, 20L, 20L); // 1초마다 갱신
    }

    // ─── 액션바 (화면 하단 텍스트) ─────────────────────────────

    private void updateActionBar(Player player, RPGPlayer rp) {
        // MC 체력 ↔ RPG HP 동기화
        com.rpgserver.listeners.DamageListener.syncMcHealth(player, rp);
        int hpPct   = rp.getMaxHp()   > 0 ? (int)((double) rp.getHp()   / rp.getMaxHp()   * 100) : 0;
        int manaPct = rp.getMaxMana() > 0 ? (int)((double) rp.getMana() / rp.getMaxMana() * 100) : 0;

        String hpColor   = hpPct  > 50 ? "§a" : hpPct  > 20 ? "§e" : "§c";
        String manaColor = manaPct> 50 ? "§b" : manaPct> 20 ? "§3" : "§8";

        String hpBar   = buildBar(hpPct,   "§a", "§8", 10);
        String manaBar = buildBar(manaPct, "§b", "§8", 10);

        String bar = hpColor + "❤ " + rp.getHp() + "§7/§a" + rp.getMaxHp()
            + "  " + hpBar
            + "  §7|  "
            + manaColor + "✦ " + rp.getMana() + "§7/§b" + rp.getMaxMana()
            + "  " + manaBar
            + "  §7|  §6★ Lv." + rp.getLevel();

        player.sendActionBar(Component.text(bar));
    }

    // ─── 사이드바 스코어보드 ────────────────────────────────────

    private void updateScoreboard(Player player, RPGPlayer rp) {
        Scoreboard board = boards.computeIfAbsent(player.getUniqueId(), id -> {
            Scoreboard b = Bukkit.getScoreboardManager().getNewScoreboard();
            Objective obj = b.registerNewObjective("rpg_hud", Criteria.DUMMY,
                Component.text("⚔ RPG 서버", NamedTextColor.GOLD).decoration(TextDecoration.BOLD, true));
            obj.setDisplaySlot(DisplaySlot.SIDEBAR);
            return b;
        });

        Objective obj = board.getObjective("rpg_hud");
        if (obj == null) return;

        // 기존 점수 초기화
        for (String entry : board.getEntries()) board.resetScores(entry);

        PlayerClass cls = rp.getPlayerClass();
        int expPct = rp.getMaxHp() > 0
            ? (int)((double) rp.getExperience() / rp.getRequiredExperience() * 100) : 0;

        // 스코어보드 라인 (높은 숫자 = 위쪽)
        int line = 14;
        setLine(obj, "§f§l" + cls.getIcon() + " " + cls.getDisplayName(), line--);
        setLine(obj, "§7레벨 §6§l" + rp.getLevel(), line--);
        setLine(obj, "§8──────────────", line--);
        setLine(obj, "§cEXP " + buildBar(expPct, "§a", "§8", 8) + " §7" + expPct + "%", line--);
        setLine(obj, "§8──────────────", line--);
        setLine(obj, "§c❤ §f" + rp.getHp() + " §7/ §f" + rp.getMaxHp(), line--);
        setLine(obj, "§b✦ §f" + rp.getMana() + " §7/ §f" + rp.getMaxMana(), line--);
        setLine(obj, "§8──────────────", line--);
        setLine(obj, "§c⚔ 공격 §f" + rp.getAttack(), line--);
        setLine(obj, "§e🛡 방어 §f" + rp.getDefense(), line--);
        setLine(obj, "§8──────────────", line--);
        setLine(obj, "§6✦ 스탯P §e" + rp.getStatPoints(), line--);
        setLine(obj, "§b✦ 스킬P §b" + rp.getSkillPoints(), line--);
        setLine(obj, "§8──────────────", line--);
        setLine(obj, "§a퀘스트 §f" + rp.getActiveQuests().size() + "§7개 진행중", line);

        player.setScoreboard(board);
    }

    private static void setLine(Objective obj, String text, int score) {
        // 중복 방지를 위해 공백으로 구분
        String entry = text + "§r".repeat(Math.max(0, 14 - score));
        Score s = obj.getScore(entry);
        s.setScore(score);
    }

    public void removePlayer(UUID uuid) {
        boards.remove(uuid);
    }

    // ─── 유틸 ──────────────────────────────────────────────────

    private static String buildBar(int percent, String fill, String empty, int len) {
        int filled = (int) (percent / 100.0 * len);
        return fill + "█".repeat(filled) + empty + "█".repeat(len - filled);
    }
}
