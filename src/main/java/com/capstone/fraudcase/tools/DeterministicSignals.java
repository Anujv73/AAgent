package com.capstone.fraudcase.tools;

import com.capstone.fraudcase.tools.dto.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Deterministic mock data generator.
 *
 * All signals are derived from a stable SHA-256 hash of the configured seed
 * plus the masked customer/transaction reference, so the same input always
 * returns the same output — making demonstrations and tests reproducible.
 *
 * A small set of documented fixture references (see README) are pinned to
 * curated training profiles so the capstone scenarios (T01-T12) can be
 * demonstrated reliably. Every other reference is purely hash-derived.
 */
@Component
public class DeterministicSignals {

    private final String seed;

    /** Pinned training profiles for documented demo fixtures. */
    private static final Map<String, String> PROFILES = Map.ofEntries(
            Map.entry("TXN-801", "FRAUD"), Map.entry("TXN-802", "FRAUD"), Map.entry("CUST-9F2A", "FRAUD"),
            Map.entry("TXN-DUP-901", "DUPLICATE"), Map.entry("TXN-DUP-902", "DUPLICATE"), Map.entry("CUST-DUPL", "DUPLICATE"),
            Map.entry("TXN-MERCH-501", "MERCHANT"), Map.entry("CUST-MERCH", "MERCHANT"),
            Map.entry("TXN-QUERY-701", "CLEAN"), Map.entry("CUST-CLEAN", "CLEAN"),
            Map.entry("TXN-CONTRA-601", "CONTRADICTORY"), Map.entry("CUST-CONTRA", "CONTRADICTORY"));

    public DeterministicSignals(@Value("${capstone.tools.deterministic-seed:training-v1}") String seed) {
        this.seed = seed;
    }

    // ---- hashing helpers -------------------------------------------------

    public static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private long hash(String input) {
        String hex = sha256(seed + ":" + input);
        return Long.parseUnsignedLong(hex.substring(0, 15), 16);
    }

    private int bucket(String input, int modulo) {
        return (int) (hash(input) % modulo);
    }

    private String profile(String ref) {
        return PROFILES.getOrDefault(ref, "HASHED");
    }

    // ---- tool computations -----------------------------------------------

    public TransactionDetails transactionDetails(String ref, BigDecimal intakeAmount, String intakeMerchant) {
        String profile = profile(ref);
        // Documented failure fixture: TXN-LOST-* is never found (scenario T04).
        boolean found = !ref.startsWith("TXN-LOST");
        if (!found) {
            return new TransactionDetails(false, ref, null, null, null, null, null, null,
                    null, false, "Transaction lookup unavailable: reference not found.",
                    "mock-transaction-ledger/training-v1");
        }
        boolean duplicate = "DUPLICATE".equals(profile) || bucket(ref + ":dup", 10) == 0;
        String[] authOutcomes = {"NONE", "NONE", "PASSED", "FAILED"};
        String auth = switch (profile) {
            case "FRAUD" -> "NONE";
            case "CLEAN" -> "PASSED";
            case "CONTRADICTORY" -> "PASSED";
            default -> authOutcomes[bucket(ref + ":auth", 4)];
        };
        BigDecimal amount = intakeAmount != null ? intakeAmount
                : BigDecimal.valueOf(10 + bucket(ref + ":amt", 9900) / 100.0).setScale(2, RoundingMode.HALF_UP);
        Instant ts = Instant.now().minus(1 + bucket(ref + ":age", 48), ChronoUnit.HOURS)
                .truncatedTo(ChronoUnit.SECONDS);
        return new TransactionDetails(true, ref,
                bucket(ref + ":pend", 3) == 0 ? "PENDING" : "POSTED",
                "ECOMMERCE", ts.toString(), amount, "USD",
                intakeMerchant != null ? intakeMerchant : "MRC-" + ref.hashCode() % 100,
                auth, duplicate,
                duplicate
                        ? "Two authorisations share the same merchant/amount fingerprint within 10 minutes."
                        : "Single authorisation; no duplicate fingerprint in lookback window.",
                "mock-transaction-ledger/training-v1");
    }

    public CustomerRiskSignals customerRisk(String customerRef) {
        String profile = profile(customerRef);
        List<CustomerRiskSignals.Signal> signals = new ArrayList<>();
        if ("FRAUD".equals(profile)) {
            signals.add(new CustomerRiskSignals.Signal("VELOCITY_ANOMALY", "HIGH",
                    "Unusually high e-commerce authorisation velocity in the last 24 hours."));
            signals.add(new CustomerRiskSignals.Signal("FIRST_TIME_MERCHANT_CATEGORY", "MEDIUM",
                    "Customer has no prior spend in this merchant category."));
        } else if ("CONTRADICTORY".equals(profile)) {
            signals.add(new CustomerRiskSignals.Signal("VELOCITY_ANOMALY", "HIGH",
                    "Elevated authorisation velocity."));
        } else {
            if (bucket(customerRef + ":vel", 4) == 0) {
                signals.add(new CustomerRiskSignals.Signal("VELOCITY_ANOMALY", "HIGH",
                        "Elevated authorisation velocity in recent window."));
            }
            if (bucket(customerRef + ":cat", 3) == 0) {
                signals.add(new CustomerRiskSignals.Signal("FIRST_TIME_MERCHANT_CATEGORY", "MEDIUM",
                        "No prior spend in this merchant category."));
            }
            if (signals.isEmpty()) {
                signals.add(new CustomerRiskSignals.Signal("NO_BEHAVIOURAL_ANOMALY", "INFO",
                        "Behaviour consistent with recent account history."));
            }
        }
        return new CustomerRiskSignals(customerRef, "OVER_2_YEARS", signals,
                "mock-customer-risk/training-v1");
    }

