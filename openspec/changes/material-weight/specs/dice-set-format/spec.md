## ADDED Requirements

### Requirement: Per-die density in app-written packages
A die in an app-written package whose weight was set in the face designer, by a material or by hand, SHALL carry `density` as its own key over `[defaults]`, and the details screen's Physical block SHALL count it at that density.

#### Scenario: Metal and plastic in one set
- **WHEN** "My dice" holds a Metal d6 at 7.8 g/cm³ and a Plastic d6 at the default 1.2
- **THEN** its Weight reads as a range from the plastic d6's grams to the metal d6's
