package de.maximanu.lobbySystem.menu;

import de.maximanu.lobbySystem.LobbySystem;
import de.maximanu.lobbySystem.config.ItemSpec;
import de.maximanu.lobbySystem.config.LobbyConfig;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;

public final class LobbySelectorMenu extends Menu {

   private final LobbyConfig.LobbySelector config;

   public LobbySelectorMenu(LobbySystem plugin) {
      this(plugin, plugin.settings().lobbySelector());
   }

   private LobbySelectorMenu(LobbySystem plugin, LobbyConfig.LobbySelector config) {
      super(plugin, config.title(), config.rows(), config.filler());
      this.config = config;
   }

   @Override
   protected void render() {
      String current = this.plugin.proxy().currentServer();
      this.config.servers().forEach((server, slot) -> {
         boolean isCurrent = server.equalsIgnoreCase(current);
         ItemSpec item = isCurrent ? this.config.currentItem() : this.config.otherItem();
         TagResolver resolvers = TagResolver.resolver(
               Placeholder.unparsed("server", server),
               Placeholder.unparsed("online", Integer.toString(this.plugin.proxy().online(server))));
         this.set(slot, item.build(resolvers), (player) -> this.select(player, server, isCurrent));
      });
   }

   private void select(Player player, String server, boolean isCurrent) {
      if (isCurrent) {
         this.plugin.messages().send(player, "already-connected", Placeholder.unparsed("server", server));
         this.plugin.settings().sounds().error().play(player);
         return;
      }

      player.closeInventory();
      this.plugin.settings().sounds().menuClick().play(player);
      this.plugin.messages().send(player, "connecting", Placeholder.unparsed("server", server));
      this.plugin.proxy().connect(player, server);
   }
}
