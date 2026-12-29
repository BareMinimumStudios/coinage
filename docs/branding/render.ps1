# Run in PowerShell on Windows with Georgia and Node.js.
# One-time artwork tools: npm install --prefix build/webp-tools --no-save sharp
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$root = (Resolve-Path "$PSScriptRoot/../..").Path
$work = "$root/build/branding"
New-Item -ItemType Directory -Force $work | Out-Null
$assets = "$root/src/main/resources/assets/coinage"
$ink = '261C19'
$bronze = '795335'
$gold = 'D79845'

function Paint-Box($x, $y, $width, $height, $color) {
    $brush = [Drawing.SolidBrush]::new([Drawing.ColorTranslator]::FromHtml("#$color"))
    $g.FillRectangle($brush, $x, $y, $width, $height)
    $brush.Dispose()
}

function Set-Lettering($text, $size, $style, $cx, $cy, $color) {
    $font = [Drawing.FontFamily]::new('Georgia')
    $path = [Drawing.Drawing2D.GraphicsPath]::new()
    $path.AddString($text, $font, [int]$style, $size, [Drawing.PointF]::Empty, [Drawing.StringFormat]::GenericTypographic)
    $bounds = $path.GetBounds()
    $g.TranslateTransform(($cx - $bounds.X - $bounds.Width / 2), ($cy - $bounds.Y - $bounds.Height / 2))
    $brush = [Drawing.SolidBrush]::new([Drawing.ColorTranslator]::FromHtml("#$color"))
    $g.FillPath($brush, $path)
    $g.ResetTransform()
    $brush.Dispose()
    $path.Dispose()
    $font.Dispose()
}

function Draw-Emblem($left, $top, $scale) {
    $g.TranslateTransform($left, $top)
    $g.ScaleTransform($scale, $scale)
    Paint-Box 0 0 32 32 $ink
    Paint-Box 1 1 30 30 $bronze
    Paint-Box 2 2 28 28 $ink

    # Center the 8px sprite in a 20px square on the 32px tile.
    # Both output scales give whole pixels for every sprite cell.
    $g.TranslateTransform(6, 6)
    $g.ScaleTransform(2.5, 2.5)
    for ($y = 4; $y -lt 12; $y++) {
        for ($x = 4; $x -lt 12; $x++) {
            $pixel = $coin.GetPixel($x, $y)
            if ($pixel.A -eq 0) { continue }
            Paint-Box ($x - 4) ($y - 4) 1 1 ($pixel.Name.Substring(2))
        }
    }
    $g.ResetTransform()
}

$coin = [Drawing.Bitmap]::new("$assets/textures/item/gold_coin.png")
$icon = [Drawing.Bitmap]::new(512, 512)
$g = [Drawing.Graphics]::FromImage($icon)
Draw-Emblem 0 0 16
$icon.Save("$work/icon.png", [Drawing.Imaging.ImageFormat]::Png)
$g.Dispose()
$icon.Dispose()

$banner = [Drawing.Bitmap]::new(1800, 600)
$g = [Drawing.Graphics]::FromImage($banner)
Paint-Box 0 0 1800 600 $ink
Paint-Box 18 18 1764 564 $bronze
Paint-Box 20 20 1760 560 $ink
Paint-Box 27 27 1746 546 '473127'
Paint-Box 29 29 1742 542 $ink
Draw-Emblem 447 75 4
Paint-Box 189 388 645 3 $gold
Paint-Box 1015 40 746 521 'AC753F'
$g.SmoothingMode = [Drawing.Drawing2D.SmoothingMode]::AntiAlias
Set-Lettering 'Coinage' 116 1 511 307 'F5E4BF'
Set-Lettering 'Coins, shops, and trading for Minecraft' 39 0 511 443 'E2CBA6'
$banner.Save("$work/lettering.png", [Drawing.Imaging.ImageFormat]::Png)
$g.Dispose()
$banner.Dispose()
$coin.Dispose()

# Preserve the original game capture and the pixel edges without lossy re-encoding.
Push-Location $root
try {
    @'
const sharp = require('./build/webp-tools/node_modules/sharp')
const dir = 'docs/branding/'
async function render() {
    const shop = await sharp(dir + 'orchard.webp').resize(738, 515).png().toBuffer()
    await sharp('build/branding/lettering.png')
        .composite([{input: shop, left: 1019, top: 43}])
        .webp({lossless: true}).toFile(dir + 'coinage-banner.webp')
    await sharp('build/branding/icon.png').webp({lossless: true}).toFile(dir + 'coinage-logo.webp')
}
render().catch(err => { console.error(err); process.exitCode = 1 })
'@ | node
    if ($LASTEXITCODE) { throw 'Could not export the Coinage artwork.' }
    Copy-Item "$work/icon.png" "$assets/icon.png" -Force
} finally {
    Pop-Location
}
