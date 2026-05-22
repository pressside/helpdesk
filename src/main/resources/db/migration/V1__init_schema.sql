CREATE TABLE ticket
(
    id             BIGSERIAL PRIMARY KEY,
    title          VARCHAR(255) NOT NULL,
    description    TEXT         NOT NULL,
    status         VARCHAR(50)  NOT NULL DEFAULT 'OPEN',
    priority       VARCHAR(50)  NOT NULL DEFAULT 'MEDIUM',
    owner_email    VARCHAR(255) NOT NULL,
    assignee_email VARCHAR(255),
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_ticket_owner_email ON ticket (owner_email);
CREATE INDEX idx_ticket_status ON ticket (status);
CREATE INDEX idx_ticket_created_at ON ticket (created_at DESC);

CREATE TABLE comment
(
    id           BIGSERIAL PRIMARY KEY,
    content      TEXT         NOT NULL,
    author_email VARCHAR(255) NOT NULL,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ticket_id    BIGINT       NOT NULL,
    CONSTRAINT fk_comment_ticket FOREIGN KEY (ticket_id) REFERENCES ticket (id) ON DELETE CASCADE
);

CREATE INDEX idx_comment_ticket_id ON comment (ticket_id);
