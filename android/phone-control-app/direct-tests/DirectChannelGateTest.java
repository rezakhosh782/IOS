package com.itamas;
public final class DirectChannelGateTest {
 public static void main(String[] args) {
  for (boolean connected : new boolean[]{false,true}) for(boolean starting : new boolean[]{false,true}) {
   if (PrivilegeChannelGate.canStartRoot("ADB",connected,starting)) throw new AssertionError("Direct mode launched root");
   if (PrivilegeChannelGate.canBindShizuku("ADB",connected,starting)) throw new AssertionError("Direct mode bound Shizuku");
  }
  if (PrivilegeChannelGate.accepts(1,2)) throw new AssertionError("Stale startup accepted");
  if (!PrivilegeChannelGate.canBindShizuku("SHIZUKU",false,false)) throw new AssertionError("Optional Shizuku regressed");
  if (!PrivilegeChannelGate.canStartRoot("ROOT",false,false)) throw new AssertionError("Optional root regressed");
  System.out.println("Direct channel isolation: passed");
 }
}
