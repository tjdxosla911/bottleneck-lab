package dev.m3.lab.event.application.port.out;

/** Overwrites the stock with a value computed in memory (the BEFORE way: read, modify, write). */
public interface WriteStockPort {
    void overwriteStock(long productId, int stock);
}
