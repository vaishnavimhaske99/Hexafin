
package com.example.demo.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class TransferTeamRequestDTO {

    @NotNull(message = "Target supervisor ID is required")
    @Positive(message = "Target supervisor ID must be positive")
    private Long targetSupervisorId;

    public Long getTargetSupervisorId() {
        return targetSupervisorId;
    }

    public void setTargetSupervisorId(Long targetSupervisorId) {
        this.targetSupervisorId = targetSupervisorId;
    }
}
