package hu.andrastim.velocity.whitelist;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * The allowed account UUIDs, from a text file: one UUID per line in its dashed lowercase form,
 * {@code #} starts a comment.
 *
 * <p>Strict on purpose: a single invalid line, or a list without any UUID, makes the whole list
 * unusable, so a mistake locks everyone out instead of letting anyone in.
 */
final class PlayerList {

  private static final Pattern UUID_FORM =
      Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

  private PlayerList() {}

  /** Reads and validates the list; any problem is an exception, never a partial list. */
  static Set<UUID> load(Path file) throws IOException {
    return parse(Files.readAllLines(file, StandardCharsets.UTF_8), file.toString());
  }

  static Set<UUID> parse(List<String> lines, String source) throws InvalidPlayerListException {
    Set<UUID> uuids = new HashSet<>();
    for (int i = 0; i < lines.size(); i++) {
      String entry = lines.get(i).replaceFirst("#.*", "").strip();
      if (entry.isEmpty()) {
        continue;
      }
      if (!UUID_FORM.matcher(entry).matches()) {
        throw new InvalidPlayerListException(
            source + " line " + (i + 1) + ": not a dashed lowercase UUID");
      }
      uuids.add(UUID.fromString(entry));
    }
    if (uuids.isEmpty()) {
      throw new InvalidPlayerListException(source + ": no UUID listed");
    }
    return Set.copyOf(uuids);
  }

  /** The list exists but is not valid. */
  static final class InvalidPlayerListException extends IOException {
    private static final long serialVersionUID = 1L;

    InvalidPlayerListException(String message) {
      super(message);
    }
  }
}
