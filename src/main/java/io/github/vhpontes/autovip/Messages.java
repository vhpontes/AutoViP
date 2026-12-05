package io.github.vhpontes.autovip;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

/** Messages from the "messages" section of config.yml, in MiniMessage format. */
public final class Messages {

    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final ConfigurationSection section;
    private final String prefix;

    public Messages(FileConfiguration config) {
        ConfigurationSection messages = config.getConfigurationSection("messages");
        this.section = messages != null ? messages : config.createSection("messages");
        this.prefix = section.getString("prefix", "");
    }

    /** Builds a message; placeholders such as {@code <days>} are filled as plain text. */
    public Component render(String key, TagResolver... placeholders) {
        String text = section.getString(key, key);
        return miniMessage.deserialize(prefix + text, TagResolver.resolver(placeholders));
    }

    public void send(CommandSender to, String key, TagResolver... placeholders) {
        to.sendMessage(render(key, placeholders));
    }

    /** A placeholder whose value is never read as MiniMessage. */
    public static TagResolver value(String name, Object value) {
        return Placeholder.unparsed(name, String.valueOf(value));
    }
}
