package io.github.vhpontes.autovip;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/** Reminds players whose VIP is about to end. */
final class JoinListener implements Listener {

    private final AutoVipPlugin plugin;

    JoinListener(AutoVipPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.service().remindOnJoin(event.getPlayer());
    }
}
