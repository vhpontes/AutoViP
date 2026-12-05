package org.mcforge.vhpontes.commands;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.mcforge.vhpontes.AutoViP;
import org.mcforge.vhpontes.utils.ConfigFileUtils;
import org.mcforge.vhpontes.utils.DatabaseUtils;

public class UseCommand extends AutoViP {

	ConfigFileUtils configYML = new ConfigFileUtils();

	public boolean use(CommandSender sender, String code) {
		if (!(sender instanceof Player)) {
			return false;
		}
		Player player = (Player) sender;

		DatabaseUtils DB = new DatabaseUtils();
		if (!DB.checkConnection()) {
			player.sendMessage(ChatColor.RED + "AutoViP No connection!");
			return false;
		}

		PreparedStatement select = null;
		PreparedStatement claim = null;
		PreparedStatement activate = null;
		ResultSet rs = null;
		try {
			// The code typed by the player is only ever sent as a parameter.
			select = DB.prepare("SELECT Code, Used, Player, Date FROM Codes WHERE Code = ?");
			select.setString(1, code);
			rs = select.executeQuery();
			if (!rs.next()) {
				return false;
			}
			if (rs.getBoolean("Used")) {
				player.sendMessage(ChatColor.RED + "Code " + ChatColor.YELLOW
						+ rs.getString("Code") + ChatColor.RED + " used by "
						+ ChatColor.WHITE + rs.getString("Player") + " in "
						+ rs.getString("Date"));
				return false;
			}

			String currentTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
					.format(new Date());

			// Claim the code before giving anything, in a single UPDATE, so
			// the same code cannot be redeemed twice.
			claim = DB.prepare("UPDATE Codes SET Used = 1, Player = ?, Date = ? WHERE Code = ? AND Used = 0");
			claim.setString(1, player.getName());
			claim.setString(2, currentTime);
			claim.setString(3, code);
			if (claim.executeUpdate() != 1) {
				player.sendMessage(ChatColor.RED + "Code " + ChatColor.YELLOW
						+ code + ChatColor.RED + " was already used.");
				return false;
			}

			activate = DB.prepare("UPDATE Vips SET Ativo = 1, Player = ?, Ativacao = ? WHERE Code_used = ?");
			activate.setString(1, player.getName());
			activate.setString(2, currentTime);
			activate.setString(3, code);
			activate.executeUpdate();

			FileConfiguration config = configYML.getCustomConfig();
			String vipGroup = config.getString("general.ViPgroup", "Vip");

			for (String item : config.getStringList("general.Items")) {
				runAsConsole("give " + player.getName() + " " + item);
			}
			for (String command : config.getStringList("general.Commands")) {
				runAsConsole(command.replace("<player>", player.getName())
						.replace("<group>", vipGroup));
			}

			int money = config.getInt("general.getViP.money");
			if (money > 0) {
				runAsConsole("eco give " + player.getName() + " " + money);
			}
			int xp = config.getInt("general.getViP.xp");
			if (xp > 0) {
				runAsConsole("exp give " + player.getName() + " " + xp);
			}

			player.sendMessage(ChatColor.GREEN
					+ config.getString("general.getViP.message",
							"The player has come to ViP Group"));
		} catch (SQLException e) {
			player.sendMessage(ChatColor.RED + "AutoViP SQLException: "
					+ e.getMessage());
		} finally {
			DatabaseUtils.close(rs);
			DatabaseUtils.close(select);
			DatabaseUtils.close(claim);
			DatabaseUtils.close(activate);
		}
		return false;
	}

	/**
	 * Runs a command from the configuration as the server console. The
	 * player is never made an operator (OP).
	 */
	private void runAsConsole(String command) {
		Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
	}
}
