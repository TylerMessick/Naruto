package com.tylermessick.shinobipath.village;

/** Shared by villagers and foes so one renderer picks the skin. */
public interface HasRole {
    Role role();
    int skin();
}
