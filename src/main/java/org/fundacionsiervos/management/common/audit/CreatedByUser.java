package org.fundacionsiervos.management.common.audit;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** Keeps the username of who created the record. */
@Getter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class CreatedByUser {
    @CreatedBy
    @Column(name = "created_by", length = 50, updatable = false)
    private String createdBy;
}
