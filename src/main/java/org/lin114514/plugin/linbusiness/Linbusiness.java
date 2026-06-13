package org.lin114514.plugin.linbusiness;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class Linbusiness extends JavaPlugin {

    private DataManager dataManager;
    private KeyCardManager keyCardManager;
    private TeleportManager teleportManager;
    private CommandManager commandManager;
    private Economy economy;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!setupEconomy()) {
            getLogger().severe("未找到 Vault 经济插件！插件已禁用。");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        dataManager = new DataManager(this);
        keyCardManager = new KeyCardManager(this);
        teleportManager = new TeleportManager(this, dataManager, keyCardManager);
        commandManager = new CommandManager(this, dataManager, keyCardManager);

        getLogger().info("LinBusiness 插件已启用!");
    }

    @Override
    public void onDisable() {
        if (dataManager != null) {
            dataManager.saveData();
        }
        getLogger().info("LinBusiness 插件已禁用!");
    }

    private boolean setupEconomy() {
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        economy = rsp.getProvider();
        return economy != null;
    }

    public DataManager getDataManager() {
        return dataManager;
    }

    public KeyCardManager getKeyCardManager() {
        return keyCardManager;
    }

    public Economy getEconomy() {
        return economy;
    }
}
