package org.mcforge.vhpontes.commands;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.mcforge.vhpontes.AutoViP;
import org.mcforge.vhpontes.utils.ConfigFileUtils;
import org.mcforge.vhpontes.utils.DatabaseUtils;

public class CheckCommand extends AutoViP {

	ConfigFileUtils configYML = new ConfigFileUtils();

	public boolean check(CommandSender sender, String code) {
		if (!(sender instanceof Player)) {
			return false;
		}
		Player player = (Player) sender;

		DatabaseUtils DB = new DatabaseUtils();
		if (DB.checkConnection()) {

			PreparedStatement select = null;
			ResultSet rs = null;
			try {
				select = DB.prepare("SELECT Code, Used, Player, Date FROM Codes WHERE Code = ?");
				select.setString(1, code);
				rs = select.executeQuery();
				if (rs.next()) {
					if (rs.getBoolean("Used")) {
						player.sendMessage(ChatColor.RED + "Code "
								+ ChatColor.YELLOW + rs.getString("Code")
								+ ChatColor.RED + " used by " + ChatColor.WHITE
								+ rs.getString("Player") + " in "
								+ rs.getString("Date"));
					} else {
						player.sendMessage(ChatColor.GREEN + "Code "
								+ ChatColor.YELLOW + rs.getString("Code")
								+ ChatColor.GREEN + " not used yet.");
					}
				}
			} catch (SQLException e) {
				player.sendMessage(ChatColor.RED + "AutoViP SQLException: "
						+ e.getMessage());
			} finally {
				DatabaseUtils.close(rs);
				DatabaseUtils.close(select);
			}
		}
		return false;
	}

}
