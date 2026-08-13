import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

// ============================================================================
// 1. STOCK CLASS
// ============================================================================
class Stock {
    private final String symbol;
    private final String name;
    private double price;

    public Stock(String symbol, String name, double price) {
        this.symbol = symbol.toUpperCase();
        this.name = name;
        this.price = price;
    }

    public String getSymbol() { return symbol; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    @Override
    public String toString() {
        return String.format("%-8s | %-20s | $%.2f", symbol, name, price);
    }
}

// ============================================================================
// 2. TRANSACTION CLASS
// ============================================================================
class Transaction {
    private final String type; // BUY or SELL
    private final String symbol;
    private final int quantity;
    private final double price;
    private final String timestamp;

    public Transaction(String type, String symbol, int quantity, double price) {
        this.type = type;
        this.symbol = symbol;
        this.quantity = quantity;
        this.price = price;
        this.timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    public Transaction(String type, String symbol, int quantity, double price, String timestamp) {
        this.type = type;
        this.symbol = symbol;
        this.quantity = quantity;
        this.price = price;
        this.timestamp = timestamp;
    }

    public String toFileFormat() {
        return type + "," + symbol + "," + quantity + "," + price + "," + timestamp;
    }

    @Override
    public String toString() {
        return String.format("[%s] %-4s %3d shares of %-6s @ $%.2f", timestamp, type, quantity, symbol, price);
    }
}

// ============================================================================
// 3. PORTFOLIO CLASS
// ============================================================================
class Portfolio {
    private static final double INITIAL_CAPITAL = 10000.00;
    private double cashBalance;
    private final Map<String, Integer> holdings;
    private final List<Transaction> history;

    public Portfolio() {
        this.cashBalance = INITIAL_CAPITAL;
        this.holdings = new HashMap<>();
        this.history = new ArrayList<>();
    }

    public double getCashBalance() { return cashBalance; }
    public Map<String, Integer> getHoldings() { return holdings; }
    public List<Transaction> getHistory() { return history; }

    public void buyStock(Stock stock, int quantity) {
        double totalCost = stock.getPrice() * quantity;
        if (totalCost > cashBalance) {
            System.out.printf("❌ Insufficient Cash! Need $%.2f but you have $%.2f%n", totalCost, cashBalance);
            return;
        }

        cashBalance -= totalCost;
        holdings.put(stock.getSymbol(), holdings.getOrDefault(stock.getSymbol(), 0) + quantity);
        history.add(new Transaction("BUY", stock.getSymbol(), quantity, stock.getPrice()));
        System.out.printf("✅ Successfully bought %d shares of %s!%n", quantity, stock.getSymbol());
    }

    public void sellStock(Stock stock, int quantity) {
        int currentShares = holdings.getOrDefault(stock.getSymbol(), 0);
        if (quantity > currentShares) {
            System.out.printf("❌ Insufficient Shares! You only own %d shares of %s%n", currentShares, stock.getSymbol());
            return;
        }

        double revenue = stock.getPrice() * quantity;
        cashBalance += revenue;

        if (quantity == currentShares) {
            holdings.remove(stock.getSymbol());
        } else {
            holdings.put(stock.getSymbol(), currentShares - quantity);
        }

        history.add(new Transaction("SELL", stock.getSymbol(), quantity, stock.getPrice()));
        System.out.printf("✅ Successfully sold %d shares of %s!%n", quantity, stock.getSymbol());
    }

    public double calculateTotalValue(Map<String, Stock> market) {
        double stockValue = 0.0;
        for (Map.Entry<String, Integer> entry : holdings.entrySet()) {
            Stock stock = market.get(entry.getKey());
            if (stock != null) {
                stockValue += stock.getPrice() * entry.getValue();
            }
        }
        return cashBalance + stockValue;
    }

    // --- File Persistence ---
    public void saveToFile(String filename) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filename))) {
            writer.println("BALANCE," + cashBalance);
            for (Map.Entry<String, Integer> entry : holdings.entrySet()) {
                writer.println("HOLDING," + entry.getKey() + "," + entry.getValue());
            }
            for (Transaction tx : history) {
                writer.println("TX," + tx.toFileFormat());
            }
            System.out.println("💾 Portfolio successfully saved!");
        } catch (IOException e) {
            System.out.println("⚠️ Save error: " + e.getMessage());
        }
    }

    public void loadFromFile(String filename) {
        File file = new File(filename);
        if (!file.exists()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            holdings.clear();
            history.clear();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                switch (parts[0]) {
                    case "BALANCE" -> this.cashBalance = Double.parseDouble(parts[1]);
                    case "HOLDING" -> holdings.put(parts[1], Integer.parseInt(parts[2]));
                    case "TX" -> history.add(new Transaction(parts[1], parts[2], Integer.parseInt(parts[3]), Double.parseDouble(parts[4]), parts[5]));
                }
            }
            System.out.println("📂 Saved portfolio state restored.");
        } catch (IOException | NumberFormatException e) {
            System.out.println("⚠️ Load error: " + e.getMessage());
        }
    }
}

// ============================================================================
// 4. MAIN PLATFORM CLASS
// ============================================================================
public class StockTradingPlatform {
    private static final String FILE_NAME = "portfolio_data.txt";
    private static final Map<String, Stock> market = new HashMap<>();
    private static final Portfolio portfolio = new Portfolio();
    private static final Random random = new Random();

