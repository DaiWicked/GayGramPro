Add-Type -AssemblyName System.Drawing
$ErrorActionPreference = 'Stop'
$root = 'H:\Mango-bak'
$srcPath = Join-Path $root 'icon\telegram x512.png'
$res = Join-Path $root 'TMessagesProj\src\main\res'
$src = [System.Drawing.Bitmap]::FromFile($srcPath)

# White paper plane with original anti-aliased alpha channel (for black backgrounds).
$white = New-Object System.Drawing.Bitmap 512, 512, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
for ($y = 0; $y -lt 512; $y++) {
    for ($x = 0; $x -lt 512; $x++) {
        $a = $src.GetPixel($x, $y).A
        if ($a -gt 0) { $white.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($a, 255, 255, 255)) }
    }
}
$src.Dispose()

function New-Canvas([int]$size) {
    $bmp = New-Object System.Drawing.Bitmap $size, $size, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.Clear([System.Drawing.Color]::Transparent)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality
    return @($bmp, $g)
}

function Draw-Plane($g, [int]$canvas, [double]$planeWidth) {
    $pw = [int][Math]::Round($planeWidth)
    $ph = [int][Math]::Round($planeWidth)
    $x = [int][Math]::Round(($canvas - $pw) / 2.0)
    $y = [int][Math]::Round(($canvas - $ph) / 2.0)
    $attrs = New-Object System.Drawing.Imaging.ImageAttributes
    $attrs.SetWrapMode([System.Drawing.Drawing2D.WrapMode]::TileFlipXY)
    $dest = New-Object System.Drawing.Rectangle $x, $y, $pw, $ph
    $g.DrawImage($white, $dest, 0, 0, 512, 512, [System.Drawing.GraphicsUnit]::Pixel, $attrs)
    $attrs.Dispose()
}

function New-RoundRectPath([int]$size, [double]$radius) {
    $p = New-Object System.Drawing.Drawing2D.GraphicsPath
    $d = $radius * 2.0
    $w = $size - 1.0
    $h = $size - 1.0
    $p.AddArc(0, 0, $d, $d, 180, 90)
    $p.AddArc($w - $d, 0, $d, $d, 270, 90)
    $p.AddArc($w - $d, $h - $d, $d, $d, 0, 90)
    $p.AddArc(0, $h - $d, $d, $d, 90, 90)
    $p.CloseFigure()
    return $p
}

$densities = @{ 'mdpi' = 1.0; 'hdpi' = 1.5; 'xhdpi' = 2.0; 'xxhdpi' = 3.0; 'xxxhdpi' = 4.0 }
$black = [System.Drawing.Color]::FromArgb(255, 0, 0, 0)

foreach ($kv in $densities.GetEnumerator()) {
    $d = $kv.Value
    $dir = Join-Path $res ("mipmap-" + $kv.Key)
    if (-not (Test-Path -LiteralPath $dir)) { throw "missing $dir" }

    # Adaptive foreground: 108dp canvas, plane 40dp wide (~55% of the 72dp visible mask).
    $fgSize = [int][Math]::Round(108 * $d)
    $pair = New-Canvas $fgSize
    $fgBmp = $pair[0]; $fgG = $pair[1]
    Draw-Plane $fgG $fgSize (40.0 * $d)
    $fgG.Dispose()
    $fgBmp.Save((Join-Path $dir 'icon_foreground.png'), [System.Drawing.Imaging.ImageFormat]::Png)
    $fgBmp.Dispose()

    # Legacy square icon: black rounded square + white plane.
    $legacySize = [int][Math]::Round(48 * $d)
    $pair = New-Canvas $legacySize
    $bmp = $pair[0]; $g = $pair[1]
    $path = New-RoundRectPath $legacySize ($legacySize * 0.22)
    $brush = New-Object System.Drawing.SolidBrush $black
    $g.FillPath($brush, $path)
    $path.Dispose(); $brush.Dispose()
    Draw-Plane $g $legacySize ($legacySize * 0.54)
    $g.Dispose()
    $bmp.Save((Join-Path $dir 'ic_launcher.png'), [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()

    # Legacy round icon: black circle + white plane.
    $pair = New-Canvas $legacySize
    $bmp = $pair[0]; $g = $pair[1]
    $brush = New-Object System.Drawing.SolidBrush $black
    $g.FillEllipse($brush, 0, 0, $legacySize - 1, $legacySize - 1)
    $brush.Dispose()
    Draw-Plane $g $legacySize ($legacySize * 0.54)
    $g.Dispose()
    $bmp.Save((Join-Path $dir 'ic_launcher_round.png'), [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()

    Write-Host ("generated " + $kv.Key + " legacy=" + $legacySize + " fg=" + $fgSize)
}
$white.Dispose()
Write-Host 'DONE'