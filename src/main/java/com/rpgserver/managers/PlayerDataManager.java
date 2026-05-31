package com.rpgserver.managers;

import com.rpgserver.RPGPlugin;
import com.rpgserver.models.PlayerClass;
import com.rpgserver.models.RPGPlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class PlayerDataManager {
    private final RPGPlugin plugin;
    private final Map<UUID, RPGPlayer> playerData;
    private final File dataFolder;

    public PlayerDataManager(RPGPlugin plugin) {
        this.plugin = plugin;
        this.playerData = new HashMap<>();
        this.dataFolder = new File(plugin.getDataFolder(), "players");
        if (!dataFolder.exists()) dataFolder.mkdirs();
    }

    public RPGPlayer loadPlayer(Player player) {
        UUID uuid = player.getUniqueId();
        File playerFile = new File(dataFolder, uuid + ".yml");

        RPGPlayer rpgPlayer;
        if (playerFile.exists()) {
            FileConfiguration config = YamlConfiguration.loadConfiguration(playerFile);
            rpgPlayer = new RPGPlayer(uuid, player.getName());
            rpgPlayer.setPlayerClass(PlayerClass.valueOf(config.getString("class", "NONE")));
            rpgPlayer.setLevel(config.getInt("level", 1));
            rpgPlayer.setExperience(config.getLong("experience", 0));
            rpgPlayer.setHp(config.getInt("hp", rpgPlayer.getMaxHp()));
            rpgPlayer.setMana(config.getInt("mana", rpgPlayer.getMaxMana()));
            rpgPlayer.setStatPoints(config.getInt("statPoints", 0));
            rpgPlayer.setSkillPoints(config.getInt("skillPoints", 0));

            // 스킬 레벨 로드
            if (config.isConfigurationSection("skillLevels")) {
                for (String key : config.getConfigurationSection("skillLevels").getKeys(false)) {
                    rpgPlayer.setSkillLevel(key, config.getInt("skillLevels." + key, 0));
                }
            }

            List<String> completed = config.getStringList("completedQuests");
            rpgPlayer.getCompletedQuests().addAll(completed);
        } else {
            rpgPlayer = new RPGPlayer(uuid, player.getName());
        }

        playerData.put(uuid, rpgPlayer);
        return rpgPlayer;
    }

    public void savePlayer(UUID uuid) {
        RPGPlayer rpgPlayer = playerData.get(uuid);
        if (rpgPlayer == null) return;

        File playerFile = new File(dataFolder, uuid + ".yml");
        FileConfiguration config = new YamlConfiguration();

        config.set("name", rpgPlayer.getName());
        config.set("class", rpgPlayer.getPlayerClass().name());
        config.set("level", rpgPlayer.getLevel());
        config.set("experience", rpgPlayer.getExperience());
        config.set("hp", rpgPlayer.getHp());
        config.set("mana", rpgPlayer.getMana());
        config.set("statPoints", rpgPlayer.getStatPoints());
        config.set("skillPoints", rpgPlayer.getSkillPoints());
        config.set("completedQuests", new ArrayList<>(rpgPlayer.getCompletedQuests()));

        // 스킬 레벨 저장
        for (Map.Entry<String, Integer> entry : rpgPlayer.getSkillLevels().entrySet()) {
            config.set("skillLevels." + entry.getKey(), entry.getValue());
        }

        try {
            config.save(playerFile);
        } catch (IOException e) {
            plugin.getLogger().severe("플레이어 데이터 저장 실패: " + uuid);
        }
    }

    public void saveAll() {
        playerData.keySet().forEach(this::savePlayer);
    }

    public RPGPlayer getPlayer(UUID uuid) { return playerData.get(uuid); }
    public RPGPlayer getPlayer(Player player) { return playerData.get(player.getUniqueId()); }

    public void unloadPlayer(UUID uuid) {
        savePlayer(uuid);
        playerData.remove(uuid);
    }

    public Collection<RPGPlayer> getAllPlayers() { return playerData.values(); }
}
