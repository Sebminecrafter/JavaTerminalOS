package io.github.sebminecrafter.javaterminalos.commands;

import java.util.List;

import static io.github.sebminecrafter.javaterminalos.IO.println;

public class Echo implements JTOSCommand {
    @Override
    public int run(List<String> args) {
        if (args.size() < 2) {
            println("");
        } else {
            println(String.join(" ", args.subList(1, args.size())));
        }
        return 0;
    }
}