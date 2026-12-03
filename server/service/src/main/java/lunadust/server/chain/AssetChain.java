package lunadust.server.chain;

import java.util.List;
import java.util.Map;

/**
 * The `luna_assets` program as seen by Java (P14 ADAPTER-01, contracts/chain-assets/v1). Reads use finalized commitment
 * only; events come only from successful transactions and only from instructions of the configured program.
 */
public interface AssetChain {

    /** A decoded program event. Keys and addresses are base58, byte arrays lower-case hex, numbers decimal strings. */
    record Event(String signature, int index, long slot, String name, Map<String, String> fields) {}

    /** True when an assets program is configured. */
    boolean assetsEnabled();

    /** Finalized signatures touching the program after {@code after} (exclusive, null = all), oldest first. */
    List<String> programSignatures(String after);

    /** Events of a finalized transaction; empty when it failed or is not finalized yet (then {@code null}). */
    List<Event> programEvents(String signature);

    /** Canonical asset PDA for a hex item key. */
    String canonicalAsset(String itemKeyHex);

    /** Core owner of an asset, or null when it does not exist. */
    String assetOwner(String asset);

    /** Program custody PDA. */
    String custody();

    /** Base64 legacy transaction with one empty signature slot for {@code feePayer}, on a fresh blockhash (UX-01). */
    String unsignedTransaction(String feePayer, List<WeaponChain.Instruction> steps);

    /** Core transfer of a held asset to another wallet (a wallet gift: no program call, no game effect). */
    List<WeaponChain.Instruction> giftInstructions(String asset, boolean legacy, String holder, String recipient);

    /** Unsigned `return_item` instruction for the holder to sign once; {@code asset} is the record's asset. */
    List<WeaponChain.Instruction> returnInstructions(String opIdHex, String itemKeyHex, String asset, String holder, String destCommitmentHex);
}
