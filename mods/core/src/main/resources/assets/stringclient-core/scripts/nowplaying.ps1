# Prints one line every two seconds: "status|title|artist" for whatever Windows says is playing.
# Reads the system media session (Spotify, browsers, VLC, ...): nothing leaves your PC.
$ErrorActionPreference = 'SilentlyContinue'
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
	$_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Wait-Op($op, $type) {
	$t = $asTask.MakeGenericMethod($type).Invoke($null, @($op))
	$t.Wait(4000) | Out-Null
	$t.Result
}
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime]
$mgrType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]
$propType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties]
$null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
$rsType = [Windows.Storage.Streams.IRandomAccessStreamWithContentType]
$artFile = Join-Path ([System.IO.Path]::GetTempPath()) "stringclient-art-$PID.bin"
$asStream = ([System.IO.WindowsRuntimeStreamExtensions].GetMethods() | Where-Object {
	$_.Name -eq 'AsStreamForRead' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IInputStream' })[0]
$lastKey = ''; $artStamp = 0
$mgr = Wait-Op ($mgrType::RequestAsync()) $mgrType
$count = 0
$cmdFile = Join-Path ([System.IO.Path]::GetTempPath()) "stringclient-cmd-$PID.txt"
function Run-Command {
	if (-not (Test-Path $cmdFile)) { return $false }
	$c = (Get-Content $cmdFile -Raw).Trim()
	Remove-Item $cmdFile -ErrorAction SilentlyContinue
	$s = $mgr.GetCurrentSession()
	if ($s) {
		switch ($c) {
			'toggle' { $null = $s.TryTogglePlayPauseAsync() }
			'next' { $null = $s.TrySkipNextAsync() }
			'prev' { $null = $s.TrySkipPreviousAsync() }
		}
	}
	return $true
}
while ($true) {
	$line = 'none||'
	$session = $mgr.GetCurrentSession()
	if ($session) {
		$p = Wait-Op ($session.TryGetMediaPropertiesAsync()) $propType
		$status = $session.GetPlaybackInfo().PlaybackStatus
		if ($p -and $p.Title) {
			$key = "$($p.Title)$($p.Artist)"
			if ($key -ne $lastKey) {
				$lastKey = $key
				$artStamp++
				try {
					if ($p.Thumbnail) {
						$rs = Wait-Op ($p.Thumbnail.OpenReadAsync()) $rsType
						$in = $asStream.Invoke($null, @($rs))
						$out = [System.IO.File]::Create($artFile)
						$in.CopyTo($out); $out.Close(); $in.Close()
					} else { Remove-Item $artFile -ErrorAction SilentlyContinue }
				} catch { Remove-Item $artFile -ErrorAction SilentlyContinue }
			}
			$tl = $session.GetTimelineProperties()
			$pos = [long]$tl.Position.TotalMilliseconds; $dur = [long]$tl.EndTime.TotalMilliseconds
			# Windows only refreshes the position now and then: add the time since it did
			if ("$status" -eq 'Playing') {
				$since = ([DateTimeOffset]::Now - $tl.LastUpdatedTime).TotalMilliseconds
				if ($since -gt 0 -and $since -lt $dur) { $pos = [long]($pos + $since) }
			}
			if ($pos -gt $dur) { $pos = $dur }
			$art = if (Test-Path $artFile) { "${artFile}?$artStamp" } else { '' }
			$line = "$status|$($p.Title -replace '\|', '/')|$($p.Artist -replace '\|', '/')|$pos|$dur|$art"
		}
	}
	[Console]::Out.WriteLine($line)
	[Console]::Out.Flush()
	for ($i = 0; $i -lt 5; $i++) { Start-Sleep -Milliseconds 100; if (Run-Command) { Start-Sleep -Milliseconds 250; break } }
	if ($args.Count -gt 1 -and ++$count -ge [int]$args[1]) { break }
	if ($args.Count -gt 0 -and [int]$args[0] -gt 0 -and -not (Get-Process -Id ([int]$args[0]) -ErrorAction SilentlyContinue)) { break }   # the game closed: stop too
}

Remove-Item $artFile -ErrorAction SilentlyContinue
Remove-Item $cmdFile -ErrorAction SilentlyContinue
