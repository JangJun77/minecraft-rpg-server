package com.rpgserver.managers;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.PlayerClass;
import com.rpgserver.models.RPGPlayer;
import com.rpgserver.utils.MessageUtil;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.Collection;

public class SkillManager {
    private final RPGPlugin plugin;

    public SkillManager(RPGPlugin plugin) {
        this.plugin = plugin;
    }

    // ─── 스킬 메타데이터 ──────────────────────────────────────────

    public static String getSkillId(PlayerClass cls, int slot) {
        return switch (cls) {
            case WARRIOR -> switch (slot) { case 1 -> "whirlwind"; case 2 -> "shieldBash"; case 3 -> "battleCry"; default -> ""; };
            case MAGE    -> switch (slot) { case 1 -> "fireball";  case 2 -> "frostNova";  case 3 -> "arcaneBlast"; default -> ""; };
            case ARCHER  -> switch (slot) { case 1 -> "rapidShot"; case 2 -> "poisonArrow"; case 3 -> "evasion"; default -> ""; };
            case HEALER  -> switch (slot) { case 1 -> "heal";      case 2 -> "holyLight";  case 3 -> "groupHeal"; default -> ""; };
            default -> "";
        };
    }

    public static String getSkillDisplayName(String skillId) {
        return switch (skillId) {
            case "whirlwind"  -> "회오리 베기";
            case "shieldBash" -> "방패 강타";
            case "battleCry"  -> "전투 함성";
            case "fireball"   -> "파이어볼";
            case "frostNova"  -> "냉기 폭발";
            case "arcaneBlast"-> "비전 폭발";
            case "rapidShot"  -> "연속 사격";
            case "poisonArrow"-> "독화살";
            case "evasion"    -> "회피";
            case "heal"       -> "치유";
            case "holyLight"  -> "성스러운 빛";
            case "groupHeal"  -> "파티 치유";
            default -> skillId;
        };
    }

    public static String getSkillDescription(String skillId) {
        return switch (skillId) {
            case "whirlwind"  -> "주변 3블록 내 모든 적에게 피해";
            case "shieldBash" -> "전방 적 밀어내기 + 둔화";
            case "battleCry"  -> "10초간 공격력/방어력 증가";
            case "fireball"   -> "전방 적에게 화염 피해 + 화상";
            case "frostNova"  -> "주변 적 피해 + 이동속도 감소";
            case "arcaneBlast"-> "강력한 단일 마법 공격";
            case "rapidShot"  -> "3연속 화살 피해";
            case "poisonArrow"-> "적에게 피해 + 독 상태이상";
            case "evasion"    -> "이동속도 증가 + 투명화";
            case "heal"       -> "자신 HP 최대치의 1/3 회복";
            case "holyLight"  -> "재생 + 흡수 버프 부여";
            case "groupHeal"  -> "근처 모든 플레이어 재생 부여";
            default -> "";
        };
    }

    // 슬롯별 해금 필요 레벨
    public static int getSkillUnlockLevel(int slot) {
        return switch (slot) { case 1 -> 1; case 2 -> 5; case 3 -> 15; default -> 999; };
    }

    // 스킬 레벨별 데미지 배율
    public static double getSkillMultiplier(int skillLevel) {
        return switch (skillLevel) {
            case 1 -> 1.0;
            case 2 -> 1.3;
            case 3 -> 1.6;
            case 4 -> 2.0;
            case 5 -> 2.5;
            default -> 1.0;
        };
    }

    // 업그레이드 비용 (현재 레벨 = 비용)
    public static int getUpgradeCost(int currentLevel) {
        return currentLevel;
    }

    // ─── 스킬 사용 진입점 ─────────────────────────────────────────

