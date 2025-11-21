package org.example;

import org.json.JSONObject;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set; 
import java.util.stream.Collectors;

/**
 * PolynomialSolver: Solves for the constant term P(0) of a polynomial 
 * using Lagrange Interpolation, based on base-encoded roots read from 
 * 'test_cases.json'.
 */
public class PolynomialSolver {

    // --- Data Model ---
    static class Point {
        final BigInteger x;
        final BigInteger y;
        public Point(BigInteger x, BigInteger y) { this.x = x; this.y = y; }
        public BigInteger getX() { return x; }
        public BigInteger getY() { return y; }
    }

    // --- Core Utility Methods ---

    /** Loads the JSON content from a specified file path. */
    private static String loadJsonFile(String filePath) throws Exception {
        return new String(Files.readAllBytes(Paths.get(filePath)));
    }

    /** Converts a number string from a given base to a BigInteger. */
    private static BigInteger decodeYValue(String valueStr, String baseStr) {
        try {
            int base = Integer.parseInt(baseStr);
            return new BigInteger(valueStr, base);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    String.format("Invalid base or number format: Value '%s', Base '%s'", valueStr, baseStr), e);
        }
    }

    // --- Parsing and Selection ---

    private static List<Point> parseAndSelectRoots(JSONObject json, int k) {
        // Filter keys to only include root points (excluding "keys")
        Set<String> rootKeys = json.keySet().stream()
                .filter(key -> !key.equals("keys"))
                .collect(Collectors.toSet());

        // Numerically sort the keys (x-coordinates) to ensure consistent selection
        List<String> sortedKeys = rootKeys.stream()
                .sorted((key1, key2) -> {
                    try {
                        return new BigInteger(key1).compareTo(new BigInteger(key2));
                    } catch (NumberFormatException e) {
                        return 0;
                    }
                })
                .collect(Collectors.toList());

        List<Point> requiredPoints = new ArrayList<>();

        for (String key : sortedKeys) {
            if (requiredPoints.size() >= k) break; // Stop when k points are collected

            try {
                BigInteger x = new BigInteger(key);
                JSONObject yObject = json.getJSONObject(key);

                String baseStr = yObject.getString("base");
                String valueStr = yObject.getString("value");
                BigInteger y = decodeYValue(valueStr, baseStr);

                requiredPoints.add(new Point(x, y));
            } catch (Exception e) {
                System.err.println("Warning: Skipping malformed point data for key '" + key + "'. Error: " + e.getMessage());
            }
        }

        if (requiredPoints.size() < k) {
            throw new IllegalStateException(String.format("Insufficient valid roots. Found %d, required %d.", requiredPoints.size(), k));
        }

        return requiredPoints;
    }

    // --- Lagrange Interpolation Core Logic ---

    /**
     * Finds the constant term P(0) using the Lagrange Interpolation formula.
     * $$P(0) = \sum_{j=1}^{k} y_j \cdot \prod_{i=1, i \ne j}^{k} \frac{-x_i}{x_j - x_i}$$
     */
    public static BigInteger solveForConstantTerm(List<Point> points) {
        BigInteger constantTerm = BigInteger.ZERO;
        int k = points.size();

        for (int j = 0; j < k; j++) {
            Point pointJ = points.get(j);
            BigInteger xj = pointJ.getX();
            BigInteger yj = pointJ.getY();

            BigInteger numerator = yj;
            BigInteger denominator = BigInteger.ONE;

            for (int i = 0; i < k; i++) {
                if (i != j) {
                    Point pointI = points.get(i);
                    BigInteger xi = pointI.getX();

                    // Numerator factor: (-x_i)
                    numerator = numerator.multiply(xi.negate());

                    // Denominator factor: (x_j - x_i)
                    BigInteger diff = xj.subtract(xi);
                    denominator = denominator.multiply(diff);
                }
            }

            // Division is performed, assuming an exact integer result.
            BigInteger termContribution = numerator.divide(denominator);
            constantTerm = constantTerm.add(termContribution);
        }

        return constantTerm;
    }

    // --- Main Runner ---

    public static void processTest(String testCaseName, JSONObject testCaseJson) {
        try {
            JSONObject keys = testCaseJson.getJSONObject("keys");
            int k = keys.getInt("k");

            System.out.println("--- Processing " + testCaseName + " (k=" + k + ") ---");

            List<Point> points = parseAndSelectRoots(testCaseJson, k);

            System.out.printf("--- Using %d Points for Interpolation ---%n", k);
            for (Point p : points) {
                String yPreview = p.getY().toString();
                // Show a truncated y value for large numbers for cleaner output
                yPreview = yPreview.substring(0, Math.min(25, yPreview.length())) + (yPreview.length() > 25 ? "..." : "");
                System.out.printf("  x=%s, y=%s%n", p.getX(), yPreview);
            }
            System.out.println("----------------------------------------------");

            BigInteger result = solveForConstantTerm(points);
            System.out.println("\nCalculated Constant Term (P(0)): **" + result + "**");
        } catch (Exception e) {
            System.err.println("\nERROR in " + testCaseName + ": " + e.getMessage());
        }
        System.out.println("\n" + "=".repeat(60) + "\n");
    }

    public static void main(String[] args) {
        // The JSON file should be in the root directory of the project
        String jsonFilePath = "test_cases.json";

        try {
            String jsonContent = loadJsonFile(jsonFilePath);
            JSONObject allTestCases = new JSONObject(jsonContent);

            // Process Test Case 1 (Sample)
            JSONObject tc1 = allTestCases.getJSONObject("testCase1");
            processTest("Test Case 1 (Sample)", tc1);

            // Process Test Case 2 (Required)
            JSONObject tc2 = allTestCases.getJSONObject("testCase2");
            processTest("Test Case 2 (Required)", tc2);

        } catch (Exception e) {
            System.err.println("CRITICAL ERROR: Could not load or parse '" + jsonFilePath + "'. Ensure the file is in the project root.");
            e.printStackTrace();
        }
    }
}