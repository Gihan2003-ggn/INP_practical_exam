@echo off
REM ================================================================
REM  RUN SERVER — Double-click this to start the Auction Server
REM  Requirements: JDK 11+  (java must be in PATH)
REM  No JavaFX needed for the server!
REM ================================================================

echo === Starting Auction Server ===
echo Type  END  and press Enter to close the auction.
echo.
java -jar target\AuctionServer.jar
pause
