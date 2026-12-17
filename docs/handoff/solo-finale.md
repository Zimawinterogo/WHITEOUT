# SOLO finale persistence and pacing — 17.12.2026

Additional integration pass for #1/#3/#8. Source changes only; no JAR, region or configuration changes in this pass.

- SignalStory constructor now checks required start/exit coordinates used by the compass before accepting the story, in addition to beat targets. Missing cycle sections get a descriptive error rather than a null dereference.
- SOLO confirmation commits vote and ending in the same atomic JSON replacement before playing effects. Older saves with a valid stored vote, completed final beat and missing ending recover on the next ready tick. The first closing tick reapplies the selected gates if a crash occurred between saving the ending and applying the blocks. DUO selection is not redesigned; the existing two-vote path is preserved with a guard against continuing after a failed write.
- Completed SOLO saves send the ending screen once per live player entity, including on rejoin, rather than leaving the player in an empty finished location without an indication. The completed flag is saved before the screen is sent. Reset clears delivery state. LakeStory join no longer sends a stale objective to a finished participant; client clears old goals, dialogue queue and scene overlays before showing the title.
- S1 road-marker and timeout thresholds move by 30 story ticks (7.5 seconds at 20 TPS). This raises minimum/maximum walk time; actual extra walk time can be less if the player reaches the marker between the old and new threshold. S2 timing and authored outcomes remain unchanged.

## Verified
SoloFinalePolicyTest compiled and executed using JDK 21 on isolated copies of the exact Git blobs: policy 07e9a6c, test 95712b3. PASS. Added to Gradle regressions. This checks recovery predicates and timing boundaries, not Minecraft integration or disk-failure handling.

## Acceptance before release
- Separate disposable saves for S1 and S2: confirm decision, quit/rejoin while closing and after credits. Verify same outcome, no repeated dialogue/old goal, no stuck waiting-for-partner message, correct gates and ending screen.
- Simulate legacy vote-only state (cycle 10, completed entry beat, personal vote first/second, empty ending), then join; it should finish with the original decision. Test invalid or incomplete vote separately; never invent an ending.
- Simulate failed progress write in a disposable copy; no effects should start after a failed SOLO commit. Restart with writable storage and verify prior durable state.
- Walk the S1 corridor at normal pace, compare with old build, ensure actual added time feels appropriate and corridor has enough length. Check S2 and existing DUO behavior are not regressed.
- Return to lobby/new game remains a separate task. The end screen is restored on rejoin, but no new replay/lobby button is claimed. Existing reset and lobby workflows require an integrated lifecycle and game testing.

Full Gradle, Fabric and Minecraft not run here. 
