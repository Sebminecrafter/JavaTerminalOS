package io.github.sebminecrafter.javaterminalos;

import java.text.SimpleDateFormat;
import java.util.Scanner;

public class IO
{
    public static void print(Object object) {
        System.out.print(object.toString());
    }

    public static void println(Object object) {
        System.out.println(object.toString());
    }

    public static void flush() {
        System.out.flush();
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
            case '/'  -> '-';
            case '-'  -> '\\';
            case '\\' -> '|';
            default   -> '/';
        };
    }

    public static char bobber() {
        return bobber('/');
    }

    public static String input() {
        Scanner scanner = new Scanner(System.in);
        return scanner.nextLine();
    }

    public static String formatTime(String format) {
        return new SimpleDateFormat(format)
                .format(Main.time);
    }

    public static String getPropertyOr(String key, String or) {
        String prop = System.getProperty(key);
        if (prop == null || prop.equals("null")) {
            return or;
        }
        return prop;
    }
}