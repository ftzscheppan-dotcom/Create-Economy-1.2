package com.example.createeconomy;

import net.minecraft.world.item.Item;

/** Bargeld: Muenze ($1), Geldschein ($100), Geldbarren ($10.000). Wird am Geldautomaten ein- und ausgezahlt. */
public class CurrencyItem extends Item {
    public final long value;

    public CurrencyItem(Properties props, long value) {
        super(props);
        this.value = value;
    }
}
