package lunadust.server.chain;

import java.util.List;
import java.util.Map;

/** Finalized Core ownership and wallet-signed instructions for the devnet simulation. */
public interface WeaponChain {
    String assetAddress(String withdrawal);
    String assetOwner(String asset);
    String depositAddress(String asset, String wallet);
    record Address(String address, boolean signer, boolean writable) {}
    record Instruction(String program, List<Address> accounts, String data) {}
    record Sale(String listing, String asset, String seller, String buyer, String artist, long price) {
        public Sale {
            if (price < 100 || price > 1_000_000_000L || seller.equals(buyer)) throw new IllegalArgumentException("Invalid sale");
        }
        public long burned() { return price / 100; }
        public long fee() { return price / 100; }
        public long royalty() { return price * 3 / 100; }
        public long proceeds() { return price - burned() - fee() - royalty(); }
    }

    List<Instruction> saleInstructions(Sale sale);
    List<Instruction> depositInstructions(String asset, String wallet);
    List<Instruction> conversionInstructions(String wallet, long tld);
    boolean finalized(String signature, List<Instruction> expected);
}
