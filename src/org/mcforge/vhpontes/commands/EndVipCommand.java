package org.mcforge.vhpontes.commands;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.mcforge.vhpontes.utils.ConfigFileUtils;
import org.mcforge.vhpontes.utils.DatabaseUtils;

public class EndVipCommand {

	ConfigFileUtils configYML = new ConfigFileUtils();

	public boolean endvip(CommandSender sender, String vipplayer) {
		if (!(sender instanceof Player)) {
			return false;
		}
		Player player = (Player) sender;

		DatabaseUtils DB = new DatabaseUtils();
		if (DB.checkConnection()) {

			if (player.isOp()) {
				String cfg_getvip_endmessage = configYML.getCustomConfig()
						.getString("general.getViP.message");

				String cfg_Defaultgroup = configYML.getCustomConfig()
						.getString("general.Defaultgroup");

				List<String> endcommandslist = configYML.getCustomConfig()
						.getStringList("general.EndCommands");

				for (String command : endcommandslist) {
					command = command.replaceAll("<player>",
							vipplayer.toString());
					command = command.replaceAll("<group>", cfg_Defaultgroup);
					player.performCommand(command);
				}

				PreparedStatement deactivate = null;
				try {
					String currentTime = new java.text.SimpleDateFormat(
							"yyyy-MM-dd HH:mm:ss").format(new Date());
					deactivate = DB.prepare("UPDATE Vips SET Ativo = 0, Desativacao = ? WHERE Player = ?");
					deactivate.setString(1, currentTime);
					deactivate.setString(2, vipplayer);
					deactivate.executeUpdate();
				} catch (SQLException e) {
					player.sendMessage(ChatColor.RED + "AutoViP SQLException: "
							+ e.getMessage());
				} finally {
					DatabaseUtils.close(deactivate);
				}
				player.performCommand("mail send "
						+ vipplayer.toString()
						+ " Seu periodo de com conta ViP encerrou. Renove em nosso site http://mcforge.org");

				player.sendMessage(ChatColor.GREEN + cfg_getvip_endmessage);
			}
		}
		return false;
	}
}