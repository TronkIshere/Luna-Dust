package lunadust.server.economy;

import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class BalanceController {
    private final Ledger ledger;

    BalanceController(Ledger ledger) {
        this.ledger = ledger;
    }

    @GetMapping("/economy/v1/balances")
    Map<String, Long> balances(@AuthenticationPrincipal Jwt token) {
        long account = Long.parseLong(token.getSubject());
        long gold = ledger.open("player:gold:" + account, "player", account, "gold");
        long dust = ledger.open("player:" + account, "player", account);
        return Map.of("gold", ledger.balance(gold), "luna_dust", ledger.balance(dust));
    }
}
