package com.skeletonarmy.marrow.settings;

import com.skeletonarmy.marrow.internal.JsonHandler;
import java.util.HashMap;
import java.util.Map;

public final class Settings {
    private static final Map<String, Object> savedData = new HashMap<>(); // Saved to file
    private static final Map<String, Object> sessionData = new HashMap<>(); // Not saved
    private static boolean loaded = false;
    private static final JsonHandler jsonUtils = new JsonHandler("settings.json");

    private Settings() {}

    /**
     * Wipes all saved settings from memory and deletes the content of the file.
     */
    public static void clear() {
        ensureLoaded();
        savedData.clear();
        sessionData.clear();
        save();
    }

    /**
     * Saves all currently loaded settings to file.
     */
    public static void save() {
        ensureLoaded();
        jsonUtils.save(savedData);
    }

    /**
     * Stores a value under the specified key and immediately saves to file.
     *
     * @param key   the case-insensitive key
     * @param value the value to store
     */
    public static void set(String key, Object value) {
        set(key, value, true);
    }

    /**
     * Stores a value under the specified key.
     * Saves the settings to file if {@code save} is true.
     *
     * @param key   case-insensitive key
     * @param value value to store
     * @param save  whether to save to file immediately
     */
    public static void set(String key, Object value, boolean save) {
        ensureLoaded();
        key = key.toLowerCase();
        Object valueToStore = (value instanceof Enum<?>) ? ((Enum<?>) value).name() : value;

        if (save) {
            savedData.put(key, valueToStore);
            save();
        } else {
            sessionData.put(key, valueToStore);
        }
    }

    /**
     * Retrieves a typed setting, inferring the type from {@code defaultValue}.
     *
     * <p>Returns {@code null} if {@code defaultValue} is {@code null}.
     *
     * @param key          the case-insensitive key
     * @param defaultValue value to return if missing, incompatible, or {@code null}
     * @param <T>          generic type
     * @return the value cast to {@code T}, or {@code defaultValue}
     * @deprecated Use {@link #get(String, Class, Object)} instead, inferring the type from
     *             {@code defaultValue} is not type-safe, you can get the old type-unsafe behavior using {@link #getRaw(String, Object)}
     */
    @Deprecated(since = "1.2.6", forRemoval = false)
    @SuppressWarnings({"unchecked"})
    public static <T> T get(String key, T defaultValue) {
        if (defaultValue == null) {
            return null;
        }

        Class<T> type = (defaultValue instanceof Enum<?>)
                ? (Class<T>) ((Enum<?>) defaultValue).getDeclaringClass()
                : (Class<T>) defaultValue.getClass();

        return get(key, type, defaultValue);
    }

    /**
     * Retrieves a setting of the given type, checking session overrides before saved values.
     *
     * <p>Handles direct matches, enum names from strings, and basic number conversions.
     *
     * @param key          the case-insensitive key
     * @param type         the desired type
     * @param defaultValue value to return if missing or conversion fails (must not be {@code null})
     * @param <T>          generic type
     * @return             the value cast to {@code T}, or {@code defaultValue}
     *
     * @throws IllegalArgumentException if {@code defaultValue} is {@code null}
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static <T> T get(String key, Class<T> type, T defaultValue) {
        ensureLoaded();

        if (defaultValue == null) {
            throw new IllegalArgumentException("[Marrow]: Default value of `get` cannot be null");
        }

        key = key.toLowerCase();
        Object raw = sessionData.containsKey(key) ? sessionData.get(key) : savedData.get(key);
        if (raw == null) {
            return defaultValue;
        }

        if (type.isInstance(raw)) {
            return type.cast(raw);
        }

        if (type.isEnum() && raw instanceof String) {
            Class<? extends Enum> enumClass = type.asSubclass(Enum.class);
            try {
                return (T) Enum.valueOf(enumClass, (String) raw);
            } catch (IllegalArgumentException e) {
                return defaultValue;
            }
        }

        if (raw instanceof Number && Number.class.isAssignableFrom(type)) {
            Number number = (Number) raw;
            return castToExactNumber(number, type, defaultValue);
        }

        return defaultValue;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> T getRaw(String key, T defaultValue) {
        ensureLoaded();

        key = key.toLowerCase();

        Object raw = sessionData.containsKey(key) ? sessionData.get(key) : savedData.get(key);
        if (raw == null) return defaultValue;

        try {
            // If defaultValue is an enum, convert the stored string back to the enum
            if (defaultValue instanceof Enum<?> && raw instanceof String) {
                Class<? extends Enum> enumClass = defaultValue.getClass().asSubclass(Enum.class);
                return (T) Enum.valueOf(enumClass, (String) raw);
            }

            return (T) raw;
        } catch (ClassCastException | IllegalArgumentException e) {
            return defaultValue;
        }
    }

    /**
     * Converts a {@link Number} to the target wrapper type if it fits without losing decimals.
     *
     * @param number       the source number
     * @param type         the target number type
     * @param defaultValue value to return if unsupported or out of range
     * @param <T>          target number type
     * @return the converted number, or {@code defaultValue}
     */
    private static <T> T castToExactNumber(Number number, Class<T> type, T defaultValue) {

        if (type == Integer.class) {
            long value = number.longValue();
            if (value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE && value == number.doubleValue()) {
                return type.cast((int) value);
            }

            return defaultValue;
        }

        if (type == Long.class) {
            if (number.longValue() == number.doubleValue()) {
                return type.cast(number.longValue());
            }

            return defaultValue;
        }

        if (type == Double.class) {
            return type.cast(number.doubleValue());
        }

        if (type == Float.class) {
            return type.cast(number.floatValue());
        }

        return defaultValue;
    }

    private static void ensureLoaded() {
        if (!loaded) {
            savedData.putAll(jsonUtils.load());
            loaded = true;
        }
    }
}
