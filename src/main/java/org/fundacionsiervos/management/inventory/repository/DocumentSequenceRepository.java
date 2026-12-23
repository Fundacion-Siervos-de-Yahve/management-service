package org.fundacionsiervos.management.inventory.repository;

import org.fundacionsiervos.management.inventory.entity.DocumentSequence;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentSequenceRepository extends JpaRepository<DocumentSequence, DocumentSequence.Key> {}
