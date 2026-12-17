@echo off
set "ROOT=%~dp0"
if exist "%ROOT%desktop\index.html" (
  set "APP=%ROOT%desktop\index.html"
) else (
  set "APP=%ROOT%..\desktop\index.html"
)
set "URL=file:///%APP:\=/%"

where msedge >nul 2>nul && start "" msedge --app="%URL%" && exit /b 0
where chrome >nul 2>nul && start "" chrome --app="%URL%" && exit /b 0
where brave >nul 2>nul && start "" brave --app="%URL%" && exit /b 0
start "" "%APP%"
