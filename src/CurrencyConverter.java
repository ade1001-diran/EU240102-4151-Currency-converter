import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CurrencyConverter {
    private static Map<String, Double> exchangeRates;
    private static final String API_URL = "https://api.exchangerate-api.com/v4/latest/";

    static {
        exchangeRates = new HashMap<>();
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        System.out.println("=== Currency Converter ===\n");
        System.out.println("Fetching real-time exchange rates...\n");

        String baseCurrency = "USD";
        if (!fetchExchangeRates(baseCurrency)) {
            System.out.println("Failed to fetch exchange rates. Check your internet connection.");
            scanner.close();
            return;
        }

        printAvailableCurrencies();

        while (running) {
            System.out.print("\nEnter amount to convert: ");
            if (!scanner.hasNextDouble()) {
                System.out.println("Invalid input. Please enter a number.");
                scanner.nextLine();
                continue;
            }

            double amount = scanner.nextDouble();
            scanner.nextLine();

            if (amount < 0) {
                System.out.println("Please enter a positive amount.");
                continue;
            }

            System.out.print("From currency (e.g., USD): ");
            String fromCurrency = scanner.nextLine().toUpperCase().trim();

            if (!exchangeRates.containsKey(fromCurrency)) {
                System.out.println("Currency not found: " + fromCurrency);
                continue;
            }

            System.out.print("To currency (e.g., EUR): ");
            String toCurrency = scanner.nextLine().toUpperCase().trim();

            if (!exchangeRates.containsKey(toCurrency)) {
                System.out.println("Currency not found: " + toCurrency);
                continue;
            }

            double result = convert(amount, fromCurrency, toCurrency);
            System.out.printf("%.2f %s = %.2f %s\n", amount, fromCurrency, result, toCurrency);

            System.out.print("\nConvert another? (yes/no): ");
            String response = scanner.nextLine().toLowerCase().trim();
            if (response.equals("no") || response.equals("n")) {
                running = false;
            }
        }

        scanner.close();
        System.out.println("Goodbye!");
    }

    private static boolean fetchExchangeRates(String baseCurrency) {
        try {
            URL url = new URL(API_URL + baseCurrency);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);

            int responseCode = connection.getResponseCode();
            if (responseCode != 200) {
                return false;
            }

            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            // Parse JSON manually without external library
            parseExchangeRates(response.toString());

            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static void parseExchangeRates(String jsonResponse) {
        // Find the "rates" section in the JSON
        int ratesIndex = jsonResponse.indexOf("\"rates\"");
        if (ratesIndex == -1) {
            return;
        }

        // Find the opening brace of the rates object
        int openBrace = jsonResponse.indexOf('{', ratesIndex);
        if (openBrace == -1) {
            return;
        }

        // Find the matching closing brace
        int closeBrace = findMatchingBrace(jsonResponse, openBrace);
        if (closeBrace == -1) {
            return;
        }

        // Extract the rates section
        String ratesSection = jsonResponse.substring(openBrace + 1, closeBrace);

        // Pattern to match "CURRENCY":VALUE
        Pattern pattern = Pattern.compile("\"([A-Z]{3})\"\\s*:\\s*([0-9.]+)");
        Matcher matcher = pattern.matcher(ratesSection);

        while (matcher.find()) {
            String currency = matcher.group(1);
            double rate = Double.parseDouble(matcher.group(2));
            exchangeRates.put(currency, rate);
        }
    }

    private static int findMatchingBrace(String json, int openBraceIndex) {
        int count = 1;
        for (int i = openBraceIndex + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '{') {
                count++;
            } else if (c == '}') {
                count--;
                if (count == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static double convert(double amount, String fromCurrency, String toCurrency) {
        double amountInUSD = amount / exchangeRates.get(fromCurrency);
        return amountInUSD * exchangeRates.get(toCurrency);
    }

    private static void printAvailableCurrencies() {
        System.out.println("Available currencies (" + exchangeRates.size() + " total):");
        int count = 0;
        for (String currency : exchangeRates.keySet()) {
            System.out.print(currency + " ");
            count++;
            if (count % 10 == 0) {
                System.out.println();
            }
        }
        System.out.println("\n");
    }
}
