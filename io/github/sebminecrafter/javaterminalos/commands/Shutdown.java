package io.github.sebminecrafter.javaterminalos.commands;

import java.util.List;

import static io.github.sebminecrafter.javaterminalos.IO.println;
import io.github.sebminecrafter.javaterminalos.Main;

public class Shutdown implements JTOSCommand {
    @Override
    public int run(List<String> args) {
        println("Sending shutdown signal.");
        Main.currentInstance.stop();
        return 0;
    }
}