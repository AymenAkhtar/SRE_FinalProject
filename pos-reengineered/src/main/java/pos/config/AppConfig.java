package pos.config;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.Properties;

/**
 * Central, read-only application configuration (Singleton pattern).
 *
 * Legacy: constants were hard-coded across classes
 * (TransactionManager.POINT_TO_DOLLAR, "data/Products.dat" in StoreApplication,
 * "MEMBER_FIRST" inside DiscountManager). Now they are loaded from
 * application.properties, so behaviour can change without recompiling.
 */
public final class AppConfig {
    private static AppConfig instance;
    private final Properties properties;

    private AppConfig(Properties properties) {
        this.properties = properties;
    }

    public static synchronized AppConfig getInstance() {
        if (instance == null) instance = new AppConfig(load("/application.properties"));
        return instance;
    }

    /** Creates a standalone config (used by tests); does not replace the singleton. */
    public static AppConfig of(Properties properties) {
        return new AppConfig(properties);
    }

    private static Properties load(String resource) {
        Properties p = new Properties();
        try (InputStream in = AppConfig.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing " + resource);
            p.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + resource, e);
        }
        return p;
    }

    public String get(String key) {
        String value = properties.getProperty(key);
        if (value == null) throw new IllegalStateException("Missing config key: " + key);
        return value.trim();
    }

    public BigDecimal getDecimal(String key) {
        return new BigDecimal(get(key));
    }
}
