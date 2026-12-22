package com.aizen.Bank_Management_Practice.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** Each successfully posted client request maps to one ledger reference. */
@Entity
@Table(name = "posting_request")
public class Posting {
    @Id @Column(name="request_id",length=36)
    private String id;
    @Column(nullable=false,length=160)
    private String instruction;
    @Column(length=36)
    private String receipt;
    @Column(name="recorded_at",nullable=false)
    private Instant recordedAt;
    protected Posting() {}
}
