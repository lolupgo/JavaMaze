package maze;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Single-owner console reader. A background daemon reads complete lines into
 * a queue so an animation can poll for pause/resume commands without creating
 * a second reader that competes with the menu.
 */
public final class ConsoleInput {
    private static final String END_OF_INPUT = "\u0000<END-OF-INPUT>";

    private final BufferedReader reader;
    private final PrintStream prompts;
    private final BlockingQueue<String> lines = new LinkedBlockingQueue<>();
    private volatile boolean endOfInput;

    public ConsoleInput() {
        this(new InputStreamReader(System.in, StandardCharsets.UTF_8), System.out);
    }

    ConsoleInput(Reader reader, PrintStream prompts) {
        this.reader = new BufferedReader(reader);
        this.prompts = prompts;
        Thread inputThread = new Thread(this::readLoop, "maze-console-input");
        inputThread.setDaemon(true);
        inputThread.start();
    }

    public String readLine(String prompt) {
        prompts.print(prompt);
        prompts.flush();
        try {
            String line = lines.take();
            if (line.equals(END_OF_INPUT)) {
                endOfInput = true;
                return "";
            }
            return line;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Console input was interrupted.", ex);
        }
    }

    /** Returns a line within the timeout, or null when no command was entered. */
    public String pollLine(long timeoutMillis) {
        try {
            String line = lines.poll(Math.max(0, timeoutMillis), TimeUnit.MILLISECONDS);
            if (line == null) {
                return null;
            }
            if (line.equals(END_OF_INPUT)) {
                endOfInput = true;
                return "";
            }
            return line;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Console input was interrupted.", ex);
        }
    }

    public boolean isEndOfInput() {
        return endOfInput;
    }

    private void readLoop() {
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.put(line);
            }
        } catch (IOException ex) {
            // Treat an input failure like end-of-input; the menu can exit cleanly.
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } finally {
            lines.offer(END_OF_INPUT);
        }
    }
}
