package de.maximanu.lobbySystem.listener;

import de.maximanu.lobbySystem.LobbySystem;
import de.maximanu.lobbySystem.service.PvpService;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;

public final class CombatListener implements Listener {

   private final LobbySystem plugin;

   public CombatListener(LobbySystem plugin) {
      this.plugin = plugin;
   }

   // Also receives EntityDamageByEntityEvent, which shares this event's handler list.
   @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
   public void onDamage(EntityDamageEvent event) {
      Player attacker = attacker(event);
      if (!(event.getEntity() instanceof Player victim)) {
         // NPCs, armor stands, item frames, ... can only be hit in build mode.
         if (attacker != null && !this.plugin.build().isBuilding(attacker)) {
            event.setCancelled(true);
         }
         return;
      }

      PvpService pvp = this.plugin.pvp();
      if (!pvp.isActive(victim)) {
         event.setCancelled(true);
         return;
      }

      if (attacker == null) {
         if (event.getCause() != EntityDamageEvent.DamageCause.FALL || !this.plugin.settings().pvp().fallDamage()) {
            event.setCancelled(true);
            return;
         }
      } else if (attacker.equals(victim) || !pvp.isActive(attacker)) {
         event.setCancelled(true);
         return;
      } else {
         pvp.recordHit(victim, attacker);
      }

      if (event.getFinalDamage() >= victim.getHealth()) {
         event.setCancelled(true);
         pvp.handleDeath(victim, attacker != null ? attacker : pvp.lastAttacker(victim));
      }
   }

   private static Player attacker(EntityDamageEvent event) {
      if (!(event instanceof EntityDamageByEntityEvent byEntity)) {
         return null;
      }

      Entity damager = byEntity.getDamager();
      if (damager instanceof Player player) {
         return player;
      }
      if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
         return shooter;
      }
      return null;
   }
}
