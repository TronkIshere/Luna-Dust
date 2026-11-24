package lunadust.wire;

import lunadust.content.ContentJson;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class WireContractTest {
    public static void main(String[] args) throws Exception {
        var v0 = new WireContract(Path.of(args[1]));
        var v1 = new WireContract(Path.of(args[2]));
        var v2 = new WireContract(Path.of(args[3]));
        var cases = (List<?>) ContentJson.read(Files.readString(Path.of(args[0])));
        int count = 0;
        for (Object item : cases) {
            var fixture = (Map<?, ?>) item;
            var payload = (Map<?, ?>) fixture.get("value");
            String name = (String) fixture.get("name");
            boolean request = payload.get("type") instanceof String kind && kind.endsWith("_request");
            expect(v0, payload, request, (Boolean) fixture.get("v0"), name + " @ v0");
            expect(v1, payload, request, (Boolean) fixture.get("v1"), name + " @ v1");
            expect(v2, payload, request, (Boolean) fixture.get("v2"), name + " @ v2");
            count += 3;
        }
        System.out.println("PASS Java contracts: " + count + " version/fixture checks");
    }

    private static void expect(WireContract contract, Map<?, ?> value, boolean request,
                               boolean expected, String label) {
        boolean result = request ? contract.validRequest(value) : contract.validResponse(value);
        if (result != expected) {
            throw new AssertionError(label + ": expected " + expected + ", got " + result);
        }
    }
}
