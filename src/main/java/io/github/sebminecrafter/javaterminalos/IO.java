package io.github.sebminecrafter.javaterminalos;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.function.IntSupplier;

import org.jline.reader.Completer;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

public class IO {
    private static final ThreadLocal<InputStream> COMMAND_INPUT = new ThreadLocal<>();
    private static final ThreadLocal<OutputStream> COMMAND_OUTPUT = new ThreadLocal<>();
    private static LineReader lineReader;
    private static BufferedReader fallbackInput;

    public static void print(Object object) {
        write(object.toString());
    }

    public static void println(Object object) {
        write(object.toString() + System.lineSeparator());
    }

    public static void flush() {
        OutputStream output = COMMAND_OUTPUT.get();
        try {
            if (output == null) {
                System.out.flush();
            } else {
                output.flush();
            }
        } catch (IOException e) {
            throw new IllegalStateException("Unable to flush command output", e);
        }
    }

    public static void printAndFlush(Object object) {
        print(object);
        flush();
    }

    public static void clear() {
        printAndFlush("\033[H\033[2J");
    }

    public static char bobber(char previous) {
        return switch (previous) {
            case '/' -> '-';
            case '-' -> '\\';
            case '\\' -> '|';
            default -> '/';
        };
    }

    public static char bobber() {
        return bobber('/');
    }

    public static String input() {
        InputStream input = COMMAND_INPUT.get();
        if (input != null) {
            ByteArrayOutputStream line = new ByteArrayOutputStream();
            try {
                int next;
                while ((next = input.read()) != -1 && next != '\n') {
                    if (next != '\r')
                        line.write(next);
                }
                if (next == -1 && line.size() == 0)
                    return null;
                return line.toString(Charset.defaultCharset());
            } catch (IOException e) {
                throw new IllegalStateException("Unable to read command input", e);
            }
        }

        if (lineReader != null) {
            try {
                return lineReader.readLine();
            } catch (UserInterruptException e) {
                return "";
            } catch (EndOfFileException e) {
                return null;
            }
        }

        try {
            if (fallbackInput == null)
                fallbackInput = new BufferedReader(new InputStreamReader(System.in));
            return fallbackInput.readLine();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read terminal input", e);
        }
    }

    public static String input(String prompt, Completer completer) {
        if (lineReader == null) {
            try {
                Terminal terminal = TerminalBuilder.builder().system(true).build();
                lineReader = LineReaderBuilder.builder()
                        .terminal(terminal)
                        .completer(completer)
                        .build();
            } catch (IOException e) {
                errorln("Interactive input is unavailable; using line-based input: " + e.getMessage());
            }
        }
        if (lineReader != null) {
            try {
                return lineReader.readLine(prompt);
            } catch (UserInterruptException e) {
                return "";
            } catch (EndOfFileException e) {
                return null;
            }
        }

        printAndFlush(prompt);
        return input();
    }

    public static int withStreams(InputStream input, OutputStream output, IntSupplier action) {
        COMMAND_INPUT.set(input);
        COMMAND_OUTPUT.set(output);
        try {
            return action.getAsInt();
        } finally {
            COMMAND_INPUT.remove();
            COMMAND_OUTPUT.remove();
        }
    }

    public static void errorln(String message) {
        System.err.println(message);
    }

    private static void write(String value) {
        OutputStream output = COMMAND_OUTPUT.get();
        if (output == null) {
            System.out.print(value);
            return;
        }
        try {
            output.write(value.getBytes(Charset.defaultCharset()));
        } catch (IOException e) {
            throw new IllegalStateException("Unable to write command output", e);
        }
    }

    public static String getPropertyOr(String key, String or) {
        String prop = System.getProperty(key);
        if (prop == null || prop.equals("null")) {
            return or;
        }
        return prop;
    }
}