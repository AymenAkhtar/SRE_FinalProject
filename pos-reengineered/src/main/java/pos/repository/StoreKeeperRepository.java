package pos.repository;

import java.util.Optional;

import pos.domain.StoreKeeper;

public interface StoreKeeperRepository {
    Optional<StoreKeeper> findByUsername(String username);
}
