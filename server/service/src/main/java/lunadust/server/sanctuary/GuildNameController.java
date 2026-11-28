package lunadust.server.sanctuary;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import lunadust.content.ContentJson;
import lunadust.server.persistence.Idempotency;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** Guild profiles belong to the authorised account. The stored profile is the source for the naming-complete view. */
@RestController
final class GuildNameController {
    private static final String PATH = "/sanctuary/guild";

    private final GuildNameStore profiles;
    private final Idempotency idempotency;

    GuildNameController(GuildNameStore profiles, Idempotency idempotency) {
        this.profiles = profiles;
        this.idempotency = idempotency;
    }

    @GetMapping(PATH)
    Map<String, Object> current(@AuthenticationPrincipal Jwt token) {
        return profiles.find(account(token)).map(GuildNameController::view).orElse(Map.of("named", false));
    }

    @PutMapping(path = PATH, produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<String> claim(@AuthenticationPrincipal Jwt token, @RequestBody String body,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        Claim request = parse(body);
        long account = account(token);
        try {
            StoredResponse response = idempotency.execute(account, "sanctuary.guild", key, sha256(body),
                    () -> new StoredResponse(200, ContentJson.write(view(profiles.claim(account, request.name, request.emblem)))));
            return ResponseEntity.status(response.status()).contentType(MediaType.APPLICATION_JSON).body(response.body());
        } catch (GuildNameStore.NameTaken taken) {
            throw new ApiException(HttpStatus.CONFLICT, "guild_name_taken", "The guild name is already registered.");
        } catch (GuildNamePolicy.Rejected rejected) {
            throw switch (rejected.reason) {
                case LENGTH -> new ApiException(HttpStatus.BAD_REQUEST, "guild_name_length", "Guild names need 3 to 24 characters.");
                case CHARACTERS -> new ApiException(HttpStatus.BAD_REQUEST, "guild_name_characters", "The name contains unsupported characters.");
                case FILTERED -> new ApiException(HttpStatus.BAD_REQUEST, "guild_name_filtered", "The name is unavailable under guild naming rules.");
                case COOLDOWN -> new ApiException(HttpStatus.CONFLICT, "guild_rename_cooldown", "Wait 24 hours between renames.");
            };
        } catch (GuildNameStore.UnknownEmblem invalidEmblem) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "guild_emblem_invalid", "Choose an emblem from the current palette.");
        }
    }

    private record Claim(String name, String emblem) {}

    private static Claim parse(String body) {
        try {
            if (ContentJson.read(body) instanceof Map<?, ?> map && map.keySet().equals(Set.of("name", "emblem"))
                    && map.get("name") instanceof String name && map.get("emblem") instanceof String emblem) {
                return new Claim(name, emblem);
            }
        } catch (IllegalArgumentException malformed) {
            // Use the same public error for malformed JSON and an invalid body shape.
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "A guild claim requires a name and emblem.");
    }

    private static Map<String, Object> view(GuildNameStore.Profile profile) {
        return Map.of("named", true, "name", profile.name(), "emblem", profile.emblem());
    }

    private static long account(Jwt token) {
        return Long.parseLong(token.getSubject());
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
