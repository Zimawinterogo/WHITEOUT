# WHITEOUT — CODEX_HANDOFF (Integration Candidate)

**Status:** TEST CANDIDATE ONLY (not a verified release).
**Integration branch:** `fix/session01-stability` @ `cf12f3b` from V3 `7ae6689`.
**Updated:** 2026-12-19

SOLO only. DUO frozen. Whiteout 3.27.2 + Echo 1.4.2 installed in the primary Prism instance 1.21.1 (saves/world). Use **ИГРАТЬ | Whiteout — Сигнал · 01**. Preserve the legacy world and wait for plot 1 before moving the post. All 56 regression tasks passed. Assisted Minecraft checks covered 20 event types, the starter, both SOLO endings, S1 reconnect, replay, rest and C7 timing. The map has no explicit lobby return point. Next run SOLO naturally with full mods, checking supplies, flashlight, pursuit and dialogue timing. See docs/CURRENT_STATE.md for test boundaries.

## Historical integration notes (older profile instructions superseded)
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

## GAMEPLAY RELIABILITY — Branches from `feature/integration-candidate` (`66b5204`)

No changes were made to `main`, the main world, or the main Prism profile.
No Minecraft runtime test was executed; all automated checks below ran via JDK 21 (`F:\Program Files\Java\jdk-21.0.12.1`).

### TASK 1 — PROGRESSION RELIABILITY (P0)
- Branch: `fix/progression-reliability` (`309d296`)
- Changes:
  - Added single authoritative `LoopPolicy.canAdvance(...)` gate shared by `SignalStory.stopRoute`, `SignalStory.crossRoute`, and `SignalStory.cross` (fixes bypassing required beats, `needsPower()`, `needsModel()`, and pending `splice`/`handle` delays on route commit).
  - Removed double `cross(p, 1)` call in `SignalStory.crossRoute` when `n == 1`.
  - Added entry dialogue when transitioning into cycle 2 after `syncCycle()` clears client HUD overlays.
  - Cleared `"Выйти из леса"` / `"Продолжить путь"` objective immediately in `LakeStory.crossedForestExit` via `goal(server, "")` and `clear(server)`.
  - Fixed `SignalStory.search` and `UseBlockCallback` so players can always re-read the story note (`FoldedNote`) from the barrel even after opening it once or after the cache barrel was inspected (history entry is still recorded only once).
  - Compass teleportation audit: `TrailCompass.java` is HUD-only and `SignalStory.giveCompass` only gives vanilla `Items.COMPASS` named `"Компас Ильи"`; no right-click compass teleport exists in `gradle/src/` or `echo-addon/src/`.
- Tests (JDK 21):
  - `LoopPolicyTest OK` (expanded to all cycles `1..10`, out-of-order jumps, incomplete beats, `needsPower`, `needsModel`, delayed gates, unfinished investigation, unhealthy/ended states).
  - `LakeStoryPolicyTest: 566 assertions passed`.

### TASK 2 — REPLAY & SESSION LIFECYCLE (P0)
- Branch: `fix/replay-session-lifecycle` (`cac0442`)
- Changes:
  - Added `SoloReplayPolicy.shouldClearStoryItem(isCompass, customName, optionalSupplyTag)` so replay reset clears only `"Компас Ильи"` and `whiteout_optional_supply`-tagged items, preserving all normal player items.
  - Updated `SignalStory.resetProps` to clean dropped story `ItemEntity` instances in loaded overworld chunks and story items in authored barrels via `clearStoryItems`.
  - Updated `SignalStory.reset` to always close finale gates (`left`, `right`) and `knockDoor()` regardless of current cycle during partial-state recovery.
- Tests (JDK 21):
  - `SoloReplayPolicyTest OK`
  - `ReplayRecoveryPolicyTest OK`
  - `PASS SoloFinalePolicyTest: recovery guard and 7.5-second pacing`

