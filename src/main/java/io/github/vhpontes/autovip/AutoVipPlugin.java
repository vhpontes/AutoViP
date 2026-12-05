package io.github.vhpontes.autovip;

import java.io.File;

import io.github.vhpontes.autovip.storage.Database;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/** Entry point: loads the configuration, opens the database and registers commands. */
public final class AutoVipPlugin extends JavaPlugin {

    private static final long TICKS_PER_MINUTE = 20L * 60L;

    private Settings settings;
    private Messages messages;
    private VipService service;
    private BukkitTask expiryTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadConfiguration();

        service = new VipService(this, openDatabase());
        service.start().whenComplete((ignored, error) -> {
            if (error != null) {
                getLogger().severe("Could not open the database: " + error.getMessage());
                getServer().getScheduler().runTask(this,
                        () -> getServer().getPluginManager().disablePlugin(this));
            }
        });

        AutoVipCommand handler = new AutoVipCommand(this);
        PluginCommand command = getCommand("autovip");
        if (command != null) {
            command.setExecutor(handler);
            command.setTabCompleter(handler);
        }
        getServer().getPluginManager().registerEvents(new JoinListener(this), this);
        scheduleExpiryCheck();
    }

    @Override
    public void onDisable() {
        if (expiryTask != null) {
            expiryTask.cancel();
        }
        if (service != null) {
            service.shutdown();
        }
    }

    /** Reloads config.yml. A change of storage takes effect after a restart. */
    void reload() {
        reloadConfig();
        loadConfiguration();
        scheduleExpiryCheck();
    }

    Settings settings() {
        return settings;
    }

    Messages messages() {
        return messages;
    }

    VipService service() {
        return service;
    }

    private void loadConfiguration() {
        settings = Settings.from(getConfig());
        messages = new Messages(getConfig());
    }

    private Database openDatabase() {
        if (settings.usesMysql()) {
            return Database.mysql(settings.mysqlHost(), settings.mysqlPort(), settings.mysqlDatabase(),
                    settings.mysqlUsername(), settings.mysqlPassword(), settings.mysqlParameters());
        }
        return Database.sqlite(new File(getDataFolder(), settings.sqliteFile()));
    }

    private void scheduleExpiryCheck() {
        if (expiryTask != null) {
            expiryTask.cancel();
        }
        long period = settings.expiryCheckMinutes() * TICKS_PER_MINUTE;
        expiryTask = getServer().getScheduler().runTaskTimer(this, () -> service.checkExpired(), 20L * 30L, period);
    }
}
