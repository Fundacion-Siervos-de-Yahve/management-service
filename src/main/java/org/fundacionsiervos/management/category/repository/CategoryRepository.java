package org.fundacionsiervos.management.category.repository;

import org.fundacionsiervos.management.category.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRepository extends JpaRepository <Category, Long> {
    boolean existsByCode(String code);

    @Query("SELECT MAX(CAST(c.code AS integer)) FROM Category c")
    Integer findMaxNumericCode();

    @Query("SELECT MAX(CAST(c.code AS integer)) FROM Category c WHERE c.code <> :excludedCode")
    Integer findMaxNumericCodeExcluding(@Param("excludedCode") String excludedCode);
}
