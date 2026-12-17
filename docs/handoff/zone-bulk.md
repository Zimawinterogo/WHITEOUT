# Zone bulk controls — 17.12.2026

Issue #5 (authoring controls). Based on main f2b6207.

## Implementation
The meteor-resonator folder overview now offers «Все вкл.» and «Все выкл.» with explicit confirmation. They target all saved zones, irrespective of folder/dimension. Server authorization reuses EditorHistory.allowed (creative, operator level 2, resonator held). The existing editor request/status protocol carries the new action, and pending changes block a second write until acknowledgement.

The only changed field is the top-level Zone.enabled. The server makes a single save and sync for a non-empty change; the existing rollback path protects the original zone list on failure. No-op requests do not save or add Undo history. One Undo restores the original mixed flags, not just the opposite global value, and rejects a conflicting edit to a touched flag. The history is session-local, as before. No world files, grid wiring, geometry, folder assignments, or JARs were changed.

## Verification
Added ZoneBulkPolicyTest to Gradle's regression list (disabled/enabled flags, no-op, unchanged other fields, original objects, conflict-aware undo, preserving newly added zones). This environment cannot access the local Fabric dependencies or clone GitHub; test is written but not run. The implementation was checked against existing Zone.enabled, Zone.copy, Store.save and EditorHistory usage.

Before merge:
- From gradle/ run .\gradlew.bat regressionZoneBulkPolicyTest and .\gradlew.bat build.
- In a disposable world with mixed zone flags, open the resonator folder overview, cancel one confirmation, disable all, Undo, enable all, Undo. Check persistence after exiting/reopening and no changes to zone IDs, geometry or assignments.
- Check denied request without operator/creative/controller and a failed save. Do not use bulk enable blindly in a release world; some existing zones are intentionally disabled. Undo is only available within the active editor session.
- Test small GUI scale/resolution. Verify all zones are listed after switching folder or reopening; this patch changes stored flags, not per-zone visual overlays or zone geometry.
