package io.github.sebminecrafter.javaterminalos;

import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.List;

import static io.github.sebminecrafter.javaterminalos.IO.*;
import io.github.sebminecrafter.javaterminalos.commands.*;

public class Commands
{
    private final Map<String, JTOSCommand> commands = new HashMap<>();
    private final Map<String, String> aliases = new HashMap<>();
    private final JTOSCommand unknown;

    public Commands() {
        // add commands
        commands.put("shutdown", new Shutdown());
        commands.put("clear", new Clear());
        commands.put("echo", new Echo());
        commands.put("uptime", new Uptime());
        // add aliases
        aliases.put("exit", "shutdown");
        aliases.put("print", "echo");
        // add "nonexistent" command ('Unknown command' message)
        unknown = new UnknownCommand();
    }

    public int execute(String input) {
        List<String> args = parse_args(input);
        if (args.isEmpty()) return 0;
        args.set(0, args.getFirst().toLowerCase());
        String program = args.getFirst();
        // if aliases has program, use it, otherwise keep
        program = aliases.getOrDefault(program, program);
        // get command or use 'Unknown command' if not found
        JTOSCommand cmd = commands.getOrDefault(program, unknown);
        return cmd.run(args);
    }

    public List<String> parse_args(String input) {
        ArrayList<String> args = new ArrayList<>();
        StringBuilder building = new StringBuilder();
        boolean nextIsEscaped = false;
        boolean inQuote = false;
        for (char c : input.toCharArray()) {
            if (c == ' ' && !inQuote) {
                args.add(building.toString());
                building = new StringBuilder();
                continue;
            } else if (c == '"') {
                if (!nextIsEscaped) {
                    inQuote = !inQuote;
                    continue;
                }
            }
            nextIsEscaped = (c == '\\' && !nextIsEscaped);
            if (!nextIsEscaped) building.append(c);
        }
        if (!building.isEmpty()) args.add(building.toString());
        return args;
    }


    static class UnknownCommand implements JTOSCommand {
        @Override
        public int run(List<String> args) {
            println("Unknown command: " + args.getFirst());
            return 1;
        }
    }
}