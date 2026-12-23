package org.fundacionsiervos.management.inventory.dto;

import java.time.LocalDate;
import java.util.List;

/** What the screen needs: until when the inventory is locked and which months can be closed now. */
public record ClosingStatusDTO(LocalDate lockedUntil, List<String> closablePeriods) {}
