package com.capstone.fraudcase.domain;

import com.capstone.fraudcase.domain.enums.AccountAgeBand;
import com.capstone.fraudcase.domain.enums.CaseChannel;
import com.capstone.fraudcase.domain.enums.CaseState;
import com.capstone.fraudcase.domain.enums.ClaimedIssue;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Owns the masked intake data for a dispute case. Large model traces are
 * stored in dedicated tables, never here.
 */
@Entity
@Table(name = "fraud_case")
public class FraudCase {

    @Id
    private String caseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CaseState state = CaseState.NEW;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CaseChannel channel;

    @Column(nullable = false)
    private Instant reportedAt;

    @Column(nullable = false, length = 4000)
    private String statement;

    // Customer group — masked/tokenised references only, never real PII.
    @Column(nullable = false)
    private String customerRef;

    @Enumerated(EnumType.STRING)
    private AccountAgeBand accountAgeBand;

    private boolean customerPresent;

    // Claim group — controlled values.
    private Boolean recognisesMerchant;

    private Boolean cardPossession;

    @Enumerated(EnumType.STRING)
    private ClaimedIssue claimedIssue;

    private String contactOutcome;

    @Column(length = 2000)
    private String claimNote;

    private boolean consentToInvestigate;

    @Column(length = 2000)
    private String attachmentsMetadata;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "fraudCase", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<TransactionClaim> transactions = new ArrayList<>();

    protected FraudCase() {
    }

    public FraudCase(String caseId) {
        this.caseId = caseId;
    }

    public void addTransaction(TransactionClaim claim) {
        claim.setFraudCase(this);
        transactions.add(claim);
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public String getCaseId() {
        return caseId;
    }

    public CaseState getState() {
        return state;
    }

    public void setState(CaseState state) {
        this.state = state;
    }

    public CaseChannel getChannel() {
        return channel;
    }

    public void setChannel(CaseChannel channel) {
        this.channel = channel;
    }

    public Instant getReportedAt() {
        return reportedAt;
    }

    public void setReportedAt(Instant reportedAt) {
        this.reportedAt = reportedAt;
    }

    public String getStatement() {
        return statement;
    }

    public void setStatement(String statement) {
        this.statement = statement;
    }

    public String getCustomerRef() {
        return customerRef;
    }

    public void setCustomerRef(String customerRef) {
        this.customerRef = customerRef;
    }

    public AccountAgeBand getAccountAgeBand() {
        return accountAgeBand;
    }

    public void setAccountAgeBand(AccountAgeBand accountAgeBand) {
        this.accountAgeBand = accountAgeBand;
    }

    public boolean isCustomerPresent() {
        return customerPresent;
    }

    public void setCustomerPresent(boolean customerPresent) {
        this.customerPresent = customerPresent;
    }

    public Boolean getRecognisesMerchant() {
        return recognisesMerchant;
    }

    public void setRecognisesMerchant(Boolean recognisesMerchant) {
        this.recognisesMerchant = recognisesMerchant;
    }

    public Boolean getCardPossession() {
        return cardPossession;
    }

    public void setCardPossession(Boolean cardPossession) {
        this.cardPossession = cardPossession;
    }

    public ClaimedIssue getClaimedIssue() {
        return claimedIssue;
    }

    public void setClaimedIssue(ClaimedIssue claimedIssue) {
        this.claimedIssue = claimedIssue;
    }

    public String getContactOutcome() {
        return contactOutcome;
    }

    public void setContactOutcome(String contactOutcome) {
        this.contactOutcome = contactOutcome;
    }

    public String getClaimNote() {
        return claimNote;
    }

    public void setClaimNote(String claimNote) {
        this.claimNote = claimNote;
    }

    public boolean isConsentToInvestigate() {
        return consentToInvestigate;
    }

    public void setConsentToInvestigate(boolean consentToInvestigate) {
        this.consentToInvestigate = consentToInvestigate;
    }

    public String getAttachmentsMetadata() {
        return attachmentsMetadata;
    }

    public void setAttachmentsMetadata(String attachmentsMetadata) {
        this.attachmentsMetadata = attachmentsMetadata;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<TransactionClaim> getTransactions() {
        return transactions;
    }
}
