# SOLO replay, lobby and journal — 17.12.2026

## Implemented in PR #18 (source candidate)
- EndTitle shows confirmed "Начать заново" for a finished SOLO owner. The optional "Вернуться в лобби" appears only when a real SOLO board session and an explicit return position are configured. Server checks S1/S2, completed credits, current owner, one online player, alive/ready, overworld, healthy stores, no shared scene or DuoTest. Ordinary players cannot use the reset before completing the run or on another player's session.
- Reuses the existing full reset rather than duplicating it: restores lake journal, resets plot progression and props, compass, goals, story variables and profiles. Loads relevant authored chunks for reset even from the finale. Preserves lobby card, photos, difficulty, start configuration and STARTED marker for direct replay. On lobby return, release the board only after successful story reset; if final board save or position check fails, fall back to cycle 1. Sends RESET to client; new Echo hook clears same-world reflection, snow marks and runner visuals. Existing operator restart and DUO gameplay preserved in scope; no DUO redesign.
- If a board is configured but has not started, lake and signal story do not activate. If no board is configured, original direct start remains possible.
- SOLO journal: J (configurable), or /whiteout signal journal or /whiteout signal history. Server sends the owner's delivered history one entry at a time. Per-run chronology, duplicate suppression within same cycle, up to 256 entries, saves alongside signal progress, clears on new run. Receives SignalStory lines, first-cycle canonical LakeDialogueLines and FoldedNote reserve hints; older saves do not retroactively invent past history. Existing DUO clue journal retained. Edited client-only dialogue scripts can differ from canonical lake text; full authored custom-script capture is not implemented.
- Added one short SOLO thermos callback in C6 and S1 internal thought "Оно вышло со мной?" before the curtain; no new notes/choices.

## World setup (after physical lobby is built)
1. On test copy, place/configure Story Board card using existing Creative + OP editor. Set start dimension minecraft:overworld and the real first-cycle start, with actual walkable floor. Do not use invented coordinates for the lobby.
2. Stand in the intended lobby return area in overworld with safe floor, Creative + OP; execute /whiteout solo-lobby set. Writes only whiteout-solo-lobby-return.json in that world, validated at use. Not a world modification in Git.
3. Start from board in survival, play SOLO normally to S1/S2, verify buttons and return position; then launch again. With no configured lobby, direct restart should still work.
4. /whiteout solo-replay confirm and /whiteout solo-lobby return confirm are guarded server commands behind the same rules; UI sends only after second click. Escape/failed action can be retried by command or rejoining.

## Verified (exact source blobs, JDK 21)
- SoloReplayPolicyTest PASS: policy 13a0896, test 804d84e.
- NarrativeHistoryTest PASS: policy 2c813ca, test 7edce91.
- SoloFinalePolicyTest rerun PASS: policy 07e9a6c, test 95712b3.
- Tests registered in Gradle check. No Fabric/Gradle dependency resolution or Minecraft launch in this environment.

## Remaining runtime acceptance and known limitations
- Validate both paths at actual game speed, with ordinary player/no OP; reject commands before credits and on multiplayer/other owner. Check all reset block states, thermos, Echo, history, repeated run, scoreboard/board, no stale UI. Confirm no target collision, low-resolution GUI, keybinding conflict, and canonical vs custom dialogue. The existing reset is across multiple files and world state, not one durable transaction; abrupt process termination between files or before teleport requires recovery testing and may still require operator intervention. Do not declare crash-safe replay. Preserve arbitrary player inventory rather than wipe it; check whether campaign items or consumed optional supplies need an authored baseline snapshot for a completely identical replay. No physical lobby or board configuration in tracked world yet.
- This pass changes source only, not binary world, JARs or dependencies. Full compile and Minecraft smoke test are mandatory.

## Follow-up
The later recovery pass adds a durable replayIntent and epoch-based resume. See docs/handoff/solo-reset-recovery.md for the current behavior and the still-required crash-injection tests. The original limitation about multi-file non-atomicity still applies; do not confuse a recoverable intent with an atomic world transaction.
