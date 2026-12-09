package de.maximanu.lobbySystem.service;

import de.maximanu.lobbySystem.LobbySystem;
import de.maximanu.lobbySystem.config.LobbyConfig;
import de.maximanu.lobbySystem.util.Text;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

// Hub PvP: holding the PvP sword for a few seconds turns PvP on, holding something else for the
// same time turns it off again. Only two players with active PvP can damage each other.
// A lethal hit never kills for real - the victim is reset and sent back to spawn instead.
public final class PvpService {

   private static final long LAST_HIT_MILLIS = 10_000L;
   // The countdown only starts once the item has been held this long, so scrolling past the
   // sword (or away from it and back) does nothing.
   private static final long SCROLL_GRACE_TICKS = 10L;

   private enum State {
      ACTIVATING,
      ACTIVE,
      DEACTIVATING
   }

   private static final class Session {
      private volatile State state;
      private ScheduledTask task;
      private int remaining;
      // Whether the countdown has started talking to the player (false during the scroll grace period).
      private boolean announced;
   }

   private record Hit(UUID attacker, long time) {
   }

   private final LobbySystem plugin;
   private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();
   private final Map<UUID, Hit> lastHits = new ConcurrentHashMap<>();

   public PvpService(LobbySystem plugin) {
      this.plugin = plugin;
   }

   // Active also covers the deactivation countdown, so switching items can't be used to escape a fight.
   public boolean isActive(Player player) {
      Session session = this.sessions.get(player.getUniqueId());
      return session != null && session.state != State.ACTIVATING;
   }

   public void handleHeldItem(Player player, boolean holdingSword) {
      Session session = this.sessions.get(player.getUniqueId());
      if (session == null) {
         if (holdingSword) {
            this.startCountdown(player, new Session(), State.ACTIVATING);
         }
         return;
      }

      switch (session.state) {
         case ACTIVATING -> {
            if (!holdingSword) {
               this.cancelTask(session);
               this.sessions.remove(player.getUniqueId());
               if (session.announced) {
                  this.plugin.messages().send(player, "pvp-activation-cancelled");
               }
            }
         }
         case ACTIVE -> {
            if (!holdingSword) {
               this.startCountdown(player, session, State.DEACTIVATING);
            }
         }
         case DEACTIVATING -> {
            if (holdingSword) {
               this.cancelTask(session);
               session.state = State.ACTIVE;
               if (session.announced) {
                  this.plugin.messages().send(player, "pvp-deactivation-cancelled");
               }
            }
         }
      }
   }

   // Turns PvP off immediately and silently (death, build mode, reset, quit).
   public void disable(Player player) {
      this.lastHits.remove(player.getUniqueId());
      Session session = this.sessions.remove(player.getUniqueId());
      if (session == null) {
         return;
      }
      this.cancelTask(session);
      if (session.state != State.ACTIVATING) {
         player.getInventory().setArmorContents(new ItemStack[4]);
      }
   }

   public void recordHit(Player victim, Player attacker) {
      this.lastHits.put(victim.getUniqueId(), new Hit(attacker.getUniqueId(), System.currentTimeMillis()));
   }

   // The player who last hit the victim within the last few seconds, if still online.
   public Player lastAttacker(Player victim) {
      Hit hit = this.lastHits.get(victim.getUniqueId());
      if (hit == null || System.currentTimeMillis() - hit.time() > LAST_HIT_MILLIS) {
         return null;
      }
      return this.plugin.getServer().getPlayer(hit.attacker());
   }

   public CompletableFuture<Boolean> handleDeath(Player victim, Player killer) {
      LobbyConfig settings = this.plugin.settings();
      if (killer != null && !killer.equals(victim)) {
         this.plugin.messages().broadcast("pvp-kill",
               Text.player("victim", victim), Text.head("victim_head", victim),
               Text.player("killer", killer), Text.head("killer_head", killer));
         killer.getScheduler().run(this.plugin, (task) -> {
            if (settings.pvp().healKiller()) {
               LobbyPlayerService.heal(killer);
            }
            settings.sounds().kill().play(killer);
         }, null);
      } else {
         this.plugin.messages().broadcast("pvp-death", Text.player("victim", victim), Text.head("victim_head", victim));
      }

      this.plugin.lobbyPlayers().reset(victim);
      return this.plugin.spawn().teleport(victim);
   }

   public void handleQuit(Player player) {
      Session session = this.sessions.remove(player.getUniqueId());
      if (session != null) {
         this.cancelTask(session);
      }
      this.lastHits.remove(player.getUniqueId());
   }

   private void startCountdown(Player player, Session session, State state) {
      this.cancelTask(session);
      session.state = state;
      session.remaining = this.plugin.settings().pvp().countdownSeconds();
      session.announced = false;
      this.sessions.put(player.getUniqueId(), session);

      if (session.remaining <= 0) {
         this.finish(player, session);
         return;
      }

      String messageKey = state == State.ACTIVATING ? "pvp-activating" : "pvp-deactivating";
      session.task = player.getScheduler().runAtFixedRate(this.plugin, (task) -> {
         if (this.sessions.get(player.getUniqueId()) != session || session.state != state) {
            task.cancel();
            return;
         }
         if (session.remaining <= 0) {
            task.cancel();
            this.finish(player, session);
            return;
         }
         session.announced = true;
         this.plugin.messages().send(player, messageKey, Placeholder.unparsed("seconds", Integer.toString(session.remaining)));
         this.plugin.settings().sounds().pvpCountdown().play(player);
         session.remaining--;
      }, null, SCROLL_GRACE_TICKS, 20L);
   }

   private void finish(Player player, Session session) {
      session.task = null;
      LobbyConfig settings = this.plugin.settings();
      if (session.state == State.ACTIVATING) {
         session.state = State.ACTIVE;
         settings.pvp().armor().forEach((slot, item) -> player.getInventory().setItem(slot, item.build()));
         this.plugin.messages().send(player, "pvp-activated");
         settings.sounds().pvpActivate().play(player);
      } else {
         this.sessions.remove(player.getUniqueId());
         this.lastHits.remove(player.getUniqueId());
         player.getInventory().setArmorContents(new ItemStack[4]);
         this.plugin.messages().send(player, "pvp-deactivated");
         settings.sounds().pvpDeactivate().play(player);
      }
   }

   private void cancelTask(Session session) {
      if (session.task != null) {
         session.task.cancel();
         session.task = null;
      }
   }
}
