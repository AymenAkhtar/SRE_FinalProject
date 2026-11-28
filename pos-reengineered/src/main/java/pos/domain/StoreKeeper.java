package pos.domain;

/**
 * Staff account. Legacy stored the password in plain text in Storekeepers.dat;
 * now only a salted hash is kept.
 */
public record StoreKeeper(String username, String passwordHash) {}
