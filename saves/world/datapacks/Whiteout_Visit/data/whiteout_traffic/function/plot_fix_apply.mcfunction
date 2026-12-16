# Whiteout one-time Plot 01 seam repair after sawmill swap
# Reconstructs tree continuity from the original forest source around B onto A.
fill 8202 61 8271 8213 92 8344 minecraft:air replace minecraft:spruce_leaves
fill 8202 61 8271 8213 92 8344 minecraft:air replace minecraft:spruce_log
fill 8202 93 8271 8213 124 8344 minecraft:air replace minecraft:spruce_leaves
fill 8202 93 8271 8213 124 8344 minecraft:air replace minecraft:spruce_log
fill 8276 61 8271 8287 92 8344 minecraft:air replace minecraft:spruce_leaves
fill 8276 61 8271 8287 92 8344 minecraft:air replace minecraft:spruce_log
fill 8276 93 8271 8287 124 8344 minecraft:air replace minecraft:spruce_leaves
fill 8276 93 8271 8287 124 8344 minecraft:air replace minecraft:spruce_log
fill 8214 61 8271 8275 92 8282 minecraft:air replace minecraft:spruce_leaves
fill 8214 61 8271 8275 92 8282 minecraft:air replace minecraft:spruce_log
fill 8214 93 8271 8275 124 8282 minecraft:air replace minecraft:spruce_leaves
fill 8214 93 8271 8275 124 8282 minecraft:air replace minecraft:spruce_log
fill 8214 61 8333 8275 92 8344 minecraft:air replace minecraft:spruce_leaves
fill 8214 61 8333 8275 92 8344 minecraft:air replace minecraft:spruce_log
fill 8214 93 8333 8275 124 8344 minecraft:air replace minecraft:spruce_leaves
fill 8214 93 8333 8275 124 8344 minecraft:air replace minecraft:spruce_log
clone 8331 65 8384 8342 96 8457 8202 61 8271 filtered minecraft:spruce_leaves force
clone 8331 65 8384 8342 96 8457 8202 61 8271 filtered minecraft:spruce_log force
clone 8331 97 8384 8342 128 8457 8202 93 8271 filtered minecraft:spruce_leaves force
clone 8331 97 8384 8342 128 8457 8202 93 8271 filtered minecraft:spruce_log force
clone 8405 65 8384 8416 96 8457 8276 61 8271 filtered minecraft:spruce_leaves force
clone 8405 65 8384 8416 96 8457 8276 61 8271 filtered minecraft:spruce_log force
clone 8405 97 8384 8416 128 8457 8276 93 8271 filtered minecraft:spruce_leaves force
clone 8405 97 8384 8416 128 8457 8276 93 8271 filtered minecraft:spruce_log force
clone 8343 65 8384 8404 96 8395 8214 61 8271 filtered minecraft:spruce_leaves force
clone 8343 65 8384 8404 96 8395 8214 61 8271 filtered minecraft:spruce_log force
clone 8343 97 8384 8404 128 8395 8214 93 8271 filtered minecraft:spruce_leaves force
clone 8343 97 8384 8404 128 8395 8214 93 8271 filtered minecraft:spruce_log force
clone 8343 65 8446 8404 96 8457 8214 61 8333 filtered minecraft:spruce_leaves force
clone 8343 65 8446 8404 96 8457 8214 61 8333 filtered minecraft:spruce_log force
clone 8343 97 8446 8404 128 8457 8214 93 8333 filtered minecraft:spruce_leaves force
clone 8343 97 8446 8404 128 8457 8214 93 8333 filtered minecraft:spruce_log force
fill 8214 103 8283 8275 112 8332 minecraft:air replace minecraft:spruce_leaves
fill 8214 103 8283 8275 112 8332 minecraft:air replace minecraft:spruce_log
fill 8214 113 8283 8275 122 8332 minecraft:air replace minecraft:spruce_leaves
fill 8214 113 8283 8275 122 8332 minecraft:air replace minecraft:spruce_log
fill 8214 123 8283 8275 126 8332 minecraft:air replace minecraft:spruce_leaves
fill 8214 123 8283 8275 126 8332 minecraft:air replace minecraft:spruce_log
clone 8343 107 8396 8404 116 8445 8214 103 8283 filtered minecraft:spruce_leaves force
clone 8343 107 8396 8404 116 8445 8214 103 8283 filtered minecraft:spruce_log force
clone 8343 117 8396 8404 126 8445 8214 113 8283 filtered minecraft:spruce_leaves force
clone 8343 117 8396 8404 126 8445 8214 113 8283 filtered minecraft:spruce_log force
clone 8343 127 8396 8404 130 8445 8214 123 8283 filtered minecraft:spruce_leaves force
clone 8343 127 8396 8404 130 8445 8214 123 8283 filtered minecraft:spruce_log force
forceload remove 8202 8271 8287 8344
forceload remove 8331 8384 8416 8457
data modify storage whiteout_plotfix:state done set value 1b
