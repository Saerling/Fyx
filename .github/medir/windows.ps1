# Mide una version publicada en un Windows de GitHub. Uso: windows.ps1 <etiqueta>
param($Tag)
function Aviso($t) { Write-Host "::notice title=windows $Tag::$t" }
$setup = Get-ChildItem descarga\*setup.exe | Select-Object -First 1
Start-Process $setup.FullName -ArgumentList '/S' -Wait
Start-Sleep 5
$dir = "$env:LOCALAPPDATA\Programs\Kaze"
$mb = [int]((Get-ChildItem $dir -Recurse -File | Measure-Object Length -Sum).Sum / 1MB)
Aviso "instalador $([int]($setup.Length/1MB)) MB; instalado $mb MB"
$perfil = "$env:TEMP\perfil-fyx"; New-Item -ItemType Directory -Force $perfil | Out-Null
function Abrir($urls) { Start-Process "$dir\zen.exe" -ArgumentList (@('-no-remote','-profile',$perfil) + $urls) }
function Proc { Get-Process zen -ErrorAction SilentlyContinue }
function Mem { "$([int](((Proc) | Measure-Object PrivateMemorySize64 -Sum).Sum/1MB)) MB en $(@(Proc).Count) procesos" }
function Cpu { [double](((Proc) | Measure-Object CPU -Sum).Sum) }
function Cerrar { Proc | Stop-Process -Force -ErrorAction SilentlyContinue; Start-Sleep 5 }
Abrir @(); Start-Sleep 25; Cerrar
$t = @()
foreach ($i in 1..5) {
  $r = [Diagnostics.Stopwatch]::StartNew(); Abrir @()
  while (-not (Proc | Where-Object { $_.MainWindowHandle -ne 0 }) -and $r.ElapsedMilliseconds -lt 30000) { Start-Sleep -Milliseconds 50 }
  $t += $r.ElapsedMilliseconds; Start-Sleep 8; Cerrar
}
Aviso "hasta ver la ventana (ms): mediana $(($t | Sort-Object)[2]); todas $($t -join ' ')"
Abrir @(); Start-Sleep 45
Aviso "memoria en inicio: $(Mem)"
$c = Cpu; Start-Sleep 30; Aviso "CPU quieto en inicio, 30 s: $([math]::Round((Cpu)-$c,2)) s"
Cerrar
Abrir @('https://es.wikipedia.org/wiki/Aurora_polar','https://example.com','https://developer.mozilla.org','https://www.wikipedia.org','https://es.wikipedia.org/wiki/Termodin%C3%A1mica','https://es.wikipedia.org/wiki/Bogot%C3%A1')
Start-Sleep 70
Aviso "memoria con 6 pestanas: $(Mem)"
$c = Cpu; Start-Sleep 30; Aviso "CPU quieto con 6 pestanas, 30 s: $([math]::Round((Cpu)-$c,2)) s"
Cerrar
