## MODIFIED Requirements

### Requirement: Fair dice assumed

The distribution SHALL assume every face of every die is equally likely. When a formula includes a mesh die, whose fairness the app cannot verify, the graph SHALL say on screen that it assumes those dice are fair.

#### Scenario: Custom-painted d20
- **WHEN** a dice set's decorated d20 with standard values is graphed
- **THEN** its distribution is identical to the built-in d20's

#### Scenario: Formula with a mesh die
- **WHEN** a formula rolling an author's mesh die is graphed
- **THEN** the graph shows its distribution as if every face were equally likely, and says it assumes that die is fair
