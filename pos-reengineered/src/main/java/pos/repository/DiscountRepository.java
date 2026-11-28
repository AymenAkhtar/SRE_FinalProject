package pos.repository;

import java.util.List;
import java.util.Optional;

import pos.domain.Discount;

public interface DiscountRepository {
    List<Discount> findAll();
    Optional<Discount> findByCode(String code);
    void insert(Discount discount);
}
