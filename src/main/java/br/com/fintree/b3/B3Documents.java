package br.com.fintree.b3;

public final class B3Documents {

    private B3Documents() {
    }

    public static String cpf(String raw) {
        if (raw == null) return null;
        String digits = raw.replaceAll("\\D", "");
        if (!digits.matches("\\d{11}") || digits.chars().distinct().count() == 1) return null;
        if (!checkDigit(digits, 9) || !checkDigit(digits, 10)) return null;
        return digits;
    }

    public static String mask(String cpf) {
        if (cpf == null || cpf.length() != 11) return "";
        return "***.***." + cpf.substring(6, 9) + "-" + cpf.substring(9);
    }

    private static boolean checkDigit(String digits, int length) {
        int sum = 0;
        for (int index = 0; index < length; index++) {
            sum += (digits.charAt(index) - '0') * (length + 1 - index);
        }
        int expected = (sum * 10) % 11;
        if (expected == 10) expected = 0;
        return expected == digits.charAt(length) - '0';
    }
}
