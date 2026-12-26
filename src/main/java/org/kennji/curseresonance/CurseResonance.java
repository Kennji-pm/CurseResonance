package org.kennji.curseresonance;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.kennji.curseresonance.command.CurseResonanceCommand;
import org.kennji.curseresonance.config.ConfigManager;
import org.kennji.curseresonance.config.GuiConfig;
import org.kennji.curseresonance.config.MessageManager;
import org.kennji.curseresonance.engine.ChainEngine;
import org.kennji.curseresonance.engine.ComboTracker;
import org.kennji.curseresonance.engine.ResonanceEngine;
import org.kennji.curseresonance.engine.ResonanceRegistry;
import org.kennji.curseresonance.integration.PlaceholderHook;
import org.kennji.curseresonance.integration.WorldGuardHook;
import org.kennji.curseresonance.listener.*;
import org.kennji.curseresonance.service.*;
import org.kennji.curseresonance.ui.ResonanceGui;

public final class CurseResonance extends JavaPlugin {

    private ConfigManager configManager;
    private MessageManager messageManager;
    private GuiConfig guiConfig;
    private ResonanceRegistry resonanceRegistry;
    private ComboTracker comboTracker;
    private ChainEngine chainEngine;
    private ResonanceEngine resonanceEngine;
    private CounterItemService counterItemService;
    private DisplayService displayService;
    private EffectVisualService effectVisualService;
    private PvPService pvpService;
    private StatsService statsService;
    private UpdateCheckerService updateCheckerService;
    private WorldGuardHook worldGuardHook;
    private ResonanceGui resonanceGui;
    private EffectListener effectListener;

    @Override
    public void onLoad() {
        WorldGuardHook.registerFlagsOnLoad(this);
    }

    @Override
    public void onEnable() {
        configManager = new ConfigManager(this);
        configManager.load();

        messageManager = new MessageManager(this);
        messageManager.load();

        guiConfig = new GuiConfig(this);
        guiConfig.load();

        statsService = new StatsService(this);
        statsService.load();

        counterItemService = new CounterItemService(this);
        pvpService = new PvPService(this);
        displayService = new DisplayService(this);
        effectVisualService = new EffectVisualService(this);

        resonanceRegistry = new ResonanceRegistry();
        resonanceRegistry.registerDefaults(this);

        comboTracker = new ComboTracker(configManager);
        chainEngine = new ChainEngine(this);
        chainEngine.load();

        resonanceEngine = new ResonanceEngine(this, resonanceRegistry, comboTracker, chainEngine);

        worldGuardHook = new WorldGuardHook(this);
        worldGuardHook.init();

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PlaceholderHook(this).register();
            getLogger().info("PlaceholderAPI hook enabled.");
        }

        resonanceGui = new ResonanceGui(this);
        effectListener = new EffectListener(this);

        var pm = getServer().getPluginManager();
        pm.registerEvents(effectListener, this);
        pm.registerEvents(new EquipmentListener(this), this);
        pm.registerEvents(new CombatListener(this), this);
        pm.registerEvents(new CounterItemListener(this), this);
        pm.registerEvents(new GuiListener(resonanceGui), this);
        pm.registerEvents(new SessionListener(this, effectListener), this);

        PluginCommand mainCommand = getCommand("curseresonance");
        if (mainCommand != null) {
            CurseResonanceCommand executor = new CurseResonanceCommand(this);
            mainCommand.setExecutor(executor);
            mainCommand.setTabCompleter(executor);
        }

        resonanceEngine.start();
        displayService.start();

        updateCheckerService = new UpdateCheckerService(this);
        updateCheckerService.checkOnceOnStartup();

        getLogger().info("CurseResonance v" + getPluginMeta().getVersion()
                + " enabled with " + resonanceRegistry.size() + " resonances.");
    }

    @Override
    public void onDisable() {
        if (effectListener != null) {
            effectListener.cleanup();
        }
        if (resonanceEngine != null) {
            resonanceEngine.stop();
        }
        if (displayService != null) {
            displayService.stop();
        }
        if (statsService != null) {
            statsService.save();
        }
    }

    public void reloadAll() {
        configManager.reload();
        messageManager.reload();
        guiConfig.reload();
        displayService.start();
        resonanceEngine.reload();
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public MessageManager getMessageManager() {
        return messageManager;
    }

    public GuiConfig getGuiConfig() {
        return guiConfig;
    }

    public ResonanceRegistry getResonanceRegistry() {
        return resonanceRegistry;
    }

    public ResonanceEngine getResonanceEngine() {
        return resonanceEngine;
    }

    public CounterItemService getCounterItemService() {
        return counterItemService;
    }

    public DisplayService getDisplayService() {
        return displayService;
    }

    public EffectVisualService getEffectVisualService() {
        return effectVisualService;
    }

    public PvPService getPvPService() {
        return pvpService;
    }

    public StatsService getStatsService() {
        return statsService;
    }

    public UpdateCheckerService getUpdateCheckerService() {
        return updateCheckerService;
    }

    public WorldGuardHook getWorldGuardHook() {
        return worldGuardHook;
    }

    public ResonanceGui getResonanceGui() {
        return resonanceGui;
    }
}
