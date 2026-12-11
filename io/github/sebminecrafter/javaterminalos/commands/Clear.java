package io.github.sebminecrafter.javaterminalos.commands;

import java.util.List;

import static io.github.sebminecrafter.javaterminalos.IO.clear;

public class Clear implements JTOSCommand {
    @Override
    public int run(List<String> args) {
        clear();
        return 0;
    }
}