package auction.client;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.io.*;
import java.net.Socket;

public class AuctionClient extends Application {

    private Socket         socket;
    private PrintWriter    networkOut;
    private BufferedReader networkIn;
    private String         username;
    private String         serverIp;
    private boolean        connected = false;

    private Label     usernameLabel;
    private Label     itemLabel;
    private Label     highestBidLabel;
    private TextArea  historyArea;
    private TextField bidField;
    private Button    placeBidBtn;
    private Button    disconnectBtn;

    public static void main(String[] args) { launch(args); }

    @Override
    public void start(Stage primaryStage) {
        if (!showLoginDialog()) { Platform.exit(); return; }

        primaryStage.setTitle("Auction System – " + username);
        primaryStage.setScene(buildScene());
        primaryStage.setMinWidth(560);
        primaryStage.setMinHeight(480);
        primaryStage.show();

        connectToServer();
    }


    private boolean showLoginDialog() {
        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("Join Auction");
        dialog.setHeaderText("Enter your details to join the auction");

        TextField nameField = new TextField();
        nameField.setPromptText("Your username");
        TextField ipField = new TextField("localhost");
        ipField.setPromptText("Server IP");

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10);
        grid.setPadding(new Insets(20));
        grid.add(new Label("Username:"),  0, 0); grid.add(nameField, 1, 0);
        grid.add(new Label("Server IP:"), 0, 1); grid.add(ipField,   1, 1);
        dialog.getDialogPane().setContent(grid);

        ButtonType joinBtn = new ButtonType("Join", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(joinBtn, ButtonType.CANCEL);
        dialog.setResultConverter(btn ->
            btn == joinBtn ? new String[]{ nameField.getText().trim(),
                                          ipField.getText().trim() } : null);

        var result = dialog.showAndWait();
        if (result.isPresent() && result.get() != null) {
            username = result.get()[0]; if (username.isEmpty()) username = "Bidder";
            serverIp = result.get()[1]; if (serverIp.isEmpty()) serverIp = "localhost";
            return true;
        }
        return false;
    }


    private Scene buildScene() {
        // Top bar
        usernameLabel = new Label("User: " + username);
        usernameLabel.setStyle("-fx-font-weight:bold; -fx-font-size:14px;");
        usernameLabel.setTextFill(Color.WHITE);

        disconnectBtn = new Button("Disconnect");
        disconnectBtn.setStyle("-fx-background-color:#e74c3c; -fx-text-fill:white;" +
                               "-fx-font-weight:bold; -fx-background-radius:4px;");
        disconnectBtn.setOnAction(e -> disconnect());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox topBar = new HBox(10, usernameLabel, spacer, disconnectBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(10, 14, 10, 14));
        topBar.setStyle("-fx-background-color:#2c3e50;");


        itemLabel       = new Label("Item: —");
        highestBidLabel = new Label("Highest Bid: LKR —");
        itemLabel.setStyle("-fx-font-size:13px; -fx-font-weight:bold;");
        highestBidLabel.setStyle("-fx-font-size:13px; -fx-font-weight:bold;" +
                                 "-fx-text-fill:#27ae60;");
        HBox infoPanel = new HBox(20, itemLabel,
                new Separator(Orientation.VERTICAL), highestBidLabel);
        infoPanel.setAlignment(Pos.CENTER_LEFT);
        infoPanel.setPadding(new Insets(10, 14, 10, 14));
        infoPanel.setStyle("-fx-background-color:#ecf0f1;" +
                           "-fx-border-color:#bdc3c7; -fx-border-width:0 0 1 0;");


        historyArea = new TextArea();
        historyArea.setEditable(false);
        historyArea.setWrapText(true);
        historyArea.setStyle("-fx-font-family:'Monospaced'; -fx-font-size:12px;");
        VBox.setVgrow(historyArea, Priority.ALWAYS);
        VBox centre = new VBox(historyArea);
        centre.setPadding(new Insets(10, 14, 0, 14));
        VBox.setVgrow(centre, Priority.ALWAYS);


        bidField = new TextField();
        bidField.setPromptText("Enter bid amount (LKR)");
        bidField.setOnAction(e -> placeBid());
        HBox.setHgrow(bidField, Priority.ALWAYS);

        placeBidBtn = new Button("Place Bid");
        placeBidBtn.setStyle("-fx-background-color:#2980b9; -fx-text-fill:white;" +
                             "-fx-font-weight:bold; -fx-background-radius:4px;");
        placeBidBtn.setPrefWidth(110);
        placeBidBtn.setOnAction(e -> placeBid());

        HBox bottomBar = new HBox(10, bidField, placeBidBtn);
        bottomBar.setAlignment(Pos.CENTER_LEFT);
        bottomBar.setPadding(new Insets(10, 14, 12, 14));
        bottomBar.setStyle("-fx-background-color:#ecf0f1;" +
                           "-fx-border-color:#bdc3c7; -fx-border-width:1 0 0 0;");

        VBox root = new VBox(topBar, infoPanel, centre, bottomBar);
        VBox.setVgrow(centre, Priority.ALWAYS);
        root.setStyle("-fx-background-color:#ffffff;");
        return new Scene(root, 580, 520);
    }


