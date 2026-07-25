import com.sun.net.httpserver.HttpServer;
import controller.CustomerController;
import controller.ItemController;
import controller.OrderController;
import database.Database;

import java.net.InetSocketAddress;

public class Main {
    public static void main(String[] args) throws Exception {
        int port = 8090;

        // ── 1. Auto-create tables, sequences and seed data ────────────────
        Database.initializeSchema();

        // ── 2. Build HTTP server ──────────────────────────────────────────
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/customer", new CustomerController());
        server.createContext("/item",     new ItemController());
        server.createContext("/order",    new OrderController());

        server.setExecutor(null); // default single-threaded executor

        // ── 3. Graceful shutdown hook ─────────────────────────────────────
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\n[POS-JDBC] Shutting down server...");
            server.stop(0);
        }));

        // ── 4. Start ──────────────────────────────────────────────────────
        server.start();

        System.out.println("╔══════════════════════════════════════════════════════╗");
        System.out.println("║      POS System (JDBC + PostgreSQL) — Running        ║");
        System.out.println("╠══════════════════════════════════════════════════════╣");
        System.out.println("║  Port   : " + port + "                                       ║");
        System.out.println("║  DB URL : jdbc:postgresql://localhost:5432/pos_system ║");
        System.out.println("║                                                      ║");
        System.out.println("║  Endpoints:                                          ║");
        System.out.println("║  GET/POST/PUT/DELETE  http://localhost:" + port + "/customer ║");
        System.out.println("║  GET/POST/PUT/DELETE  http://localhost:" + port + "/item     ║");
        System.out.println("║  GET/POST             http://localhost:" + port + "/order    ║");
        System.out.println("╚══════════════════════════════════════════════════════╝");
    }
}
