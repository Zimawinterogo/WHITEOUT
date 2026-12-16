scoreboard objectives add wo_drive dummy
scoreboard players set #clock wo_drive 0
execute unless score #enabled wo_drive matches 0..1 run scoreboard players set #enabled wo_drive 1
execute unless data storage whiteout_plotfix:state {done:1b} run function whiteout_traffic:plot_fix_prepare
