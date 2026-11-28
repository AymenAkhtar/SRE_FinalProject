package pos.ui;

import java.awt.BorderLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import pos.service.AuthService;
import pos.ui.common.Forms;

/**
 * Login screen. Legacy LoginPanel was abstract and StoreApplication created
 * an anonymous subclass to inject the login check; now AuthService is passed in.
 */
public class LoginDialog extends JDialog {
    private final AuthService auth;
    private final JTextField username = new JTextField(18);
    private final JPasswordField password = new JPasswordField(18);
    private boolean success;

    public LoginDialog(AuthService auth) {
        super((java.awt.Frame) null, "Store Keeper Login", true);
        this.auth = auth;

        var form = Forms.form("Username:", username, "Password:", password);
        form.setBorder(BorderFactory.createTitledBorder("Login to Continue"));
        JButton login = new JButton("LOGIN");
        login.addActionListener(e -> attemptLogin());
        getRootPane().setDefaultButton(login);

        setLayout(new BorderLayout(8, 8));
        add(form, BorderLayout.CENTER);
        add(login, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    }

    private void attemptLogin() {
        if (auth.login(username.getText(), new String(password.getPassword()))) {
            success = true;
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "Incorrect Username/Password.");
        }
    }

    public boolean isSuccess() { return success; }
}
