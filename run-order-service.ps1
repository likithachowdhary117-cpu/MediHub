$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$m2 = Join-Path $env:USERPROFILE ".m2\repository"
$classes = Join-Path $root "meplus-order-service\target\classes"
$argFile = Join-Path $env:TEMP "medihub-order-java.args"

if (-not (Test-Path $classes)) {
    throw "Compiled classes not found at $classes. Build the meplus-order-service module in IntelliJ first."
}

$jars = Get-ChildItem $m2 -Recurse -Filter *.jar -ErrorAction SilentlyContinue |
    Where-Object { $_.FullName -notmatch "spring-cloud-gateway|gateway-server|gateway-mvc" } |
    Sort-Object LastWriteTime -Descending |
    ForEach-Object { $_.FullName }

$classpath = @($classes) + $jars

@(
    "-Xshare:off",
    "-Xint",
    "-XX:TieredStopAtLevel=1",
    "-Dio.netty.noUnsafe=true",
    "-Dio.netty.noPreferDirect=true",
    "-Dio.netty.transport.noNative=true",
    "-Djava.net.preferIPv4Stack=true",
    "-XX:ErrorFile=$root\hs_err_pid%p.log",
    "-cp",
    ($classpath -join ";"),
    "com.meplus.order.MePlusOrderApplication"
) | Set-Content -LiteralPath $argFile -Encoding ASCII

java "@$argFile"
