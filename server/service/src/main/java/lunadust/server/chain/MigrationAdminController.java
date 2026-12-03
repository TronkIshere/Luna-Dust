package lunadust.server.chain;

import java.util.Map;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** P14 custody operator endpoints (MIG-01, #472). ROLE_ADMIN and audited like every /admin endpoint. */
@RestController
@ConditionalOnProperty(name = "luna.chain.adapter", havingValue = "solana")
class MigrationAdminController {
    private final LegacyMigration migration;
    private final AssetCustody custody;

    MigrationAdminController(LegacyMigration migration, AssetCustody custody) { this.migration = migration; this.custody = custody; }

    /** #472 operator path: same checks as the player's cancel, for any account's stuck export. */
    @PostMapping("/admin/chain/operations/{id}/cancel")
    Map<String, Object> cancel(@PathVariable UUID id) { return custody.cancel(null, id); }

    @GetMapping("/admin/chain/migration/ledger")
    Map<String, Object> ledger() { return migration.ledger(); }

    @PostMapping("/admin/chain/migration/cutover")
    Map<String, Object> cutover() { return migration.cutover(); }

    @PostMapping("/admin/chain/migration/reconcile")
    Map<String, Object> reconcile() { return migration.reconcile(); }
}
