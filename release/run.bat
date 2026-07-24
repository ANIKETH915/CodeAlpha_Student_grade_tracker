@echo off
title Student Grade Tracker
java -jar StudentGradeTracker.jar
if errorlevel 1 (
    echo.
    echo Application terminated with an error or Java is not installed/configured.
    pause
)
