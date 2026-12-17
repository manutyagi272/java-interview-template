# Decisions

Fill this in before you submit. A few sentences per heading is enough.

## 1. Rule engine pattern and extensibility

How would you add a new rule type without modifying existing rule classes?

I used a stateless promotion engine with separate helper/applier classes for each promotion type, keeping each discount calculation independent. To add a new rule type more cleanly, I would introduce a common applier interface and register implementations by rule type, rather than adding more branches to the engine's switch statement.

## 2. Precision and rounding choices

Where did you round, and why does that keep every line and the cart total at or above `0.00`?

I used BigDecimal for monetary calculations and two-decimal HALF_UP rounding. Pro-rata allocation uses integer cents and the largest-remainder method to ensure allocated discounts add up exactly. Discounts are capped at eligible subtotals so line prices and the cart total never become negative.

## 3. Edge cases handled vs deferred

Which edge cases did you handle inside the 2-hour cap, and which did you deliberately leave out?

I handled invalid configurations, validity windows, exclusive groups, incomplete bundles, insufficient Buy X Get Y quantities, zero-saving bundles, discount caps, and deterministic ordering and allocation. I deferred features outside the assignment scope, such as persistent promotion storage, distributed caching, and dynamic rule registration from external configuration.

## 4. AI usage note

Name one place an AI assistant accelerated you, and one place you corrected or overrode its suggestion.

I used an AI assistant to speed up code reviews and understand edge cases in discount allocation and bundle handling. I reviewed its suggestions against the assignment requirements rather than accepting them blindly, particularly when checking how zero-saving bundles should be consumed.
