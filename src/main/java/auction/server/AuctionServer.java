package auction.server;

import java.io.*;
import java.net.*;
import java.util.*;

public class AuctionServer {

    private static final int    PORT           = 6000;
    private static final String ITEM_NAME      = "Vintage Watch";
    private static final int    STARTING_PRICE = 5000;

    private static volatile int     currentHighestBid    = STARTING_PRICE;
    private static volatile String  currentHighestBidder = null;
    private static volatile boolean auctionOpen          = true;

    private static final List<ClientHandler> clients =
            Collections.synchronizedList(new ArrayList<>());

    public static void main(String[] args) throws IOException {
        ServerSocket serverSocket = new ServerSocket(PORT);
        log("Auction Server Started - port " + PORT);
        log("Item : " + ITEM_NAME + " | Starting Price : LKR " + fmt(STARTING_PRICE));
        log("Type  END  and press Enter to close the auction.");

        new Thread(AuctionServer::readConsoleCommands, "console-reader").start();

        while (auctionOpen) {
            try {
                Socket socket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(socket);
                clients.add(handler);
                new Thread(handler, "client-" + socket.getInetAddress()).start();
            } catch (SocketException e) {
                if (!auctionOpen) break;
                e.printStackTrace();
            }
        }
        try { serverSocket.close(); } catch (IOException ignored) {}
    }

    private static void readConsoleCommands() {
        Scanner scanner = new Scanner(System.in);
        while (scanner.hasNextLine()) {
            String line = scanner.nextLine().trim();
            if (line.equalsIgnoreCase("END")) {
                endAuction();
                break;
            } else {
                System.out.println("[Server] Unknown command. Type END to close the auction.");
            }
        }
    }

    public static synchronized boolean processBid(String bidder, int amount) {
        if (!auctionOpen) return false;
        if (amount > currentHighestBid) {
            currentHighestBid    = amount;
            currentHighestBidder = bidder;
            log("BID ACCEPTED - " + bidder + " : LKR " + fmt(amount) + " (new highest)");
            broadcastAll("UPDATE:" + bidder + ":" + amount);
            return true;
        } else {
            log("BID REJECTED - " + bidder + " : LKR " + fmt(amount) + " (too low)");
            return false;
        }
    }

    public static void broadcastAll(String message) {
        List<ClientHandler> snapshot;
        synchronized (clients) {
            snapshot = new ArrayList<>(clients);
        }
        for (ClientHandler c : snapshot) c.send(message);
    }

    public static synchronized void endAuction() {
        if (!auctionOpen) return;
        auctionOpen = false;

        String winner = currentHighestBidder != null ? currentHighestBidder : "No bids placed";
        int    winBid = currentHighestBid;

        log("[Auction Closed] Winner: " + winner + " - LKR " + fmt(winBid));

        broadcastAll("AUCTION_END:" + winner + ":" + winBid);

        try { Thread.sleep(600); } catch (InterruptedException ignored) {}

        List<ClientHandler> snapshot;
        synchronized (clients) { snapshot = new ArrayList<>(clients); }
        for (ClientHandler c : snapshot) c.close();
    }

    public static void removeClient(ClientHandler handler) { clients.remove(handler); }

    public static String  getItemName()      { return ITEM_NAME; }
    public static int     getStartingPrice() { return STARTING_PRICE; }
    public static int     getCurrentBid()    { return currentHighestBid; }
    public static String  getCurrentBidder() { return currentHighestBidder; }
    public static boolean isAuctionOpen()    { return auctionOpen; }

    public static void log(String msg) {
        System.out.println("[" + new java.util.Date() + "] " + msg);
    }

    public static String fmt(int n) { return String.format("%,d", n); }
}
