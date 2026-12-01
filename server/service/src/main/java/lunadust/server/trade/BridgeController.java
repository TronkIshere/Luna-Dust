package lunadust.server.trade;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.server.chain.WeaponChain;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/bridge/v1")
@ConditionalOnProperty(name="luna.chain.enabled", havingValue="true")
@ConditionalOnProperty(name="luna.chain.adapter", havingValue="solana")
@ConditionalOnProperty(name="luna.market.bridge-enabled", havingValue="false", matchIfMissing=true)
class BridgeController {
    private final WeaponBridge bridge;
    BridgeController(WeaponBridge bridge) { this.bridge = bridge; }
    private static long account(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }
    record Withdraw(String item) {}
    record Proof(String signature) {}
    record Price(long price) {}
    record Convert(long tld,String signature) {}

    @PostMapping("/weapons")
    Map<String,Object> withdraw(@AuthenticationPrincipal Jwt jwt,@RequestHeader("Idempotency-Key") String key,@RequestBody Withdraw request) {
        return bridge.withdraw(account(jwt),key,request.item());
    }
    @GetMapping("/weapons/{id}")
    Map<String,Object> weapon(@PathVariable UUID id) { return bridge.withdrawal(bridge.weapon(id,false)); }
    @GetMapping("/weapons/{id}/deposit")
    List<WeaponChain.Instruction> prepareDeposit(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id) {
        return bridge.prepareDeposit(account(jwt),id);
    }
    @PostMapping("/weapons/{id}/deposit")
    Map<String,Object> deposit(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestBody Proof proof) {
        return bridge.deposit(account(jwt),id,proof.signature());
    }
    @PostMapping("/weapons/{id}/list")
    WeaponBridge.Listing list(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestBody Price price) {
        return bridge.list(account(jwt),id,price.price());
    }
    @GetMapping("/market") List<Map<String,Object>> listings() { return bridge.listings(); }
    @DeleteMapping("/market/{id}")
    void cancel(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id) { bridge.cancel(account(jwt),id); }
    @GetMapping("/market/{id}/buy")
    List<WeaponChain.Instruction> prepareBuy(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id) {
        return bridge.prepareBuy(account(jwt),id);
    }
    @PostMapping("/market/{id}/buy")
    WeaponBridge.Listing confirm(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestBody Proof proof) {
        return bridge.confirmBuy(account(jwt),id,proof.signature());
    }
    @GetMapping("/conversion")
    List<WeaponChain.Instruction> prepareConversion(@AuthenticationPrincipal Jwt jwt,@RequestParam long tld) {
        return bridge.prepareConversion(account(jwt),tld);
    }
    @PostMapping("/conversion")
    Map<String,Object> convert(@AuthenticationPrincipal Jwt jwt,@RequestBody Convert body) {
        return bridge.convert(account(jwt),body.tld(),body.signature());
    }
}
