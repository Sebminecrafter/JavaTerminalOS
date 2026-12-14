package io.github.sebminecrafter.javaterminalos.init;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static io.github.sebminecrafter.javaterminalos.IO.*;

public final class Init {
    static void main() {
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        Path terminalJar = Path.of(System.getProperty("javaos.terminal.jar", "/usr/lib/javaterminalos/terminal.jar"));

        clear();

        println("[INFO] Starting JavaTerminalOS...");
        SystemInfo.print();

        if (Files.notExists(terminalJar)) {
            System.err.printf("[ERROR] JavaTerminalOS terminal jar not found: %s%n", terminalJar);
            powerOff();
            return;
        }

        try {
            System.out.printf("[INFO] Starting terminal: %s%n", terminalJar);
            int exitCode = new ProcessBuilder(java.toString(), "-jar", terminalJar.toString())
                    .inheritIO()
                    .start()
                    .waitFor();

            if (exitCode != 0) {
                System.err.printf("[ERROR] JavaTerminalOS terminal exited with status %d%n", exitCode);
            } else {
                println("[INFO] Terminal exited successfully");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            System.err.printf("[ERROR] Unable to start JavaTerminalOS terminal: %s%n", e.getMessage());
        }

        powerOff();
    }

    private static void powerOff() {
        clear();
        println("[INFO] Synchronizing filesystems...");
        try {
            new ProcessBuilder("/bin/sync").inheritIO().start().waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            System.err.println("[ERROR] Unable to synchronize disks: " + e.getMessage());
        }

        println("[INFO] Powering off...");
        try {
            new ProcessBuilder("/sbin/poweroff", "-f").inheritIO().start().waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            System.err.println("[ERROR] Unable to power off: " + e.getMessage());
        }
    }
}