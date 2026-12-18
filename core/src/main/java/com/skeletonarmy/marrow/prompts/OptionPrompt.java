package com.skeletonarmy.marrow.prompts;

import com.skeletonarmy.marrow.internal.Button;

public class OptionPrompt<T> extends Prompt<T> {
    private final String header;
    private final T[] options;
    private int cursorIndex = 0;

    @SafeVarargs
    public OptionPrompt(String header, T... options) {
        if (header == null || header.isEmpty()) throw new IllegalArgumentException("Header cannot be empty.");
        if (options == null || options.length == 0)
            throw new IllegalArgumentException("Options cannot be null or empty.");
        for (T option : options) {
            if (option == null) throw new IllegalArgumentException("Option cannot be null.");
        }

        this.header = header;
        this.options = options.clone();
    }

    @SuppressWarnings("unchecked")
    public OptionPrompt(String header, Class<? extends Enum<?>> options) {
        this(header, (T[]) requireEnumValues(options));
    }

    private static Object[] requireEnumValues(Class<? extends Enum<?>> options) {
        if (options == null) throw new IllegalArgumentException("Option cannot be null.");
        return options.getEnumConstants();
    }

    @Override
    public T process() {
        addLine("=== " + header + " ===");
        addLine("");

        for (int i = 0; i < options.length; i++) {
            String cursor = (i == cursorIndex) ? " <" : "";
            addLine(" - " + options[i] + cursor);
        }

        double speedup = Math.max(2, options.length / 20);
        if (pressAndHold(Button.DPAD_UP, 500, 500, speedup)) {
            cursorIndex = (cursorIndex - 1 + options.length) % options.length;
        } else if (pressAndHold(Button.DPAD_DOWN, 500, 500, speedup)) {
            cursorIndex = (cursorIndex + 1) % options.length;
        }

        if (justPressed(Button.A)) {
            return options[cursorIndex];
        }

        return null;
    }
}
