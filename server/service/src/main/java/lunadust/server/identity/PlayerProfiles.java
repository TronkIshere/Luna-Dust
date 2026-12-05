package lunadust.server.identity;

import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Optional;
import lunadust.server.sanctuary.GuildNamePolicy;
import lunadust.server.web.ApiException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * The player profile every account needs before it can play (#503, D-71): an in-game name under the guild naming
 * rules, a date of birth at or over the minimum age, and the accepted terms version.
 */
@Service
public class PlayerProfiles {

    public static final int MINIMUM_AGE = 13;
    public static final String TERMS_VERSION = "2026-12-05";

    /** What a sign-up or a profile completion sends. */
    public record Request(String displayName, String birthDate, Boolean acceptTerms) {
        boolean empty() {
            return displayName == null && birthDate == null && acceptTerms == null;
        }
    }

    record Valid(GuildNamePolicy.Name name, LocalDate birthDate) {}

    private final JdbcClient jdbc;
    private final GuildNamePolicy names = new GuildNamePolicy(GuildNamePolicy.PROHIBITED);

    PlayerProfiles(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Checks a request without writing; the service, not the form, decides the minimum age. */
    Valid validate(Request request, LocalDate today) {
        GuildNamePolicy.Name name;
        try {
            name = names.parse(request.displayName());
        } catch (GuildNamePolicy.Rejected rejected) {
            throw switch (rejected.reason) {
                case CHARACTERS -> new ApiException(HttpStatus.BAD_REQUEST, "display_name_characters", "The name contains unsupported characters.");
                case FILTERED -> new ApiException(HttpStatus.BAD_REQUEST, "display_name_filtered", "The name is unavailable under naming rules.");
                default -> new ApiException(HttpStatus.BAD_REQUEST, "display_name_length", "Names need 3 to 24 characters.");
            };
        }
        LocalDate birth;
        try {
            birth = LocalDate.parse(request.birthDate() == null ? "" : request.birthDate());
        } catch (DateTimeParseException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "birth_date_invalid", "A date of birth (YYYY-MM-DD) is required.");
        }
        if (birth.isAfter(today) || birth.getYear() < 1900) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "birth_date_invalid", "A date of birth (YYYY-MM-DD) is required.");
        }
        if (Period.between(birth, today).getYears() < MINIMUM_AGE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "age_restricted",
                    "Players must be at least " + MINIMUM_AGE + " years old.");
        }
        if (!Boolean.TRUE.equals(request.acceptTerms())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "terms_required", "The terms must be accepted.");
        }
        return new Valid(name, birth);
    }

    Valid validate(Request request) {
        return validate(request, LocalDate.now(ZoneOffset.UTC));
    }

    /** Stores a validated profile; the caller's transaction rolls back with it. */
    void insert(long account, Valid profile) {
        // Checked first: after a failed INSERT the PostgreSQL transaction can run no further query.
        if (find(account).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "profile_exists", "This account already has a profile.");
        }
        try {
            jdbc.sql("""
                    INSERT INTO player_profiles (account_id, display_name, name_key, birth_date, terms_version)
                    VALUES (?, ?, ?, ?, ?)""")
                    .params(account, profile.name().display(), profile.name().comparisonKey(), profile.birthDate(), TERMS_VERSION)
                    .update();
        } catch (DuplicateKeyException e) {
            throw new ApiException(HttpStatus.CONFLICT, "display_name_taken", "That name is already taken.");
        }
    }

    public Optional<String> find(long account) {
        return jdbc.sql("SELECT display_name FROM player_profiles WHERE account_id = ?").param(account)
                .query(String.class).optional();
    }

    /** Refuses an account that has not completed its profile (an account made before #503). */
    public void require(long account) {
        if (find(account).isEmpty()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "profile_required", "Complete the player profile first.");
        }
    }

    static Map<String, Object> view(Optional<String> name) {
        return name.<Map<String, Object>>map(n -> Map.of("complete", true, "displayName", n))
                .orElse(Map.of("complete", false));
    }
}
