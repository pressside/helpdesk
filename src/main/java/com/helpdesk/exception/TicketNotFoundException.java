package com.helpdesk.exception;

public class TicketNotFoundException extends RuntimeException {

    public TicketNotFoundException(Long id) {
        super("Тікет з id=" + id + " не знайдено");
    }
}
