package lunadust.server.chain.solana;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.p2p.solanaj.core.Account;

/** P14 ADAPTER-01: the IDL-driven codec decodes only this program's events and encodes instructions in IDL order. */
class AssetProgramTest {
    private static final String ID = "GkYNXmZ2NcS1t4bTtXoHbXsYWFRBjxWQF7KiWRWTqA56";
    private static final byte[] ITEM_EXPORTED = {52, (byte) 125, (byte) 168, 21, 36, 118, 43, 49};

    @Test
    void eventsComeOnlyFromThisProgramAndDecodeByTheIdlLayout() throws Exception {
        var program = new AssetProgram(ID, Path.of("../../contracts/chain-assets/v1/luna_assets.json"));
        byte[] op = new byte[16], key = new byte[32];
        op[0] = 7; key[31] = 9;
        var asset = new Account().getPublicKey();
        var owner = new Account().getPublicKey();
        var data = new ByteArrayOutputStream();
        data.writeBytes(ITEM_EXPORTED);
        data.write(1);
        data.writeBytes(op);
        data.writeBytes(key);
        data.writeBytes(asset.toByteArray());
        data.writeBytes(owner.toByteArray());
        data.write(0);
        String encoded = "Program data: " + Base64.getEncoder().encodeToString(data.toByteArray());
        var logs = List.of(
                "Program " + ID + " invoke [1]",
                "Program CoREENxT6tW1HoK8ypY1SxRMZTcVPm7R94rH4PZNhX7d invoke [2]",
                encoded, // written while Core executes: not a receipt
                "Program CoREENxT6tW1HoK8ypY1SxRMZTcVPm7R94rH4PZNhX7d success",
                encoded,
                "Program " + ID + " success",
                "Program Other111111111111111111111111111111111 invoke [1]",
                encoded,
                "Program Other111111111111111111111111111111111 success");
        var events = program.events("sig", 42, logs);
        assertEquals(1, events.size());
        var f = events.getFirst().fields();
        assertEquals("ItemExported", events.getFirst().name());
        assertEquals(HexFormat.of().formatHex(op), f.get("op_id"));
        assertEquals(HexFormat.of().formatHex(key), f.get("item_key"));
        assertEquals(asset.toBase58(), f.get("asset"));
        assertEquals(owner.toBase58(), f.get("owner"));
        assertEquals("1", f.get("version"));

        var ix = program.returnItem(owner, op, key, program.asset(key), new byte[32]);
        assertEquals(7, ix.getKeys().size());
        assertEquals(program.asset(key), ix.getKeys().get(3).getPublicKey());
        assertArrayEquals(new byte[] {121, (byte) 207, 89, 69, (byte) 234, 123, 106, 117}, java.util.Arrays.copyOf(ix.getData(), 8));
        assertEquals(8 + 16 + 32, ix.getData().length);
    }
}
