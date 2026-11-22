import java.nio.file.*;
import java.util.*;

/**
 * Option B authoritative validation: re-executes a client's settlement claim (setup + command log) with the
 * Java rules and accepts it only if the recomputed state hash equals the claimed one.
 *   java E07Validator <content.json> [--server-setup=<golden.json>] <claim.json>...
 * prints ACCEPT/REJECT per claim and the validation time. Without --server-setup the setup (incl. seed) is taken
 * from the claim (trusting the client); with it, the server's own stored setup replaces the claim's and only the
 * command log comes from the client (see the E-07 security note).
 */
public final class E07Validator {
    @SuppressWarnings("unchecked")
    public static void main(String[] a) throws Exception {
        E07Rules rules = new E07Rules((Map<String, Object>) E07Json.parse(Files.readString(Path.of(a[0]))));
        int rejected = 0, first = 1;
        Object serverSetup = null;
        if (a.length > 1 && a[1].startsWith("--server-setup=")) {
            serverSetup = ((Map<String, Object>) E07Json.parse(Files.readString(Path.of(a[1].substring(15))))).get("setup");
            first = 2;
        }
        for (int k = first; k < a.length; k++) {
            Map<String, Object> claim = (Map<String, Object>) E07Json.parse(Files.readString(Path.of(a[k])));
            if (serverSetup != null) claim.put("setup", serverSetup);
            long t0 = System.nanoTime();
            String got = E07Cli.run(rules, claim)[1];
            long us = (System.nanoTime() - t0) / 1000;
            boolean ok = got.equals(claim.get("claimed_hash"));
            if (!ok) rejected++;
            System.out.println((ok ? "ACCEPT " : "REJECT ") + (serverSetup != null ? "[server-setup] " : "[claim-setup] ") + Path.of(a[k]).getFileName() + " claimed=" + claim.get("claimed_hash")
                    + " recomputed=" + got + " us=" + us);
        }
        System.exit(rejected == 0 ? 0 : 2);
    }
}
