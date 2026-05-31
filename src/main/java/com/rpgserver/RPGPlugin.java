package com.rpgserver;

import com.rpgserver.commands.*;
import com.rpgserver.listeners.*;
import com.rpgserver.managers.*;
import com.rpgserver.ui.HudManager;
import com.rpgserver.ui.MenuManager;
import org.bukkit.plugin.java.JavaPlugin;
import com.rpgserver.commands.ShopCommand;

public class RPGPlugin extends JavaPlugin {

    private PlayerDataManager playerDataManager;
    private SkillManager skillManager;
    private QuestManager questManager;
    private PartyManager partyManager;
    private WeaponManager weaponManager;
    private MenuManager menuManager;
    private HudManager hudManager;

    @Override
    public void onEnable() {
        getLogger().info("RPG 서버 플러그인 활성화 중...");
        saveDefaultConfig();

        // 매니저 초기화
        playerDataManager = new PlayerDataManager(this);
        skillManager      = new SkillManager(this);
        questManager      = new QuestManager(this);
        partyManager      = new PartyManager(this);
        weaponManager     = new WeaponManager(this);
        menuManager       = new MenuManager(this);
        hudManager        = new HudManager(this);

        // 이벤트 리스너 등록
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new CombatListener(this), this);
        getServer().getPluginManager().registerEvents(new SkillListener(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new DamageListener(this), this);

        // 커맨드 등록
        getCommand("class").setExecutor(new ClassCommand(this));
        getCommand("stat").setExecutor(new StatCommand(this));
        getCommand("quest").setExecutor(new QuestCommand(this));
        getCommand("party").setExecutor(new PartyCommand(this));
        getCommand("skill").setExecutor(new SkillCommand(this));
        getCommand("menu").setExecutor(new MenuCommand(this));
        getCommand("shop").setExecutor(new ShopCommand(this));

        // HUD 시작 (1초마다 갱신)
        hudManager.start();

        // 자동 저장 (5분마다)
        getServer().getScheduler().runTaskTimer(this, () -> {
            playerDataManager.saveAll();
            getLogger().info("플레이어 데이터 자동 저장 완료.");
        }, 6000L, 6000L);

        getLogger().info("RPG 서버 플러그인이 활성화되었습니다!");
    }

    @Override
    public void onDisable() {
        if (playerDataManager != null) playerDataManager.saveAll();
        getLogger().info("RPG 서버 플러그인이 비활성화되었습니다.");
    }

    public PlayerDataManager getPlayerDataManager() { return playerDataManager; }
    public SkillManager getSkillManager()           { return skillManager; }
    public QuestManager getQuestManager()           { return questManager; }
    public PartyManager getPartyManager()           { return partyManager; }
    public WeaponManager getWeaponManager()          { return weaponManager; }
    public MenuManager getMenuManager()             { return menuManager; }
    public HudManager getHudManager()               { return hudManager; }
}
