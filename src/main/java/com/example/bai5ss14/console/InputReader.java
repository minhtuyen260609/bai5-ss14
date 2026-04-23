package com.example.bai5ss14.console;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Scanner;

public class InputReader {

    private static final BigInteger LONG_MIN = BigInteger.valueOf(Long.MIN_VALUE);
    private static final BigInteger LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE);

    private final Scanner scanner;

    public InputReader(Scanner scanner) {
        this.scanner = scanner;
    }

    public Integer readIntInRange(String prompt, int min, int max) {
        while (true) {
            String raw = readLine(prompt);
            if (raw == null) {
                return null;
            }

            Long value = parseLongValue(raw);
            if (value == null) {
                System.out.println("Gia tri khong hop le. Hay nhap dung kieu so nguyen.");
                continue;
            }

            if (value < min || value > max) {
                System.out.printf("Vui long nhap so trong khoang %d den %d.%n", min, max);
                continue;
            }

            return value.intValue();
        }
    }

    public Long readLong(String prompt, long minValue) {
        while (true) {
            String raw = readLine(prompt);
            if (raw == null) {
                return null;
            }

            Long value = parseLongValue(raw);
            if (value == null) {
                System.out.println("Gia tri khong hop le. Hay nhap dung kieu so.");
                continue;
            }

            if (value < minValue) {
                System.out.printf("Gia tri phai lon hon hoac bang %d.%n", minValue);
                continue;
            }

            return value;
        }
    }

    public Integer readPositiveInt(String prompt) {
        Long value = readLong(prompt, 1);
        return value == null ? null : value.intValue();
    }

    public BigDecimal readPositiveMoney(String prompt) {
        while (true) {
            String raw = readLine(prompt);
            if (raw == null) {
                return null;
            }

            BigDecimal value = parseMoneyValue(raw);
            if (value == null) {
                System.out.println("Gia tri khong hop le. Hay nhap so tien dung dinh dang.");
                continue;
            }

            if (value.signum() <= 0) {
                System.out.println("So tien phai lon hon 0.");
                continue;
            }

            return value;
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine().trim();
    }

    private Long parseLongValue(String raw) {
        if (!isWholeNumber(raw)) {
            return null;
        }

        boolean negative = raw.startsWith("-");
        String digits = negative ? raw.substring(1) : raw;
        BigInteger value = new BigInteger(digits);
        if (negative) {
            value = value.negate();
        }

        if (value.compareTo(LONG_MIN) < 0 || value.compareTo(LONG_MAX) > 0) {
            return null;
        }

        return value.longValue();
    }

    private BigDecimal parseMoneyValue(String raw) {
        if (!isDecimalNumber(raw)) {
            return null;
        }
        return new BigDecimal(raw);
    }

    private boolean isWholeNumber(String raw) {
        if (raw == null || raw.isBlank()) {
            return false;
        }

        int startIndex = raw.charAt(0) == '-' ? 1 : 0;
        if (startIndex == raw.length()) {
            return false;
        }

        for (int i = startIndex; i < raw.length(); i++) {
            if (!Character.isDigit(raw.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private boolean isDecimalNumber(String raw) {
        if (raw == null || raw.isBlank()) {
            return false;
        }

        int startIndex = raw.charAt(0) == '-' ? 1 : 0;
        if (startIndex == raw.length()) {
            return false;
        }

        boolean dotSeen = false;
        int digitsBeforeDot = 0;
        int digitsAfterDot = 0;

        for (int i = startIndex; i < raw.length(); i++) {
            char current = raw.charAt(i);
            if (Character.isDigit(current)) {
                if (dotSeen) {
                    digitsAfterDot++;
                } else {
                    digitsBeforeDot++;
                }
                continue;
            }

            if (current == '.' && !dotSeen) {
                dotSeen = true;
                continue;
            }

            return false;
        }

        if (!dotSeen) {
            return digitsBeforeDot > 0;
        }

        return digitsBeforeDot > 0 && digitsAfterDot > 0;
    }
}
