package com.example.demo.service;

public class PolicyRules {

    public static final String DEFAULT_POLICY_RULES = """
        === STANDARD AUTO INSURANCE POLICY RULES & CLAUSE VERIFICATION ===
        1. COVERAGE & DEDUCTIBLE TERMS:
           - Policy Coverage: Comprehensive & Collision up to $50,000 per incident limit.
           - Standard Deductible: $500.00 applicable to collision and physical damage repairs.
           - Coverage Eligibility: Incident must occur within active policy start and end dates.

        2. REPORTING & TIMEFRAME CLAUSE:
           - Incident Reporting Window: Claims must be submitted within 30 days of the incident date.
           - Incident Details Required: Date, precise location, weather conditions, and involved third parties.

        3. DOCUMENTATION & EVIDENCE REQUIREMENTS:
           - Detailed Policyholder Statement describing exact sequence of events.
           - Photographic Evidence: Clear photos showing damaged vehicle areas.
           - Police Report / Formal Statement: Mandatory for multi-vehicle collisions, hit-and-run, theft, or estimated damages exceeding $1,000.

        4. EXCLUSIONS & NON-COVERAGE CLAUSES:
           - Excluded: Intentional damage, fraud or deliberate misrepresentation.
           - Excluded: Driving Under the Influence (DUI/DWI) or reckless speed racing.
           - Excluded: Unregistered or unauthorized drivers not listed on policy.
           - Excluded: Mechanical failure, normal wear and tear, or pre-existing un-repaired damage.

        5. STATEMENT COMPLIANCE & CROSS-VERIFICATION:
           - Policyholder statement must be consistent with police reports, photo metadata, and third-party witness accounts.
           - Discrepancies between police statements and policyholder statements trigger mandatory high-risk audit flags.
        """;
}
