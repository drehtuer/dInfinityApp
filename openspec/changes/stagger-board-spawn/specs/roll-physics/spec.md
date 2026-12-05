## ADDED Requirements

### Requirement: The spawn schedule is part of the throw
The step on which each die of a throw is spawned SHALL be derived only from the throw, so a live roll, its replay, a headless run and a power-saving roll spawn every die on the same step. The golden digest SHALL include each die's spawn step. A die whose step has not come SHALL take no part in the world and SHALL NOT be drawn.

#### Scenario: Replay of a staggered throw
- **WHEN** a throw of `5d6` is replayed from its seed and shake record
- **THEN** every die is spawned on the same step as in the live roll and comes to the same face

#### Scenario: Die waiting its turn
- **WHEN** the third die of a throw has not reached its spawn step
- **THEN** no other die can touch it and it is not drawn

### Requirement: A late die never starts inside another
A die spawned after others are already in play SHALL be placed so that it does not overlap any die at that step, lifted above whatever lies under its spawn point and kept under the lid. No die already in play SHALL be moved to make room.

#### Scenario: Spawn point covered by a moving die
- **WHEN** a die's spawn point is occupied by a die thrown earlier at the step it is due
- **THEN** the new die starts above it, clear of it, and the earlier die is not moved by code
