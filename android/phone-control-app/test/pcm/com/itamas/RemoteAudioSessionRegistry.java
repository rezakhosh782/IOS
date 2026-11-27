package com.itamas;
public final class RemoteAudioSessionRegistry {
    public static volatile boolean active;
    public static void setVoWLAN(boolean value) { active = value; }
}
