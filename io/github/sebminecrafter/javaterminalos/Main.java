package io.github.sebminecrafter.javaterminalos;

import java.time.Instant;

import static io.github.sebminecrafter.javaterminalos.Formatters.formatInstant;
import static io.github.sebminecrafter.javaterminalos.IO.*;

/** Main class that runs the terminal and controls overall flow */
public class Main
{
    /** Prompt format sets the format of the terminal prompt<br>
     * and can use %user%, %hostname%, %status%, and %dir% placeholders */
    private static final String PROMPT_FORMAT = "%status% %user%@%hostname% | %dir% > ";

    public static final Instant startTime = Instant.now();

    public static Main currentInstance;
    public static boolean running = true;
    public static Instant time = Instant.now();
    public static String cwd = null;
    public static String user = null;
    public static String hostname = null;

    private int prevStatus = 0;
    private Commands commands = new Commands();
    private String prompt = null;

    static void main() {
        currentInstance = new Main();
        currentInstance.run();
    }

    public void run() {
        setGlobals();

        println("""
                JavaTerminalOS
                (c) Sebminecrafter 2026
                It is\s""" + formatInstant(time, "h:mm a, EEEE, LLLL dd, yyyy."));

        while (running) {
            setGlobals();
            printAndFlush(prompt);
            String input = input().strip();
            prevStatus = commands.execute(input);
        }
    }

    public void stop() {
        println("System shutting down...");
        BobberThread bobberThread = new BobberThread();
        bobberThread.start();

        clear();
        println("\r[:] Shutting down...");

        println("\r[:] Cleaning up variables...");
        currentInstance = null;
        commands = null;

        running = false;
        bobberThread.interrupt();

        println("[:] Goodbye!");
        System.exit(0);
    }

    private void setGlobals() {
        cwd = getPropertyOr("user.dir", "~");
        user = getPropertyOr("user.name", "user");
        hostname = getPropertyOr("java.vm.name", "machine");
        time = Instant.now();

        prompt = "\r" + (
                PROMPT_FORMAT
                .replace("%user%", user)
                .replace("%hostname%", hostname)
                .replace("%dir%", cwd)
                .replace("%status%", (prevStatus != 0 ? String.valueOf(prevStatus) : ""))
                .stripLeading()
        );
    }
}