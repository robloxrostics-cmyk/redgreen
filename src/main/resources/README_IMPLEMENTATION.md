# Implementation status

This is an initial code foundation, not a feature-complete release.

Implemented foundation:
- Maven project and Paper plugin descriptor.
- Default configuration for the agreed game design.
- Coordinate persistence helper.
- Basic /arg join and /arg leave registration.
- Admin coordinate setters: /arg setstart, /arg setfinish, /arg setdoll, /arg setwatchroom, /arg setlobby, /arg sethouse1, /arg sethouse2, /arg sethouse3.
- Initial red-light movement listener and spectator-room teleport when a spectator-room coordinate is configured.
- Initial command restriction for eliminated players.

Not yet implemented:
- Three-house player distribution, countdown and door control.
- Green/red light scheduler and doll animation.
- Finish ordering, top-three reward execution and match lifecycle.
- Scoreboard, title/actionbar, GUI administration and player management.
- Spectator restoration, SQLite stats and leaderboard.
- Full region protection and offline/quit recovery.
- Resource-pack hosting/prompt.

Do not deploy as a finished minigame until these items are implemented and the build and gameplay have been tested.
