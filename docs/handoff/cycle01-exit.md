# Cycle 01 — missing exit target (17.12.2026)

Issues #1, #2, #10; main f2b6207. Only one text configuration value was added; no region files, NBT, route bounds, Java, or JAR were modified.

SignalStory.tick() calls point(1,"exit") when LakeStory.canExitLake becomes true. The installed sites JSON previously omitted that key. This can throw during a server tick. The new [8320,72,8423] is the center X / lower Z of the existing plot_01_next trigger, with Y inferred from the next arrival and route dy. This exact derivation matches all eight configured exits 02–09; the next arrival is inside the translated trigger. SignalStory uses only X/Z for its compass packet, so Y is not an asserted walkable floor coordinate.

Read-only preflight function from PR #11 was executed on actual repository JSON before and after the change: before 1 error (missing/invalid site 1/exit), after 0 errors; the same warning for plot_10_next remains. Structural comparison confirms no other JSON changes.

World owner/integrator: take this one text change into the current working copy only if the route has not been moved. Confirm in a disposable world that after finding tracks the compass points to the actual walkable exit and the 01→02 transition works. If the path was moved, update the target to match the real route. Minecraft and Gradle were not run; do not close #1/#2 or infer all progression is fixed.