### TASK 3 — AUDIO & ATMOSPHERE POLISH (P1)
- Branch: `feat/audio-atmosphere-polish` (`c0204b7`)
- Changes:
  - Extended `AtmosphereSoundPolicy` with `indoorWindFactor`, `transitionFactor`, and `canTriggerEventSound` (clamped, NaN-safe, prevents overlapping sound triggers within cooldown).
  - Added subtle vanilla sound cues in `SignalStory` for chessboard move (`BLOCK_WOOD_PLACE`, pitch `0.78`) and first reflection reveal (`BLOCK_GLASS_PLACE`, pitch `0.62`); intentionally kept `STILL`/`CAMP` silent.
  - Added `gradle/tests/AtmosphereSoundPolicyTest.java`.
- Tests (JDK 21):
  - `PASS AtmosphereSoundPolicyTest: storm, falloff, radio, indoor muffling, crossfade, cooldown`
  - `PASS GeneratorSoundWatchdogTest: healthy, initial load, interruption, distance, pause, cooldown`
  - `PASS: music continuity for all 16 saved slots and non-music keys`

### Local Gradle Build Instructions
```powershell
$env:JAVA_HOME = "F:\Program Files\Java\jdk-21.0.12.1"
$env:GRADLE_USER_HOME = "F:\Users\jabac\.gradle"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
Set-Location "D:\WHITEOUT-frosted-ui\gradle"
.\gradlew.bat assembleWhiteout --offline --no-daemon
```
- Remaining limitations: full `gradlew.bat` build and live Minecraft SOLO/DUO playthrough verification were not run inside this environment.

## FINAL RELIABILITY AUDIT — `feature/integration-candidate-v2`

Merged cleanly from `feature/integration-candidate` (`60a0358`, containing `66b5204` + `9ad03af` + `60a0358`) with:
- `fix/progression-reliability` (`309d296`)
- `fix/replay-session-lifecycle` (`cac0442`)
- `feat/audio-atmosphere-polish` (`c0204b7`, `084a14f`)

### TASK 1 — DUO RELIABILITY
- Added `DuoReliabilityPolicy` (`validVote`, `canBothAdvance`, `canFinish`, `shouldSendEndTitleOnReconnect`) and `gradle/tests/DuoReliabilityPolicyTest.java`.
- Updated `SignalStory.select()` (`commit/`), `SignalStory.finale()`, and `SignalStory.finish()` to validate votes strictly (`"first"`/`"second"`), require both DUO participants online and voted, and block double-finale triggers.
- Updated `SignalStory.closing()` so returning DUO players after credits also receive `EndTitle` (`В главное меню`) instead of an empty winter world.

### TASK 2 — LOBBY & ENDING
- Verified `BoardScreen` / `PartyScreen` SOLO/DUO flow and `EndTitle` return/replay/exit actions.
- Aligned `EndTitle.java` with Frosted UI V2 slate-blue frosted palette (`0xff0b1217` backdrop, `0xcd101b21` panel, `0xff9cb6bc` frost divider/label, `0xffeef4f6` title) without changing the approved `DialoguePanel`.

