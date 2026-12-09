package de.maximanu.lobbySystem.config;

import de.maximanu.lobbySystem.util.Text;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class Messages {

   private static final String FILE_NAME = "messages.yml";

   private final JavaPlugin plugin;
   // Replaced as a whole on reload; read from arbitrary Folia region threads.
   private volatile Map<String, String> entries = Map.of();

   public Messages(JavaPlugin plugin) {
      this.plugin = plugin;
   }

   public void load() {
      File file = new File(this.plugin.getDataFolder(), FILE_NAME);
      if (!file.exists()) {
         this.plugin.saveResource(FILE_NAME, false);
      }

      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
      YamlConfiguration defaults = new YamlConfiguration();
      try (InputStream in = this.plugin.getResource(FILE_NAME)) {
         if (in != null) {
            defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
         }
      } catch (IOException exception) {
         this.plugin.getLogger().log(Level.WARNING, "Could not read default messages", exception);
      }

      // Keys missing from the user's file fall back to the bundled defaults.
      Map<String, String> loaded = new HashMap<>();
      for (String key : defaults.getKeys(false)) {
         loaded.put(key, defaults.getString(key, ""));
      }
      for (String key : yaml.getKeys(false)) {
         loaded.put(key, yaml.getString(key, ""));
      }
      this.entries = Map.copyOf(loaded);
   }

   public void send(Audience audience, String key, TagResolver... resolvers) {
      String raw = this.entries.getOrDefault(key, key);
      if (!raw.isEmpty()) {
         audience.sendMessage(Text.parse(raw, resolvers));
      }
   }

   public void broadcast(String key, TagResolver... resolvers) {
      String raw = this.entries.getOrDefault(key, key);
      if (!raw.isEmpty()) {
         this.plugin.getServer().broadcast(Text.parse(raw, resolvers));
      }
   }
}
