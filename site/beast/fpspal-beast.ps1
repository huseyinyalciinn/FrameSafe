<#
.SYNOPSIS
    FpsPal PC Companion — Multi-OEM Android Deep Maintenance & Reversible ADB CLI.
.DESCRIPTION
    Open-source, auditable desktop companion for Android gamers.
    Zero root, zero game file edits, zero Play Protect weakening, zero am kill-all.
    Supports Inspect, Full, QuickRefresh, and Rollback modes with -DryRun preview.
#>
param(
    [ValidateSet("Inspect", "Full", "QuickRefresh", "Rollback")]
    [string]$Mode = "Inspect",
    [string]$Serial = "",
    [string]$AdbPath = "",
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"

function Resolve-AdbExecutable {
    param([string]$ExplicitPath)
    if (-not [string]::IsNullOrWhiteSpace($ExplicitPath) -and (Test-Path $ExplicitPath)) { return $ExplicitPath }
    $cmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $sdkDefault = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
    if (Test-Path $sdkDefault) { return $sdkDefault }
    throw "ADB not found. Install Android Platform-Tools and add adb to PATH or pass -AdbPath."
}

$Adb = Resolve-AdbExecutable -ExplicitPath $AdbPath
if ([string]::IsNullOrWhiteSpace($Serial)) {
    $lines = & $Adb devices
    foreach ($line in $lines) {
        if ($line -match "^(\S+)\s+device$") { $Serial = $Matches[1]; break }
    }
}
if ([string]::IsNullOrWhiteSpace($Serial)) {
    throw "No authorized ADB device found. Enable USB Debugging and accept the RSA prompt."
}

function Invoke-Adb {
    param([string[]]$ArgsList)
    if ($DryRun) {
        Write-Host "[DRY-RUN] adb -s $Serial $($ArgsList -join ' ')"
        return ""
    }
    return (& $Adb -s $Serial @ArgsList 2>&1 | Out-String).Trim()
}

function Read-Adb {
    param([string[]]$ArgsList)
    return (& $Adb -s $Serial @ArgsList 2>&1 | Out-String).Trim()
}

$Mfg = (Read-Adb @("shell", "getprop", "ro.product.manufacturer")).ToLowerInvariant()
$Model = Read-Adb @("shell", "getprop", "ro.product.model")
$Sdk = [int](Read-Adb @("shell", "getprop", "ro.build.version.sdk"))
$MemInfo = Read-Adb @("shell", "cat", "/proc/meminfo")
$MemTotalKb = 0L
if ($MemInfo -match "MemTotal:\s+(\d+)\s+kB") { $MemTotalKb = [long]$Matches[1] }
$MemTotalMb = [int]($MemTotalKb / 1024)
$SafeModel = ($Model -replace "[^A-Za-z0-9_-]", "_")
$SnapshotPath = Join-Path (Get-Location) "fpspal-rollback-$SafeModel.json"

Write-Host "Device: $Mfg $Model | Android SDK $Sdk | Physical RAM: $MemTotalMb MB | Mode: $Mode"

if ($Mode -eq "Inspect") {
    Write-Host "--- Memory & Swap ---"
    $MemInfo -split "`n" | Where-Object { $_ -match "^(MemTotal|MemAvailable|SwapTotal|SwapFree):" } | ForEach-Object { Write-Host $_ }
    Write-Host "--- /data Storage ---"
    Write-Host (Read-Adb @("shell", "df", "-h", "/data"))
    Write-Host "--- Global Settings ---"
    Write-Host ("cached_apps_freezer = " + (Read-Adb @("shell", "settings", "get", "global", "cached_apps_freezer")))
    Write-Host ("window_animation_scale = " + (Read-Adb @("shell", "settings", "get", "global", "window_animation_scale")))
    exit 0
}

if ($Mode -eq "Rollback") {
    if (-not (Test-Path $SnapshotPath)) { throw "Rollback snapshot not found: $SnapshotPath" }
    $snap = Get-Content $SnapshotPath -Raw | ConvertFrom-Json
    foreach ($s in $snap.settings) {
        if ([string]::IsNullOrWhiteSpace($s.prev) -or $s.prev -eq "null") {
            Invoke-Adb @("shell", "settings", "delete", $s.ns, $s.key) | Out-Null
        } else {
            Invoke-Adb @("shell", "settings", "put", $s.ns, $s.key, $s.prev) | Out-Null
        }
    }
    if ($Sdk -ge 31) {
        Invoke-Adb @("shell", "cmd", "device_config", "delete", "activity_manager_native_boot", "use_freezer") | Out-Null
    }
    Write-Host "Rollback complete."
    exit 0
}

if ($Mode -eq "QuickRefresh") {
    Invoke-Adb @("shell", "pm", "trim-caches", "999G") | Out-Null
    Invoke-Adb @("shell", "sm", "fstrim") | Out-Null
    Write-Host "QuickRefresh complete (cache trim + fstrim)."
    exit 0
}

# Full Mode: capture pre-change snapshot first
$captured = @()
foreach ($k in @("cached_apps_freezer", "window_animation_scale", "transition_animation_scale", "animator_duration_scale")) {
    $prev = Read-Adb @("shell", "settings", "get", "global", $k)
    $captured += [pscustomobject]@{ ns = "global"; key = $k; prev = $prev }
}
if ($Mfg -eq "samsung" -and $MemTotalMb -ge 5200) {
    $prevVram = Read-Adb @("shell", "settings", "get", "global", "ram_expand_size")
    $captured += [pscustomobject]@{ ns = "global"; key = "ram_expand_size"; prev = $prevVram }
} elseif ($Mfg -match "oppo|realme|oneplus" -and $MemTotalMb -ge 5200) {
    $prevOplus = Read-Adb @("shell", "settings", "get", "global", "oplus_customize_ram_expand_size")
    $captured += [pscustomobject]@{ ns = "global"; key = "oplus_customize_ram_expand_size"; prev = $prevOplus }
}
if (-not $DryRun -and -not (Test-Path $SnapshotPath)) {
    [pscustomobject]@{ model = $Model; sdk = $Sdk; settings = $captured } | ConvertTo-Json -Depth 4 | Set-Content -Encoding UTF8 $SnapshotPath
    Write-Host "Saved rollback snapshot: $SnapshotPath"
}

# 1. Storage care (zero verifier_timeout weakening, zero am kill-all)
Invoke-Adb @("shell", "pm", "trim-caches", "999G") | Out-Null
Invoke-Adb @("shell", "sm", "fstrim") | Out-Null

# 2. Android 12+ dual-key Cached Apps Freezer
if ($Sdk -ge 31) {
    Invoke-Adb @("shell", "cmd", "device_config", "put", "activity_manager_native_boot", "use_freezer", "true") | Out-Null
    Invoke-Adb @("shell", "settings", "put", "global", "cached_apps_freezer", "enabled") | Out-Null
}

# 3. 0.5x UI animation scales
foreach ($k in @("window_animation_scale", "transition_animation_scale", "animator_duration_scale")) {
    Invoke-Adb @("shell", "settings", "put", "global", $k, "0.5") | Out-Null
}

# 4. RAM-tier adaptive Virtual RAM handling (>= 5200 MB physical RAM only)
if ($MemTotalMb -ge 5200) {
    if ($Mfg -eq "samsung") {
        Invoke-Adb @("shell", "settings", "put", "global", "ram_expand_size", "0") | Out-Null
        Write-Host "Samsung RAM Plus set to 0 (restart phone when convenient; skipped auto-reboot to protect hotspot)."
    } elseif ($Mfg -match "xiaomi|redmi|poco") {
        Write-Host "Xiaomi/HyperOS detected: disable Memory Extension in Settings > Additional settings > Memory extension."
    } elseif ($Mfg -match "oppo|realme|oneplus") {
        Invoke-Adb @("shell", "settings", "put", "global", "oplus_customize_ram_expand_size", "0") | Out-Null
    }
} else {
    Write-Host "Low-RAM guard active ($MemTotalMb MB < 5200 MB): Virtual RAM preserved."
}

# 5. Per-package native ARM64 (-m speed) compilation (no stdin pipe, no --compile-layouts on SDK 31+)
$targets = @("com.android.vending", "com.google.android.packageinstaller", "com.android.systemui", "com.android.settings")
foreach ($pkg in $targets) {
    Invoke-Adb @("shell", "cmd", "package", "compile", "-m", "speed", "-f", $pkg) | Out-Null
}

Write-Host "FpsPal PC Companion Full maintenance finished."
