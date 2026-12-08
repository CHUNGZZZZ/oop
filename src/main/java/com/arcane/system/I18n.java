package com.arcane.system;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Lightweight UTF-8 localization lookup with zero per-frame allocation.
 * Bundles live in {@code /i18n/messages_<lang>.properties}.
 */
public final class I18n {
    private static final Map<Language, Map<String, String>> BUNDLES = new EnumMap<>(Language.class);
    private static volatile Language current = Language.EN;

    static {
        for (Language lang : Language.values()) {
            BUNDLES.put(lang, loadBundle(lang));
        }
    }

    private I18n() {
    }

    public static Language language() {
        return current;
    }

    public static void setLanguage(Language lang) {
        if (lang != null) {
            current = lang;
        }
    }

    public static Language toggleLanguage() {
        current = current.next();
        return current;
    }

    /** Returns the localized string for {@code key}, falling back to English then the key itself. */
    public static String t(String key) {
        Map<String, String> map = BUNDLES.get(current);
        String val = map != null ? map.get(key) : null;
        if (val == null && current != Language.EN) {
            Map<String, String> en = BUNDLES.get(Language.EN);
            val = en != null ? en.get(key) : null;
        }
        return val != null ? val : key;
    }

    /** Formats a localized pattern using {@link Locale#ROOT} arguments safely. */
    public static String tf(String key, Object... args) {
        String pattern = t(key);
        try {
            return String.format(Locale.ROOT, pattern, args);
        } catch (java.util.IllegalFormatException e) {
            return pattern;
        }
    }

    private static Map<String, String> loadBundle(Language lang) {
        Map<String, String> out = new HashMap<>();
        String path = "/i18n/messages_" + lang.code() + ".properties";
        try (InputStream in = I18n.class.getResourceAsStream(path)) {
            if (in == null) {
                return out;
            }
            Properties props = new Properties();
            props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String k : props.stringPropertyNames()) {
                out.put(k, props.getProperty(k));
            }
        } catch (IOException ignored) {
            // Leave missing keys to fall back cleanly.
        }
        return out;
    }
}
