package pos.service;

import pos.repository.StoreKeeperRepository;

/** Store keeper login (legacy: StoreKeeperManager.login with plain-text passwords). */
public class AuthService {
    private final StoreKeeperRepository storeKeepers;
    private final PasswordHasher hasher;

    public AuthService(StoreKeeperRepository storeKeepers, PasswordHasher hasher) {
        this.storeKeepers = storeKeepers;
        this.hasher = hasher;
    }

    public boolean login(String username, String password) {
        if (username == null || username.isBlank()) return false;
        return storeKeepers.findByUsername(username.trim())
                .map(sk -> hasher.matches(password, sk.passwordHash()))
                .orElse(false);
    }
}
