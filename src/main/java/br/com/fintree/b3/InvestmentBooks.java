package br.com.fintree.b3;

import java.util.Map;

public final class InvestmentBooks {

    public static final String LOCAL_EQUITY = "local_equity";
    public static final String LOCAL_REAL_ESTATE = "local_real_estate";
    public static final String GLOBAL_EQUITY = "global_equity";
    public static final String GLOBAL_REAL_ESTATE = "global_real_estate";
    public static final String LISTED_FIXED_INCOME = "listed_fixed_income";
    public static final String ILLIQUID_FUNDS = "illiquid_funds";

    private static final Map<String, String> BOOKS = Map.ofEntries(
            Map.entry("acoes", LOCAL_EQUITY),
            Map.entry("opcoes", LOCAL_EQUITY),
            Map.entry("etf", LOCAL_EQUITY),
            Map.entry("termo", LOCAL_EQUITY),
            Map.entry("fii", LOCAL_REAL_ESTATE),
            Map.entry("bdr", GLOBAL_EQUITY),
            Map.entry("reit", GLOBAL_REAL_ESTATE),
            Map.entry("etf_rf", LISTED_FIXED_INCOME),
            Map.entry("fip", ILLIQUID_FUNDS),
            Map.entry("fip_ie", ILLIQUID_FUNDS),
            Map.entry("fidc", ILLIQUID_FUNDS),
            Map.entry("fiset", ILLIQUID_FUNDS),
            Map.entry("fi_infra", ILLIQUID_FUNDS),
            Map.entry("fiagro", ILLIQUID_FUNDS),
            Map.entry("fia", ILLIQUID_FUNDS),
            Map.entry("fim", ILLIQUID_FUNDS)
    );

    private InvestmentBooks() {
    }

    public static String bookId(String marketId) {
        return BOOKS.getOrDefault(marketId, LOCAL_EQUITY);
    }

    public static String liquidity(String bookId) {
        return ILLIQUID_FUNDS.equals(bookId) ? "illiquid" : "liquid";
    }
}
