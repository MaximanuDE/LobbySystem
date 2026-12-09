package de.maximanu.lobbySystem.service;

import de.maximanu.lobbySystem.LobbySystem;
import de.maximanu.lobbySystem.config.LobbyConfig;
import de.maximanu.lobbySystem.util.Text;
import java.time.Duration;
import net.kyori.adventure.title.Title;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;

public final class LobbyPlayerService {

   private final LobbySystem plugin;

   public LobbyPlayerService(LobbySystem plugin) {
      this.plugin = plugin;
   }

   public void join(Player player) {
      LobbyConfig.Join join = this.plugin.settings().join();
      this.reset(player);
      if (join.teleportToSpawn()) {
         this.plugin.spawn().teleport(player);
      }
      if (join.title() != null) {
         this.showTitle(player, join.title());
      }
      this.plugin.visibility().handleJoin(player);
   }

   // Puts the player into the default lobby state: adventure mode, clean inventory, lobby hotbar.
   public void reset(Player player) {
      this.plugin.pvp().disable(player);

      player.setGameMode(GameMode.ADVENTURE);
      PlayerInventory inventory = player.getInventory();
      inventory.clear();
      player.setItemOnCursor(null);
      heal(player);
      player.setFireTicks(0);
      player.setFallDistance(0.0F);
      player.clearActivePotionEffects();
      player.setExp(0.0F);
      player.setLevel(0);
      player.setFlying(false);
      player.setAllowFlight(false);

      this.plugin.hotbar().give(player);
      inventory.setHeldItemSlot(this.plugin.settings().join().heldSlot());
   }

   public static void heal(Player player) {
      AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
      player.setHealth(maxHealth != null ? maxHealth.getValue() : 20.0D);
      player.setFoodLevel(20);
      player.setSaturation(20.0F);
   }

   private void showTitle(Player player, LobbyConfig.JoinTitle title) {
      player.showTitle(Title.title(
            Text.parse(title.title(), Text.player("player", player)),
            Text.parse(title.subtitle(), Text.player("player", player)),
            Title.Times.times(ticks(title.fadeIn()), ticks(title.stay()), ticks(title.fadeOut()))));
   }

   private static Duration ticks(int ticks) {
      return Duration.ofMillis(ticks * 50L);
   }
}
