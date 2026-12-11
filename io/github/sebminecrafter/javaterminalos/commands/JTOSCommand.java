package io.github.sebminecrafter.javaterminalos.commands;

import java.util.List;

public interface JTOSCommand {
    @SuppressWarnings("unused")
    int run(List<String> args);
}