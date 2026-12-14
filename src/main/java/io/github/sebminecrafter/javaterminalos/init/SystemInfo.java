package io.github.sebminecrafter.javaterminalos.init;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class SystemInfo {
    private SystemInfo() {
    }

    public static void print() {
        Properties configuration;
        try {
            configuration = loadConfiguration();
        } catch (IOException e) {
            System.out.println("[INFO] Error loading configuration file");
            return;
        }
        System.out.printf("[INFO] %s %s%n",
                configuration.getProperty("name", "JavaTerminalOS"),
                configuration.getProperty("version", "unknown"));
        System.out.printf("[INFO] Kernel: %s %s%n",
                System.getProperty("os.name", "unknown"),
                System.getProperty("os.version", "unknown"));
        System.out.printf("[INFO] Architecture: %s%n", System.getProperty("os.arch", "unknown"));
        System.out.printf("[INFO] Java runtime: %s%n", System.getProperty("java.version", "unknown"));
    }

    private static Properties loadConfiguration() throws IOException {
        Properties configuration = new Properties();
        try (InputStream resource = SystemInfo.class.getResourceAsStream("/etc/javaterminalos/system.conf")) {
            if (resource != null)
                configuration.load(resource);
        }

        Path configurationPath = Path.of(System.getProperty("javaos.config", "/etc/javaterminalos/system.conf"));
        if (Files.isRegularFile(configurationPath)) {
            try (InputStream file = Files.newInputStream(configurationPath)) {
                configuration.load(file);
            }
        }
        return configuration;
    }
}