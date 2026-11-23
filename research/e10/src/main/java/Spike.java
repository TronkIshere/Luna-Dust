import java.io.File;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.testcontainers.postgresql.PostgreSQLContainer;

public final class Spike {
    public static void main(String[] args) throws Exception {
        try (var pg = new PostgreSQLContainer("postgres:18.7")) {
            pg.start();
            String url = pg.getJdbcUrl();
            String user = pg.getUsername();
            String secret = pg.getPassword();
            try (var query = DriverManager.getConnection(url, user, secret);
                 var pool = Executors.newFixedThreadPool(10)) {
                try (var statement = query.createStatement()) {
                    statement.execute("""
                        create table commands (id int primary key);
                        create table effects (id int references commands, amount int not null);
                        create table receipts (id int references commands);
                        """);
                }
                var jobs = new java.util.ArrayList<java.util.concurrent.Future<Void>>();
                for (int i = 0; i < 250; ++i) {
                    int run = i;
                    jobs.add(pool.submit(() -> {
                        int key = run * 4;
                        Worker.apply(url, user, secret, key, "");
                        Worker.apply(url, user, secret, key, "");
                        invariant(url, user, secret, key, 1);
                        try (var contenders = Executors.newFixedThreadPool(2)) {
                            var ready = new CountDownLatch(2);
                            var go = new CountDownLatch(1);
                            java.util.concurrent.Callable<Void> action = () -> {
                                ready.countDown();
                                go.await();
                                Worker.apply(url, user, secret, key + 1, "");
                                return null;
                            };
                            var first = contenders.submit(action);
                            var second = contenders.submit(action);
                            require(ready.await(15, TimeUnit.SECONDS), "Contenders did not start");
                            go.countDown();
                            first.get();
                            second.get();
                        }
                        invariant(url, user, secret, key + 1, 1);
                        crash(url, user, secret, key + 2, "after", 22);
                        invariant(url, user, secret, key + 2, 1);
                        Worker.apply(url, user, secret, key + 2, "");
                        invariant(url, user, secret, key + 2, 1);
                        crash(url, user, secret, key + 3, "mid", 21);
                        invariant(url, user, secret, key + 3, 0);
                        Worker.apply(url, user, secret, key + 3, "");
                        invariant(url, user, secret, key + 3, 1);
                        return null;
                    }));
                }
                for (var job : jobs) {
                    job.get();
                }
                try (var stmt = query.createStatement();
                     var result = stmt.executeQuery("select count(*), sum(amount) from effects")) {
                    require(result.next() && result.getInt(1) == 1000
                            && result.getInt(2) == 1000, "Aggregate invariant failed");
                }
            }
        }
        System.out.println("250 sequential duplicates + 250 concurrent duplicates");
        System.out.println("250 process crashes after commit + 250 process crashes mid-transaction");
        System.out.println("1000/1000 runs: duplicate effects=0, partial writes=0");
    }

    private static void crash(String url, String user, String secret, int key, String fault,
                              int expectedCode) throws Exception {
        var java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        var classes = Path.of(Worker.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        var jdbc = Path.of(org.postgresql.Driver.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        var process = new ProcessBuilder(java, "-cp", classes + File.pathSeparator + jdbc,
                "Worker", url, user, secret, Integer.toString(key), fault)
                .redirectError(ProcessBuilder.Redirect.INHERIT)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start();
        if (!process.waitFor(30, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IllegalStateException("Worker did not finish");
        }
        require(process.exitValue() == expectedCode, "Unexpected worker exit: " + process.exitValue());
    }

    private static void invariant(String url, String user, String secret, int key, int expected)
            throws Exception {
        try (var db = DriverManager.getConnection(url, user, secret);
             var stmt = db.prepareStatement("""
                 select (select count(*) from commands where id = ?),
                        (select count(*) from effects where id = ?),
                        (select count(*) from receipts where id = ?)
                 """)) {
            for (int column = 1; column <= 3; ++column) {
                stmt.setInt(column, key);
            }
            try (var row = stmt.executeQuery()) {
                require(row.next() && row.getInt(1) == expected && row.getInt(2) == expected
                                && row.getInt(3) == expected,
                        "Database invariant failed for key " + key);
            }
        }
    }

    private static void require(boolean valid, String message) {
        if (!valid) {
            throw new IllegalStateException(message);
        }
    }
}
