package lunadust.server.chain;

import java.util.List;

/** The isolated market pilot uses exact LD millionths on a separate test mint. */
public interface MarketDustChain {
    String treasury();
    long balance(String owner);

    void verifyMarketMint();
    List<WeaponChain.Instruction> marketDeposit(String wallet, long amount, String intent);
    boolean finalized(String signature, List<WeaponChain.Instruction> expected);
}
