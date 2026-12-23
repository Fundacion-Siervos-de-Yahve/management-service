package org.fundacionsiervos.management.inventory.entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.io.Serializable;

@Entity
@Getter
@Table(name = "document_sequences")
public class DocumentSequence {

    @Embeddable
    public record Key(@Column(length = 3) String prefix, @Column(name = "sequence_year") int year) implements Serializable {}

    @EmbeddedId
    private Key key;

    @Column(name = "last_number", nullable = false)
    private int lastNumber;

    protected DocumentSequence() {}

    public DocumentSequence(Key key, int lastNumber) {
        this.key = key;
        this.lastNumber = lastNumber;
    }

    public int advance() {
        return ++lastNumber;
    }
}