### TASK 3 — MODPACK AUDIT (PrismLauncher `WHITEOUT-SOLO-Key`)
- **Compass teleportation root cause CONFIRMED:** `worldedit-mod-7.3.8.jar` has `nav-wand-item=minecraft\:compass` and `nav-wand-distance=50` in `config/worldedit/worldedit.properties`. Neither `Whiteout` nor `Echo` implements right-click compass teleportation.
- **Builder-only mods (exclude from player release after checking world block usage):** `Axiom-6.1.3-for-MC1.21.1.jar`, `worldedit-mod-7.3.8.jar`, `litematica-fabric-1.21-0.19.61.jar`, `malilib-fabric-1.21-0.21.10.jar`.
- **Potential conflicts / review:** `AmbientSounds_FABRIC_v6.3.9_mc1.21.1.jar` (84 MB) and `sound-physics-remastered-fabric-1.21.1-1.5.1.jar` may overlap with Whiteout wind/silence ambience; `SimpleRPC-4.1.4.jar` is optional; `Whiteout-3.26.0-1.21.1.jar` and `Echo-1.4.0.jar` sizes differ between `D:\WHITEOUT-frosted-ui\mods` and the Prism instance (`27549822` vs `27806862`, `57124` vs `58049`).
- **Sodium + Iris + BSL:** `sodium-fabric-0.8.12-beta.1+mc1.21.1.jar` and `iris-fabric-1.8.14-beta.1+mc1.21.1.jar` are both `beta.1` builds; `shaderpacks` folder in `WHITEOUT-SOLO-Key` is currently empty (no BSL zip installed).
- **Dependencies verified (`fabric.mod.json`):**
  - `whiteout` (`3.26.0`): `fabricloader >=0.18.4`, `minecraft 1.21.1`, `java >=21`, `fabric-api >=0.116.17`, suggests `easy_npc 7.13.0` / `easy_npc_config_ui 7.13.0`.
  - `whiteout_echo` (`1.4.0`): `minecraft 1.21.1`, `java >=21`, `fabricloader >=0.16.0`, `fabric-api *`, `whiteout >=3.18.1`.
- No mods were automatically deleted.

### TASK 4 — STASH & TEST RESULTS
- Inspected `stash@{0}` (`PowerClient.java`): adds `BlockRenderLayerMap.INSTANCE.putBlock(Blocks.ICE, RenderLayer.getSolid())` so vanilla `minecraft:ice` enters `OpaqueDepth` during blizzard fog while keeping glass/windows in `TRANSLUCENT`. **Not auto-applied**; keep stashed until verified visually in-game.
- **JDK 21 tests (9/9 PASS):**
  - `LoopPolicyTest OK`
  - `LakeStoryPolicyTest: 566 assertions passed`
  - `SoloReplayPolicyTest OK`
  - `ReplayRecoveryPolicyTest OK`
  - `PASS SoloFinalePolicyTest: recovery guard and 7.5-second pacing`
  - `PASS AtmosphereSoundPolicyTest: storm, falloff, radio, indoor muffling, crossfade, cooldown`
  - `PASS GeneratorSoundWatchdogTest: healthy, initial load, interruption, distance, pause, cooldown`
  - `PASS: music continuity for all 16 saved slots and non-music keys`
  - `PASS DuoReliabilityPolicyTest: votes, dual-arrival, double-finale guard, reconnect EndTitle`
- **Status:** Integration candidate only — **not** a finished release until full `gradlew.bat assembleWhiteout` build and live SOLO/DUO Minecraft verification are completed.

## Performance & Release Engineering (base: eature/integration-candidate-v2 @ 9958db1)

- ix/performance-optimization (8d65928):
  - MomentView.java: replaced per-call 
ew Vec3d(...) allocation in mbience() with scalar squared-distance math, added props.clear() in clear(), replaced repeated unguarded world.getTime() calls with null-safe local long wt.
  - SignalStory.java: cleared cached maps/sets (BROKEN_NOTIFIED, offers, endTitles, locationWarned, isibility, sideViews, 
otified, openedSupplies) in SERVER_STOPPING.
- ix/save-integrity (4b8aa87):
  - Added SaveIntegrityPolicy.java (Check, alidEnding, sanitizeNonNegative, sanitizeString, alidate) and wired non-destructive validation + null-safe collection initialization into SignalStory.
  - Added gradle/tests/SaveIntegrityPolicyTest.java (verified on JDK 21: PASS).
- eature/release-automation (2eed623):
  - Upgraded 	ools/build_whiteout_and_echo.ps1 (JDK 21 auto-detect, GRADLE_USER_HOME, offline by default with -Online, runs pure-Java policy tests, builds Whiteout + Echo, prints SHA-256, logs to 	ools/logs/build-*.log).
  - Added 	ools/deploy_test.ps1 (defaults to WHITEOUT-SOLO-Key, refuses 1.21.1/main, checks Minecraft closed and duplicate JARs, -DryRun, backup to minecraft\mods_backups\<timestamp>, SHA-256 verification).
  - Added 	ools/rollback_test.ps1 (lists backups, verifies SHA-256, saves current JARs to pre-rollback-<timestamp>, asks confirmation unless -Force).
  - PowerShell AST syntax check: 0 errors across all 3 scripts.
