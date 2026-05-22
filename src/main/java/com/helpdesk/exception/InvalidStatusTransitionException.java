package com.helpdesk.exception;

import com.helpdesk.domain.enums.Status;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(Status from, Status to) {
        super("Недозволений перехід статусу: " + from + " → " + to);
    }
}
