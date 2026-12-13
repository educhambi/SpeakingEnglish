import java.util.LinkedHashMap;
import java.util.Map;

/** Built-in songs (public domain only). Songs of the folders song/ and content/songs/ are added to these. */
final class DefaultSongs {
    private DefaultSongs() {}
    static final Map<String, String> ALL = new LinkedHashMap<>();
    private static final String TWINKLE = """
        title: Twinkle, Twinkle, Little Star
        artist: Traditional (public domain)
        level: basic
        tempo: 100
        audio:
        # start|end|lyric line|melody (note:beats ...)   start/end = seconds in the recording (optional)
        # A blank line separates one stanza from the next.
        ||Twinkle, twinkle, little star,|C4:1 C4:1 G4:1 G4:1 A4:1 A4:1 G4:2
        ||How I wonder what you are!|F4:1 F4:1 E4:1 E4:1 D4:1 D4:1 C4:2
        ||Up above the world so high,|G4:1 G4:1 F4:1 F4:1 E4:1 E4:1 D4:2
        ||Like a diamond in the sky.|G4:1 G4:1 F4:1 F4:1 E4:1 E4:1 D4:2

        ||Twinkle, twinkle, little star,|C4:1 C4:1 G4:1 G4:1 A4:1 A4:1 G4:2
        ||How I wonder what you are!|F4:1 F4:1 E4:1 E4:1 D4:1 D4:1 C4:2
        """;
    static { ALL.put("twinkle", TWINKLE); }
}
