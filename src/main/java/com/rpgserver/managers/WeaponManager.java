package com.rpgserver.managers;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.PlayerClass;
import com.rpgserver.models.RPGPlayer;
import com.rpgserver.models.RPGWeapon;
import com.rpgserver.models.WeaponRarity;
import com.rpgserver.utils.MessageUtil;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public class WeaponManager {
    private final RPGPlugin plugin;
    private final Map<String, RPGWeapon> weapons = new LinkedHashMap<>();
    private final NamespacedKey WEAPON_KEY;

    public WeaponManager(RPGPlugin plugin) {
        this.plugin     = plugin;
        this.WEAPON_KEY = new NamespacedKey(plugin, "rpg_weapon_id");
        registerWeapons();
    }

    // ─── 무기 등록 ─────────────────────────────────────────────

    private void registerWeapons() {
        // ── 전사 (WARRIOR) ──────────────────────────────────────
        reg("warrior_1", "녹슨 검",        WeaponRarity.NORMAL,    Material.WOODEN_SWORD,    PlayerClass.WARRIOR,  1,  5,  0,   0,   0, null);
        reg("warrior_2", "강철검",          WeaponRarity.UNCOMMON,  Material.IRON_SWORD,      PlayerClass.WARRIOR,  5, 12,  3,   0,   0, null);
        reg("warrior_3", "기사의 검",       WeaponRarity.RARE,      Material.IRON_SWORD,      PlayerClass.WARRIOR, 10, 22,  8,   0,   0, null);
        reg("warrior_4", "용사의 검",       WeaponRarity.EPIC,      Material.DIAMOND_SWORD,   PlayerClass.WARRIOR, 15, 38, 15,  50,   0, "장착 시 강렬한 빛을 발한다");
        reg("warrior_5", "전설의 대검",     WeaponRarity.LEGENDARY, Material.NETHERITE_SWORD, PlayerClass.WARRIOR, 20, 60, 25, 100,   0, "전설 속 영웅이 사용했던 검");

        // ── 마법사 (MAGE) ────────────────────────────────────────
        reg("mage_1",    "견습생의 지팡이", WeaponRarity.NORMAL,    Material.BLAZE_ROD,       PlayerClass.MAGE,     1,  3,  0,   0,  15, null);
        reg("mage_2",    "마법사의 지팡이", WeaponRarity.UNCOMMON,  Material.BLAZE_ROD,       PlayerClass.MAGE,     5,  8,  0,   0,  30, null);
        reg("mage_3",    "고대 지팡이",    WeaponRarity.RARE,      Material.END_ROD,          PlayerClass.MAGE,    10, 15,  0,   0,  50, null);
        reg("mage_4",    "현자의 지팡이",  WeaponRarity.EPIC,      Material.END_ROD,          PlayerClass.MAGE,    15, 25,  0,   0,  80, "마나가 불꽃처럼 타오른다");
        reg("mage_5",    "창조의 지팡이",  WeaponRarity.LEGENDARY, Material.BLAZE_ROD,        PlayerClass.MAGE,    20, 40,  0,   0, 120, "우주의 근원 에너지가 깃들었다");

        // ── 궁수 (ARCHER) ────────────────────────────────────────
        reg("archer_1",  "낡은 활",        WeaponRarity.NORMAL,    Material.BOW,             PlayerClass.ARCHER,   1,  5,  0,   0,   0, null);
        reg("archer_2",  "사냥꾼의 활",    WeaponRarity.UNCOMMON,  Material.BOW,             PlayerClass.ARCHER,   5, 12,  0,  20,   0, null);
        reg("archer_3",  "엘프의 활",      WeaponRarity.RARE,      Material.BOW,             PlayerClass.ARCHER,  10, 22,  0,  40,   0, null);
        reg("archer_4",  "용사의 석궁",    WeaponRarity.EPIC,      Material.CROSSBOW,        PlayerClass.ARCHER,  15, 38,  0,  70,   0, "화살이 바람을 가른다");
        reg("archer_5",  "신궁의 활",      WeaponRarity.LEGENDARY, Material.CROSSBOW,        PlayerClass.ARCHER,  20, 60,  0, 110,   0, "과녁을 벗어난 적이 없다");

        // ── 힐러 (HEALER) ────────────────────────────────────────
        reg("healer_1",  "치유 지팡이",    WeaponRarity.NORMAL,    Material.WOODEN_HOE,      PlayerClass.HEALER,   1,  2,  0,  20,  10, null);
        reg("healer_2",  "성직자 지팡이",  WeaponRarity.UNCOMMON,  Material.GOLDEN_HOE,      PlayerClass.HEALER,   5,  5,  0,  40,  20, null);
        reg("healer_3",  "축성 지팡이",    WeaponRarity.RARE,      Material.GOLDEN_HOE,      PlayerClass.HEALER,  10, 10,  0,  70,  35, null);
        reg("healer_4",  "대사제 지팡이",  WeaponRarity.EPIC,      Material.DIAMOND_HOE,     PlayerClass.HEALER,  15, 18,  0, 100,  60, "치유의 빛이 흘러나온다");
        reg("healer_5",  "신성한 지팡이",  WeaponRarity.LEGENDARY, Material.NETHERITE_HOE,   PlayerClass.HEALER,  20, 28,  0, 150, 100, "신의 가호가 깃들었다");
    }

    private void reg(String id, String name, WeaponRarity rarity, Material mat,
                     PlayerClass cls, int reqLv, int atk, int def, int hp, int mana, String fx) {
        weapons.put(id, new RPGWeapon(id, name, rarity, mat, cls, reqLv, atk, def, hp, mana, fx));
    }

    // ─── 아이템 생성 ───────────────────────────────────────────

    public ItemStack createWeaponItem(RPGWeapon weapon) {
        ItemStack item = new ItemStack(weapon.getMaterial());
        ItemMeta meta  = item.getItemMeta();
        if (meta == null) return item;

        String color = weapon.getRarity().getColor();
        meta.setDisplayName(color + weapon.getName());

        List<String> lore = new ArrayList<>();
        lore.add(weapon.getRarity().getLoreColor() + "[ " + weapon.getRarity().getDisplayName() + " §r" + weapon.getRarity().getLoreColor() + " ]");
        lore.add("");
        if (weapon.getAttackBonus()  > 0) lore.add("§c⚔ 공격력 §f+" + weapon.getAttackBonus());
        if (weapon.getDefenseBonus() > 0) lore.add("§e🛡 방어력 §f+" + weapon.getDefenseBonus());
        if (weapon.getHpBonus()      > 0) lore.add("§a❤ 최대HP §f+" + weapon.getHpBonus());
        if (weapon.getManaBonus()    > 0) lore.add("§b✦ 최대마나 §f+" + weapon.getManaBonus());
        if (weapon.getSpecialEffect() != null) {
            lore.add("");
            lore.add("§d✦ " + weapon.getSpecialEffect());
        }
        lore.add("");
        lore.add("§7필요 레벨: §e" + weapon.getRequiredLevel());
        if (weapon.getRequiredClass() != null)
            lore.add("§7전용 직업: §e" + weapon.getRequiredClass().getDisplayName());
        lore.add("");
        lore.add("§8[RPG 무기]");

        meta.setLore(lore);

        // Epic/Legendary에 마법 광채 효과
        if (weapon.getRarity() == WeaponRarity.EPIC || weapon.getRarity() == WeaponRarity.LEGENDARY) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

        // CustomModelData 설정 (리소스팩 3D 모델 연결)
        int cmd = getCustomModelData(weapon.getId());
        if (cmd > 0) meta.setCustomModelData(cmd);

        // 무기 식별자 저장 (PersistentDataContainer)
        meta.getPersistentDataContainer().set(WEAPON_KEY, PersistentDataType.STRING, weapon.getId());
        item.setItemMeta(meta);
        return item;
    }

    // 무기 ID → CustomModelData 값
    public static int getCustomModelData(String id) {
        return switch (id) {
            case "warrior_1" -> 10001; case "warrior_2" -> 10002;
            case "warrior_3" -> 10003; case "warrior_4" -> 10004; case "warrior_5" -> 10005;
            case "mage_1"    -> 10011; case "mage_2"    -> 10012;
            case "mage_3"    -> 10013; case "mage_4"    -> 10014; case "mage_5"    -> 10015;
            case "archer_1"  -> 10021; case "archer_2"  -> 10022;
            case "archer_3"  -> 10023; case "archer_4"  -> 10024; case "archer_5"  -> 10025;
            case "healer_1"  -> 10031; case "healer_2"  -> 10032;
            case "healer_3"  -> 10033; case "healer_4"  -> 10034; case "healer_5"  -> 10035;
            default -> 0;
        };
    }

    // ─── 무기 장착 스탯 적용 ───────────────────────────────────

    public void applyWeaponStats(Player player, RPGPlayer rp, ItemStack item) {
        // 기존 무기 보너스 제거
        rp.setMaxHp  (rp.getMaxHp()   - rp.getWeaponHpBonus());
        rp.setMaxMana(rp.getMaxMana() - rp.getWeaponManaBonus());
        if (rp.getHp()   > rp.getMaxHp())   rp.setHp(rp.getMaxHp());
        if (rp.getMana() > rp.getMaxMana()) rp.setMana(rp.getMaxMana());

        RPGWeapon weapon = getWeaponFromItem(item);
        if (weapon == null) {
            rp.setWeaponAttackBonus(0);
            rp.setWeaponDefenseBonus(0);
            rp.setWeaponHpBonus(0);
            rp.setWeaponManaBonus(0);
            return;
        }

        // 직업 확인
        if (weapon.getRequiredClass() != null && weapon.getRequiredClass() != rp.getPlayerClass()) {
            MessageUtil.sendError(player, "§c" + weapon.getRequiredClass().getDisplayName() + " 전용 무기입니다.");
            rp.setWeaponAttackBonus(0); rp.setWeaponDefenseBonus(0);
            rp.setWeaponHpBonus(0);     rp.setWeaponManaBonus(0);
            return;
        }

        // 레벨 확인
        if (rp.getLevel() < weapon.getRequiredLevel()) {
            MessageUtil.sendError(player, "레벨 " + weapon.getRequiredLevel() + " 이상 필요합니다.");
            rp.setWeaponAttackBonus(0); rp.setWeaponDefenseBonus(0);
            rp.setWeaponHpBonus(0);     rp.setWeaponManaBonus(0);
            return;
        }

        // 새 보너스 적용
        rp.setWeaponAttackBonus (weapon.getAttackBonus());
        rp.setWeaponDefenseBonus(weapon.getDefenseBonus());
        rp.setWeaponHpBonus     (weapon.getHpBonus());
        rp.setWeaponManaBonus   (weapon.getManaBonus());
        rp.setMaxHp  (rp.getMaxHp()   + weapon.getHpBonus());
        rp.setMaxMana(rp.getMaxMana() + weapon.getManaBonus());
    }

    // ─── 구매 ──────────────────────────────────────────────────

    public boolean buyWeapon(Player player, RPGPlayer rp, String weaponId) {
        RPGWeapon weapon = weapons.get(weaponId);
        if (weapon == null) return false;

        if (rp.getPlayerClass() != weapon.getRequiredClass()) {
            MessageUtil.sendError(player, weapon.getRequiredClass().getDisplayName() + " 전용 무기입니다.");
            return false;
        }
        if (rp.getLevel() < weapon.getRequiredLevel()) {
            MessageUtil.sendError(player, "레벨 " + weapon.getRequiredLevel() + " 이상 필요합니다.");
            return false;
        }

        int price = weapon.getRarity().getPrice();
        if (player.getLevel() < price) {
            MessageUtil.sendError(player, "경험치 레벨 부족 (필요: §b" + price + " 레벨§c, 보유: §b" + player.getLevel() + " 레벨§c)");
            return false;
        }

        player.setLevel(player.getLevel() - price);
        player.getInventory().addItem(createWeaponItem(weapon));
        player.sendTitle("§6§l무기 구매!", weapon.getRarity().getColor() + weapon.getName(), 5, 50, 10);
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.5f);
        MessageUtil.sendSuccess(player, "§f[" + weapon.getRarity().getColor() + weapon.getName() + "§f] 구매 완료! (§b-" + price + " 레벨§a)");
        return true;
    }

    // ─── 유틸 ──────────────────────────────────────────────────

    public RPGWeapon getWeaponFromItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String id = item.getItemMeta().getPersistentDataContainer()
            .get(WEAPON_KEY, PersistentDataType.STRING);
        return id != null ? weapons.get(id) : null;
    }

    public List<RPGWeapon> getWeaponsForClass(PlayerClass cls) {
        List<RPGWeapon> list = new ArrayList<>();
        for (RPGWeapon w : weapons.values())
            if (w.getRequiredClass() == cls) list.add(w);
        return list;
    }

    public Map<String, RPGWeapon> getAllWeapons() { return Collections.unmodifiableMap(weapons); }
}
