package lunadust.server.chain;

import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** Runs chain reconciliation on demand (#140). ROLE_ADMIN and audited like every /admin endpoint. */
@RestController
@ConditionalOnProperty(name = "luna.chain.enabled", havingValue = "true")
class ChainAdminController {

    private final ChainReconciler reconciler;

    ChainAdminController(ChainReconciler reconciler) {
        this.reconciler = reconciler;
    }

    @PostMapping("/admin/chain/reconcile")
    Map<String, Object> reconcile() {
        return reconciler.reconcile();
    }
}
