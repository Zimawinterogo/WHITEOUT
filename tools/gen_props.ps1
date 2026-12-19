$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

$RES = "D:\WHITEOUT-frosted-ui\gradle\src\main\resources"
$TEX_DIR = Join-Path $RES "assets\whiteout\textures\prop"
$MOD_B   = Join-Path $RES "assets\whiteout\models\block"
$MOD_I   = Join-Path $RES "assets\whiteout\models\item"
$BS_DIR  = Join-Path $RES "assets\whiteout\blockstates"
$LT_DIR  = Join-Path $RES "data\whiteout\loot_table\blocks"

foreach ($d in @($TEX_DIR, $MOD_B, $MOD_I, $BS_DIR, $LT_DIR)) {
    New-Item -ItemType Directory -Force -Path $d | Out-Null
}

function Clamp([int]$v) { if ($v -lt 0) { 0 } elseif ($v -gt 255) { 255 } else { $v } }
function Col([int]$r, [int]$g, [int]$b, [int]$a = 255) { [System.Drawing.Color]::FromArgb((Clamp $a), (Clamp $r), (Clamp $g), (Clamp $b)) }
function SetPx($bmp, [int]$x, [int]$y, $c) { if ($x -ge 0 -and $x -lt $bmp.Width -and $y -ge 0 -and $y -lt $bmp.Height) { $bmp.SetPixel($x, $y, $c) } }
function Rect($bmp, [int]$x0, [int]$y0, [int]$x1, [int]$y1, $c) {
    for ($y = $y0; $y -lt $y1; $y++) { for ($x = $x0; $x -lt $x1; $x++) { SetPx $bmp $x $y $c } }
}
function NoiseRect($bmp, [int]$x0, [int]$y0, [int]$x1, [int]$y1, [int]$r, [int]$g, [int]$b, [int]$amp, $rng) {
    for ($y = $y0; $y -lt $y1; $y++) {
        for ($x = $x0; $x -lt $x1; $x++) {
            $d = $rng.Next(-$amp, $amp + 1)
            SetPx $bmp $x $y (Col ($r+$d) ($g+$d) ($b+$d))
        }
    }
}
function LinePx($bmp, [int]$x0, [int]$y0, [int]$x1, [int]$y1, $c, [int]$dash = 0) {
    $dx = $x1 - $x0; $dy = $y1 - $y0
    $steps = [Math]::Max([Math]::Abs($dx), [Math]::Max([Math]::Abs($dy), 1))
    for ($i = 0; $i -le $steps; $i++) {
        if ($dash -gt 0 -and ([int]([Math]::Floor($i / $dash)) % 2) -eq 1) { continue }
        $x = [int][Math]::Round($x0 + $dx * $i / $steps)
        $y = [int][Math]::Round($y0 + $dy * $i / $steps)
        SetPx $bmp $x $y $c
    }
}
function SavePng($bmp, [string]$name) {
    $p = Join-Path $TEX_DIR $name
    $bmp.Save($p, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}
function WriteUtf8NoBom([string]$path, [string]$text) {
    $enc = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($path, $text, $enc)
}
function AllFaces([string]$t) { return [ordered]@{ north=@{texture=$t}; east=@{texture=$t}; south=@{texture=$t}; west=@{texture=$t}; up=@{texture=$t}; down=@{texture=$t} } }
function Box($fr, $to, $faces, $rot = $null) {
    $o = [ordered]@{ from=$fr; to=$to; faces=$faces }
    if ($null -ne $rot) { $o.rotation = $rot }
    return $o
}
function WriteJson([string]$path, $obj) {
    $txt = $obj | ConvertTo-Json -Depth 12
    WriteUtf8NoBom $path ($txt + "`n")
}

# =========================================================================
# 1. RADIO RECEIVER
# =========================================================================
$rng = New-Object System.Random 101
$b = New-Object System.Drawing.Bitmap 16, 16
NoiseRect $b 0 0 16 16 78 84 79 8 $rng
for ($i = 0; $i -lt 16; $i++) {
    SetPx $b $i 0 (Col 104 110 104); SetPx $b $i 15 (Col 50 54 51)
    SetPx $b 0 $i (Col 94 100 94);   SetPx $b 15 $i (Col 52 56 53)
}
foreach ($pt in @(@(2,13),@(3,13),@(12,14),@(13,12),@(1,11),@(14,3))) { SetPx $b $pt[0] $pt[1] (Col 108 72 48) }
foreach ($pt in @(@(1,1),@(14,1),@(1,14),@(14,14))) { SetPx $b $pt[0] $pt[1] (Col 44 47 45) }
SavePng $b "radio_body.png"

$b = New-Object System.Drawing.Bitmap 16, 16
Rect $b 0 0 16 16 (Col 60 64 60)
for ($y = 0; $y -lt 16; $y++) {
    if ($y % 2 -eq 1) { Rect $b 1 $y 15 ($y+1) (Col 26 28 27) }
    else { NoiseRect $b 1 $y 15 ($y+1) 72 76 72 5 $rng }
}
SavePng $b "radio_grille.png"

$b = New-Object System.Drawing.Bitmap 16, 16
NoiseRect $b 0 0 16 16 46 49 51 7 $rng
for ($y = 0; $y -lt 16; $y += 4) { Rect $b 0 $y 16 ($y+1) (Col 64 68 70) }
SavePng $b "radio_metal_dark.png"

$dialStyles = [ordered]@{
    off          = @{ bg=@(34,38,36);   tk=@(90,94,88);    nd=@(150,72,58);  ld=@(42,32,32);  nx=9 }
    on           = @{ bg=@(138,108,56); tk=@(230,198,128); nd=@(210,64,42);  ld=@(225,165,55); nx=14 }
    signal       = @{ bg=@(66,128,92);  tk=@(185,245,200); nd=@(255,92,52);  ld=@(72,235,118); nx=21 }
    interference = @{ bg=@(124,58,42);  tk=@(235,145,95);  nd=@(255,225,160); ld=@(235,62,42);  nx=25 }
}
$rotMap = [ordered]@{ north=0; east=90; south=180; west=270 }

foreach ($st in $dialStyles.Keys) {
    $d = $dialStyles[$st]
    $im = New-Object System.Drawing.Bitmap 32, 16
    NoiseRect $im 1 1 31 15 $d.bg[0] $d.bg[1] $d.bg[2] 10 $rng
    if ($st -eq "interference") {
        for ($i = 0; $i -lt 55; $i++) {
            $c = if ($rng.NextDouble() -gt 0.5) { Col 245 210 150 } else { Col 45 28 24 }
            SetPx $im ($rng.Next(1,31)) ($rng.Next(1,15)) $c
        }
    }
    for ($x = 0; $x -lt 32; $x++) { SetPx $im $x 0 (Col 28 30 29); SetPx $im $x 15 (Col 28 30 29) }
    for ($y = 0; $y -lt 16; $y++) { SetPx $im 0 $y (Col 28 30 29); SetPx $im 31 $y (Col 28 30 29) }
    for ($x = 3; $x -lt 29; $x += 2) {
        $ht = if ($x % 4 -eq 1) { 4 } else { 2 }
        Rect $im $x (14-$ht) ($x+1) 14 (Col $d.tk[0] $d.tk[1] $d.tk[2])
    }
    Rect $im 3 7 29 8 (Col $d.tk[0] $d.tk[1] $d.tk[2])
    Rect $im $d.nx 2 ($d.nx+1) 14 (Col $d.nd[0] $d.nd[1] $d.nd[2])
    SavePng $im "radio_dial_$st.png"

    $ld = New-Object System.Drawing.Bitmap 8, 8
    Rect $ld 0 0 8 8 (Col $d.ld[0] $d.ld[1] $d.ld[2])
    for ($y = 0; $y -lt 8; $y++) {
        for ($x = 0; $x -lt 8; $x++) {
            if ($x -eq 0 -or $x -eq 7 -or $y -eq 0 -or $y -eq 7) { SetPx $ld $x $y (Col 32 34 34) }
            elseif ($x -ge 2 -and $x -le 3 -and $y -ge 2 -and $y -le 3 -and $st -ne "off") {
                SetPx $ld $x $y (Col ($d.ld[0]+65) ($d.ld[1]+65) ($d.ld[2]+65))
            }
        }
    }
    SavePng $ld "radio_led_$st.png"

    $els = @(
        (Box @(2.3,0,5.3) @(3.5,0.5,6.5) (AllFaces "#dark")),
        (Box @(12.5,0,5.3) @(13.7,0.5,6.5) (AllFaces "#dark")),
        (Box @(2.3,0,9.5) @(3.5,0.5,10.7) (AllFaces "#dark")),
        (Box @(12.5,0,9.5) @(13.7,0.5,10.7) (AllFaces "#dark")),
        (Box @(2,0.5,5) @(14,7.0,11) (AllFaces "#body")),
        (Box @(2.3,0.8,4.75) @(13.7,6.7,5.0) (AllFaces "#dark")),
        (Box @(2.8,1.3,4.65) @(7.9,6.2,4.85) ([ordered]@{ north=@{texture="#grille"}; south=@{texture="#dark"}; east=@{texture="#dark"}; west=@{texture="#dark"}; up=@{texture="#dark"}; down=@{texture="#dark"} })),
        (Box @(8.4,3.6,4.65) @(13.2,6.0,4.85) ([ordered]@{ north=@{texture="#dial"}; south=@{texture="#dark"}; east=@{texture="#dark"}; west=@{texture="#dark"}; up=@{texture="#dark"}; down=@{texture="#dark"} })),
        (Box @(8.7,1.5,4.0) @(10.1,2.9,4.75) (AllFaces "#dark")),
        (Box @(11.3,1.5,4.0) @(12.7,2.9,4.75) (AllFaces "#dark")),
        (Box @(12.4,6.05,4.55) @(13.1,6.55,4.85) (AllFaces "#led")),
        (Box @(3.2,7.0,7.5) @(3.8,8.2,8.5) (AllFaces "#dark")),
        (Box @(12.2,7.0,7.5) @(12.8,8.2,8.5) (AllFaces "#dark")),
        (Box @(3.2,7.9,7.5) @(12.8,8.4,8.5) (AllFaces "#dark")),
        (Box @(12.4,7.0,9.6) @(13.1,8.0,10.3) (AllFaces "#dark")),
        (Box @(12.55,7.8,9.75) @(12.95,14.5,10.15) (AllFaces "#body") ([ordered]@{ origin=@(12.75,7.8,9.95); axis="x"; angle=22.5 })),
        (Box @(12.45,14.1,12.1) @(13.05,14.7,12.7) (AllFaces "#dark"))
    )
    WriteJson (Join-Path $MOD_B "radio_receiver_$st.json") ([ordered]@{
        credit="WHITEOUT interactive prop model"
        textures=[ordered]@{ body="whiteout:prop/radio_body"; grille="whiteout:prop/radio_grille"; dark="whiteout:prop/radio_metal_dark"; dial="whiteout:prop/radio_dial_$st"; led="whiteout:prop/radio_led_$st"; particle="whiteout:prop/radio_body" }
        elements=$els
        display=[ordered]@{
            gui=[ordered]@{ rotation=@(25,225,0); translation=@(0,1,0); scale=@(0.85,0.85,0.85) }
            ground=[ordered]@{ translation=@(0,3,0); scale=@(0.6,0.6,0.6) }
            thirdperson_righthand=[ordered]@{ rotation=@(70,45,0); translation=@(0,2.5,0); scale=@(0.55,0.55,0.55) }
            firstperson_righthand=[ordered]@{ rotation=@(0,45,0); translation=@(0,1,0); scale=@(0.6,0.6,0.6) }
        }
    })
}
WriteJson (Join-Path $MOD_I "radio_receiver.json") ([ordered]@{ parent="whiteout:block/radio_receiver_on" })
$vs = [ordered]@{}
foreach ($f in $rotMap.Keys) {
    foreach ($st in $dialStyles.Keys) {
        $e = [ordered]@{ model="whiteout:block/radio_receiver_$st" }
        if ($rotMap[$f] -ne 0) { $e.y = $rotMap[$f] }
        $vs["facing=$f,state=$st"] = $e
    }
}
WriteJson (Join-Path $BS_DIR "radio_receiver.json") ([ordered]@{ variants=$vs })

# =========================================================================
# 2. ELECTRICAL TRANSFORMER
# =========================================================================
$rng = New-Object System.Random 202
$b = New-Object System.Drawing.Bitmap 32, 32
NoiseRect $b 0 0 32 32 68 76 82 9 $rng
Rect $b 0 0 32 1 (Col 96 104 110)
Rect $b 0 31 32 32 (Col 42 46 50)
Rect $b 15 0 16 32 (Col 48 52 56)
foreach ($rx in @(3,4,14,15,24,25,26)) {
    $rl = $rng.Next(5, 15)
    for ($ry = 32 - $rl; $ry -lt 32; $ry++) { SetPx $b $rx $ry (Col (108+$rng.Next(-12,13)) (68+$rng.Next(-10,11)) (44+$rng.Next(-8,9))) }
}
foreach ($rx in @(2,13,17,29)) { foreach ($ry in @(2,10,20,28)) { SetPx $b $rx $ry (Col 40 44 48) } }
SavePng $b "transformer_tank.png"

$b = New-Object System.Drawing.Bitmap 16, 16
for ($x = 0; $x -lt 16; $x++) {
    $cr = if ($x % 3 -eq 0) { @(38,42,46) } else { @(66,73,78) }
    for ($y = 0; $y -lt 16; $y++) { $d = $rng.Next(-6,7); SetPx $b $x $y (Col ($cr[0]+$d) ($cr[1]+$d) ($cr[2]+$d)) }
}
SavePng $b "transformer_fin.png"

$b = New-Object System.Drawing.Bitmap 16, 16
NoiseRect $b 0 0 16 16 212 206 192 8 $rng
foreach ($y in @(3,7,11)) { Rect $b 0 $y 16 ($y+1) (Col 148 140 128) }
SavePng $b "transformer_ceramic.png"

$b = New-Object System.Drawing.Bitmap 16, 16
NoiseRect $b 0 0 16 16 206 164 48 8 $rng
for ($i = 0; $i -lt 16; $i++) {
    SetPx $b $i 0 (Col 28 28 28); SetPx $b $i 15 (Col 28 28 28)
    SetPx $b 0 $i (Col 28 28 28); SetPx $b 15 $i (Col 28 28 28)
}
LinePx $b 8 2 2 13 (Col 28 28 28)
LinePx $b 8 2 14 13 (Col 28 28 28)
LinePx $b 2 13 14 13 (Col 28 28 28)
foreach ($pt in @(@(8,5),@(7,6),@(7,7),@(8,7),@(9,7),@(8,8),@(8,9),@(7,10),@(8,11))) { SetPx $b $pt[0] $pt[1] (Col 26 26 26) }
SavePng $b "transformer_warning.png"

$b = New-Object System.Drawing.Bitmap 16, 16
NoiseRect $b 0 0 16 16 152 96 62 10 $rng
SavePng $b "transformer_copper.png"

$trSt = [ordered]@{ deenergized=@(40,44,42); energized=@(88,224,128); faulty=@(236,76,44) }
foreach ($st in $trSt.Keys) {
    $sc = $trSt[$st]
    $im = New-Object System.Drawing.Bitmap 8, 8
    Rect $im 0 0 8 8 (Col $sc[0] $sc[1] $sc[2])
    for ($i = 0; $i -lt 8; $i++) { SetPx $im $i 0 (Col 24 26 28); SetPx $im $i 7 (Col 24 26 28); SetPx $im 0 $i (Col 24 26 28); SetPx $im 7 $i (Col 24 26 28) }
    SavePng $im "transformer_status_$st.png"

    $els = @(
        (Box @(0.5,0,2.0) @(15.5,1.5,4.0) (AllFaces "#dark")),
        (Box @(0.5,0,12.0) @(15.5,1.5,14.0) (AllFaces "#dark")),
        (Box @(1.0,1.5,2.5) @(15.0,2.2,13.5) (AllFaces "#dark")),
        (Box @(2.2,2.2,3.2) @(13.8,15.2,12.8) (AllFaces "#tank")),
        (Box @(1.8,15.2,2.8) @(14.2,16.2,13.2) (AllFaces "#dark")),
        (Box @(0.6,3.2,3.8) @(2.2,14.2,4.8) (AllFaces "#fin")),
        (Box @(0.6,3.2,6.0) @(2.2,14.2,7.0) (AllFaces "#fin")),
        (Box @(0.6,3.2,8.2) @(2.2,14.2,9.2) (AllFaces "#fin")),
        (Box @(0.6,3.2,10.4) @(2.2,14.2,11.4) (AllFaces "#fin")),
        (Box @(13.8,3.2,3.8) @(15.4,14.2,4.8) (AllFaces "#fin")),
        (Box @(13.8,3.2,6.0) @(15.4,14.2,7.0) (AllFaces "#fin")),
        (Box @(13.8,3.2,8.2) @(15.4,14.2,9.2) (AllFaces "#fin")),
        (Box @(13.8,3.2,10.4) @(15.4,14.2,11.4) (AllFaces "#fin")),
        (Box @(4.0,3.2,12.8) @(5.2,14.2,14.0) (AllFaces "#fin")),
        (Box @(7.4,3.2,12.8) @(8.6,14.2,14.0) (AllFaces "#fin")),
        (Box @(10.8,3.2,12.8) @(12.0,14.2,14.0) (AllFaces "#fin")),
        (Box @(4.2,5.0,2.3) @(11.8,12.0,3.2) (AllFaces "#dark")),
        (Box @(5.4,7.0,2.15) @(10.6,11.0,2.3) ([ordered]@{ north=@{texture="#warn"}; south=@{texture="#dark"}; east=@{texture="#dark"}; west=@{texture="#dark"}; up=@{texture="#dark"}; down=@{texture="#dark"} })),
        (Box @(7.2,5.4,2.05) @(8.8,6.5,2.3) (AllFaces "#status")),
        (Box @(3.2,16.2,7.0) @(5.2,20.0,9.0) (AllFaces "#ceramic")),
        (Box @(2.8,17.5,6.6) @(5.6,18.2,9.4) (AllFaces "#ceramic")),
        (Box @(3.7,20.0,7.5) @(4.7,21.6,8.5) (AllFaces "#copper")),
        (Box @(7.0,16.2,7.0) @(9.0,20.0,9.0) (AllFaces "#ceramic")),
        (Box @(6.6,17.5,6.6) @(9.4,18.2,9.4) (AllFaces "#ceramic")),
        (Box @(7.5,20.0,7.5) @(8.5,21.6,8.5) (AllFaces "#copper")),
        (Box @(10.8,16.2,7.0) @(12.8,20.0,9.0) (AllFaces "#ceramic")),
        (Box @(10.4,17.5,6.6) @(13.2,18.2,9.4) (AllFaces "#ceramic")),
        (Box @(11.3,20.0,7.5) @(12.3,21.6,8.5) (AllFaces "#copper")),
        (Box @(14.2,11.5,11.6) @(15.4,13.0,12.6) (AllFaces "#dark")),
        (Box @(14.6,2.2,11.8) @(15.3,11.5,12.5) (AllFaces "#dark"))
    )
    WriteJson (Join-Path $MOD_B "electrical_transformer_$st.json") ([ordered]@{
        credit="WHITEOUT interactive prop model"
        textures=[ordered]@{ tank="whiteout:prop/transformer_tank"; fin="whiteout:prop/transformer_fin"; ceramic="whiteout:prop/transformer_ceramic"; warn="whiteout:prop/transformer_warning"; copper="whiteout:prop/transformer_copper"; dark="whiteout:prop/radio_metal_dark"; status="whiteout:prop/transformer_status_$st"; particle="whiteout:prop/transformer_tank" }
        elements=$els
        display=[ordered]@{
            gui=[ordered]@{ rotation=@(25,225,0); translation=@(0,-1.5,0); scale=@(0.55,0.55,0.55) }
            ground=[ordered]@{ translation=@(0,2,0); scale=@(0.35,0.35,0.35) }
            thirdperson_righthand=[ordered]@{ rotation=@(75,45,0); translation=@(0,2,0); scale=@(0.32,0.32,0.32) }
            firstperson_righthand=[ordered]@{ rotation=@(0,45,0); scale=@(0.35,0.35,0.35) }
        }
    })
}
WriteJson (Join-Path $MOD_I "electrical_transformer.json") ([ordered]@{ parent="whiteout:block/electrical_transformer_energized" })
$vs = [ordered]@{}
foreach ($f in $rotMap.Keys) {
    foreach ($st in $trSt.Keys) {
        $e = [ordered]@{ model="whiteout:block/electrical_transformer_$st" }
        if ($rotMap[$f] -ne 0) { $e.y = $rotMap[$f] }
        $vs["facing=$f,state=$st"] = $e
    }
}
WriteJson (Join-Path $BS_DIR "electrical_transformer.json") ([ordered]@{ variants=$vs })

# =========================================================================
# 3. FOREST WALL MAP
# =========================================================================
$rng = New-Object System.Random 303
$b = New-Object System.Drawing.Bitmap 16, 16
NoiseRect $b 0 0 16 16 78 56 38 8 $rng
for ($y = 0; $y -lt 16; $y += 4) { Rect $b 0 $y 16 ($y+1) (Col 62 44 30) }
SavePng $b "map_frame.png"

foreach ($rt in @("none","route_1","route_2","route_3","all")) {
    $mrng = New-Object System.Random 303
    $im = New-Object System.Drawing.Bitmap 48, 36
    NoiseRect $im 0 0 48 36 204 192 160 10 $mrng
    Rect $im 0 18 48 19 (Col 176 164 134)
    Rect $im 24 0 25 36 (Col 176 164 134)
    for ($i = 6; $i -lt 42; $i++) {
        SetPx $im $i ([int](9 + [Math]::Sin($i * 0.22) * 2.5)) (Col 164 150 120)
        SetPx $im $i ([int](26 + [Math]::Cos($i * 0.18) * 2.5)) (Col 164 150 120)
    }
    foreach ($p in @(@(10,9,5),@(35,11,6),@(12,26,4),@(37,25,5),@(23,7,3))) {
        $cx=$p[0]; $cy=$p[1]; $rad=$p[2]
        for ($dy = -$rad; $dy -le $rad; $dy++) {
            for ($dx = -$rad; $dx -le $rad; $dx++) {
                if (($dx*$dx + $dy*$dy) -le ($rad*$rad) -and $mrng.NextDouble() -gt 0.22) {
                    SetPx $im ($cx+$dx) ($cy+$dy) (Col (124+$mrng.Next(-12,11)) (138+$mrng.Next(-10,11)) (104+$mrng.Next(-8,9)))
                }
            }
        }
    }
    for ($dy = -3; $dy -le 3; $dy++) {
        for ($dx = -5; $dx -le 5; $dx++) {
            if ((($dx/5.0)*($dx/5.0) + ($dy/3.0)*($dy/3.0)) -le 1.0) { SetPx $im (14+$dx) (22+$dy) (Col 112 138 152) }
        }
    }
    LinePx $im 19 22 28 29 (Col 112 138 152)
    LinePx $im 28 29 44 31 (Col 112 138 152)
    Rect $im 22 16 25 19 (Col 68 52 44)
    if ($rt -eq "route_1" -or $rt -eq "all") {
        $c = Col 188 46 42; LinePx $im 23 16 25 9 $c 2; LinePx $im 25 9 31 5 $c 2; Rect $im 30 4 33 7 $c
    }
    if ($rt -eq "route_2" -or $rt -eq "all") {
        $c = Col 44 88 168; LinePx $im 25 17 34 17 $c 2; LinePx $im 34 17 41 13 $c 2; Rect $im 40 12 43 15 $c
    }
    if ($rt -eq "route_3" -or $rt -eq "all") {
        $c = Col 212 148 34; LinePx $im 22 18 17 27 $c 2; LinePx $im 17 27 8 24 $c 2; Rect $im 7 23 10 26 $c
    }
    Rect $im 36 29 45 34 (Col 186 174 144)
    Rect $im 37 31 44 32 (Col 88 76 62)
    SavePng $im "forest_wall_map_$rt.png"

    $els = @(
        (Box @(1.0,2.0,14.5) @(15.0,14.0,15.2) ([ordered]@{ north=@{texture="#map"}; south=@{texture="#frame"}; east=@{texture="#frame"}; west=@{texture="#frame"}; up=@{texture="#frame"}; down=@{texture="#frame"} })),
        (Box @(0.0,14.0,14.0) @(16.0,15.0,16.0) (AllFaces "#frame")),
        (Box @(0.0,1.0,14.0) @(16.0,2.0,16.0) (AllFaces "#frame")),
        (Box @(0.0,2.0,14.0) @(1.0,14.0,16.0) (AllFaces "#frame")),
        (Box @(15.0,2.0,14.0) @(16.0,14.0,16.0) (AllFaces "#frame")),
        (Box @(0.0,13.5,13.9) @(1.5,15.0,14.2) (AllFaces "#dark")),
        (Box @(14.5,13.5,13.9) @(16.0,15.0,14.2) (AllFaces "#dark")),
        (Box @(0.0,1.0,13.9) @(1.5,2.5,14.2) (AllFaces "#dark")),
        (Box @(14.5,1.0,13.9) @(16.0,2.5,14.2) (AllFaces "#dark"))
    )
    WriteJson (Join-Path $MOD_B "forest_wall_map_$rt.json") ([ordered]@{
        credit="WHITEOUT interactive prop model"
        textures=[ordered]@{ map="whiteout:prop/forest_wall_map_$rt"; frame="whiteout:prop/map_frame"; dark="whiteout:prop/radio_metal_dark"; particle="whiteout:prop/map_frame" }
        elements=$els
        display=[ordered]@{
            gui=[ordered]@{ rotation=@(15,200,0); translation=@(0,0,2); scale=@(0.75,0.75,0.75) }
            ground=[ordered]@{ translation=@(0,3,-3); scale=@(0.45,0.45,0.45) }
            thirdperson_righthand=[ordered]@{ rotation=@(0,180,0); translation=@(0,1,-2); scale=@(0.5,0.5,0.5) }
            firstperson_righthand=[ordered]@{ rotation=@(0,180,0); translation=@(0,1,-2); scale=@(0.55,0.55,0.55) }
        }
    })
}
WriteJson (Join-Path $MOD_I "forest_wall_map.json") ([ordered]@{ parent="whiteout:block/forest_wall_map_route_1" })
$vs = [ordered]@{}
foreach ($f in $rotMap.Keys) {
    foreach ($rt in @("none","route_1","route_2","route_3","all")) {
        $e = [ordered]@{ model="whiteout:block/forest_wall_map_$rt" }
        if ($rotMap[$f] -ne 0) { $e.y = $rotMap[$f] }
        $vs["facing=$f,route=$rt"] = $e
    }
}
WriteJson (Join-Path $BS_DIR "forest_wall_map.json") ([ordered]@{ variants=$vs })

# =========================================================================
# 4. STEAMING MUG
# =========================================================================
$rng = New-Object System.Random 404
$b = New-Object System.Drawing.Bitmap 16, 16
NoiseRect $b 0 0 16 16 92 114 122 8 $rng
Rect $b 0 6 16 9 (Col 196 192 178)
Rect $b 0 0 16 2 (Col 48 52 56)
foreach ($pt in @(@(4,1),@(11,2),@(12,13),@(3,12))) { SetPx $b $pt[0] $pt[1] (Col 64 52 46) }
SavePng $b "steaming_mug_body.png"

$b = New-Object System.Drawing.Bitmap 8, 8
NoiseRect $b 0 0 8 8 58 36 22 6 $rng
SavePng $b "steaming_mug_coffee.png"

$mugEls = @(
    (Box @(5.5,0,5.5) @(10.5,0.8,10.5) (AllFaces "#mug")),
    (Box @(5.5,0.8,5.5) @(10.5,4.6,6.2) (AllFaces "#mug")),
    (Box @(5.5,0.8,9.8) @(10.5,4.6,10.5) (AllFaces "#mug")),
    (Box @(5.5,0.8,6.2) @(6.2,4.6,9.8) (AllFaces "#mug")),
    (Box @(9.8,0.8,6.2) @(10.5,4.6,9.8) (AllFaces "#mug")),
    (Box @(5.4,4.6,5.4) @(10.6,5.0,6.2) (AllFaces "#dark")),
    (Box @(5.4,4.6,9.8) @(10.6,5.0,10.6) (AllFaces "#dark")),
    (Box @(5.4,4.6,6.2) @(6.2,5.0,9.8) (AllFaces "#dark")),
    (Box @(9.8,4.6,6.2) @(10.6,5.0,9.8) (AllFaces "#dark")),
    (Box @(6.2,0.8,6.2) @(9.8,4.0,9.8) (AllFaces "#coffee")),
    (Box @(10.5,3.5,7.5) @(12.0,4.1,8.5) (AllFaces "#dark")),
    (Box @(10.5,1.2,7.5) @(12.0,1.8,8.5) (AllFaces "#dark")),
    (Box @(11.5,1.8,7.5) @(12.1,3.5,8.5) (AllFaces "#dark"))
)
WriteJson (Join-Path $MOD_B "steaming_mug.json") ([ordered]@{
    credit="WHITEOUT interactive prop model"
    textures=[ordered]@{ mug="whiteout:prop/steaming_mug_body"; coffee="whiteout:prop/steaming_mug_coffee"; dark="whiteout:prop/radio_metal_dark"; particle="whiteout:prop/steaming_mug_body" }
    elements=$mugEls
    display=[ordered]@{
        gui=[ordered]@{ rotation=@(30,225,0); scale=@(1.2,1.2,1.2) }
        ground=[ordered]@{ translation=@(0,3,0); scale=@(0.75,0.75,0.75) }
        thirdperson_righthand=[ordered]@{ rotation=@(75,45,0); translation=@(0,2.5,0); scale=@(0.65,0.65,0.65) }
        firstperson_righthand=[ordered]@{ rotation=@(0,45,0); scale=@(0.7,0.7,0.7) }
    }
})
WriteJson (Join-Path $MOD_I "steaming_mug.json") ([ordered]@{ parent="whiteout:block/steaming_mug" })
$vs = [ordered]@{}
foreach ($f in $rotMap.Keys) {
    foreach ($sm in @("true","false")) {
        $e = [ordered]@{ model="whiteout:block/steaming_mug" }
        if ($rotMap[$f] -ne 0) { $e.y = $rotMap[$f] }
        $vs["facing=$f,steaming=$sm"] = $e
    }
}
WriteJson (Join-Path $BS_DIR "steaming_mug.json") ([ordered]@{ variants=$vs })

# =========================================================================
# 5. LOOT TABLES
# =========================================================================
foreach ($bid in @("radio_receiver","electrical_transformer","forest_wall_map","steaming_mug")) {
    WriteJson (Join-Path $LT_DIR "$bid.json") ([ordered]@{
        type="minecraft:block"
        pools=@([ordered]@{
            rolls=1
            bonus_rolls=0
            entries=@([ordered]@{ type="minecraft:item"; name="whiteout:$bid" })
            conditions=@([ordered]@{ condition="minecraft:survives_explosion" })
        })
    })
}

Write-Host "OK: generated all PNG textures, 3D JSON models, blockstates, and loot tables" -ForegroundColor Green
