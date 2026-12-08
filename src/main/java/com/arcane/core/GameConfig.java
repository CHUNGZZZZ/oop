package com.arcane.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

/**
 * Read-only access to the tuning values in {@code config/game.properties}.
 * A missing key is an error rather than a silent default, so no gameplay value
 * can end up hardcoded by accident.
 */
public final class GameConfig {
    private static final String RESOURCE = "/config/game.properties";
    private final Properties props;

    /** Wraps an already-loaded set of properties. */
    public GameConfig(Properties props) {
        this.props = props;
    }

    /** Loads the bundled {@code config/game.properties} from the classpath. */
    public static GameConfig loadDefault() {
        try (InputStream in = GameConfig.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing classpath resource " + RESOURCE);
            }
            Properties p = new Properties();
            p.load(in);
            return new GameConfig(p);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String raw(String key) {
        String value = props.getProperty(key);
        if (value == null) {
            throw new IllegalStateException("Missing config key: " + key);
        }
        return value.trim();
    }

    /** Float value for {@code key}. */
    public float f(String key) {
        return Float.parseFloat(raw(key));
    }

    /** Integer value for {@code key}. */
    public int i(String key) {
        return Integer.parseInt(raw(key));
    }
}