    private void connectToServer() {
        try {
            socket     = new Socket(serverIp, 6000);
            networkOut = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);
            networkIn  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            connected  = true;
            networkOut.println("JOIN:" + username);

            Thread t = new Thread(this::listenToServer, "server-listener");
            t.setDaemon(true);
            t.start();
            appendHistory(" Connected to " + serverIp + ":6000");
        } catch (IOException e) {
            appendHistory(" Could not connect to " + serverIp + ":6000 — " + e.getMessage());
            appendHistory("   Make sure the server is running first.");
            disableBidding();
        }
    }

    private void listenToServer() {
        try {
            String line;
            while ((line = networkIn.readLine()) != null) {
                final String msg = line;
                Platform.runLater(() -> handleServerMessage(msg));
            }
        } catch (IOException e) {
            if (connected) {
                Platform.runLater(() -> appendHistory("⚠  Connection to server lost."));
            }
        }
    }


    private void handleServerMessage(String message) {
        if (message.startsWith("INFO:")) {
            String[] p = message.substring(5).split(":", 2);
            if (p.length == 2) {
                itemLabel.setText("Item: " + p[0]);
                try {
                    int price = Integer.parseInt(p[1].trim());
                    highestBidLabel.setText("Highest Bid: LKR " + fmt(price));
                    appendHistory("🏷  Item: " + p[0] + "  |  Starting Price: LKR " + fmt(price));
                } catch (NumberFormatException ignored) {}
            }

        } else if (message.startsWith("UPDATE:")) {
            String[] p = message.substring(7).split(":", 2);
            if (p.length == 2) {
                try {
                    int amount = Integer.parseInt(p[1].trim());
                    highestBidLabel.setText("Highest Bid: LKR " + fmt(amount));
                    highestBidLabel.setStyle("-fx-font-size:13px; -fx-font-weight:bold;" +
                                            "-fx-text-fill:#27ae60;");
                    appendHistory(" NEW HIGHEST BID — " + p[0] + ": LKR " + fmt(amount));
                } catch (NumberFormatException ignored) {}
            }

        } else if (message.startsWith("REJECTED:")) {
            appendHistory(" BID REJECTED — " + message.substring(9));

        } else if (message.startsWith("AUCTION_END:")) {
            String payload  = message.substring(12);
            int    lastCol  = payload.lastIndexOf(':');
            String winner   = lastCol > 0 ? payload.substring(0, lastCol) : payload;
            String bidStr   = lastCol > 0 ? payload.substring(lastCol + 1) : "0";
            int    finalBid = 0;
            try { finalBid = Integer.parseInt(bidStr.trim()); } catch (NumberFormatException ignored) {}

            appendHistory("\n ══════════════════════════════════");
            appendHistory("   AUCTION CLOSED");
            appendHistory("   WINNER: " + winner + "  |  Final Bid: LKR " + fmt(finalBid));
            appendHistory("   ══════════════════════════════════\n");
            highestBidLabel.setText("WINNER: " + winner + " — LKR " + fmt(finalBid));
            highestBidLabel.setStyle("-fx-font-size:13px; -fx-font-weight:bold;" +
                                     "-fx-text-fill:#c0392b;");
            disableBidding();
        }
    }

    private void placeBid() {
        if (!connected || bidField == null) return;
        String text = bidField.getText().trim().replace(",", "").replace(" ", "");
        if (text.isEmpty()) return;
        try {
            networkOut.println("BID:" + Integer.parseInt(text));
            bidField.clear();
        } catch (NumberFormatException e) {
            appendHistory("️  Please enter a valid numeric bid amount.");
        }
    }

    private void disconnect() {
        connected = false;
        PrintWriter w = networkOut;
        if (w != null) w.println("DISCONNECT");
        appendHistory(" You have disconnected from the auction.");
        disableBidding();
        try { if (socket != null && !socket.isClosed()) socket.close(); }
        catch (IOException ignored) {}
    }

    private void disableBidding() {
        if (bidField      != null) bidField.setDisable(true);
        if (placeBidBtn   != null) placeBidBtn.setDisable(true);
        if (disconnectBtn != null) disconnectBtn.setDisable(true);
    }

    private void appendHistory(String text) {
        if (historyArea != null) historyArea.appendText(text + "\n");
    }

    private String fmt(int n) { return String.format("%,d", n); }

    @Override
    public void stop() { disconnect(); }
}