- eature/release-packaging (957a58e):
  - Added README_PLAYER.md, RELEASE_CHECKLIST.md, KNOWN_ISSUES.md, BUILD_MANIFEST.json (
eleaseStatus: "CANDIDATE_NOT_VERIFIED_IN_GAME"), and 	ools/build_release_package.ps1 (0 PowerShell syntax errors).
- Limitations & Safety:
  - Full gradlew.bat builds and live Minecraft runtime/gameplay tests were not executed in this environment; no FPS numbers claimed.
  - main, the main world, and the main Prism profile (1.21.1) were not modified.
## Player Experience Polish (branch: `feature/player-experience-polish`, base: `feature/integration-candidate-v2` @ `74e4929`)

- **TASK 1 — Navigation & gradual hints (`2c984a8`):**
  - Added `NavigationHintPolicy.java` + `NavigationHintPolicyTest.java` (PASS on JDK 21).
  - Two-stage hints for mandatory beats in cycles 1..10: stage 1 observation at `60s`, stage 2 concrete direction at `120s`.
  - Deduplicated per `cycle:step:stage`; never fires immediately; never reveals optional caches/events or markers.
- **TASK 2 — Survival balance (`e28a581`, PRELIMINARY):**
  - Added `SurvivalBalancePolicy.java` + `SurvivalBalancePolicyTest.java` (PASS on JDK 21).
  - Grounded in `ShelterRest` (`13` half-second samples = `6.5s` rest → `120` samples = `60s` warmth, `minFood = 8`, `exposure = rate * 0.5f`) and `SupplyCache` (6 optional food caches in cycles 2,4,5,8,9,10; 2 fuses; 1 fuel).
  - Blocks repeat barrel claims (`canClaimSupplyBarrel`), flags DUO cycles where a single shared food cache requires shelter rest.
- **TASK 3 — Cycle diversity audit (1..10, grounded in `SignalScript.java`):**
  - Cycle 1 («Занесу по дороге»): lake/forest exit, tracks + thermos onboarding.
  - Cycle 2 («Я же закрывал»): own yard & gate furrow, first return illusion.
  - Cycle 3 («Смена»): sawmill humming + shift intercom (`use`), industrial shift from home.
  - Cycle 4 («Журнал приёма»): ranger station journal + radio model (`use`), introduces 3-second delay.
  - Cycle 5 («Лишний шаг»): blizzard navigation along white markers/lamps to elevated post.
  - Cycle 6 («Вчера»): post road check + return to cabin + unbroken window anomaly.
  - Cycle 7 («Сухие варежки»): service cabin shelter + gate latch memo (`use`), calm before chase.
  - Cycle 8 («Не отставай»): signal flare chase along clearing to station door, peak tension.
  - Cycle 9 («Три секунды»): transmission hall recordings + shutdown panel (`use`) + disappearing figure.
  - Cycle 10 («По другую сторону»): twin gates with shared latch mechanism, SOLO/DUO final choice.
  - Pacing note: sawmill/generator/cabin stops differ in interaction type (`reach` vs `use`) and atmosphere; watch cycle 3–4 back-to-back `use` steps during live playtest.
- **TASK 4 — Interaction prompts (`2658ffb`):**
  - Added `InteractionPromptPolicy.java` + `InteractionPromptPolicyTest.java` (PASS on JDK 21).
  - Requires line-of-sight (`!wall`), reach check, and `!hiddenAnomaly`; deduplicates same-tick `MAIN_HAND`/`OFF_HAND` triggers; preserves re-reading for `NOTE`/`PHOTO`.
