import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.p2p.solanaj.core.Account;
import org.p2p.solanaj.core.Transaction;
import org.p2p.solanaj.programs.SystemProgram;
import org.p2p.solanaj.programs.TokenProgram;
import org.p2p.solanaj.rpc.RpcClient;

class SolanajProbe {
    public static void main(String[] args) throws Exception {
        if (!args[0].startsWith("http://127.0.0.1:")) {
            throw new IllegalArgumentException("Use the local validator only");
        }
        var api = new RpcClient(args[0]).getApi();
        var payer = read(args[2]);
        var mint = read(args[3]);
        var source = read(args[4]);
        var destination = read(args[5]);
        var tx = new Transaction();
        List<Account> signers = List.of(payer);
        var owner = payer.getPublicKey();
        var mintId = mint.getPublicKey();
        var sourceId = source.getPublicKey();
        var destId = destination.getPublicKey();
        switch (args[1]) {
            case "create" -> {
                tx.addInstruction(SystemProgram.createAccount(owner, mintId,
                        api.getMinimumBalanceForRentExemption(82), 82, TokenProgram.PROGRAM_ID));
                tx.addInstruction(TokenProgram.initializeMint(mintId, 0, owner, null));
                signers = List.of(payer, mint);
            }
            case "mint" -> {
                long rent = api.getMinimumBalanceForRentExemption(165);
                for (var address : List.of(sourceId, destId)) {
                    tx.addInstruction(SystemProgram.createAccount(owner, address, rent, 165, TokenProgram.PROGRAM_ID));
                    tx.addInstruction(TokenProgram.initializeAccount(address, mintId, owner));
                }
                tx.addInstruction(TokenProgram.mintTo(mintId, sourceId, owner, 10));
                signers = List.of(payer, source, destination);
            }
            case "transfer" -> tx.addInstruction(TokenProgram.transfer(sourceId, destId, 4, owner));
            case "burn" -> tx.addInstruction(TokenProgram.burn(destId, mintId, owner, 1));
            default -> throw new IllegalArgumentException("Unknown operation");
        }
        System.out.println(api.sendTransaction(tx, signers, null));
    }

    private static Account read(String path) throws Exception {
        return Account.fromJson(Files.readString(Path.of(path)));
    }
}
