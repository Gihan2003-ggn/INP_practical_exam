package auction.server;

import java.io.*;
import java.net.*;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private volatile PrintWriter out;
    private String username = "Unknown";

    public ClientHandler(Socket socket) { this.socket = socket; }

    @Override
    public void run() {
        try {
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            String line;
            while ((line = in.readLine()) != null) {
                handleMessage(line.trim());
            }
        } catch (SocketException e) {

        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            AuctionServer.log("Client disconnected : " + username);
            AuctionServer.removeClient(this);
            close();
        }
    }

    private void handleMessage(String message) {
        if (message.startsWith("JOIN:"))       handleJoin(message.substring(5).trim());
        else if (message.startsWith("BID:"))   handleBid(message.substring(4).trim());
        else if (message.equals("DISCONNECT")) close();
    }

    private void handleJoin(String name) {
        this.username = (name == null || name.isEmpty()) ? "Bidder" : name;
        AuctionServer.log("Client Connected : " + username);

        send("INFO:" + AuctionServer.getItemName() + ":" + AuctionServer.getStartingPrice());

        if (AuctionServer.getCurrentBidder() != null) {
            send("UPDATE:" + AuctionServer.getCurrentBidder() + ":" + AuctionServer.getCurrentBid());
        }

        if (!AuctionServer.isAuctionOpen()) {
            String winner = AuctionServer.getCurrentBidder();
            if (winner == null) winner = "No bids placed";
            send("AUCTION_END:" + winner + ":" + AuctionServer.getCurrentBid());
        }
    }

    private void handleBid(String amountStr) {
        try {
            int amount = Integer.parseInt(amountStr);
            boolean accepted = AuctionServer.processBid(username, amount);
            if (!accepted) {
                send("REJECTED:Your bid of LKR " + AuctionServer.fmt(amount) +
                     " is too low. Current highest: LKR " +
                     AuctionServer.fmt(AuctionServer.getCurrentBid()));
            }
        } catch (NumberFormatException e) {
            send("REJECTED:Invalid bid amount.");
        }
    }

    public void send(String message) {
        PrintWriter w = out;
        if (w != null) w.println(message);
    }

    public void close() {
        try { if (!socket.isClosed()) socket.close(); }
        catch (IOException ignored) {}
    }
}
