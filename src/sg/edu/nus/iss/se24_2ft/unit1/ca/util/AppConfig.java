package sg.edu.nus.iss.se24_2ft.unit1.ca.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/** Reads file locations from application.properties instead of hard-coding them (A-R2). */
public final class AppConfig {
    private static final String CONFIG_FILE = "application.properties";
    private final Properties properties = new Properties();

    public AppConfig() {
        Path path = Paths.get(CONFIG_FILE);
        if (Files.exists(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                properties.load(in);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /** Folder that holds the .dat files; defaults to the legacy value "data". */
    public String dataDir() {
        return properties.getProperty("data.dir", "data");
    }

    /** Full path of one data file, e.g. file("products") -> data/Products.dat */
    public String file(String key) {
        String defaultName = DEFAULTS.getProperty(key);
        return dataDir() + "/" + properties.getProperty("file." + key, defaultName);
    }

    private static final Properties DEFAULTS = new Properties();
    static {
        DEFAULTS.setProperty("storekeepers", "Storekeepers.dat");
        DEFAULTS.setProperty("categories", "Category.dat");
        DEFAULTS.setProperty("products", "Products.dat");
        DEFAULTS.setProperty("members", "Members.dat");
        DEFAULTS.setProperty("discounts", "Discounts.dat");
        DEFAULTS.setProperty("transactions", "Transactions.dat");
    }
}
