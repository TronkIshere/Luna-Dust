package lunadust.server.chain;

import java.util.List;

/** The isolated market pilot uses exact LD millionths on a separate test mint. */
public interface MarketDustChain {
    String treasury();
    long balance(String owner);

    void verifyMarketMint();
    List<WeaponChain.Instruction> marketDeposit(String wallet, long amount, String intent);
    record DepositTransaction(String blockhash, String transaction) {}
    DepositTransaction prepareMarketDeposit(String wallet, long amount, String intent);
    String marketDepositSignature(String wallet, long amount, String intent, String blockhash, String transaction);
    void broadcastMarketDeposit(String transaction, String signature);
    boolean marketDepositFinalized(String signature, String wallet, long amount, String intent);
}
