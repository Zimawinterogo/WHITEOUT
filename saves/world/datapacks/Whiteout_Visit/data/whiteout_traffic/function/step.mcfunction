execute if entity @s[tag=traffic_seed_0] unless score @s wo_drive matches 0.. run scoreboard players set @s wo_drive 0
execute if entity @s[tag=traffic_seed_604] unless score @s wo_drive matches 0.. run scoreboard players set @s wo_drive 604
scoreboard players add @s wo_drive 1
execute if score @s wo_drive matches 1208.. run scoreboard players set @s wo_drive 0
function whiteout_traffic:route/root
