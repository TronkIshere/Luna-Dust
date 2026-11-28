package lunadust.server.chain.solana;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.server.chain.BlockchainPort;
import lunadust.server.chain.WeaponChain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.p2p.solanaj.core.Account;
import org.p2p.solanaj.core.AccountMeta;
import org.p2p.solanaj.core.PublicKey;
import org.p2p.solanaj.core.Transaction;
import org.p2p.solanaj.core.TransactionInstruction;
import org.p2p.solanaj.utils.Base58;

@EnabledIfEnvironmentVariable(named="LUNA_WEAPON_MARKET_DEVNET",matches="true")
class WeaponMarketDevnetTest {
    @Test void weaponSaleAndDepositFinalizeOnDevnet() throws Exception {
        var adapter = new SolanaChainAdapter(SolanaChainAdapter.DEVNET,true,System.getenv("LUNA_SOLANA_DEVNET_KEYPAIR"),
                System.getenv("LUNA_SOLANA_DEVNET_MINT"),"TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb",0);
        var rpc = new SolanaRpc(SolanaChainAdapter.DEVNET);
        var seller = new Account();
        var buyer = new Account();
        String artist = new Account().getPublicKeyBase58();
        String s = seller.getPublicKeyBase58(), b = buyer.getPublicKeyBase58();
        String tag = UUID.randomUUID().toString();
        land(adapter,tag+"-fees",BlockchainPort.Kind.DEVNET_SOL,Map.of("to",b,"amount",12000000));
        land(adapter,tag+"-stock",BlockchainPort.Kind.MINT,Map.of("owner",b,"amount",101));
        String key = "weapon:" + tag;
        String asset = adapter.assetAddress(key);
        land(adapter,key,BlockchainPort.Kind.WEAPON_MINT,Map.of("asset",asset,"owner",s,"template","knight_sword","metadata","knight_longsword",
                "attributes",Map.of("damage","[6,11]","crit","3","history",tag)));
        assertEquals(s,adapter.assetOwner(asset));
        System.out.println("DEVNET weapon "+asset);
        var sale = new WeaponChain.Sale(tag,asset,s,b,artist,100);
        var plan = adapter.saleInstructions(sale);
        String saleSignature = send(adapter,rpc,List.of(buyer,seller),plan);
        assertTrue(adapter.finalized(saleSignature,plan));
        assertFalse(adapter.finalized(saleSignature,adapter.saleInstructions(new WeaponChain.Sale(tag,asset,s,b,artist,101))));
        assertEquals(b,adapter.assetOwner(asset));
        assertEquals(1,adapter.balance(b));
        assertEquals(95,adapter.balance(s));
        assertEquals(3,adapter.balance(artist));
        System.out.println("DEVNET sale "+saleSignature+" seller=95 royalty=3 fee=1 burn=1");
        var deposit = adapter.depositInstructions(asset,b);
        String depositSignature = send(adapter,rpc,List.of(buyer),deposit);
        assertTrue(adapter.finalized(depositSignature,deposit));
        assertEquals(adapter.depositAddress(asset,b),adapter.assetOwner(asset));
        System.out.println("DEVNET deposit "+depositSignature);
        var burn = adapter.conversionInstructions(b,1);
        String conversion = send(adapter,rpc,List.of(buyer),burn);
        assertTrue(adapter.finalized(conversion,burn));
        land(adapter,"convert:"+conversion,BlockchainPort.Kind.DEVNET_SOL,Map.of("to",b,"amount",100000));
        assertEquals(0,adapter.balance(b));
        System.out.println("DEVNET conversion burn "+conversion);
    }

    private static void land(SolanaChainAdapter adapter,String key,BlockchainPort.Kind kind,Map<String,Object> payload) throws Exception {
        var attempt = adapter.submit(new BlockchainPort.Intent(key,kind,payload));
        assertNotEquals(BlockchainPort.Status.FAILED,attempt.status(),kind+" "+attempt.id());
        await(adapter,attempt.id());
        System.out.println("DEVNET "+kind+" "+attempt.id());
    }

    private static String send(SolanaChainAdapter adapter,SolanaRpc rpc,List<Account> signers,List<WeaponChain.Instruction> plan) throws Exception {
        var tx = new Transaction();
        plan.forEach(ix -> tx.addInstruction(new TransactionInstruction(new PublicKey(ix.program()),ix.accounts().stream()
                .map(k -> new AccountMeta(new PublicKey(k.address()),k.signer(),k.writable())).toList(), Base58.decode(ix.data()))));
        var block = (Map<?,?>)((Map<?,?>)rpc.call("getLatestBlockhash",List.of(Map.of("commitment","confirmed")))).get("value");
        tx.setRecentBlockHash((String)block.get("blockhash"));
        tx.sign(signers);
        String signature = (String)rpc.call("sendTransaction",List.of(java.util.Base64.getEncoder().encodeToString(tx.serialize()),
                Map.of("encoding","base64","preflightCommitment","confirmed")));
        await(adapter,signature);
        return signature;
    }

    private static void await(SolanaChainAdapter adapter,String signature) throws Exception {
        for (int i=0;i<60;i++) {
            var state=adapter.status(signature);
            if (state==BlockchainPort.Status.FINALIZED) return;
            assertNotEquals(BlockchainPort.Status.FAILED,state,signature);
            assertNotEquals(BlockchainPort.Status.EXPIRED,state,signature);
            Thread.sleep(1500);
        }
        fail("Unconfirmed devnet transaction "+signature);
    }
}
