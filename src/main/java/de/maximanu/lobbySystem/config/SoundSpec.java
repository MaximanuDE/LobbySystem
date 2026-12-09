package de.maximanu.lobbySystem.config;

import java.util.logging.Logger;
import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.entity.Player;

public record SoundSpec(Sound sound) {

   public static final SoundSpec NONE = new SoundSpec(null);

   public void play(Player player) {
      if (this.sound != null) {
         player.playSound(this.sound, Sound.Emitter.self());
      }
   }

   // Format: "<key> [volume] [pitch]", e.g. "minecraft:ui.button.click 0.8 1.0". Blank = no sound.
   public static SoundSpec parse(String input, String path, Logger logger) {
      if (input == null || input.isBlank()) {
         return NONE;
      }

      String[] parts = input.trim().split("\\s+");
      try {
         float volume = parts.length > 1 ? Float.parseFloat(parts[1]) : 1.0F;
         float pitch = parts.length > 2 ? Float.parseFloat(parts[2]) : 1.0F;
         return new SoundSpec(Sound.sound(Key.key(parts[0]), Sound.Source.MASTER, volume, pitch));
      } catch (InvalidKeyException | NumberFormatException exception) {
         logger.warning("Invalid sound '" + input + "' at " + path + ": " + exception.getMessage());
         return NONE;
      }
   }
}
