package com.helpdesk.domain.enums;

public enum Status {
    OPEN {
        @Override public String getLabel() { return "Відкрито"; }
        @Override public String getBadgeClass() { return "bg-info text-dark"; }
    },
    IN_PROGRESS {
        @Override public String getLabel() { return "В роботі"; }
        @Override public String getBadgeClass() { return "bg-warning text-dark"; }
    },
    RESOLVED {
        @Override public String getLabel() { return "Вирішено"; }
        @Override public String getBadgeClass() { return "bg-success"; }
    },
    CLOSED {
        @Override public String getLabel() { return "Закрито"; }
        @Override public String getBadgeClass() { return "bg-secondary"; }
    };

    public abstract String getLabel();
    public abstract String getBadgeClass();

    public boolean canTransitionTo(Status next) {
        return switch (this) {
            case OPEN -> next == IN_PROGRESS;
            case IN_PROGRESS -> next == RESOLVED;
            case RESOLVED -> next == CLOSED || next == IN_PROGRESS;
            case CLOSED -> false;
        };
    }
}
