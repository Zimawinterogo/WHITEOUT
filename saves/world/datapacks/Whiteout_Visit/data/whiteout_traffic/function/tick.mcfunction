scoreboard players add #clock wo_drive 1
execute if score #clock wo_drive matches 4.. if score #enabled wo_drive matches 1 as @e[type=minecraft:item_display,tag=whiteout_traffic] at @s unless entity @a[distance=..5] run function whiteout_traffic:step
execute if score #clock wo_drive matches 4.. run scoreboard players set #clock wo_drive 0