    public boolean useSkill(Player player, RPGPlayer rpgPlayer, int skillSlot) {
        if (rpgPlayer.getPlayerClass() == PlayerClass.NONE) {
            MessageUtil.sendError(player, "직업을 선택해야 스킬을 사용할 수 있습니다. /class 사용");
            return false;
        }

        String skillId = getSkillId(rpgPlayer.getPlayerClass(), skillSlot);
        if (skillId.isEmpty()) return false;

        int skillLevel = rpgPlayer.getSkillLevel(skillId);
        if (skillLevel == 0) {
            int unlockLevel = getSkillUnlockLevel(skillSlot);
            if (rpgPlayer.getLevel() < unlockLevel) {
                MessageUtil.sendError(player, "슬롯 " + skillSlot + " 스킬은 레벨 "
                    + unlockLevel + " 이상에서 해금 가능합니다.");
            } else {
                MessageUtil.sendError(player, "스킬이 잠겨 있습니다. §e/skill learn "
                    + getSkillDisplayName(skillId) + " §c으로 배우세요.");
            }
            return false;
        }

        return switch (rpgPlayer.getPlayerClass()) {
            case WARRIOR -> useWarriorSkill(player, rpgPlayer, skillSlot, skillLevel);
            case MAGE    -> useMageSkill(player, rpgPlayer, skillSlot, skillLevel);
            case ARCHER  -> useArcherSkill(player, rpgPlayer, skillSlot, skillLevel);
            case HEALER  -> useHealerSkill(player, rpgPlayer, skillSlot, skillLevel);
            default -> false;
        };
    }

    // 쿨다운/마나 공통 체크
    private boolean checkCooldownAndMana(Player player, RPGPlayer rp, String skillId, int manaCost) {
        if (rp.isSkillOnCooldown(skillId)) {
            MessageUtil.sendError(player, "쿨다운 중입니다. §e" + rp.getRemainingCooldown(skillId) + "초 §c남음");
            return false;
        }
        if (rp.getMana() < manaCost) {
            MessageUtil.sendError(player, "마나 부족 (필요: §b" + manaCost + "§c, 현재: §b" + rp.getMana() + "§c)");
            return false;
        }
        return true;
    }

    // ─── 전사 스킬 ───────────────────────────────────────────────

    private boolean useWarriorSkill(Player player, RPGPlayer rp, int slot, int lv) {
        return switch (slot) {
            case 1 -> whirlwindSlash(player, rp, lv);
            case 2 -> shieldBash(player, rp, lv);
            case 3 -> battleCry(player, rp, lv);
            default -> false;
        };
    }

