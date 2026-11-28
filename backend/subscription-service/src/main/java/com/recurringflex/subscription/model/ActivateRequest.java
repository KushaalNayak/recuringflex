package com.recurringflex.subscription.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class ActivateRequest {
    @NotNull(message = "userId is required")
    @Positive(message = "userId must be positive")
    private Long userId;

    @NotNull(message = "planId is required")
    @Positive(message = "planId must be positive")
    private Long planId;
    private boolean autoRenew = true;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }
    public boolean isAutoRenew() { return autoRenew; }
    public void setAutoRenew(boolean autoRenew) { this.autoRenew = autoRenew; }
}