package ui;

import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Locale;

// ---------------------------------------------------------------------
// Utils.java - console input/output helpers.
// ---------------------------------------------------------------------
public class Utils {

    private static BufferedReader keyboard = new BufferedReader(new InputStreamReader(System.in));

    // Prints the prompt and reads one line.
    public static String readLine(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        try {
            String s = keyboard.readLine();
            if (s == null) {          // input ended (Ctrl+Z / Ctrl+D)
                System.out.println("\nInput closed. Goodbye.");
                System.exit(0);
            }
            return s;
        } catch (IOException e) {
            return "";
        }
    }

    public static String readNonEmpty(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (!s.isEmpty()) {
                return s;
            }
            System.out.println("  Value cannot be empty.");
        }
    }

    // Reads an integer between low and high. Returns after valid input.
    public static int readInt(String prompt, int low, int high) {
        while (true) {
            String s = readLine(prompt);
            try {
                int value = Integer.parseInt(s);
                if (value >= low && value <= high) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // fall through to the message below
            }
            System.out.println("  Please enter a number between " + low + " and " + high + ".");
        }
    }

    public static boolean confirm(String prompt) {
        String s = readLine(prompt + " (y/n): ");
        return !s.isEmpty() && (s.charAt(0) == 'y' || s.charAt(0) == 'Y');
    }

    // Password input without echo (nothing is shown while typing).
    // Some IDE consoles do not support this, so we fall back to a normal line.
    public static String readPassword(String prompt) {
        Console console = System.console();
        if (console == null) {
            return readLine(prompt);
        }
        char[] chars = console.readPassword(prompt);
        if (chars == null) {
            return "";
        }
        return new String(chars);
    }

    public static void pause() {
        readLine("\nPress Enter to continue...");
    }

    public static void clearScreen() {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("windows")) {
                new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
            } else {
                System.out.print("\033[H\033[2J");
                System.out.flush();
            }
        } catch (Exception e) {
            // if clearing fails, just continue
        }
    }

    // Cuts long text so table columns stay aligned.
    public static String fit(String s, int width) {
        if (s.length() > width) {
            return s.substring(0, width - 1) + "~";
        }
        return s;
    }

    // Number with 2 decimals, e.g. 5.00
    public static String money(double value) {
        return String.format(Locale.US, "%.2f", value);
    }
}
