package de.maximanu.lobbySystem.menu;

import de.maximanu.lobbySystem.LobbySystem;
import de.maximanu.lobbySystem.config.LobbyConfig;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

public final class ServerSelectorMenu extends Menu {

   private final LobbyConfig.ServerSelector config;

   public ServerSelectorMenu(LobbySystem plugin) {
      this(plugin, plugin.settings().serverSelector());
   }

   private ServerSelectorMenu(LobbySystem plugin, LobbyConfig.ServerSelector config) {
      super(plugin, config.title(), config.rows(), config.filler());
      this.config = config;
   }

   @Override
   protected void render() {
      for (LobbyConfig.GameServer entry : this.config.servers()) {
         int online = this.plugin.proxy().online(entry.countServers());
         this.set(entry.slot(), entry.item().build(Placeholder.unparsed("online", Integer.toString(online))), (player) -> this.join(player, entry));
      }
   }

   private void join(Player player, LobbyConfig.GameServer entry) {
      player.closeInventory();
      this.plugin.settings().sounds().menuClick().play(player);
      this.plugin.messages().send(player, "connecting", Placeholder.unparsed("server", entry.displayName()));
      this.plugin.proxy().connect(player, entry.server());
   }
}
