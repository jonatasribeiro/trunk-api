package br.com.fintree.domain;

import java.math.BigDecimal;

public class Allocation {
    public AssetClass assetClass;
    public BigDecimal percentage;

    // No-arg constructor required by MongoDB codec
    public Allocation() {}

    public Allocation(AssetClass assetClass, BigDecimal percentage) {
        this.assetClass = assetClass;
        this.percentage = percentage;
    }
}
