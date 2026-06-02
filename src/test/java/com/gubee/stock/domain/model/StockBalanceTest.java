package com.gubee.stock.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StockBalanceTest {

    @Test
    void decrement_reducesBalance() {
        var balance = new StockBalance("acc", "SKU", 10);
        int before = balance.decrement(3);
        assertThat(before).isEqualTo(10);
        assertThat(balance.getAvailableQuantity()).isEqualTo(7);
    }

    @Test
    void decrement_floorAtZero_whenInsufficient() {
        var balance = new StockBalance("acc", "SKU", 2);
        balance.decrement(10);
        assertThat(balance.getAvailableQuantity()).isEqualTo(0);
    }

    @Test
    void increment_increasesBalance() {
        var balance = new StockBalance("acc", "SKU", 7);
        int before = balance.increment(3);
        assertThat(before).isEqualTo(7);
        assertThat(balance.getAvailableQuantity()).isEqualTo(10);
    }

    @Test
    void setAbsolute_overwritesBalance() {
        var balance = new StockBalance("acc", "SKU", 50);
        int before = balance.setAbsolute(30);
        assertThat(before).isEqualTo(50);
        assertThat(balance.getAvailableQuantity()).isEqualTo(30);
    }

    @Test
    void isInsufficient_returnsTrueWhenNotEnough() {
        var balance = new StockBalance("acc", "SKU", 5);
        assertThat(balance.isInsufficient(6)).isTrue();
        assertThat(balance.isInsufficient(5)).isFalse();
        assertThat(balance.isInsufficient(4)).isFalse();
    }

    @Test
    void decrement_neverGoesNegative() {
        var balance = new StockBalance("acc", "SKU", 0);
        balance.decrement(100);
        assertThat(balance.getAvailableQuantity()).isGreaterThanOrEqualTo(0);
    }

    @Test
    void setAbsolute_canSetToZero() {
        var balance = new StockBalance("acc", "SKU", 50);
        balance.setAbsolute(0);
        assertThat(balance.getAvailableQuantity()).isEqualTo(0);
    }

    @Test
    void increment_fromZero() {
        var balance = new StockBalance("acc", "SKU", 0);
        balance.increment(5);
        assertThat(balance.getAvailableQuantity()).isEqualTo(5);
    }

    @Test
    void balance_updatesLastUpdatedAt_onChange() throws Exception {
        var balance = new StockBalance("acc", "SKU", 10);
        var before = balance.getLastUpdatedAt();
        Thread.sleep(1);
        balance.decrement(1);
        assertThat(balance.getLastUpdatedAt()).isAfterOrEqualTo(before);
    }

    @Test
    void multiAccount_independentBalances() {
        var b1 = new StockBalance("acc-001", "SKU", 10);
        var b2 = new StockBalance("acc-002", "SKU", 20);
        b1.decrement(5);
        assertThat(b1.getAvailableQuantity()).isEqualTo(5);
        assertThat(b2.getAvailableQuantity()).isEqualTo(20);
    }
}
