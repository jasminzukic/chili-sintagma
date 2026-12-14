# Chilli Sintagma

A Web app for a party game where teams try to guess adjective-noun pairs (syntagmas) using progressively harder means of communication.

## How the Game Works

- minimum 4 players
- split into teams of 2 (if odd number of players, then one team is 3 persons)
- each team takes turns where one player reads the syntagma and tries to explain it to their teammate
- each team has a certain amount of time to explain as many syntagmas as they can
- each correct guess scores 1 point
- players are allowed to skip only one syntagma per turn
- the game runs for a certain amount of rounds where each round uses the same syntagmas

| Round | Name | Rule |
|-------|------|------|
| 1 | Verbal Explanation | Explain by talking. You cannot say either word shown on screen |
| 2 | Silent Charades | No sounds. Body language and gestures only |
| 3 | One Word | Say only one word related to the syntagma. You cannot say either word shown on screen |

- round ends when all syntagmas are guessed
- after each round, top-5 scorers are shown in a table
- next round begins with the same syntagmas as in the beginning of the game
- next round begins with the same team that ended the previous round
- next round's first team starts with only the remaining time from previous round
- when the last round finishes, the team with most points wins
  - if there are ties in scores, then the team with fewer skips wins


## License

Copyright (C) 2026 jasminzukic

This program is free software: you can redistribute it and/or modify it under the terms of the
GNU Affero General Public License as published by the Free Software Foundation, either version 3
of the License, or (at your option) any later version. See [LICENSE](LICENSE).
