function Get-AquaHostsPlan {
    param([string]$Content,[switch]$Remove)
    $begin='# BEGIN AquaControl local domains'; $end='# END AquaControl local domains'
    $domains=@('aquacontrol.test','admin.aquacontrol.test')
    $newline=if($Content.Contains("`r`n")){"`r`n"}else{"`n"}
    $beginCount=([regex]::Matches($Content,[regex]::Escape($begin))).Count
    $endCount=([regex]::Matches($Content,[regex]::Escape($end))).Count
    if($beginCount -gt 1 -or $endCount -gt 1 -or $beginCount -ne $endCount) { throw 'Marcadores AquaControl ambiguos o incompletos.' }
    if($beginCount -eq 1) {
        $start=$Content.IndexOf($begin);$finish=$Content.IndexOf($end)
        if($finish -lt $start) { throw 'Marcadores AquaControl fuera de orden.' }
        $inside=$Content.Substring($start+$begin.Length,$finish-$start-$begin.Length).Trim()
        foreach($line in ($inside -split '\r?\n')) {
            if($line -notin @('127.0.0.1 aquacontrol.test','127.0.0.1 admin.aquacontrol.test')) { throw 'Bloque AquaControl editado; revisar manualmente para conservar cambios ajenos.' }
        }
        if($Remove) {
            $removeStart=$start
            if($start -ge 2 -and $Content.Substring($start-2,2) -eq "`r`n"){$removeStart-=2}
            elseif($start -ge 1 -and $Content.Substring($start-1,1) -eq "`n"){$removeStart--}
            $removeEnd=$finish+$end.Length
            if($Content.Substring($removeEnd).StartsWith("`r`n")){$removeEnd+=2}
            elseif($Content.Substring($removeEnd).StartsWith("`n")){$removeEnd++}
            return @{Changed=$true;Content=$Content.Remove($removeStart,$removeEnd-$removeStart)}
        }
    } elseif($Remove) { return @{Changed=$false;Content=$Content} }
    $missing=@()
    foreach($domain in $domains) {
        $found=$false
        foreach($line in ($Content -split '\r?\n')) {
            $tokens=(($line -split '#',2)[0].Trim() -split '\s+')
            if($tokens.Count -ge 2 -and $domain -in $tokens[1..($tokens.Count-1)]) {
                if($tokens[0] -ne '127.0.0.1') { throw "Conflicto hosts para $domain : $($tokens[0]). No se modifica el archivo." }
                $found=$true
            }
        }
        if(-not $found){$missing+="127.0.0.1 $domain"}
    }
    if($missing.Count -eq 0){return @{Changed=$false;Content=$Content}}
    if($beginCount -eq 1){throw 'Bloque existente incompleto: revisar manualmente.'}
    return @{Changed=$true;Content=$Content+$newline+$begin+$newline+($missing -join $newline)+$newline+$end+$newline}
}
