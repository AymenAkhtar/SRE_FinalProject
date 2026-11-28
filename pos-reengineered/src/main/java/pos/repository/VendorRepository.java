package pos.repository;

import java.util.List;

import pos.domain.Vendor;

public interface VendorRepository {
    List<Vendor> findByCategory(String categoryId);
}