- **TASK 5 — Accessibility settings (`fe9922e`):**
  - Added `AccessibilityConfig.java` + `AccessibilityConfigTest.java` (PASS on JDK 21).
  - Covers camera shake (`0..100`), visual static (`0..100`), dialogue text scale (`80..150`), text speed (`50..200`), atmosphere volume (`0..100`), decorative UI particles toggle; key=value persistence with safe clamping and Frosted UI V2 palette constants.
- **TASK 6 — Finale sequence verification:**
  - Verified `S1` keeps ambiguous final line (`"Оно вышло со мной?"` at `curtainAt - 28`), `S2`/`D2` curtain at `76`, `D3` at `54`, `D1` at `t+36` after threshold/walk.
  - Verified `SoloFinalePolicyTest` (7.5s pacing) and `DuoReliabilityPolicyTest` (double-finale & vote guards from `74e4929`).
- **Remaining manual checks:**
  - Wire client HUD/screen hooks for `NavigationHintPolicy`, `InteractionPromptPolicy`, and `AccessibilityConfig` inside Minecraft runtime.
  - Live playtest all 10 cycles (SOLO & DUO), survival feel, RX 580 + Sodium/Iris visuals, and finale pacing.
  - Main world, `main` branch, and Prism profile (`1.21.1`) were not modified during this task.

## Final Agent Handoff (`feature/integration-candidate-v3`)

### Merged branches into `feature/integration-candidate-v3` (base: `feature/integration-candidate-v2` @ `74e4929`)
- `fix/performance-optimization` (`8d65928`) — merged `3a20f52`
- `fix/save-integrity` (`4b8aa87`) — merged `a9d0a1c`
- `feature/release-automation` (`4841a32`, incl. `rollback_test.ps1` `-Include` fix, Minecraft process guard, JDK 21 & test checks) — merged `c372a21`
- `feature/release-packaging` (`8a0a2c4`, incl. UTF-8 no-BOM `BUILD_MANIFEST.json`) — merged `88370ab`
- `feature/player-experience-polish` (`1bf5779`) — merged in this commit (conflict in `CODEX_HANDOFF.md` resolved by preserving both sections)

### Additional bug fixes in `feature/integration-candidate-v2` (`74e4929`)
- `SignalStory.java`: added `!state.ending.isEmpty() || state.closingTicks != 0 || !data.vote.isEmpty()` guard in `choose/` and `commit/` handlers.
- `EndTitle.java`: increased `panelH` from `134` to `150` so the bottom button has clean padding.

### Stash & Working Tree
- `stash@{0}`: `On feature/integration-candidate: preserve uncommitted PowerClient ICE SolidLayer fix` (intentionally preserved, NOT applied automatically).
- Untracked folder: `release/` (pre-existing).
- `main` branch and main world were NOT modified.

### Unfinished Tasks & Known Issues
- Wire client HUD/screen hooks for `NavigationHintPolicy`, `InteractionPromptPolicy`, and `AccessibilityConfig` inside Minecraft runtime.
- Full `gradlew.bat` build and live Minecraft runtime testing (SOLO + DUO, all 10 cycles, survival feel, finale pacing, AMD RX 580 + Sodium/Iris) were NOT executed in this environment; `BUILD_MANIFEST.json` remains `CANDIDATE_NOT_VERIFIED_IN_GAME`.
- Compass teleport root cause: `config/worldedit/worldedit.properties` (`nav-wand-item=minecraft:compass`, `nav-wand-distance=50`), not Whiteout/Echo code.
- Blizzard ice visibility: `whiteout/shaders/winter.fsh` still uses `opaqueDepth` for fog distance (only flashlight `beamDepth` updated); optional `PowerClient.java` ICE `SolidLayer` workaround stays in `stash@{0}`.
- User preference: future updates/installs target Prism profile `1.21.1` directly and should bump the mod version before building/installing.

### GitHub Push Command
```powershell
git -C D:\WHITEOUT-frosted-ui push -u origin feature/integration-candidate-v3
```
