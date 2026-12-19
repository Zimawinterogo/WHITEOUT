# WHITEOUT — World Interaction Atlas

Baseline verified from `MomentView.java` and `DevToolkitPolicy.java` (`feature/solo-investigation` @ `4f3cf40`).
Formula for cycles `c = 1..10`: `x = baseX + ((c - 1) % 3) * 384`, `z = baseZ + ((c - 1) / 3) * 384`.
Exception: Cycle 5 wired phone is fixed at `8719.5, 74.0, 8774.5`.

## Post (Session 02, +27 Z, southern marker at 8447)
- Cycle 1: `8321, 73, 8441` | C2: `8705, 73, 8441` | C3: `9089, 73, 8441`
- C4: `8321, 73, 8825` | C5: `8705, 73, 8825` | C6: `9089, 73, 8825`
- C7: `8321, 73, 9209` | C8: `8705, 73, 9209` | C9: `9089, 73, 9209`
- C10: `8321, 73, 9593`

## Story Events (`MomentView.java`)
- C1 `rod`: `8409.5, 72.05, 8382.5` (`!seen(Moment.ROD)`)
- C2–10 `exchange_box`: `8304.5, 73.38, 8310.83` (`cycle >= 2`)
- C2 `supper_cups`: `8316.17, 73.08, 8306.12`, `8316.15, 73.08, 8306.87`, lantern `8316.6, 73.68, 8306.7` (`!second`)
- C3 `field_log`: `8387.4, 73.28, 8420.96`; `worker_coat`: `8356.5, 73.38, 8432.5`; `HALF`: `8355.6, 72.47, 8435.5`
- C4–10 `chessboard`: `8408.5, 73.02, 8382.7` (`turn` 0..6, `Moment.MOVES`)
- C4 `camp`: `8331.5, 71.34, 8270.5`, bed `8330.4, 71.34, 8270.5`, bread `8330.9, 71.36, 8271.1`
- C5 `phone` (fixed): `8719.5, 74.0, 8774.5` (`hung`); `EXTRA` lever: `8356.5, 73.3, 8432.5`; `hard_hat`: `8333.5, 74.26, 8395.6` (`power && !hung`)
- C6 `boot_pair_a`: `8287.5, 74.16, 8345.97`; `boot_pair_b`: `8292.93, 73.36, 8343.5`; `signal_hook`: `8328.5, 74.26, 8395.5`; lanterns: `8327.15, 74.36, 8392.5..8394.5`; `OTHER`: `8415.5, 73.25, 8382.87`
- C7 `PRINT`: `8316.4, 73.5, 8306.96`; `CUP`/`BOOK`: `8305.5, 72.92, 8304.5` & `8306.5, 72.92, 8302.5`
- C8 `glass_shard`: `8329.16, 74.18, 8388.9`
- C9 `hearth_lantern`: `8290.5, 75.45, 8339.7`; bowl: `8293.5, 74.25, 8345.5`
- C10 `still_candle`: `8331.5, 71.45, 8270.5` (`thaw ? CHEST : WHITE_CANDLE`); `ambience()`: `8331.5, 71, 9422.5`

## Dry-Run Tool
Run read-only against a backup copy of the world:
```powershell
python tools/audit_world_geometry.py --world "D:\path\to\backup_world" --out geometry_dry_run_report.json
```