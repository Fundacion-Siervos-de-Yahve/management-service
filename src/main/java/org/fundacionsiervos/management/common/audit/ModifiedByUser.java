package org.fundacionsiervos.management.common.audit;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.springframework.data.annotation.LastModifiedBy;

/** Also keeps the username of who changed the record last. */
@Getter
@MappedSuperclass
public abstract class ModifiedByUser extends CreatedByUser {
    @LastModifiedBy
    @Column(name = "updated_by", length = 50)
    private String updatedBy;
}