    private boolean whirlwindSlash(Player player, RPGPlayer rp, int lv) {
        String skillId = "whirlwind";
        int manaCost = 15;
        if (!checkCooldownAndMana(player, rp, skillId, manaCost)) return false;

        double multiplier = getSkillMultiplier(lv);
        Collection<Entity> nearby = player.getWorld().getNearbyEntities(player.getLocation(), 3, 3, 3);
        int damage = (int) (rp.getAttack() * 2 * multiplier);
        int hitCount = 0;
        for (Entity entity : nearby) {
            if (entity instanceof LivingEntity target && entity != player) {
                target.damage(damage, player);
                hitCount++;
            }
        }

        rp.setMana(rp.getMana() - manaCost);
        rp.setSkillCooldown(skillId, Math.max(3, 8 - lv));
        player.getWorld().spawnParticle(Particle.SWEEP_ATTACK, player.getLocation(), 10 + lv * 3);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.0f, 1.0f);
        MessageUtil.sendSuccess(player, "§c회오리 베기 Lv." + lv + "§a! " + hitCount + "명 타격 (피해: " + damage + ")");
        return true;
    }

    private boolean shieldBash(Player player, RPGPlayer rp, int lv) {
        String skillId = "shieldBash";
        int manaCost = 10;
        if (!checkCooldownAndMana(player, rp, skillId, manaCost)) return false;

        Entity target = getTargetEntity(player, 4 + lv);
        if (target == null) { MessageUtil.sendError(player, "대상이 없습니다."); return false; }

        double multiplier = getSkillMultiplier(lv);
        int damage = (int) (rp.getAttack() * multiplier);
        ((LivingEntity) target).damage(damage, player);
        target.setVelocity(player.getLocation().getDirection().multiply(2 + lv * 0.5));
        ((LivingEntity) target).addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60 + lv * 20, Math.min(lv, 5)));

        rp.setMana(rp.getMana() - manaCost);
        rp.setSkillCooldown(skillId, Math.max(4, 10 - lv));
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_STRONG, 1.0f, 0.8f);
        MessageUtil.sendSuccess(player, "§c방패 강타 Lv." + lv + "§a! 적을 밀어냈습니다. (피해: " + damage + ")");
        return true;
    }

    private boolean battleCry(Player player, RPGPlayer rp, int lv) {
        String skillId = "battleCry";
        int manaCost = 20;
        if (!checkCooldownAndMana(player, rp, skillId, manaCost)) return false;

        int duration = 200 + lv * 60; // lv5 = 500틱(25초)
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, duration, Math.min(lv - 1, 4)));
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, duration, Math.min(lv - 1, 4)));
        player.getWorld().spawnParticle(Particle.FLAME, player.getLocation(), 20, 0.5, 1, 0.5, 0.05);

        rp.setMana(rp.getMana() - manaCost);
        rp.setSkillCooldown(skillId, Math.max(15, 30 - lv * 3));
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1.0f, 1.0f);
        MessageUtil.sendSuccess(player, "§c전투 함성 Lv." + lv + "§a! " + (duration / 20) + "초간 힘 & 저항 증가!");
        return true;
    }

    // ─── 마법사 스킬 ─────────────────────────────────────────────

    private boolean useMageSkill(Player player, RPGPlayer rp, int slot, int lv) {
        return switch (slot) {
            case 1 -> fireball(player, rp, lv);
            case 2 -> frostNova(player, rp, lv);
            case 3 -> arcaneBlast(player, rp, lv);
            default -> false;
        };
    }

    private boolean fireball(Player player, RPGPlayer rp, int lv) {
        String skillId = "fireball";
        int manaCost = 20;
        if (!checkCooldownAndMana(player, rp, skillId, manaCost)) return false;

        Entity target = getTargetEntity(player, 10 + lv * 2);
        if (target == null) { MessageUtil.sendError(player, "대상이 없습니다."); return false; }

        double multiplier = getSkillMultiplier(lv);
        int damage = (int) (rp.getAttack() * 3 * multiplier);
        ((LivingEntity) target).damage(damage, player);
        ((LivingEntity) target).setFireTicks(100 + lv * 40);
        player.getWorld().spawnParticle(Particle.FLAME, target.getLocation(), 20 + lv * 5, 0.5, 0.5, 0.5, 0.1);
        player.getWorld().playSound(target.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1.0f, 1.0f);

        rp.setMana(rp.getMana() - manaCost);
        rp.setSkillCooldown(skillId, Math.max(2, 5 - lv));
        MessageUtil.sendSuccess(player, "§c파이어볼 Lv." + lv + "§a! 화염 피해: " + damage);
        return true;
    }

    private boolean frostNova(Player player, RPGPlayer rp, int lv) {
        String skillId = "frostNova";
        int manaCost = 25;
        if (!checkCooldownAndMana(player, rp, skillId, manaCost)) return false;

        double multiplier = getSkillMultiplier(lv);
        double radius = 4 + lv;
        Collection<Entity> nearby = player.getWorld().getNearbyEntities(player.getLocation(), radius, radius, radius);
        int damage = (int) (rp.getAttack() * multiplier);
        int count = 0;
        for (Entity entity : nearby) {
            if (entity instanceof LivingEntity target && entity != player) {
                target.damage(damage, player);
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100 + lv * 20, Math.min(lv, 5)));
                count++;
            }
        }

        player.getWorld().spawnParticle(Particle.SNOWFLAKE, player.getLocation(), 50 + lv * 10, radius, radius, radius, 0.1);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_POWDER_SNOW_PLACE, 1.0f, 0.5f);

        rp.setMana(rp.getMana() - manaCost);
        rp.setSkillCooldown(skillId, Math.max(6, 12 - lv));
        MessageUtil.sendSuccess(player, "§b냉기 폭발 Lv." + lv + "§a! " + count + "명 동결 (피해: " + damage + ")");
        return true;
    }

    private boolean arcaneBlast(Player player, RPGPlayer rp, int lv) {
        String skillId = "arcaneBlast";
        int manaCost = 35;
        if (!checkCooldownAndMana(player, rp, skillId, manaCost)) return false;

        Entity target = getTargetEntity(player, 12 + lv * 2);
        if (target == null) { MessageUtil.sendError(player, "대상이 없습니다."); return false; }

        double multiplier = getSkillMultiplier(lv);
        int damage = (int) (rp.getAttack() * 5 * multiplier);
        ((LivingEntity) target).damage(damage, player);
        player.getWorld().spawnParticle(Particle.PORTAL, target.getLocation(), 30 + lv * 10, 0.5, 1, 0.5, 0.5);
        player.getWorld().playSound(target.getLocation(), Sound.ENTITY_ILLUSIONER_CAST_SPELL, 1.0f, 1.5f);

        rp.setMana(rp.getMana() - manaCost);
        rp.setSkillCooldown(skillId, Math.max(10, 20 - lv * 2));
        MessageUtil.sendSuccess(player, "§d비전 폭발 Lv." + lv + "§a! 마법 피해: " + damage);
        return true;
    }

    // ─── 궁수 스킬 ───────────────────────────────────────────────

    private boolean useArcherSkill(Player player, RPGPlayer rp, int slot, int lv) {
        return switch (slot) {
            case 1 -> rapidShot(player, rp, lv);
            case 2 -> poisonArrow(player, rp, lv);
            case 3 -> evasion(player, rp, lv);
            default -> false;
        };
    }

    private boolean rapidShot(Player player, RPGPlayer rp, int lv) {
        String skillId = "rapidShot";
        int manaCost = 15;
        if (!checkCooldownAndMana(player, rp, skillId, manaCost)) return false;

        Entity target = getTargetEntity(player, 15 + lv * 3);
        if (target == null) { MessageUtil.sendError(player, "대상이 없습니다."); return false; }

        double multiplier = getSkillMultiplier(lv);
        int hits = 3 + (lv > 3 ? lv - 3 : 0); // lv4=4발, lv5=5발
        int damage = (int) (rp.getAttack() * multiplier);
        for (int i = 0; i < hits; i++) {
            ((LivingEntity) target).damage(damage, player);
        }
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ARROW_SHOOT, 1.0f, 1.5f);

        rp.setMana(rp.getMana() - manaCost);
        rp.setSkillCooldown(skillId, Math.max(3, 6 - lv));
        MessageUtil.sendSuccess(player, "§a연속 사격 Lv." + lv + "§a! " + hits + "발 명중 (발당: " + damage + ")");
        return true;
    }

    private boolean poisonArrow(Player player, RPGPlayer rp, int lv) {
        String skillId = "poisonArrow";
        int manaCost = 18;
        if (!checkCooldownAndMana(player, rp, skillId, manaCost)) return false;

        Entity target = getTargetEntity(player, 15 + lv * 2);
        if (target == null) { MessageUtil.sendError(player, "대상이 없습니다."); return false; }

        double multiplier = getSkillMultiplier(lv);
        ((LivingEntity) target).damage((int) (rp.getAttack() * 1.5 * multiplier), player);
        ((LivingEntity) target).addPotionEffect(
            new PotionEffect(PotionEffectType.POISON, 120 + lv * 40, Math.min(lv - 1, 4)));

        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ARROW_HIT, 1.0f, 0.8f);
        rp.setMana(rp.getMana() - manaCost);
        rp.setSkillCooldown(skillId, Math.max(5, 10 - lv));
        MessageUtil.sendSuccess(player, "§2독화살 Lv." + lv + "§a! 독 " + (lv) + "단계 적용");
        return true;
    }

    private boolean evasion(Player player, RPGPlayer rp, int lv) {
        String skillId = "evasion";
        int manaCost = 20;
        if (!checkCooldownAndMana(player, rp, skillId, manaCost)) return false;

        int duration = 100 + lv * 40;
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, duration, Math.min(lv, 5)));
        player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, duration / 2 + 20, 0));

        rp.setMana(rp.getMana() - manaCost);
        rp.setSkillCooldown(skillId, Math.max(10, 25 - lv * 3));
        player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation(), 20, 0.5, 1, 0.5, 0.05);
        MessageUtil.sendSuccess(player, "§7회피 Lv." + lv + "§a! " + (duration / 20) + "초간 속도 증가 + 투명화");
        return true;
    }

    // ─── 힐러 스킬 ───────────────────────────────────────────────

    private boolean useHealerSkill(Player player, RPGPlayer rp, int slot, int lv) {
        return switch (slot) {
            case 1 -> heal(player, rp, lv);
            case 2 -> holyLight(player, rp, lv);
            case 3 -> groupHeal(player, rp, lv);
            default -> false;
        };
    }

    private boolean heal(Player player, RPGPlayer rp, int lv) {
        String skillId = "heal";
        int manaCost = 20;
        if (!checkCooldownAndMana(player, rp, skillId, manaCost)) return false;

        double multiplier = getSkillMultiplier(lv);
        int healAmount = (int) (rp.getMaxHp() / 3.0 * multiplier);
        rp.setHp(rp.getHp() + healAmount);
        com.rpgserver.listeners.DamageListener.syncMcHealth(player, rp);

        player.getWorld().spawnParticle(Particle.HEART, player.getLocation(), 10 + lv * 3, 0.5, 1, 0.5, 0.1);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.5f, 2.0f);

        rp.setMana(rp.getMana() - manaCost);
        rp.setSkillCooldown(skillId, Math.max(4, 8 - lv));
        MessageUtil.sendSuccess(player, "§a치유 Lv." + lv + "§a! HP +" + healAmount + " 회복");
        return true;
    }

    private boolean holyLight(Player player, RPGPlayer rp, int lv) {
        String skillId = "holyLight";
        int manaCost = 25;
        if (!checkCooldownAndMana(player, rp, skillId, manaCost)) return false;

        int duration = 200 + lv * 60;
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, duration, Math.min(lv - 1, 4)));
        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, duration, Math.min(lv - 1, 4)));

        player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation(), 20 + lv * 5, 1, 1, 1, 0.05);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.5f, 1.5f);

        rp.setMana(rp.getMana() - manaCost);
        rp.setSkillCooldown(skillId, Math.max(10, 20 - lv * 2));
        MessageUtil.sendSuccess(player, "§e성스러운 빛 Lv." + lv + "§a! 재생 & 흡수 " + lv + "단계 부여");
        return true;
    }

    private boolean groupHeal(Player player, RPGPlayer rp, int lv) {
        String skillId = "groupHeal";
        int manaCost = 40;
        if (!checkCooldownAndMana(player, rp, skillId, manaCost)) return false;

        double radius = 8 + lv * 2;
        Collection<Entity> nearby = player.getWorld().getNearbyEntities(player.getLocation(), radius, radius, radius);
        int healed = 0;
        for (Entity entity : nearby) {
            if (entity instanceof Player nearbyPlayer) {
                nearbyPlayer.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100 + lv * 40, Math.min(lv, 4)));
                nearbyPlayer.getWorld().spawnParticle(Particle.HEART, nearbyPlayer.getLocation(), 5, 0.3, 0.5, 0.3, 0.1);
                healed++;
            }
        }

        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1.0f, 1.0f);
        rp.setMana(rp.getMana() - manaCost);
        rp.setSkillCooldown(skillId, Math.max(15, 30 - lv * 3));
        MessageUtil.sendSuccess(player, "§a파티 치유 Lv." + lv + "§a! " + healed + "명 치유 (재생 " + lv + "단계)");
        return true;
    }

    // ─── 유틸 ─────────────────────────────────────────────────────

    private Entity getTargetEntity(Player player, double range) {
        Collection<Entity> nearby = player.getWorld().getNearbyEntities(player.getLocation(), range, range, range);
        Entity closest = null;
        double closestDist = range * range;
        for (Entity entity : nearby) {
            if (entity == player || !(entity instanceof LivingEntity)) continue;
            double dist = entity.getLocation().distanceSquared(player.getLocation());
            if (dist < closestDist) {
                closestDist = dist;
                closest = entity;
            }
        }
        return closest;
    }
}
