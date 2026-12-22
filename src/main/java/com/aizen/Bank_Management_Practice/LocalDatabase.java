package com.aizen.Bank_Management_Practice;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** A private MySQL instance for this Windows demo. Never touches the installed service. */
final class LocalDatabase {
    private LocalDatabase() {}

    static void start() throws Exception {
        Path home = Path.of(System.getenv().getOrDefault("MYSQL_HOME", "C:\\Program Files\\MySQL\\MySQL Server 8.0"));
        String server = home.resolve("bin/mysqld.exe").toString();
        if (!Files.isRegularFile(Path.of(server))) {
            throw new IllegalStateException("Set MYSQL_HOME to MySQL Server 8.0 or configure BANK_DB_URL.");
        }
        Path folder = Path.of(Boolean.getBoolean("bank.test") ? "target/check-db" : Boolean.getBoolean("bank.showcase") ? ".showcase" : ".bank-demo").toAbsolutePath();
        Files.createDirectories(folder);
        Path data = folder.resolve("data");
        String base = "--basedir=" + home;
        String dir = "--datadir=" + data;
        if (!Files.exists(data.resolve("mysql"))) {
            Process init = new ProcessBuilder(server, "--no-defaults", "--initialize-insecure", base, dir,
                    "--skip-log-bin", "--innodb-buffer-pool-size=32M", "--console")
                    .redirectError(folder.resolve("init.log").toFile()).start();
            if (init.waitFor() != 0) throw new IllegalStateException("See " + folder.resolve("init.log"));
        }
        int port;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            port = socket.getLocalPort();
        }
        String admin = UUID.randomUUID().toString();
        String pass = UUID.randomUUID().toString();
        Path sql = Files.createTempFile(folder, "start-", ".sql");
        Files.writeString(sql, """
                ALTER USER 'root'@'localhost' IDENTIFIED BY '%s';
                CREATE DATABASE IF NOT EXISTS bank_demo;
                CREATE USER IF NOT EXISTS 'bank_demo'@'localhost' IDENTIFIED BY '%s';
                ALTER USER 'bank_demo'@'localhost' IDENTIFIED BY '%s';
                GRANT ALL ON bank_demo.* TO 'bank_demo'@'localhost';
                """.formatted(admin, pass, pass));
        Path log = folder.resolve("mysql.log");
        Process db = new ProcessBuilder(server, "--no-defaults", base, dir, "--bind-address=127.0.0.1",
                "--port=" + port, "--mysqlx=OFF", "--skip-log-bin", "--innodb-buffer-pool-size=32M",
                "--init-file=" + sql, "--console").redirectError(log.toFile()).start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (!db.isAlive()) return;
            try {
                ProcessBuilder stop = new ProcessBuilder(home.resolve("bin/mysqladmin.exe").toString(), "--no-defaults",
                        "--host=127.0.0.1", "--port=" + port, "--user=root", "shutdown");
                stop.environment().put("MYSQL_PWD", admin);
                stop.start().waitFor(12, TimeUnit.SECONDS);
                db.waitFor(5, TimeUnit.SECONDS);
            } catch (Exception e) {
                System.err.println("Check local MySQL process " + db.pid());
            }
            if (db.isAlive()) db.destroy();
        }));
        String url = "jdbc:mysql://127.0.0.1:" + port + "/bank_demo?connectTimeout=1200&connectionTimeZone=UTC";
        try {
            for (int i = 0; i < 120 && db.isAlive(); i++) {
                try (var connection = DriverManager.getConnection(url, "bank_demo", pass)) {
                    if (!connection.isValid(2)) continue;
                    System.setProperty("spring.datasource.url", url);
                    System.setProperty("spring.datasource.username", "bank_demo");
                    System.setProperty("spring.datasource.password", pass);
                    return;
                } catch (SQLException e) {
                    Thread.sleep(350);
                }
            }
            throw new IllegalStateException("Cannot start private MySQL. See " + log);
        } finally {
            Files.deleteIfExists(sql);
        }
    }
}
