# WHITEOUT — Developer Toolkit

Branch: `feature/developer-toolkit` (based on `feature/solo-investigation` @ `4f3cf40`)

Built-in debugging, event inspection, validation, and diagnostic reporting toolkit.
Disabled by default during normal gameplay.

## Security & Activation

All `/whiteout debug ...` commands require **both**:
1. Operator permission level `>= 2`.
2. Development mode enabled via `/whiteout debug enable` or JVM flag `-Dwhiteout.dev=true`.

Normal players cannot access or trigger debug commands, and accidental resets are prevented by a 30-second single-use confirmation code.

## Server Commands (`/whiteout debug ...`)

### Mode & Progression (P0)
- `/whiteout debug enable` — Enable developer toolkit (op >= 2).
- `/whiteout debug disable` — Disable developer toolkit (op >= 2).
- `/whiteout debug status` — Show current cycle, mode, completed events count, zones, last trigger, block reason.
- `/whiteout debug cycle <1-10>` — Log & delegate cycle transition to `whiteout signal cycle <n>`.
- `/whiteout debug mode <solo|duo>` — Switch mode flag with validation.
- `/whiteout debug objectives` — Show counts of completed events and story variables.
- `/whiteout debug flags` — List up to 24 active story flags/variables from `Store`.
- `/whiteout debug reset` — Generate a 30s single-use confirmation code.
- `/whiteout debug reset confirm <code>` — Confirm and delegate full reset to `whiteout signal reset`.

### Story Events (P0)
- `/whiteout debug event list` — List all catalogued story events with cycle ranges.
- `/whiteout debug event info <id>` — Show base & current-cycle coordinates, description, and delayed consequence coordinates.
- `/whiteout debug event tp <id>` — Teleport player safely near the event for the active cycle.
- `/whiteout debug event trigger <id>` — Record & log event trigger.
- `/whiteout debug event reset <id>` — Remove event from `completedEvents`.
- `/whiteout debug event dependencies <id>` — Show dependency IDs and delayed interaction coordinates.

### Environment Testing (P1)
- `/whiteout debug env hunger <0-20>` — Set player food level using vanilla `HungerManager`.
- `/whiteout debug env weather <clear|rain|thunder>` — Delegate to vanilla weather command.
- `/whiteout debug env sound <sound_id>` — Play `whiteout:<sound_id>` for the executing player.
- `/whiteout debug env diagnostics` — Delegate to existing `whiteout power diagnostics`.

### Diagnostics & Map Validator (P1/P2)
- `/whiteout debug validate` — Run read-only validation of duplicate event IDs, cycle bounds, overworld coordinate bounds, dimension format, dependency references, and loaded-chunk state. Never modifies the world.
- `/whiteout debug export` — Write privacy-safe diagnostic report (redacting tokens/secrets/auth/IP/UUID patterns) to `config/whiteout/dev_diagnostics_<timestamp>.txt`.

## Client Commands & Debug HUD

- `/whiteout-debug-hud on|off|toggle` — Toggle compact debug overlay (OFF by default). Shows cycle, mode, player coordinates, nearest story event & distance, last trigger, block reason, and `hung`/`power`/`thaw` flags.
- Dialogue preview (reusing existing Frosted UI V2 command): `/whiteout-ui-test short|long|npc|clear`.

## Added / Modified Files

- `gradle/src/main/java/dev/whiteout/power/DevToolkitPolicy.java` — pure-Java permissions, parsing, reset TTL confirmation, ring-buffer logger, secret scrubber, event catalog, and read-only validator.
- `gradle/src/main/java/dev/whiteout/power/DevToolkit.java` — server commands under `/whiteout debug`.
- `gradle/src/main/java/dev/whiteout/power/DevToolkitHud.java` — toggleable client Debug HUD.
- `gradle/src/main/java/dev/whiteout/power/PowerDevices.java` — calls `DevToolkit.register();`.
- `gradle/src/main/java/dev/whiteout/power/StoryDialogueHud.java` — calls `DevToolkitHud.register();`.
- `gradle/tests/DevToolkitTest.java` — offline regression test for `DevToolkitPolicy`.
- `DEVELOPER_TOOLKIT.md` — this documentation.

## Build & Verification (Run Locally)

```powershell
Set-Location D:\WHITEOUT-frosted-ui\gradle
.\gradlew.bat clean assembleWhiteout check
```

Notes / Honest limitations:
- `DevToolkit.java` delegates cycle transitions and resets to existing `/whiteout signal ...` commands instead of duplicating story state mutation logic.
- Full in-game testing of `whiteout signal cycle`, `whiteout signal reset`, chunk/block-entity checks, and HUD rendering requires launching Minecraft manually.
- Echo compatibility (`LakeStoryClient.onReset`) is untouched.