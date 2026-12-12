package io.github.sebminecrafter.javaterminalos.commands;

import io.github.sebminecrafter.javaterminalos.Main;

import static io.github.sebminecrafter.javaterminalos.Formatters.formatDuration;
import static io.github.sebminecrafter.javaterminalos.IO.println;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

public class Uptime implements JTOSCommand {
    @Override
    public int run(List<String> args) {
        Duration duration = Duration.between(Main.startTime, Instant.now());
        println("Uptime: " + formatDuration(duration, "D'd' h'h' m'm' s's'"));
        return 0;
    }
}
