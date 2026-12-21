package com.capstone.fraudcase.domain;

import com.capstone.fraudcase.domain.enums.TransactionChannel;
import com.capstone.fraudcase.domain.enums.TransactionStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One disputed transaction inside a case. Uses synthetic or masked values only.
 */
@Entity
@Table(name = "transaction_claim", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"case_id", "transactionRef"})
})
public class TransactionClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long claimId;

    @com.fasterxml.jackson.annotation.JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    private FraudCase fraudCase;

    @Column(nullable = false)
    private String transactionRef;

    private Instant txnTimestamp;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private String merchant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status;

    protected TransactionClaim() {
    }

    public TransactionClaim(String transactionRef) {
        this.transactionRef = transactionRef;
    }

    public Long getClaimId() {
        return claimId;
    }

    public FraudCase getFraudCase() {
        return fraudCase;
    }

    public void setFraudCase(FraudCase fraudCase) {
        this.fraudCase = fraudCase;
    }

    public String getTransactionRef() {
        return transactionRef;
    }

    public Instant getTxnTimestamp() {
        return txnTimestamp;
    }

    public void setTxnTimestamp(Instant txnTimestamp) {
        this.txnTimestamp = txnTimestamp;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getMerchant() {
        return merchant;
    }

    public void setMerchant(String merchant) {
        this.merchant = merchant;
    }

    public TransactionChannel getChannel() {
        return channel;
    }

    public void setChannel(TransactionChannel channel) {
        this.channel = channel;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public void setStatus(TransactionStatus status) {
        this.status = status;
    }
}
