# WHITEOUT — CODEX_HANDOFF (Integration Candidate)

**Status:** TEST CANDIDATE ONLY (not a verified release).
**Integration branch:** `feature/integration-candidate` (branched from `feature/solo-investigation` @ `4f3cf40`).
**Updated:** 2026-12-18

## Hard Invariants (Preserved)
- `main` (`54a2e85`), `feature/solo-investigation` (`4f3cf40`), `feature/frosted-ui-test` (`4f3cf40`) were NOT modified.
- Main world, main Prism profile `1.21.1`, and `D:\MinecraftProject` (`feature/claude-map-development`) were NOT modified.
- No force pushes were used.

## Integrated Branches & Commits

| Component | Branch | Source Commit | Merge Commit | Key Files |
|---|---|---|---|---|
| Frosted Glass V2 (approved base) | `feature/solo-investigation` | `4f3cf40` | base | `DialoguePanel.java`, `frosted_panel.png`, `frosted_portrait_frame.png` |
| Narrative Polish | `feature/narrative-polish` | `c08496c` | `ae844ff` | `LakeDialogueLines.java`, `LakeDialogueLinesTest.java`, `NARRATIVE_AUDIT.md`, `POLISH_HANDOFF.md` |
| Flashlight Diagnostics & Cleanup | `fix/flashlight-rendering` | `32b0a29` | `e4fcd05` | `FlashlightDiagnostics.java`, `LastLight.java` |
| Developer Toolkit | `feature/developer-toolkit` | `d0a2340` | `196bb4a` | `DevToolkit.java`, `DevToolkitHud.java`, `DevToolkitPolicy.java`, `PowerDevices.java`, `StoryDialogueHud.java`, `DevToolkitTest.java`, `DEVELOPER_TOOLKIT.md` |
| Custom Story Props | `feature/custom-story-props` | `3d5486a` | `a32c3c2` | `MomentPropModels.java`, `MomentView.java`, `ReflectionScene.java`, 6 PNG textures |
| World Geometry Audit | `fix/world-geometry-polish` | `e00fbb3` | `8145051` | `WORLD_INTERACTION_ATLAS.md`, `geometry_dry_run_report.json`, `tools/audit_world_geometry.py` |

## Additional Integration Changes
- **Archival photos wired in `SignalCard.java`:** replaced procedural pixel placeholders with `DrawContext.drawTexture` for:
  - `whiteout:textures/gui/photos/photo_porch_evening.png` (`"Вечер на крыльце"`)
  - `whiteout:textures/gui/photos/photo_pier_west.png` (`"Снимок · ... запад"`)
  - `whiteout:textures/gui/photos/photo_pier_east.png` (`"Снимок · ..."` east)
- **Build script added:** `tools/build_whiteout_and_echo.ps1` (sets `JAVA_HOME=F:\Program Files\Java\jdk-21.0.12.1`, builds Whiteout + Echo, prints SHA-256 hashes, never touches main Prism `1.21.1`).

## Compatibility Verification (Static + JDK 21 Unit Tests)
- **Git merge conflicts:** 0 across all 5 branches.
- **`LakeDialogueLinesTest` (JDK 21):** `PASS: 12 stable dialogue IDs, non-blank texts, and fallbacks`.
- **`DevToolkitTest` (JDK 21):** `PASS DevToolkitTest: permissions, parsing, reset TTL, scrubbing, validator, coords`.
- **Frosted UI V2:** intact in `DialoguePanel.java` (`frosted_panel.png`, `frosted_portrait_frame.png`); `DevToolkitHud.register()` coexists in `StoryDialogueHud.java:43`.
- **Echo API compatibility:**
  - `ReflectionScene.java:47` -> `dev.whiteout.power.LakeStoryClient.onReset(Runnable)` (present in `LakeStoryClient.java:31`).
  - `StoryMixin.java:14` -> `@Mixin(targets="dev.whiteout.power.SignalStory",remap=false)`, calls `SignalScript.Beat` / `completeBeat(SignalScript.Beat)` (unchanged at `SignalStory.java:387`).
  - `LastLight.java:59-60` -> registers `FlashlightDiagnostics.register()` and clears `tempLightPos` on `LakeStoryClient.onReset`.
