@echo off
rem Abre el Monitor del Launcher Anual en el navegador (http://127.0.0.1:8765).
rem Deje esta ventana abierta mientras use el monitor.
title Monitor - Launcher Anual
cd /d "%~dp0..\.."
python herramientas\monitor\monitor.py
pause
