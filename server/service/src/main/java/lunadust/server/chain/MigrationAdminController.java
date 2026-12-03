package lunadust.server.chain;

import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** P14 MIG-01 operator endpoints. ROLE_ADMIN and audited like every /admin endpoint. */
@RestController
@ConditionalOnProperty(name = "luna.chain.adapter", havingValue = "solana")
class MigrationAdminController {
    private final LegacyMigration migration;

    MigrationAdminController(LegacyMigration migration) { this.migration = migration; }

    @GetMapping("/admin/chain/migration/ledger")
    Map<String, Object> ledger() { return migration.ledger(); }

    @PostMapping("/admin/chain/migration/cutover")
    Map<String, Object> cutover() { return migration.cutover(); }

    @PostMapping("/admin/chain/migration/reconcile")
    Map<String, Object> reconcile() { return migration.reconcile(); }
}