- **Flashlight bytecode findings (JDK 21 `javap`):**
  - `LampFeature` is only the player headlamp 3D model (hidden in first person), NOT the `packed_ice` artifact source.
  - `OpaqueDepthSelector` reflects `IrisRenderingPipeline.renderTargets` (`setAccessible(true)`), fragile on `iris-fabric-1.8.14-beta.1+mc1.21.1.jar`.

## Sandbox Build Limitation
Full Gradle build (`clean assembleWhiteout check` + `echo-addon`) **could not run in the sandbox** because the sandbox lacks write access to `F:\Users\jabac\.gradle\wrapper\dists\...` (`Could not create parent directory for lock file`). Run locally:

```powershell
Set-Location D:\WHITEOUT-frosted-ui
.\tools\build_whiteout_and_echo.ps1
```

## Prioritized Remaining Tasks
1. **P0 — Local full build:** Run `.\tools\build_whiteout_and_echo.ps1` and install both JARs into a **test** Prism instance (`WHITEOUT-SOLO-Key`).
2. **P0 — Flashlight artifact root cause on `packed_ice`:** Run `/whiteout-flashlight-diag report` in-game with and without BSL/Iris; inspect remaining bytecode of `OpaqueDepthSelector` and `WinterEffect` if artifact persists.
3. **P1 — World geometry post move:** Execute physical Anvil/NBT post move (`8321 73 8414` across 10 cycles) on the backup copy (`D:\WHITEOUT-frosted-ui\backups\solo-key-world-regions-20261218\`) and verify structures/block entities.
4. **P1 — SignalCard visual polish:** Verify aspect ratio/framing of the 3 archival photos in-game at GUI scale 2 and 3.
5. **P2 — Optional real map screenshots:** Replace stylized archival PNGs with actual in-game screenshots if desired.

## Manual Test Sequence (30–45 min, Test Profile Only)
1. **0–5 min — Launch & Sanity:** Start `WHITEOUT-SOLO-Key` with freshly built `Whiteout` + `Echo` JARs. Confirm zero mixin/crash errors in log.
2. **5–12 min — Developer Toolkit:**
   - `/whiteout debug status`
   - `/whiteout debug objectives`
   - `/whiteout debug flags`
   - `/whiteout debug cycle 1` -> `/whiteout debug cycle 5` -> `/whiteout debug cycle 10` -> back to `1`
   - Verify `DevToolkitHud` does not overlap Frosted Glass V2 dialogue panel.
3. **12–20 min — Frosted UI V2 & Narrative Polish:**
   - Trigger Cycle 1 lake dialogue (`8321 73 8414` area) and check `lake_01_arrival`..`lake_08_reserve_started` phrasing and readability.
   - Open SignalCard for `"Вечер на крыльце"` and `"Снимок · ..."` (west/east) to verify all 3 archival photos render crisply without stretching/pink-black missing textures.
4. **20–30 min — Custom Story Props & Echo:**
   - Inspect `MomentPropModels` props (`old_telephone`, `chessboard`) and `ReflectionScene` (`reflection_watcher.png` wide model).
   - Trigger a reset and confirm `ReflectionScene` + `LastLight` cleanup via `LakeStoryClient.onReset` works without NPE/duplication.
5. **30–40 min — Flashlight Diagnostics on `packed_ice`:**
   - Stand on frozen lake (`minecraft:packed_ice`), turn flashlight on/off with BSL shaders enabled.
   - Run `/whiteout-flashlight-diag report` and record Sodium/Iris state, foot/target block, nearby `minecraft:light` count, and `LastLight.hasTempLight()`.
   - Repeat once with shaders disabled to isolate `OpaqueDepthSelector`/`WinterEffect` vs. `Blocks.LIGHT`.
6. **40–45 min — Reset Safety:**
   - Run `/whiteout debug reset` (verify confirmation TTL flow) and confirm clean state return.