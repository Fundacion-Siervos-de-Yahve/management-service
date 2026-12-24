package org.fundacionsiervos.management.change.dto;

import org.fundacionsiervos.management.change.entity.ChangeLog;
import org.fundacionsiervos.management.change.entity.ChangedEntity;

import java.time.LocalDateTime;

public record ChangeDTO(Long id, ChangedEntity type, String label, String field, String oldValue, String newValue,
                        String changedBy, LocalDateTime changedAt) {
    public static ChangeDTO from(ChangeLog c) {
        return new ChangeDTO(c.getId(), c.getEntityType(), c.getEntityLabel(), c.getField(), c.getOldValue(),
                c.getNewValue(), c.getChangedBy(), c.getChangedAt());
    }
}
