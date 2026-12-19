#Requires -Version 7.2
# Use an explicit list even when the working directory also contains private test files.
[CmdletBinding()]
param([switch]$CheckOnly)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version 3
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    $files = @(
        '.gitattributes', '.gitignore',
        '.github/ISSUE_TEMPLATE/bug_report.md', '.github/PULL_REQUEST_TEMPLATE.md',
        '.github/workflows/tests.yml',
        'LICENSE', 'README.md', 'CHANGELOG.md', 'CONTRIBUTING.md',
        'docs/screenshots/home.png', 'docs/screenshots/hall.png', 'docs/screenshots/login.png',
        'licenses/NOTICE.txt', 'licenses/Apache-2.0.txt',
        'AndroidManifest.xml', 'build.ps1', 'tools/package.ps1',
        'assets/scan.js', 'assets/appearance.js', 'assets/appearance.css', 'assets/campus.svg',
        'res/drawable/ic_drop.xml', 'res/xml/network_security_config.xml', 'res/values/styles.xml',
        'src/io/github/wbupocket/Ui.java', 'src/io/github/wbupocket/Decoder.java',
        'src/io/github/wbupocket/MainActivity.java', 'src/io/github/wbupocket/Route.java',
        'src/io/github/wbupocket/ScanActivity.java',
        'tests/CoreTests.java', 'tests/adapter.test.js', 'tests/appearance.test.js'
    )
    $version = ([xml](Get-Content -LiteralPath 'AndroidManifest.xml' -Raw -Encoding utf8)).manifest.versionName
    if ($version -notmatch '^[0-9A-Za-z][0-9A-Za-z._+-]*$') { throw 'Invalid APK versionName' }
    $root = (Get-Location).Path
    foreach ($file in $files) {
        if (!(Test-Path -LiteralPath $file -PathType Leaf)) { throw "Missing file $file" }
    }

    # Keep the Git checkout and the public source archive in sync. Source ZIPs
    # can still be built and repackaged without Git installed.
    if ($CheckOnly -and (Test-Path -LiteralPath '.git')) {
        $tracked = @(git ls-files --cached)
        if ($LASTEXITCODE -ne 0) { throw 'Cannot list Git files' }
        $diff = Compare-Object -CaseSensitive -ReferenceObject $files -DifferenceObject $tracked
        if ($diff) {
            $diff | Format-Table InputObject,SideIndicator
            throw 'Git index differs from source manifest (<= archive only, => Git only)'
        }
    }
    # Check local links in the root guides, including the inline screenshot gallery.
    foreach ($doc in 'README.md','CONTRIBUTING.md','CHANGELOG.md') {
        $body = Get-Content -LiteralPath $doc -Raw -Encoding utf8
        foreach ($link in [regex]::Matches($body, '(?:\]\(|(?:href|src)=")([^"\s)]+)')) {
            $path = $link.Groups[1].Value.Split('#')[0]
            if (!$path -or $path -match '^https://') { continue }
            if ($path.EndsWith('/') -and ($files -clike "$path*")) { continue }
            if ($path -cnotin $files) { throw "Broken local link in $doc -> $path" }
        }
    }
    Write-Output "Source checks passed ($($files.Count) files, version $version)"
    if ($CheckOnly) { return }

    $base = Join-Path $root "dist\WBU-Pocket-$version"
    $apkPath = "$base.apk"
    $zipPath = "$base-source.zip"
    if (!(Test-Path -LiteralPath $apkPath -PathType Leaf)) { throw 'Build the APK first' }
    $stream = [System.IO.File]::Create($zipPath)
    try {
        $archive = [System.IO.Compression.ZipArchive]::new($stream,[System.IO.Compression.ZipArchiveMode]::Create)
        try {
            foreach ($file in $files) {
                $source = Join-Path $root $file
                $null = [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive,$source,"WBU-Pocket/$file")
            }
        } finally { $archive.Dispose() }
    } finally { $stream.Dispose() }

    $sums = Get-FileHash -LiteralPath $apkPath,$zipPath -Algorithm SHA256 | ForEach-Object {
        "$($_.Hash.ToLowerInvariant())  $([IO.Path]::GetFileName($_.Path))"
    }
    $sums | Set-Content -LiteralPath 'dist\SHA256SUMS.txt' -Encoding ascii
    $sums
} finally { Pop-Location }
