package pos;

import java.time.Clock;

import javax.swing.SwingUtilities;

import pos.config.AppConfig;
import pos.config.Database;
import pos.repository.Repositories;
import pos.repository.jdbc.JdbcRepositories;
import pos.service.Services;
import pos.ui.LoginDialog;
import pos.ui.MainFrame;

/**
 * Composition root: the only place that knows every layer.
 * config -> database -> repositories -> services -> UI.
 *
 * Legacy StoreApplication.main() created every manager with hard-coded file
 * paths and wired GUI and managers together with anonymous subclasses and
 * method references in one 100-line method.
 */
public final class App {
    private App() {}

    public static void main(String[] args) {
        AppConfig config = AppConfig.getInstance();
        Database db = Database.getInstance(config);
        db.requireSchema();

        Repositories repos = JdbcRepositories.create(db.connection());
        Services services = Services.create(repos, db, config, Clock.systemDefaultZone());

        SwingUtilities.invokeLater(() -> {
            LoginDialog login = new LoginDialog(services.auth());
            login.setVisible(true);
            if (!login.isSuccess()) System.exit(0);
            new MainFrame(services).setVisible(true);
        });
    }
}
