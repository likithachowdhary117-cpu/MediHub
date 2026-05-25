package com.meplus.inventory.repository;

import com.meplus.inventory.model.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MedicineRepository extends JpaRepository<Medicine, Long> {
    Optional<Medicine> findByNameIgnoreCase(String name);
    boolean existsByName(String name);
    List<Medicine> findByActiveTrue();

    @Query("SELECT m FROM Medicine m WHERE lower(m.name) LIKE lower(concat('%', :keyword, '%')) OR lower(m.genericName) LIKE lower(concat('%', :keyword, '%'))")
    List<Medicine> searchByName(String keyword);
}
