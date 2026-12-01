package hu.andrastim.velocity.whitelist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.Logger;

class UuidWhitelistPluginTest {

  private static final UUID LISTED = UUID.fromString("00000000-0000-4000-8000-00000000000a");
  private static final UUID OTHER = UUID.fromString("00000000-0000-4000-8000-00000000000b");

  @TempDir Path dataDirectory;

  private UuidWhitelistPlugin plugin;

  @BeforeEach
  void setUp() {
    plugin = new UuidWhitelistPlugin(mock(Logger.class), dataDirectory);
  }

  private void writeList(String content) throws IOException {
    Files.writeString(dataDirectory.resolve(UuidWhitelistPlugin.LIST_FILE), content);
  }

  private static Player player(UUID uuid) {
    Player player = mock(Player.class);
    when(player.getUniqueId()).thenReturn(uuid);
    when(player.getUsername()).thenReturn("player");
    return player;
  }

  private LoginEvent login(UUID uuid) {
    LoginEvent event = new LoginEvent(player(uuid), null);
    plugin.onLogin(event);
    return event;
  }

  @Test
  void listedPlayerLogsIn() throws IOException {
    writeList(LISTED + "\n");

    assertThat(login(LISTED).getResult().isAllowed()).isTrue();
  }

  @Test
  void unlistedPlayerIsDenied() throws IOException {
    writeList(LISTED + "\n");

    LoginEvent event = login(OTHER);

    assertThat(event.getResult().isAllowed()).isFalse();
    assertThat(event.getResult().getReasonComponent()).contains(UuidWhitelistPlugin.DENIED);
  }

  @Test
  void missingListDeniesEveryone() {
    assertThat(login(LISTED).getResult().isAllowed()).isFalse();
  }

  @Test
  void invalidListDeniesEveryone() throws IOException {
    writeList(LISTED + "\nnot-a-uuid\n");

    assertThat(login(LISTED).getResult().isAllowed()).isFalse();
  }

  @Test
  void unreadableListDeniesEveryone() throws IOException {
    // A directory where the file should be: reading it fails
    Files.createDirectory(dataDirectory.resolve(UuidWhitelistPlugin.LIST_FILE));

    assertThat(login(LISTED).getResult().isAllowed()).isFalse();
  }

  @Test
  void anUnexpectedErrorDenies() throws IOException {
    writeList(LISTED + "\n");
    Player player = mock(Player.class);
    when(player.getUniqueId()).thenThrow(new IllegalStateException("boom"));

    LoginEvent event = new LoginEvent(player, null);
    plugin.onLogin(event);

    assertThat(event.getResult().isAllowed()).isFalse();
  }

  @Test
  void aFailingLoggerStillDenies() throws IOException {
    Logger logger = mock(Logger.class);
    doThrow(new IllegalStateException("logger down"))
        .when(logger)
        .error(anyString(), any(Object[].class));
    doThrow(new IllegalStateException("logger down"))
        .when(logger)
        .error(anyString(), any(), any(Throwable.class));
    plugin = new UuidWhitelistPlugin(logger, dataDirectory);
    Player player = mock(Player.class);
    when(player.getUniqueId()).thenThrow(new IllegalStateException("boom"));

    LoginEvent event = new LoginEvent(player, null);
    plugin.onLogin(event);

    assertThat(event.getResult().isAllowed()).isFalse();
  }

  @Test
  void editTakesEffectWithoutRestart() throws IOException {
    writeList(OTHER + "\n");
    assertThat(login(LISTED).getResult().isAllowed()).isFalse();

    writeList(LISTED + "\n");
    assertThat(login(LISTED).getResult().isAllowed()).isTrue();
  }

  @Test
  void serverConnectOfAnUnlistedPlayerIsDeniedAndDisconnected() throws IOException {
    writeList(LISTED + "\n");
    Player player = player(OTHER);
    ServerPreConnectEvent event = new ServerPreConnectEvent(player, mock(RegisteredServer.class));

    plugin.onServerPreConnect(event);

    assertThat(event.getResult().isAllowed()).isFalse();
    verify(player).disconnect(UuidWhitelistPlugin.DENIED);
  }

  @Test
  void serverConnectOfAListedPlayerGoesThrough() throws IOException {
    writeList(LISTED + "\n");
    Player player = player(LISTED);
    ServerPreConnectEvent event = new ServerPreConnectEvent(player, mock(RegisteredServer.class));

    plugin.onServerPreConnect(event);

    assertThat(event.getResult().isAllowed()).isTrue();
    verify(player, never()).disconnect(UuidWhitelistPlugin.DENIED);
  }
}
