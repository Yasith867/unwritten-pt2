Add-Type -AssemblyName System.IO.Compression.FileSystem

$maxRetries = 20
$retryCount = 0
$cacheDir = "C:\Users\yasit\.gradle\caches\minecraftforge\forgegradle\mavenizer\caches"

while ($retryCount -lt $maxRetries) {
    $retryCount++
    Write-Output "========================================"
    Write-Output "--- Attempt $retryCount of $maxRetries ---"
    
    # Run the build
    cmd.exe /c ".\gradlew.bat build --refresh-dependencies --stacktrace > buildlog_loop.txt 2>&1"
    
    # Check if a JAR was actually produced in build/libs
    $builtJars = @()
    if (Test-Path "d:\minecraft  mod\build\libs") {
        $builtJars = Get-ChildItem -Path "d:\minecraft  mod\build\libs" -Filter "*.jar"
    }
    
    if ($builtJars.Count -gt 0) {
        Write-Output "`n[SUCCESS] Build completed!"
        Write-Output "Generated JAR is located at: $($builtJars[0].FullName)"
        break
    }
    
    $logOutput = Get-Content buildlog_loop.txt -Raw
    
    # Define known network/cache errors
    $isKnownError = $false
    if ($logOutput -match "timed out" -or 
        $logOutput -match "Tag mismatch" -or 
        $logOutput -match "zip END header not found" -or 
        $logOutput -match "non-zero exit value 1" -or
        $logOutput -match "Could not resolve" -or
        $logOutput -match "Premature end of Content-Length" -or
        $logOutput -match "Connection reset") {
        $isKnownError = $true
    }
    
    if (-not $isKnownError) {
        Write-Output "`n[STOP] A different, unexpected error occurred!"
        Write-Output "Here is the tail of the build log:"
        Get-Content buildlog_loop.txt | Select-Object -Last 50
        break
    }
    
    Write-Output "Build failed due to network/cache issues. Scanning cache for corrupted JARs..."
    $corruptedFound = $false
    
    if (Test-Path $cacheDir) {
        $files = Get-ChildItem -Path $cacheDir -Recurse -Include "*.jar","*.zip"
        foreach ($file in $files) {
            if ($file.Length -eq 0) {
                Write-Output "Deleting 0-byte file: $($file.FullName)"
                Remove-Item $file.FullName -Force
                $corruptedFound = $true
                continue
            }
            
            try {
                $zip = [System.IO.Compression.ZipFile]::OpenRead($file.FullName)
                $zip.Dispose()
            } catch {
                Write-Output "Deleting corrupted zip/jar file: $($file.FullName)"
                Remove-Item $file.FullName -Force
                $corruptedFound = $true
            }
        }
    }
    
    if (-not $corruptedFound) {
        Write-Output "No corrupted jars found. It was likely a timeout. Retrying..."
    }
    
    Write-Output "Retrying in 2 seconds..."
    Start-Sleep -Seconds 2
}

if ($retryCount -eq $maxRetries) {
    Write-Output "Max retries reached without generating a JAR."
}
