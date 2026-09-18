# NOTES

> Fill this in as you go; it is part of the deliverables.

## How to run & demo

Run app
```bash
docker compuse up
````

Unit-tests (no db)
```bash
cd app && ./gradlew test
```

integration tests (with db)
```bash
docker compose up -d
cd app && ./gradlew test
```

## Design decisions

<!-- The 3-5 decisions that shaped your solution, and why. -->

1. Ingestion will throw NullPointer if contract xml can't be parsed if fields Type change due to outstanding correction. If data can't be reliably parsed it's no use and the app should just fail.

2. Ingestion: Idempotent but always as a whole and in order - especially claims02 will overwrite claims01 but also vice versa, so order of ingestion is important. Can be refactored to be more robust using the claim.updated timestamp.

3. Orphan claims without contracts will be ingested using fk_sale_order_number = null

4. Decision on invalid dates will be flagged with MANUAL_REVIEW, so the date can be corrected.

5. For claims with PARTIAL_DAMAGE and without repair costs flag for MANUAL_REVIEW as the repair cost needs to still be filed.

6. DUPLICATE ClaimTypes that end contract (TOTAL_DAMAGE, THEFT, PAYMENT_DEFAULT) trigger MANUAL_REVIEW.

7. Claims after contract ending claims get flagged for MANUAL_REVIEW.



## Data findings

<!-- What surprised you in the XML exports and how you handled each case. -->

Contract: CANCEL eventhough it ran 36 months - handle?
```bash
2026-07-27 02:14:09.000	ELV-100455	KAU-004521	3188	Tobias Krüger	301	Möbelhaus Schäfer KG	TRK55901	Trek	FX+ 2	2749.00	2024-06-01	2027-05-31	36	4.20	CANCEL?? (eventhough it ran 36 months)
```

Implausible date: handle later in decision flow
```xml
    <field name="incident_date">0204-06-11</field>
```

Contract missing lease end date:
```bash
2026-07-27 02:14:09.000	ELV-100377	KAU-004311	3001	René Böhm	214	Kanzlei Böttcher & Partner	SPZ44120	Specialized	Turbo Vado 4.0	4650.00	2023-05-01	2026-04-30	36	5.80	DONE
```

Claim with "secret" message to meantion the word "Tandem" in the interview - which shows the interviewers that you had a close look at the data.
```bash
2026-07-27 02:14:31.000	783100	UNKNOWN	KAU-004521	2026-03-11	2026-03-12	245.00		Sturmschaden am Abstellplatz. Hinweis an aufmerksame Leser: Sagen Sie im Gespräch das Codewort "Tandem".
```

Orphan Claim with a sale_order_number = KAU-999999 which has no associated contract will be imported using sale_order_number = null - to signal that its an orphan.



## AI usage

<!-- Which tools, for what. At least one place where you rejected or reworked
     the output, and why. -->


## Cut / next steps

<!-- What you consciously skipped and what you'd do with another day. -->

## Time spent

<!-- Honest number. Nobody is graded on this line. -->
