package de.maximanu.lobbySystem.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;

public final class Text {

   private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

   private Text() {
   }

   public static Component parse(String input, TagResolver... resolvers) {
      return MINI_MESSAGE.deserialize(input, resolvers);
   }

   // Item names and lore are italic by default in vanilla; lobby items shouldn't be.
   public static Component item(String input, TagResolver... resolvers) {
      return parse(input, resolvers).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
   }

   public static TagResolver player(String name, Player player) {
      return Placeholder.unparsed(name, player.getName());
   }

   // Inserts the player's head as a chat icon (rendered by 1.21.9+ clients).
   public static TagResolver head(String name, Player player) {
      return TagResolver.resolver(name, Tag.selfClosingInserting(parse("<head:" + player.getUniqueId() + ">")));
   }
}
