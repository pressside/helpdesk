package com.helpdesk.domain.enums;

public enum Priority {
    LOW {
        @Override public String getLabel() { return "Низький"; }
        @Override public String getBadgeClass() { return "bg-secondary"; }
    },
    MEDIUM {
        @Override public String getLabel() { return "Середній"; }
        @Override public String getBadgeClass() { return "bg-primary"; }
    },
    HIGH {
        @Override public String getLabel() { return "Високий"; }
        @Override public String getBadgeClass() { return "bg-warning text-dark"; }
    },
    CRITICAL {
        @Override public String getLabel() { return "Критичний"; }
        @Override public String getBadgeClass() { return "bg-danger"; }
    };

    public abstract String getLabel();
    public abstract String getBadgeClass();
}
