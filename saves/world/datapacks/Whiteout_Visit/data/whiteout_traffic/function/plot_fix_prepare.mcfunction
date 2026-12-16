# Whiteout one-time Plot 01 repair: preload chunks, then apply after a few ticks.
forceload add 8202 8271 8287 8344
forceload add 8331 8384 8416 8457
schedule function whiteout_traffic:plot_fix_apply 5t replace
