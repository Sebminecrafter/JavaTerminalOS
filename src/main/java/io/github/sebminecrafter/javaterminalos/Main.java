package io.github.sebminecrafter.javaterminalos;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.Properties;

import static io.github.sebminecrafter.javaterminalos.Formatters.formatInstant;
import static io.github.sebminecrafter.javaterminalos.IO.*;

/** Main class that runs the terminal and controls overall flow */
public class Main {
    public static final Instant startTime = Instant.now();

    public static Main currentInstance;
    public static Properties properties;
    public static boolean running = true;
    public static String cwd = null;
    public static String user = null;
    public static String hostname = null;
    public static String version = null;

    private int prevStatus = 0;
    private Commands commands = new Commands();
    private String prompt = null;

    static void main() {
        currentInstance = new Main();
        currentInstance.run();
    }

    public Main() {
        Properties props = new Properties();
        try (InputStream stream = Main.class.getResourceAsStream("/jtos.properties")) {
            if (stream != null)
                props.load(stream);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        properties = props;
        version = Main.properties.getProperty("version");
    }

    public void run() {
        setGlobals();

        println(properties.getProperty("welcome")
                .replace("%ver%", version)
                .replace("%copy%", properties.getProperty("copy"))
                .replace("%time%", formatInstant(startTime, "h:mm a, EEEE, LLLL dd, yyyy")));

        while (running) {
            setGlobals();
            String line = input(prompt, commands);
            if (line == null) {
                running = false;
                break;
            }
            String input = line.strip();
            prevStatus = commands.execute(input);
        }
    }

    public void stop() {
        println("[:] System shutting down...");
        BobberThread bobberThread = new BobberThread();
        bobberThread.start();

        clear();
        println("\r[:] Shutting down...");

        println("\r[:] Cleaning up variables...");
        currentInstance = null;
        commands = null;
        cwd = null;
        user = null;
        hostname = null;
        prompt = null;
        version = null;

        running = false;
        bobberThread.interrupt();

        println("[:] Goodbye!");
        System.exit(0);
    }

    private void setGlobals() {
        cwd = getPropertyOr("user.dir", "~");
        user = getPropertyOr("user.name", "user");
        hostname = getPropertyOr("java.vm.name", "machine");

        prompt = "\r" + (properties.getProperty("prompt")
                .replace("%user%", user)
                .replace("%hostname%", hostname)
                .replace("%dir%", cwd)
                .replace("%status%", (prevStatus != 0 ? String.valueOf(prevStatus) : ""))
                .stripLeading());
    }
}