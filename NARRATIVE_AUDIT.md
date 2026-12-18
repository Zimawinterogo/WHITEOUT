# WHITEOUT — Narrative & Dialogue Audit (`feature/narrative-polish`)

## Verified Findings
- `LakeDialogueLines.java`: found **6** lines containing ellipsis (`...` / `…`) — candidate spots to tighten pacing and remove excessive pauses.
- `StoryDialogueHud.java`: informational lines are queued through `QUEUE` (`ArrayDeque`), cleared cleanly per story via `clearScript(String id)`, and interactive scripts (choices / auto-replies) fall back to modal `DialogueScreen`.
- Compatible with Frosted Glass V2 (`4f3cf40`) and `LakeStoryClient.onReset` (Echo 1.4.0).

## Polish Checklist (No Unapproved Plot Changes)
- Replace artificial horror clichés, redundant descriptions of obvious events, and excessive ellipses with short, grounded speech.
- Gradual emotional arc across cycles 1–10: irritation/confusion → fatigue → quiet dread → direct resolve.
- Add small optional everyday details for Ilya, the fisherman, and side characters through existing props/interactions (avoid piling on extra notes).
- Technical audit items to verify in-game:
  - One-shot dialogue non-repetition across save/load.
  - Simultaneous trigger queue ordering (`StoryDialogueHud.QUEUE`).
  - No lost critical lines during cycle transitions.
  - DUO sync and full reset via `LakeStoryClient.onReset`.
  - Line wrapping and readability inside Frosted Glass V2 panel.