    public DeviceGeoSignals deviceGeo(String customerRef, String txnRef) {
        String profile = profile(customerRef);
        if ("HASHED".equals(profile)) {
            profile = profile(txnRef);
        }
        boolean newDevice;
        long distanceKm;
        boolean impossibleTravel;
        double confidence;
        String detail;
        switch (profile) {
            case "FRAUD" -> {
                newDevice = true;
                distanceKm = 4200 + bucket(txnRef + ":dkm", 300);
                impossibleTravel = true;
                confidence = 0.9;
                detail = "First-seen device; purchase location inconsistent with recent activity, "
                        + "physically impossible travel within elapsed time.";
            }
            case "CONTRADICTORY" -> {
                // T06: device says trusted, geo says anomalous — a contradiction.
                newDevice = false;
                distanceKm = 3800;
                impossibleTravel = true;
                confidence = 0.4;
                detail = "CONTRADICTION: recognised trusted device but impossible-travel geo anomaly.";
            }
            case "CLEAN" -> {
                newDevice = false;
                distanceKm = 12;
                impossibleTravel = false;
                confidence = 0.95;
                detail = "Known device and location consistent with recent activity.";
            }
            default -> {
                newDevice = bucket(customerRef + ":nd", 3) == 0;
                distanceKm = 5 + bucket(customerRef + txnRef + ":km", 4000);
                impossibleTravel = distanceKm > 2000 && bucket(txnRef + ":it", 2) == 0;
                confidence = 0.6 + bucket(txnRef + ":conf", 35) / 100.0;
                detail = "Hash-derived device/geo comparison for training.";
            }
        }
        boolean geoAnomaly = impossibleTravel || distanceKm > 1500;
        return new DeviceGeoSignals(customerRef, txnRef, newDevice, distanceKm, impossibleTravel,
                geoAnomaly, Math.min(confidence, 0.99), detail, "mock-device-geo/training-v1");
    }

    public MerchantRiskSignals merchantRisk(String merchantRef) {
        String[] categories = {"STREAMING_MEDIA", "ELECTRONICS", "TRAVEL", "GROCERY", "GAMING"};
        String category = merchantRef.contains("STREAM")
                ? "STREAMING_MEDIA" : categories[bucket(merchantRef + ":cat", categories.length)];
        String band = merchantRef.contains("STREAM-14") ? "HIGH"
                : switch (bucket(merchantRef + ":band", 3)) {
                    case 0 -> "LOW";
                    case 1 -> "MEDIUM";
                    default -> "HIGH";
                };
        List<String> flags = new ArrayList<>();
        if ("HIGH".equals(band)) {
            flags.add("ELEVATED_CARDHOLDER_DISPUTE_RATE");
        }
        if (bucket(merchantRef + ":moto", 2) == 0) {
            flags.add("CARD_NOT_PRESENT_ONLY_MERCHANT");
        }
        return new MerchantRiskSignals(merchantRef, category, band, flags,
                "mock-merchant-profile/training-v1");
    }

    public PriorDisputesSummary priorDisputes(String customerRef) {
        int c30 = bucket(customerRef + ":d30", 2);
        int c90 = c30 + bucket(customerRef + ":d90", 3);
        int c12 = c90 + bucket(customerRef + ":d12", 4);
        if ("FRAUD".equals(profile(customerRef))) {
            c30 = 0;
            c90 = 0;
            c12 = 1;
        }
        return new PriorDisputesSummary(customerRef, c30, c90, c12,
                "Prior outcomes mostly resolved in customer's favour; aggregate counts only.",
                "mock-dispute-history/training-v1");
    }

    public CaseSla caseSla(String route, String riskLevel) {
        long hours = switch (riskLevel == null ? "LOW" : riskLevel) {
            case "HIGH" -> 4;
            case "MEDIUM" -> 24;
            default -> 72;
        };
        String queue = (route == null ? "MANUAL_REVIEW" : route) + "_QUEUE";
        Instant target = Instant.now().plus(hours, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
        return new CaseSla(queue, target.toString(), hours,
                "Target %d hours for %s risk routed to %s per training SLA guide."
                        .formatted(hours, riskLevel, queue),
                "mock-sla-calculator/training-v1");
    }
}
