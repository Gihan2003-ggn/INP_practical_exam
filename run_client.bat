@echo off
REM ================================================================
REM  RUN CLIENT — Double-click this to start an Auction Client
REM  Requirements: JDK 11+, Maven (mvn must be in PATH)
REM  Maven downloads JavaFX automatically — no manual setup needed!
REM ================================================================

echo === Starting Auction Client ===
mvn javafx:run
pause
