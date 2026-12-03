package dev.axiomutilities;

import net.minecraft.nbt.CompoundTag;

/**
 * NBT accessors whose signatures differ between Minecraft versions. Minecraft 1.21.5 removed the
 * primitive {@code CompoundTag.getBoolean/getString/getInt} getters (and added the explicit
 * {@code ...Or} variants with default values plus {@code getCompoundOrEmpty}); Stonecutter picks
 * the right implementation per build. All fallbacks replicate the exact semantics of the modern
 * variants, so preset/config files stay fully compatible across all supported versions.
 */
public final class NbtCompat {
    private NbtCompat() {
    }

    /** Returns the compound at {@code key}, or an empty compound when it is missing/not a compound. */
    public static CompoundTag compoundOrEmpty(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        return tag.getCompoundOrEmpty(key);
        //?} else {
        /*return tag.getCompound(key);
         *///?}
    }

    /** Returns the string at {@code key}, or {@code fallback} when it is missing/not a string. */
    public static String stringOr(CompoundTag tag, String key, String fallback) {
        //? if >=1.21.5 {
        return tag.getStringOr(key, fallback);
        //?} else {
        /*return tag.contains(key) ? tag.getString(key) : fallback;
         *///?}
    }

    /** Returns the boolean at {@code key}, or {@code fallback} when it is missing/not a boolean. */
    public static boolean booleanOr(CompoundTag tag, String key, boolean fallback) {
        //? if >=1.21.5 {
        return tag.getBooleanOr(key, fallback);
        //?} else {
        /*return tag.contains(key) ? tag.getBoolean(key) : fallback;
         *///?}
    }

    /** Returns the int at {@code key}, or {@code fallback} when it is missing/not an int. */
    public static int intOr(CompoundTag tag, String key, int fallback) {
        //? if >=1.21.5 {
        return tag.getIntOr(key, fallback);
        //?} else {
        /*return tag.contains(key) ? tag.getInt(key) : fallback;
         *///?}
    }
}
