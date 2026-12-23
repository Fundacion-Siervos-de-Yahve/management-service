package org.fundacionsiervos.management.change.service;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.change.entity.ChangeLog;
import org.fundacionsiervos.management.change.entity.ChangedEntity;
import org.fundacionsiervos.management.change.repository.ChangeLogRepository;
import org.fundacionsiervos.management.common.audit.CurrentUser;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

/**
 * Writes down who changed what. Callers take a snapshot of the fields, keyed by the name shown to the
 * administrator, before and after the change.
 */
@Component
@RequiredArgsConstructor
public class ChangeLogger {
    private static final int VALUE_MAX = 500;
    private static final int LABEL_MAX = 200;

    private final ChangeLogRepository repository;
    private final Clock clock;

    public void created(ChangedEntity type, Long id, String label) {
        save(type, id, label, null, null, null);
    }

    public void changed(ChangedEntity type, Long id, String label, Map<String, Object> before, Map<String, Object> after) {
        after.forEach((field, value) -> {
            String old = text(before.get(field));
            String now = text(value);
            if (!Objects.equals(old, now)) {
                save(type, id, label, field, old, now);
            }
        });
    }

    /** An action on a record that is not a field value, for example a new password. */
    public void action(ChangedEntity type, Long id, String label, String action) {
        save(type, id, label, action, null, null);
    }

    private void save(ChangedEntity type, Long id, String label, String field, String old, String now) {
        repository.save(ChangeLog.builder()
                .entityType(type)
                .entityId(id)
                .entityLabel(cut(label, LABEL_MAX))
                .field(field)
                .oldValue(old)
                .newValue(now)
                .changedBy(CurrentUser.username().orElse(null))
                .changedAt(LocalDateTime.now(clock))
                .build());
    }

    private static String text(Object value) {
        if (value == null) {
            return null;
        }
        String text = value instanceof BigDecimal number ? number.setScale(2).toPlainString() : value.toString();
        return text.isBlank() ? null : cut(text, VALUE_MAX);
    }

    private static String cut(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }
}
