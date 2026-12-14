package io.github.sebminecrafter.javaterminalos.commands;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static io.github.sebminecrafter.javaterminalos.IO.println;

public class Help implements JTOSCommand {
    private final Map<String, JTOSCommand> commands;
    private final Map<String, String> aliases;

    public Help(Map<String, JTOSCommand> commands, Map<String, String> aliases) {
        this.commands = commands;
        this.aliases = aliases;
    }

    @Override
    public int run(List<String> args) {
        println("Built-in commands: " + String.join(", ", new TreeMap<>(commands).keySet()));
        String aliasList = new TreeMap<>(aliases).entrySet().stream()
                .map(entry -> entry.getKey() + " -> " + entry.getValue())
                .collect(java.util.stream.Collectors.joining(", "));
        println("Aliases: " + aliasList);
        return 0;
    }
}