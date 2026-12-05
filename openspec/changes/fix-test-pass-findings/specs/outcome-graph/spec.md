## MODIFIED Requirements

### Requirement: Division rounding in the graph

Division in a graphed formula SHALL use the division rounding chosen in Settings at the moment the graph is opened, fixed before any throw; the result sheet's per-throw rounding override SHALL never apply to the graph.

#### Scenario: Settings rounding reaches the graph
- **GIVEN** Division is set to Up in Settings
- **WHEN** the player opens the graph on `1d6 / 2`
- **THEN** the totals 1, 2 and 3 each have probability 33.3 % and no bar is drawn at 0

#### Scenario: Default rounding
- **GIVEN** Division is left at Down
- **WHEN** the player opens the graph on `1d6 / 2`
- **THEN** 0 and 3 each have probability 16.7 % and 1 and 2 each 33.3 %

#### Scenario: Override does not reach the graph
- **WHEN** a result of `1d6 / 2` was re-rounded Up and the player opens See the odds
- **THEN** the graph's distribution is unchanged by that override
