package io.github.sebminecrafter.javaterminalos;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicReference;

import static io.github.sebminecrafter.javaterminalos.IO.*;
import io.github.sebminecrafter.javaterminalos.commands.*;
import org.jline.reader.Candidate;
import org.jline.reader.Completer;
import org.jline.reader.LineReader;
import org.jline.reader.ParsedLine;

public class Commands implements Completer {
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
        commands.put("help", new Help(commands, aliases));
        // add "nonexistent" command ('Unknown command' message)
        unknown = new UnknownCommand();
    }

    public int execute(String input) {
        List<ShellCommand> pipeline;
        try {
            pipeline = parseShell(input);
        } catch (IllegalArgumentException e) {
            errorln("Syntax error: " + e.getMessage());
            return 2;
        }

        byte[] pipelineInput = new byte[0];
        int status = 0;
        for (ShellCommand command : pipeline) {
            try {
                byte[] commandInput = command.inputFile() == null
                        ? pipelineInput
                        : Files.readAllBytes(resolvePath(command.inputFile()));
                StageResult result = runStage(new ArrayList<>(command.arguments()), commandInput);
                status = result.status();

                if (command.outputFile() != null) {
                    Path output = resolvePath(command.outputFile());
                    if (command.append()) {
                        Files.write(output, result.output(), StandardOpenOption.CREATE,
                                StandardOpenOption.WRITE, StandardOpenOption.APPEND);
                    } else {
                        Files.write(output, result.output(), StandardOpenOption.CREATE,
                                StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
                    }
                    pipelineInput = new byte[0];
                } else {
                    pipelineInput = result.output();
                }
            } catch (IOException e) {
                errorln("I/O error: " + e.getMessage());
                return 1;
            }
        }
        return status;
    }

    private StageResult runStage(List<String> args, byte[] input) throws IOException {
        if (args.isEmpty())
            return new StageResult(0, new byte[0]);

        String program = args.getFirst().toLowerCase();
        String alias = aliases.get(program);
        if (alias != null) {
            args.set(0, alias);
            program = alias;
        }

        JTOSCommand command = commands.get(program);
        if (command != null) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            int status = withStreams(new ByteArrayInputStream(input), output, () -> command.run(args));
            return new StageResult(status, output.toByteArray());
        }

        try {
            return runExternal(args, input);
        } catch (IOException e) {
            if (e.getMessage() != null && (e.getMessage().contains("error=2")
                    || e.getMessage().contains("No such file or directory")))
                return new StageResult(unknown.run(args), new byte[0]);
            throw e;
        }
    }

    private StageResult runExternal(List<String> args, byte[] input) throws IOException {
        Process process = new ProcessBuilder(args)
                .directory(Path.of(Main.cwd).toFile())
                .redirectError(ProcessBuilder.Redirect.INHERIT)
                .start();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        AtomicReference<IOException> readError = new AtomicReference<>();
        AtomicReference<IOException> writeError = new AtomicReference<>();
        Thread outputReader = Thread.ofVirtual().start(() -> {
            try (InputStream stream = process.getInputStream()) {
                stream.transferTo(output);
            } catch (IOException e) {
                readError.set(e);
            }
        });
        Thread inputWriter = Thread.ofVirtual().start(() -> {
            try (OutputStream processInput = process.getOutputStream()) {
                processInput.write(input);
            } catch (IOException e) {
                writeError.set(e);
            }
        });

        try {
            int status = process.waitFor();
            outputReader.join();
            inputWriter.join();
            if (readError.get() != null)
                throw readError.get();
            if (writeError.get() != null && !isClosedPipe(writeError.get()))
                throw writeError.get();
            return new StageResult(status, output.toByteArray());
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            return new StageResult(130, output.toByteArray());
        }
    }

    private static boolean isClosedPipe(IOException exception) {
        String message = exception.getMessage();
        return message != null && (message.contains("Broken pipe")
                || message.contains("Pipe closed")
                || message.contains("The pipe is being closed")
                || message.contains("The pipe has been ended"));
    }

    private static Path resolvePath(String path) {
        Path currentDirectory = Main.cwd == null ? Path.of("") : Path.of(Main.cwd);
        return currentDirectory.resolve(path).normalize();
    }

    private List<ShellCommand> parseShell(String input) {
        List<Token> tokens = tokenize(input);
        List<ShellCommand> pipeline = new ArrayList<>();
        List<String> arguments = new ArrayList<>();
        String inputFile = null;
        String outputFile = null;
        boolean append = false;

        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);
            switch (token.type()) {
                case WORD -> arguments.add(token.value());
                case PIPE -> {
                    if (arguments.isEmpty())
                        throw new IllegalArgumentException("missing command before '|'");
                    pipeline.add(new ShellCommand(List.copyOf(arguments), inputFile, outputFile, append));
                    arguments.clear();
                    inputFile = null;
                    outputFile = null;
                    append = false;
                }
                case INPUT, OUTPUT, APPEND -> {
                    if (i + 1 >= tokens.size() || tokens.get(i + 1).type() != TokenType.WORD)
                        throw new IllegalArgumentException("expected a file name after '" + token.value() + "'");
                    String file = tokens.get(++i).value();
                    if (token.type() == TokenType.INPUT) {
                        if (inputFile != null)
                            throw new IllegalArgumentException("multiple input redirections");
                        inputFile = file;
                    } else {
                        if (outputFile != null)
                            throw new IllegalArgumentException("multiple output redirections");
                        outputFile = file;
                        append = token.type() == TokenType.APPEND;
                    }
                }
            }
        }

        if (!tokens.isEmpty()) {
            if (arguments.isEmpty())
                throw new IllegalArgumentException("missing command after '|'");
            pipeline.add(new ShellCommand(List.copyOf(arguments), inputFile, outputFile, append));
        }
        return pipeline;
    }

    private List<Token> tokenize(String input) {
        List<Token> tokens = new ArrayList<>();
        StringBuilder word = new StringBuilder();
        boolean escaped = false;
        boolean quoted = false;
        boolean started = false;

        for (int i = 0; i < input.length(); i++) {
            char current = input.charAt(i);
            if (escaped) {
                word.append(current);
                escaped = false;
                continue;
            }
            if (current == '\\') {
                escaped = true;
                started = true;
                continue;
            }
            if (current == '"') {
                quoted = !quoted;
                started = true;
                continue;
            }
            if (!quoted && Character.isWhitespace(current)) {
                addWord(tokens, word, started);
                started = false;
                continue;
            }
            if (!quoted && (current == '|' || current == '<' || current == '>')) {
                addWord(tokens, word, started);
                started = false;
                if (current == '|') {
                    tokens.add(new Token(TokenType.PIPE, "|"));
                } else if (current == '<') {
                    tokens.add(new Token(TokenType.INPUT, "<"));
                } else if (i + 1 < input.length() && input.charAt(i + 1) == '>') {
                    tokens.add(new Token(TokenType.APPEND, ">>"));
                    i++;
                } else {
                    tokens.add(new Token(TokenType.OUTPUT, ">"));
                }
                continue;
            }
            word.append(current);
            started = true;
        }

        if (escaped)
            word.append('\\');
        if (quoted)
            throw new IllegalArgumentException("unclosed double quote");
        addWord(tokens, word, started);
        return tokens;
    }

    private static void addWord(List<Token> tokens, StringBuilder word, boolean started) {
        if (started) {
            tokens.add(new Token(TokenType.WORD, word.toString()));
            word.setLength(0);
        }
    }

    @Override
    public void complete(LineReader reader, ParsedLine line, List<Candidate> candidates) {
        String word = line.word();
        boolean commandPosition = isCommandPosition(line);
        Set<String> suggestions = new TreeSet<>();
        if (commandPosition) {
            suggestions.addAll(commands.keySet());
            suggestions.addAll(aliases.keySet());
        }
        if (!word.isEmpty() || !commandPosition)
            suggestions.addAll(fileCompletions(word));
        for (String suggestion : suggestions) {
            if (suggestion.startsWith(word))
                candidates.add(new Candidate(suggestion));
        }
    }

    private boolean isCommandPosition(ParsedLine line) {
        int wordStart = Math.max(0, line.cursor() - line.wordCursor());
        try {
            List<Token> preceding = tokenize(line.line().substring(0, wordStart));
            return preceding.isEmpty() || preceding.getLast().type() == TokenType.PIPE;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private List<String> fileCompletions(String word) {
        int separator = Math.max(word.lastIndexOf('/'), word.lastIndexOf('\\'));
        String directoryPart = separator < 0 ? "" : word.substring(0, separator + 1);
        String filePart = word.substring(separator + 1);
        Path directory = resolvePath(directoryPart.isEmpty() ? "." : directoryPart);
        try (var entries = Files.list(directory)) {
            return entries
                    .filter(entry -> entry.getFileName().toString().startsWith(filePart))
                    .sorted(Comparator.comparing(entry -> entry.getFileName().toString()))
                    .map(entry -> directoryPart + entry.getFileName()
                            + (Files.isDirectory(entry) ? "/" : ""))
                    .toList();
        } catch (IOException e) {
            errorln("Unable to complete paths in '" + directory + "': " + e.getMessage());
            return List.of();
        }
    }

    static class UnknownCommand implements JTOSCommand {
        @Override
        public int run(List<String> args) {
            println("Unknown command: " + args.getFirst());
            return 1;
        }
    }

    private enum TokenType {
        WORD, PIPE, INPUT, OUTPUT, APPEND
    }

    private record Token(TokenType type, String value) {
    }

    private record ShellCommand(List<String> arguments, String inputFile, String outputFile, boolean append) {
    }

    private record StageResult(int status, byte[] output) {
    }
}