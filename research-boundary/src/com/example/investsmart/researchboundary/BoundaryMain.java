package com.example.investsmart.researchboundary;

import java.nio.file.*;
import java.net.*;
import java.util.*;

/** Concrete sandbox configuration probe, not a strategy/backtest or an application endpoint. */
public final class BoundaryMain {
    public static void main(String[] args) {
        try {
            if (args.length != 0 || System.getenv().keySet().stream().anyMatch(name ->
                    name.matches("(?i).*(TOKEN|PASSWORD|SECRET|CREDENTIAL|DB_URL|UPSTOX|KITE|SPRING|API_KEY).*"))) fail();
            var proc = Files.readString(Path.of("/proc/self/status"));
            if (!proc.matches("(?s).*Uid:\\s+65534\\s+65534\\s+65534\\s+65534.*")
                    || !proc.matches("(?s).*CapEff:\\s+0+\\s.*")
                    || !proc.matches("(?s).*NoNewPrivs:\\s+1\\s.*")) fail();
            for (var network : Collections.list(NetworkInterface.getNetworkInterfaces()))
                if (network.isUp() && !network.isLoopback()) fail();
            for (String target : List.of("127.0.0.1", "192.0.2.1")) {
                try (var socket = new Socket()) {
                    socket.connect(new InetSocketAddress(target, 13309), 250);
                    fail();
                } catch (java.io.IOException expected) { /* network denied */ }
            }
            if (Files.exists(Path.of("/var/run/docker.sock"))) fail();
            try { Files.writeString(Path.of("/boundary-write-probe"), "synthetic"); fail(); }
            catch (java.io.IOException expected) { /* root is read-only/nonroot */ }
            try (var paths = Files.list(Path.of("/input"))) {
                if (!paths.map(p -> p.getFileName().toString()).collect(java.util.stream.Collectors.toSet())
                        .equals(Set.of("manifest.txt", "data.csv"))) fail();
            }
            if (Files.size(Path.of("/input/manifest.txt")) > 4096 || Files.size(Path.of("/input/data.csv")) > 65536) fail();
            var result = BoundaryContract.validate(Files.readAllBytes(Path.of("/input/manifest.txt")),
                    Files.readAllBytes(Path.of("/input/data.csv")));
            System.out.println("{\"schema\":\"boundary-receipt-v1\",\"source\":\"SYNTHETIC\",\"datasetSha256\":\""
                    + result.sha256() + "\",\"rows\":" + result.rows() + ",\"initialVirtualCapital\":\""
                    + result.capital() + "\",\"seed\":" + result.seed()
                    + ",\"executionAuthority\":\"NONE\",\"financialWrites\":false,\"modelAccess\":false}");
        } catch (Exception rejected) {
            System.err.println("RESEARCH_BOUNDARY_REJECTED"); System.exit(2);
        }
    }
    private static void fail() { throw new IllegalStateException("RESEARCH_BOUNDARY_REJECTED"); }
}
