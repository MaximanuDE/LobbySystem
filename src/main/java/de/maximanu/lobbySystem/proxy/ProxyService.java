package de.maximanu.lobbySystem.proxy;

import de.maximanu.lobbySystem.LobbySystem;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Collection;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.plugin.messaging.PluginMessageListener;

// Talks to BungeeCord/Velocity through the "BungeeCord" plugin channel: player counts, the name of
// this server, and sending players to other servers. Plugin messages always travel through a
// connected player, so nothing is requested while the lobby is empty.
public final class ProxyService implements PluginMessageListener {

   private static final String CHANNEL = "BungeeCord";

   private final LobbySystem plugin;
   private final Map<String, Integer> playerCounts = new ConcurrentHashMap<>();
   private volatile String detectedServer;
   private ScheduledTask pollTask;

   public ProxyService(LobbySystem plugin) {
      this.plugin = plugin;
   }

   public void start() {
      Messenger messenger = this.plugin.getServer().getMessenger();
      messenger.registerOutgoingPluginChannel(this.plugin, CHANNEL);
      messenger.registerIncomingPluginChannel(this.plugin, CHANNEL, this);
      this.schedulePolling();
   }

   public void restart() {
      this.cancelPolling();
      this.schedulePolling();
   }

   public void stop() {
      this.cancelPolling();
      Messenger messenger = this.plugin.getServer().getMessenger();
      messenger.unregisterOutgoingPluginChannel(this.plugin, CHANNEL);
      messenger.unregisterIncomingPluginChannel(this.plugin, CHANNEL, this);
   }

   public void connect(Player player, String server) {
      this.send(player, "Connect", server);
   }

   public int online(String server) {
      return this.playerCounts.getOrDefault(server.toLowerCase(Locale.ROOT), 0);
   }

   public int online(Collection<String> servers) {
      return servers.stream().mapToInt(this::online).sum();
   }

   // The proxy name of this server: the configured override, else what the proxy reported (may be null).
   public String currentServer() {
      String configured = this.plugin.settings().lobbySelector().currentServer();
      return configured.isEmpty() ? this.detectedServer : configured;
   }

   private void schedulePolling() {
      long interval = this.plugin.settings().proxyRefreshTicks();
      this.pollTask = this.plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(this.plugin, (task) -> this.poll(), 20L, interval);
   }

   private void cancelPolling() {
      if (this.pollTask != null) {
         this.pollTask.cancel();
         this.pollTask = null;
      }
   }

   private void poll() {
      Iterator<? extends Player> players = this.plugin.getServer().getOnlinePlayers().iterator();
      if (!players.hasNext()) {
         return;
      }

      Player carrier = players.next();
      Set<String> servers = this.plugin.settings().trackedServers();
      boolean askServerName = this.detectedServer == null;
      carrier.getScheduler().run(this.plugin, (task) -> {
         if (askServerName) {
            this.send(carrier, "GetServer");
         }
         for (String server : servers) {
            this.send(carrier, "PlayerCount", server);
         }
      }, null);
   }

   private void send(Player carrier, String... data) {
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      try (DataOutputStream out = new DataOutputStream(bytes)) {
         for (String part : data) {
            out.writeUTF(part);
         }
      } catch (IOException exception) {
         throw new UncheckedIOException(exception);
      }
      carrier.sendPluginMessage(this.plugin, CHANNEL, bytes.toByteArray());
   }

   @Override
   public void onPluginMessageReceived(String channel, Player player, byte[] message) {
      if (!CHANNEL.equals(channel)) {
         return;
      }

      try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(message))) {
         switch (in.readUTF()) {
            case "PlayerCount" -> {
               String server = in.readUTF();
               this.playerCounts.put(server.toLowerCase(Locale.ROOT), in.readInt());
            }
            case "GetServer" -> this.detectedServer = in.readUTF();
            default -> {
            }
         }
      } catch (IOException ignored) {
         // Malformed or unrelated message on the shared channel.
      }
   }
}
