package com.medistock.repository;

import com.medistock.entity.Supplier;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    @Query("""
            SELECT s FROM Supplier s
            WHERE LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(COALESCE(s.contactPerson, '')) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(COALESCE(s.email, '')) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(s.phone) LIKE LOWER(CONCAT('%', :search, '%'))
            ORDER BY s.id ASC
            """)
    List<Supplier> search(@Param("search") String search);
}
