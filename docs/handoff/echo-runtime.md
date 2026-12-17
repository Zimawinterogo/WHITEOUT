# Echo — runtime pass (17.12.2026)

Issue #6, base main f2b6207. Changes are confined to Echo source; no world, main-mod source, dependency, or binary JAR changes. PR #13 handles the build input separately.

## Changes
- Encounter checks that the active story step and actor UUID still match before ticking a leased scene. Disconnected, dead, spectator and wrong-world players are ignored. Time spent without a valid nearby target no longer advances the encounter clock.
- Cycle 5: the base mod now uses track +18 rather than the old +9. Keep the existing safe, visible spawn where possible; if hidden or too close, search a narrow corridor ahead for a visible floor at least 10 blocks from the viewer. If none exists, retain the original floor fallback. No terrain was inspected in-game; do not assume visibility is guaranteed.
- Cycle 8: use the same north-entry Z threshold as SignalStory (account for the half-block center).
- Runner, ReflectionScene, SnowTrail: visual effects are tied to the receiving client world and cleared on death/world change, including when the game is paused. No packet format changes.

## Acceptance (SOLO)
1. Cycle 5: approach track from the usual path, walk and stop twice. Check first appearance, movement, disappearance, trailing sound, and that the scene does not repeat after reaching the post.
2. Cycle 8: approach the red light, briefly lose sight, reach the door threshold; verify scene stops at the same threshold as progression. Try leaving the world mid-scene, rejoining and reaching the station.
3. Cycle 6 and 7: see the reflection and tracks; exit to title or change world while visible. No effects should render in a different world.
4. Restart a completed run and verify no old actor is moved or old effect rendered. Same-world client visual resets during a restart still require an explicit session-reset signal if observed; this patch only guards world identity/death.
5. Build from repository root using .\gradle\gradlew.bat -p echo-addon build (after PR #13 is integrated, use its documented full Whiteout JAR input). Install only the new Echo jar in a test copy.

## Verification
Static source comparisons and exact replacement checks only. The cloud runtime cannot clone from GitHub or access the local Fabric/Gradle setup; neither full compilation nor a Minecraft test has run. Verify before merging and do not treat the tracked Echo JAR as updated.
