package com.example.createeconomy.client;

import java.util.List;

import com.example.createeconomy.StorageEntry;

/** Vom Server gesyncte Werte fuers HUD. */
public class ClientState {
    public static long money = 0;
    public static List<StorageEntry> storage = List.of();
}
