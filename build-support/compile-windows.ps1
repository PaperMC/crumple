# Builds the Windows x86_64 natives with MSVC into src/main/resources/windows_x86_64/.
# Needs Git, CMake and Visual Studio (or its Build Tools) with the "Desktop development with C++" workload, and
# JAVA_HOME pointing to a JDK, which provides the JNI headers.
#
#   .\build-support\compile-windows.ps1

$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
$root = (Get-Location).Path

if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\include\jni.h")) {
    throw "JAVA_HOME must point to a JDK (no include\jni.h under '$env:JAVA_HOME')"
}
if (-not (Get-Command cmake -ErrorAction SilentlyContinue)) {
    # Not on PATH outside a Developer prompt: use the CMake that ships with Visual Studio.
    $vswhere = "${env:ProgramFiles(x86)}\Microsoft Visual Studio\Installer\vswhere.exe"
    $vs = if (Test-Path $vswhere) { & $vswhere -latest -products * -property installationPath }
    $vsCmake = "$vs\Common7\IDE\CommonExtensions\Microsoft\CMake\CMake\bin"
    if (-not $vs -or -not (Test-Path "$vsCmake\cmake.exe")) {
        throw "cmake was not found on PATH or in a Visual Studio installation"
    }
    $env:PATH = "$vsCmake;$env:PATH"
}

function Invoke-Checked {
    & $args[0] $args[1..($args.Length - 1)]
    if ($LASTEXITCODE -ne 0) {
        throw "$($args[0]) failed with exit code $LASTEXITCODE"
    }
}

# Same pin and checkout handling as fetch-libdeflate.sh, which holds the commit.
$pin = Select-String -Path build-support/fetch-libdeflate.sh -Pattern '^LIBDEFLATE_COMMIT=([0-9a-f]{40})'
if (-not $pin) {
    throw "No LIBDEFLATE_COMMIT=<sha> line in build-support/fetch-libdeflate.sh"
}
$commit = $pin.Matches[0].Groups[1].Value

if (-not (Test-Path libdeflate)) {
    Write-Host "Cloning libdeflate..."
    Invoke-Checked git clone --no-checkout https://github.com/ebiggers/libdeflate.git
    Invoke-Checked git -C libdeflate checkout --quiet --detach $commit
} elseif ((git -C libdeflate rev-parse HEAD) -ne $commit) {
    Write-Host "Updating libdeflate to $commit..."
    if (git -C libdeflate status --porcelain --untracked-files=no) {
        throw "libdeflate\ has uncommitted changes; commit, stash or discard them, or remove libdeflate\ to re-clone."
    }
    # By commit, so checkouts cloned with --single-branch (as before the pin) get it too.
    Invoke-Checked git -C libdeflate fetch --quiet origin $commit
    git -C libdeflate merge-base --is-ancestor HEAD $commit
    if ($LASTEXITCODE -ne 0) {
        throw "libdeflate\ can't fast-forward to ${commit}: it has commits of its own (or the pin moved back); remove libdeflate\ to re-clone."
    }
    Invoke-Checked git -C libdeflate merge --quiet --ff-only $commit
}

$build = Join-Path $root 'build\natives-windows'
if (Test-Path $build) {
    Remove-Item -Recurse -Force $build
}

Invoke-Checked cmake -S build-support/windows -B $build -A x64
Invoke-Checked cmake --build $build --config Release

$out = 'src\main\resources\windows_x86_64'
New-Item -ItemType Directory -Force $out | Out-Null
foreach ($library in 'crumple-compress.dll', 'crumple-cipher.dll') {
    Copy-Item (Join-Path $build "Release\$library") $out
    Write-Host "Built $out\$library"
}
