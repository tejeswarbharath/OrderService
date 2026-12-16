package com.practical.orderapplication.outbox;

public enum OutboxStatus {

    PENDING,

    IN_PROGRESS,

    PUBLISHED,

    FAILED

}