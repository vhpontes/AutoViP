package org.mcforge.vhpontes.utils;

import java.sql.PreparedStatement;
import java.sql.SQLException;

import lib.PatPeter.SQLibrary.MySQL;

import org.bukkit.configuration.file.FileConfiguration;
import org.mcforge.vhpontes.AutoViP;

/**
 * MySQL connection used by the AutoViP commands.
 *
 * Every query that receives player input must go through
 * {@link #prepare(String)} with "?" placeholders, never through string
 * concatenation.
 */
public class DatabaseUtils {

	public MySQL mySQL;

	public DatabaseUtils() {
		FileConfiguration config = new ConfigFileUtils().getCustomConfig();
		mySQL = new MySQL(AutoViP.logger, "[AutoViP] ",
				config.getString("general.mysql.host", "localhost"),
				config.getString("general.mysql.port", "3306"),
				config.getString("general.mysql.database", ""),
				config.getString("general.mysql.username", ""),
				config.getString("general.mysql.password", ""));
	}

	/**
	 * Opens the connection if needed.
	 *
	 * @return true when the database can be used.
	 */
	public boolean checkConnection() {
		if (!mySQL.checkConnection()) {
			try {
				mySQL.open();
			} catch (SQLException e) {
				AutoViP.logger.warning(AutoViP.AUTO_VIP_TAG1
						+ "MySQL connection failed: " + e.getMessage());
				return false;
			}
		}
		return mySQL.checkConnection();
	}

	/**
	 * Creates a parameterized statement on the open connection.
	 */
	public PreparedStatement prepare(String sql) throws SQLException {
		return mySQL.prepare(sql);
	}

	/**
	 * Closes a statement or result set, ignoring errors on close.
	 */
	public static void close(AutoCloseable resource) {
		if (resource == null) {
			return;
		}
		try {
			resource.close();
		} catch (Exception ignored) {
			// nothing else to do here
		}
	}
}
