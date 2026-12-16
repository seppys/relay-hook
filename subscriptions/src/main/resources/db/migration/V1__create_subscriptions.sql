CREATE TABLE subscription (
    id         uuid          PRIMARY KEY,
    client_id  varchar(100)  NOT NULL,
    url        varchar(2048) NOT NULL
);

CREATE INDEX idx_subscription_client_id ON subscription (client_id);

CREATE TABLE subscription_event_type (
    subscription_id uuid         NOT NULL REFERENCES subscription (id) ON DELETE CASCADE,
    event_type      varchar(200) NOT NULL,
    PRIMARY KEY (subscription_id, event_type)
);

CREATE INDEX idx_subscription_event_type_event_type ON subscription_event_type (event_type);
