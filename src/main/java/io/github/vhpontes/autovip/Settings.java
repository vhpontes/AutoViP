package io.github.vhpontes.autovip;

import java.util.List;

import org.bukkit.configuration.file.FileConfiguration;

/** Values read from config.yml. */
public record Settings(
        String storageType,
        String sqliteFile,
        String mysqlHost,
        int mysqlPort,
        String mysqlDatabase,
        String mysqlUsername,
        String mysqlPassword,
        String mysqlParameters,
        int expiryCheckMinutes,
        int warnDays,
        String dateFormat,
        int redeemXp,
        List<String> redeemItems,
        List<String> redeemCommands,
        List<String> expireCommands) {

    public static Settings from(FileConfiguration config) {
        return new Settings(
                config.getString("storage.type", "sqlite"),
                config.getString("storage.sqlite-file", "autovip.db"),
                config.getString("storage.mysql.host", "localhost"),
                config.getInt("storage.mysql.port", 3306),
                config.getString("storage.mysql.database", "minecraft"),
                config.getString("storage.mysql.username", ""),
                config.getString("storage.mysql.password", ""),
                config.getString("storage.mysql.parameters", ""),
                Math.max(1, config.getInt("expiry-check-minutes", 5)),
                Math.max(0, config.getInt("warn-days", 5)),
                config.getString("date-format", "dd/MM/yyyy"),
                Math.max(0, config.getInt("rewards.on-redeem.xp", 0)),
                config.getStringList("rewards.on-redeem.items"),
                config.getStringList("rewards.on-redeem.commands"),
                config.getStringList("rewards.on-expire.commands"));
    }

    public boolean usesMysql() {
        return "mysql".equalsIgnoreCase(storageType);
    }
}
