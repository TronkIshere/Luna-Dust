package lunadust.server.sanctuary;

import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Guild and player name validation and canonical comparison for the hosted profiles. */
public final class GuildNamePolicy {
    /** Terms no guild or player name may contain. */
    public static final Set<String> PROHIBITED = Set.of("fuck", "fucking", "shit", "bitch",
            "motherfucker", "địt", "đụ má", "địt mẹ", "đéo", "cặc", "lồn", "chó đẻ");

    public enum Reason { LENGTH, CHARACTERS, FILTERED, COOLDOWN }
    public record Name(String display, String comparisonKey) {}

    public static final class Rejected extends RuntimeException {
        public final Reason reason;

        Rejected(Reason reason) {
            super(reason.name());
            this.reason = reason;
        }
    }

    private static final Duration RENAME_WINDOW = Duration.ofHours(24);
    private static final Pattern SPACE = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{M}\\p{N}]*(?:[ '-][\\p{L}\\p{N}][\\p{L}\\p{M}\\p{N}]*)*");
    private static final Pattern TOKEN_BREAK = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Pattern ACCENTS = Pattern.compile("\\p{M}+");

    private final List<List<String>> blocked;

    public GuildNamePolicy(Set<String> prohibitedTerms) {
        blocked = prohibitedTerms.stream().map(GuildNamePolicy::tokens).filter(term -> !term.isEmpty()).toList();
    }

    public Name parse(String input) {
        if (input == null) throw new Rejected(Reason.LENGTH);
        if (input.codePoints().anyMatch(Character::isISOControl)) throw new Rejected(Reason.CHARACTERS);
        String display = Normalizer.normalize(SPACE.matcher(input).replaceAll(" ").strip(), Normalizer.Form.NFC);
        int length = display.codePointCount(0, display.length());
        if (length < 3 || length > 24) throw new Rejected(Reason.LENGTH);
        if (!NAME.matcher(display).matches()) throw new Rejected(Reason.CHARACTERS);
        var words = tokens(display);
        if (blocked.stream().anyMatch(phrase -> java.util.Collections.indexOfSubList(words, phrase) >= 0)) {
            throw new Rejected(Reason.FILTERED);
        }
        String comparisonKey = Normalizer.normalize(display.toLowerCase(Locale.ROOT), Normalizer.Form.NFC);
        return new Name(display, comparisonKey);
    }

    /** Initial naming does not consume a rename. Compare against the time of the last successful rename. */
    void checkRename(Instant lastRename, Instant now) {
        if (lastRename != null && now.isBefore(lastRename.plus(RENAME_WINDOW))) throw new Rejected(Reason.COOLDOWN);
    }

    private static List<String> tokens(String input) {
        String base = Normalizer.normalize(input.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replace('đ', 'd');
        String folded = ACCENTS.matcher(base).replaceAll("");
        return TOKEN_BREAK.splitAsStream(folded).filter(word -> !word.isEmpty()).toList();
    }
}
