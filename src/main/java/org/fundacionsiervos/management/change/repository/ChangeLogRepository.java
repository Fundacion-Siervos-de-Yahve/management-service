package org.fundacionsiervos.management.change.repository;

import org.fundacionsiervos.management.change.entity.ChangeLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ChangeLogRepository extends JpaRepository<ChangeLog, Long> {
    List<ChangeLog> findByChangedAtGreaterThanEqualAndChangedAtLessThanOrderByChangedAtDescIdDesc(LocalDateTime from,
                                                                                                 LocalDateTime to);
}