    public static void main(String[] args) {
        initializeMarket();
        portfolio.loadFromFile(FILE_NAME);

        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        System.out.println("==================================================");
        System.out.println("        WELCOME TO STOCK TRADING PLATFORM         ");
        System.out.println("==================================================");

        while (running) {
            updateMarketPrices();
            printMenu();
            System.out.print("Enter choice (1-6): ");
            String choice = scanner.nextLine().trim();

            System.out.println();
            switch (choice) {
                case "1" -> showMarket();
                case "2" -> buyStockFlow(scanner);
                case "3" -> sellStockFlow(scanner);
                case "4" -> showPortfolio();
                case "5" -> showHistory();
                case "6" -> {
                    portfolio.saveToFile(FILE_NAME);
                    System.out.println("Goodbye!");
                    running = false;
                }
                default -> System.out.println("❌ Invalid choice. Try again.");
            }
            System.out.println();
        }
        scanner.close();
    }

    private static void initializeMarket() {
        market.put("AAPL", new Stock("AAPL", "Apple Inc.", 180.00));
        market.put("GOOGL", new Stock("GOOGL", "Alphabet Inc.", 140.00));
        market.put("AMZN", new Stock("AMZN", "Amazon.com Inc.", 175.00));
        market.put("MSFT", new Stock("MSFT", "Microsoft Corp.", 410.00));
        market.put("TSLA", new Stock("TSLA", "Tesla Inc.", 170.00));
    }

    private static void updateMarketPrices() {
        for (Stock stock : market.values()) {
            double changePercent = (random.nextDouble() * 4.0 - 2.0) / 100.0; // -2% to +2%
            double updatedPrice = Math.max(1.0, stock.getPrice() * (1 + changePercent));
            stock.setPrice(updatedPrice);
        }
    }

    private static void printMenu() {
        System.out.println("--------------------------------------------------");
        System.out.println("1. View Market Prices");
        System.out.println("2. Buy Stock");
        System.out.println("3. Sell Stock");
        System.out.println("4. Portfolio & Performance Report");
        System.out.println("5. Transaction History");
        System.out.println("6. Save & Exit");
        System.out.println("--------------------------------------------------");
    }

    private static void showMarket() {
        System.out.println("==================== MARKET DATA ====================");
        System.out.printf("%-8s | %-20s | %-10s%n", "Symbol", "Company", "Price");
        System.out.println("-----------------------------------------------------");
        for (Stock stock : market.values()) {
            System.out.println(stock);
        }
        System.out.println("=====================================================");
    }

    private static void buyStockFlow(Scanner scanner) {
        showMarket();
        System.out.print("Enter Stock Symbol to BUY: ");
        String symbol = scanner.nextLine().trim().toUpperCase();
        Stock stock = market.get(symbol);

        if (stock == null) {
            System.out.println("❌ Invalid stock symbol.");
            return;
        }

        System.out.print("Enter Quantity: ");
        try {
            int qty = Integer.parseInt(scanner.nextLine().trim());
            if (qty <= 0) {
                System.out.println("❌ Quantity must be greater than 0.");
                return;
            }
            portfolio.buyStock(stock, qty);
        } catch (NumberFormatException e) {
            System.out.println("❌ Please enter a valid integer number.");
        }
    }

    private static void sellStockFlow(Scanner scanner) {
        showPortfolio();
        if (portfolio.getHoldings().isEmpty()) {
            return;
        }

        System.out.print("Enter Stock Symbol to SELL: ");
        String symbol = scanner.nextLine().trim().toUpperCase();
        Stock stock = market.get(symbol);

        if (stock == null) {
            System.out.println("❌ Invalid stock symbol.");
            return;
        }

        System.out.print("Enter Quantity: ");
        try {
            int qty = Integer.parseInt(scanner.nextLine().trim());
            if (qty <= 0) {
                System.out.println("❌ Quantity must be greater than 0.");
                return;
            }
            portfolio.sellStock(stock, qty);
        } catch (NumberFormatException e) {
            System.out.println("❌ Please enter a valid integer number.");
        }
    }

    private static void showPortfolio() {
        System.out.println("================ PORTFOLIO REPORT ================");
        System.out.printf("Cash Available : $%.2f%n", portfolio.getCashBalance());
        System.out.println("--------------------------------------------------");
        
        Map<String, Integer> holdings = portfolio.getHoldings();
        if (holdings.isEmpty()) {
            System.out.println("You currently own no stock shares.");
        } else {
            System.out.printf("%-8s | %-10s | %-12s | %-12s%n", "Symbol", "Shares", "Price", "Value");
            System.out.println("--------------------------------------------------");
            for (Map.Entry<String, Integer> entry : holdings.entrySet()) {
                Stock stock = market.get(entry.getKey());
                double val = stock.getPrice() * entry.getValue();
                System.out.printf("%-8s | %-10d | $%-11.2f | $%.2f%n",
                        entry.getKey(), entry.getValue(), stock.getPrice(), val);
            }
        }

        double totalVal = portfolio.calculateTotalValue(market);
        double pnl = totalVal - 10000.00;
        double pnlPercent = (pnl / 10000.00) * 100;

        System.out.println("--------------------------------------------------");
        System.out.printf("Total Valuation : $%.2f%n", totalVal);
        System.out.printf("Profit / Loss   : $%.2f (%.2f%%)%n", pnl, pnlPercent);
        System.out.println("==================================================");
    }

    private static void showHistory() {
        System.out.println("================ TRANSACTION HISTORY ================");
        List<Transaction> history = portfolio.getHistory();
        if (history.isEmpty()) {
            System.out.println("No trades made yet.");
        } else {
            for (Transaction tx : history) {
                System.out.println(tx);
            }
        }
        System.out.println("=====================================================");
    }
}