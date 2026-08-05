param(
    [string]$FfmpegPath = ""
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

$projectRoot = Split-Path -Parent $PSScriptRoot
$assetsRoot = Join-Path $projectRoot "src/main/resources/assets/the_unwritten"
$itemRoot = Join-Path $assetsRoot "textures/item"
$blockRoot = Join-Path $assetsRoot "textures/block"
$entityRoot = Join-Path $assetsRoot "textures/entity"
$soundRoot = Join-Path $assetsRoot "sounds"
New-Item -ItemType Directory -Force -Path $itemRoot, $blockRoot, $entityRoot, $soundRoot | Out-Null

function New-PixelTexture {
    param([string]$Path, [int]$Size, [scriptblock]$Painter)
    $bitmap = [System.Drawing.Bitmap]::new($Size, $Size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    try {
        & $Painter $bitmap
        $bitmap.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
    } finally {
        $bitmap.Dispose()
    }
}

function Set-PixelRect {
    param($Bitmap, [int]$X, [int]$Y, [int]$Width, [int]$Height, [string]$Color)
    $parsed = [System.Drawing.ColorTranslator]::FromHtml($Color)
    for ($px = $X; $px -lt $X + $Width; $px++) {
        for ($py = $Y; $py -lt $Y + $Height; $py++) {
            $Bitmap.SetPixel($px, $py, $parsed)
        }
    }
}

New-PixelTexture (Join-Path $itemRoot "instant_camera.png") 16 {
    param($b)
    Set-PixelRect $b 2 5 12 8 "#202327"
    Set-PixelRect $b 4 3 5 3 "#8e5d3c"
    Set-PixelRect $b 5 6 7 6 "#0b0d10"
    Set-PixelRect $b 7 7 4 4 "#354b58"
    Set-PixelRect $b 8 8 2 2 "#a8d5d8"
    Set-PixelRect $b 12 6 1 1 "#d9c46f"
}

New-PixelTexture (Join-Path $itemRoot "unwritten_photo.png") 16 {
    param($b)
    Set-PixelRect $b 2 1 12 14 "#ded9c9"
    Set-PixelRect $b 3 2 10 9 "#393d42"
    Set-PixelRect $b 7 3 2 6 "#08090a"
    Set-PixelRect $b 6 5 4 3 "#0d0e10"
    Set-PixelRect $b 4 12 7 1 "#777369"
}

New-PixelTexture (Join-Path $itemRoot "surveyor_note.png") 16 {
    param($b)
    Set-PixelRect $b 2 2 12 12 "#c8b990"
    Set-PixelRect $b 4 5 8 1 "#443b35"
    Set-PixelRect $b 5 8 7 1 "#443b35"
    Set-PixelRect $b 3 11 6 1 "#443b35"
    Set-PixelRect $b 11 2 3 3 "#8c3240"
}

New-PixelTexture (Join-Path $blockRoot "false_door.png") 16 {
    param($b)
    Set-PixelRect $b 0 0 16 16 "#211812"
    Set-PixelRect $b 2 1 12 14 "#3a271e"
    Set-PixelRect $b 3 2 10 5 "#171314"
    Set-PixelRect $b 4 3 8 3 "#30282b"
    Set-PixelRect $b 3 9 10 5 "#2b1e1a"
    Set-PixelRect $b 11 8 2 2 "#aa945c"
    Set-PixelRect $b 7 4 2 1 "#d8d1bd"
}

New-PixelTexture (Join-Path $entityRoot "surveyor.png") 64 {
    param($b)
    Set-PixelRect $b 0 0 64 64 "#101113"
    Set-PixelRect $b 8 8 8 8 "#b8b3a5"
    Set-PixelRect $b 9 11 2 1 "#08090a"
    Set-PixelRect $b 13 11 2 1 "#08090a"
    Set-PixelRect $b 10 14 4 1 "#4a4441"
    Set-PixelRect $b 40 8 8 8 "#18191c"
    Set-PixelRect $b 20 20 8 12 "#17181b"
    Set-PixelRect $b 4 20 4 12 "#111214"
    Set-PixelRect $b 44 20 4 12 "#111214"
    Set-PixelRect $b 4 36 4 12 "#0b0c0e"
    Set-PixelRect $b 20 36 4 12 "#0b0c0e"
}

New-PixelTexture (Join-Path $assetsRoot "icon.png") 128 {
    param($b)
    Set-PixelRect $b 0 0 128 128 "#111216"
    Set-PixelRect $b 20 18 88 92 "#31231d"
    Set-PixelRect $b 30 28 68 32 "#08090b"
    Set-PixelRect $b 57 34 14 10 "#d4d0c4"
    Set-PixelRect $b 36 70 56 28 "#171316"
    Set-PixelRect $b 82 62 12 12 "#b89a55"
}

function Write-Wave {
    param([string]$Path, [double]$Seconds, [scriptblock]$Sample)
    $sampleRate = 44100
    $sampleCount = [int]($sampleRate * $Seconds)
    $dataSize = $sampleCount * 2
    $stream = [System.IO.File]::Create($Path)
    $writer = [System.IO.BinaryWriter]::new($stream)
    try {
        $writer.Write([Text.Encoding]::ASCII.GetBytes("RIFF"))
        $writer.Write([int](36 + $dataSize))
        $writer.Write([Text.Encoding]::ASCII.GetBytes("WAVEfmt "))
        $writer.Write([int]16)
        $writer.Write([int16]1)
        $writer.Write([int16]1)
        $writer.Write([int]$sampleRate)
        $writer.Write([int]($sampleRate * 2))
        $writer.Write([int16]2)
        $writer.Write([int16]16)
        $writer.Write([Text.Encoding]::ASCII.GetBytes("data"))
        $writer.Write([int]$dataSize)
        for ($i = 0; $i -lt $sampleCount; $i++) {
            $time = $i / $sampleRate
            $value = & $Sample $time $Seconds
            $clamped = [Math]::Max(-1.0, [Math]::Min(1.0, $value))
            $writer.Write([int16]($clamped * 32760))
        }
    } finally {
        $writer.Dispose()
        $stream.Dispose()
    }
}

$random = [System.Random]::new(7319)
Write-Wave (Join-Path $soundRoot "camera_shutter.wav") 0.18 {
    param($t, $duration)
    $envelope = [Math]::Exp(-25 * $t)
    (($random.NextDouble() * 2 - 1) * 0.75 + [Math]::Sin(2 * [Math]::PI * 130 * $t) * 0.25) * $envelope
}
Write-Wave (Join-Path $soundRoot "extra_step.wav") 0.32 {
    param($t, $duration)
    $envelope = [Math]::Exp(-13 * $t)
    ([Math]::Sin(2 * [Math]::PI * 68 * $t) * 0.55 + ($random.NextDouble() * 2 - 1) * 0.18) * $envelope
}
Write-Wave (Join-Path $soundRoot "surveyed.wav") 1.1 {
    param($t, $duration)
    $fade = [Math]::Sin([Math]::PI * $t / $duration)
    ([Math]::Sin(2 * [Math]::PI * (42 + 5 * $t) * $t) * 0.34 +
        [Math]::Sin(2 * [Math]::PI * 57 * $t) * 0.18) * $fade
}

if ($FfmpegPath -and (Test-Path $FfmpegPath)) {
    Get-ChildItem $soundRoot -Filter *.wav | ForEach-Object {
        $ogg = [System.IO.Path]::ChangeExtension($_.FullName, ".ogg")
        & $FfmpegPath -hide_banner -loglevel error -y -i $_.FullName -c:a libvorbis -q:a 4 $ogg
        if ($LASTEXITCODE -ne 0) { throw "ffmpeg failed for $($_.Name)" }
        Remove-Item -LiteralPath $_.FullName
    }
}
