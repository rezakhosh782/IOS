package com.itamas;
public final class ConnectionLeaseTests {
    static void check(boolean condition) { if (!condition) throw new AssertionError(); }
    public static void main(String[] args) {
        ConnectionLease lease = new ConnectionLease();
        check(!lease.connected(0));
        lease.seen("a", 1000); check(lease.connected(16000)); check(!lease.connected(16001));
        lease.seen("a", 20000); lease.seen("b", 25000);
        lease.remove("a"); check(lease.connected(39000)); check(!lease.connected(40001));
        lease.seen("a", 50000); lease.clear(); check(!lease.connected(50000));
        lease.seen("a", 50000); check(!lease.connected(100));
        System.out.println("ConnectionLeaseTests passed: idle, expiry, multiple peers, disconnect, clock reset");
    }
}
