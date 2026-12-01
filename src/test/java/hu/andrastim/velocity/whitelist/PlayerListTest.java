package hu.andrastim.velocity.whitelist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import hu.andrastim.velocity.whitelist.PlayerList.InvalidPlayerListException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class PlayerListTest {

  private static final UUID A = UUID.fromString("00000000-0000-4000-8000-00000000000a");
  private static final UUID B = UUID.fromString("00000000-0000-4000-8000-00000000000b");

  @Test
  void parsesUuidsCommentsAndBlankLines() throws Exception {
    var lines =
        List.of(
            "# players",
            "",
            "00000000-0000-4000-8000-00000000000a",
            "  00000000-0000-4000-8000-00000000000b  # with a comment",
            "00000000-0000-4000-8000-00000000000a");

    assertThat(PlayerList.parse(lines, "test")).containsExactlyInAnyOrder(A, B);
  }

  static Stream<Arguments> invalidLists() {
    return Stream.of(
        Arguments.of(List.of(), "test: no UUID listed"),
        Arguments.of(List.of("# nobody", "  "), "test: no UUID listed"),
        Arguments.of(
            List.of("00000000-0000-4000-8000-00000000000a", "player_name"),
            "test line 2: not a dashed lowercase UUID"),
        Arguments.of(
            List.of("00000000-0000-4000-8000-00000000000A"),
            "test line 1: not a dashed lowercase UUID"),
        Arguments.of(
            List.of("000000000000400080000000000000a"), "test line 1: not a dashed lowercase UUID"),
        Arguments.of(
            List.of("00000000-0000-4000-8000-00000000000a extra"),
            "test line 1: not a dashed lowercase UUID"));
  }

  @ParameterizedTest
  @MethodSource("invalidLists")
  void rejectsTheWholeListOnAnyProblem(List<String> lines, String message) {
    assertThatThrownBy(() -> PlayerList.parse(lines, "test"))
        .isInstanceOf(InvalidPlayerListException.class)
        .hasMessage(message);
  }

  @Test
  void missingFileIsAnError(@TempDir Path dir) {
    assertThatThrownBy(() -> PlayerList.load(dir.resolve("players.txt")))
        .isInstanceOf(NoSuchFileException.class);
  }

  @Test
  void loadsAFile(@TempDir Path dir) throws Exception {
    Path file = dir.resolve("players.txt");
    Files.writeString(file, "00000000-0000-4000-8000-00000000000a\n");

    assertThat(PlayerList.load(file)).containsExactly(A);
  }
}
