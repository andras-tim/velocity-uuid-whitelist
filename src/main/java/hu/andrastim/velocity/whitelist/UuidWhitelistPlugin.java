package hu.andrastim.velocity.whitelist;

import com.google.inject.Inject;
import com.velocitypowered.api.event.ResultedEvent.ComponentResult;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent.ServerResult;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.Player;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

/**
 * Lets in only the players listed in {@code players.txt} of the plugin's data directory, and fails
 * closed: a missing, unreadable, empty or invalid list, or any error, denies everyone.
 *
 * <p>The list is read at every check, so an edit takes effect without a restart.
 */
public final class UuidWhitelistPlugin {

  static final String LIST_FILE = "players.txt";

  // The same text for every denial: a client learns nothing about the list or its state
  static final Component DENIED = Component.text("You are not on the player list of this server.");

  private final Logger logger;
  private final Path listFile;

  @Inject
  public UuidWhitelistPlugin(Logger logger, @DataDirectory Path dataDirectory) {
    this.logger = logger;
    this.listFile = dataDirectory.resolve(LIST_FILE);
  }

  @Subscribe
  public void onProxyInitialize(ProxyInitializeEvent event) {
    try {
      logger.info("{} players listed in {}", PlayerList.load(listFile).size(), listFile);
    } catch (Exception e) {
      logger.error(
          "Player list not usable, everyone is denied until it is fixed: {}", e.toString());
    }
  }

  /** The lowest priority runs last, so no other handler can turn this denial back into an allow. */
  @Subscribe(priority = Short.MIN_VALUE)
  public void onLogin(LoginEvent event) {
    if (!isAllowed(event.getPlayer(), "login")) {
      event.setResult(ComponentResult.denied(DENIED));
    }
  }

  /** Second layer: a player who got past the login check still reaches no backend server. */
  @Subscribe(priority = Short.MIN_VALUE)
  public void onServerPreConnect(ServerPreConnectEvent event) {
    if (!isAllowed(event.getPlayer(), "server connect")) {
      event.setResult(ServerResult.denied());
      event.getPlayer().disconnect(DENIED);
    }
  }

  /**
   * Never throws: an event handler that throws leaves the event allowed, so every error, the
   * logging of it included, ends in a denial here.
   */
  boolean isAllowed(Player player, String stage) {
    try {
      UUID uuid = player.getUniqueId();
      String name = player.getUsername();
      Set<UUID> listed;
      try {
        listed = PlayerList.load(listFile);
      } catch (IOException e) {
        logger.error(
            "Denied at {}: {} ({}), the player list is not usable: {}",
            stage,
            name,
            uuid,
            e.toString());
        return false;
      }
      if (listed.contains(uuid)) {
        return true;
      }
      logger.warn("Denied at {}: {} ({}) is not listed", stage, name, uuid);
      return false;
    } catch (Throwable e) {
      logUnexpected(stage, e);
      return false;
    }
  }

  @SuppressWarnings("EmptyCatch") // the denial stands even when the logger fails
  private void logUnexpected(String stage, Throwable error) {
    try {
      logger.error("Denied at {}: the check failed", stage, error);
    } catch (Throwable ignored) {
    }
  }
}
