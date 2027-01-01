$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$shared = Join-Path $root 'shared'
function Read-Json([string] $name) {
    $raw = [IO.File]::ReadAllText((Join-Path $shared $name), [Text.UTF8Encoding]::new($false, $true))
    if ($raw.Contains([char]0xFFFD)) { throw "Invalid UTF-8: $name" }
    return ($raw | ConvertFrom-Json)
}
$base = Read-Json 'primeprofast-education.json'
$locales = Read-Json 'primeprofast-locales.json'
$codes = @('pt-BR','en','fr','es','zh-Hans','hi')
$experiments = @('interval','factor','gcd','sieve','mersenne','perfect','density','special','legendre','mod','sundaram','atkin')
$uiKeys = @('name','education','subtitle','language','close','learn','challenge','reveal','hide','experiment','calculate_example','calculating','invalid_value','unavailable','lesson','references','exp_limit','exp_n','exp_exponent','exp_gcd','exp_mod','exp_integer','exp_sieve','exp_special','back','lessons','twins','candidates','squares_remaining','prime_status','composite_status','undefined','calc_error','result','primes','count','density_label','approximation','remaining','eliminated','sophie','palindrome','fermat','perfect_number','unknown_exponent','info','version','developed_by','contact','features','free_access','premium_access','cover_credit','security_info','integrity_info','environment_info','technology_info','android_native_info','algorithms_info','interface_info','native_examples')
foreach ($code in $codes) {
    $catalog = if ($code -eq 'pt-BR') { $base } else { Read-Json "education-catalogs/$code.json" }
    if ($catalog.locale -ne $code -or $catalog.modules.Count -ne $base.modules.Count -or $catalog.modules.Count -lt 1) { throw "Invalid catalog: $code" }
    $count = 0
    for ($m=0; $m -lt $base.modules.Count; $m++) {
        $module = $catalog.modules[$m]
        if (!$module.title -or $module.lessons.Count -ne $base.modules[$m].lessons.Count -or $module.lessons.Count -lt 1) { throw "Invalid module $code/$m" }
        for ($n=0; $n -lt $base.modules[$m].lessons.Count; $n++) {
            $lesson = $module.lessons[$n]
            foreach ($field in @('title','body','question','answer','experiment')) {
                if ([string]::IsNullOrWhiteSpace($lesson.$field)) { throw "Missing $field : $code/$m/$n" }
            }
            if ($lesson.experiment -notin $experiments -or $lesson.experiment -ne $base.modules[$m].lessons[$n].experiment) {
                throw "Experiment mismatch $code/$m/$n"
            }
            $count++
        }
    }
    foreach ($key in $uiKeys) {
        if ([string]::IsNullOrWhiteSpace($locales.$code.$key)) { throw "Missing UI label $code/$key" }
    }
    if ($catalog.sources.Count -ne $base.sources.Count -or @($catalog.sources | Where-Object { $_ -notin $base.sources }).Count) {
        throw "Source mismatch: $code"
    }
    Write-Host "$code : $($catalog.modules.Count) modules, $count lessons and UI keys OK"
}
$totalLessons = ($base.modules | ForEach-Object { $_.lessons.Count } | Measure-Object -Sum).Sum
Write-Host "PASS: $($codes.Count) catalogs, $($base.modules.Count * $codes.Count) module copies, $($totalLessons * $codes.Count) lessons, shared experiments and references."
