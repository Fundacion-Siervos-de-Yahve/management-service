package org.fundacionsiervos.management.category.repository;

import org.fundacionsiervos.management.category.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRepository extends JpaRepository <Category, Long> {
    boolean existsByCode(String code);

    /** Ordered by code length first so that 100 comes after 99 and not between 10 and 11. */
    @Query("SELECT c FROM Category c ORDER BY LENGTH(c.code), c.code")
    List<Category> findAllOrderedByCode();

    @Query("SELECT MAX(CAST(c.code AS integer)) FROM Category c")
    Integer findMaxNumericCode();

    @Query("SELECT MAX(CAST(c.code AS integer)) FROM Category c WHERE c.code <> :excludedCode")
    Integer findMaxNumericCodeExcluding(@Param("excludedCode") String excludedCode);
}
