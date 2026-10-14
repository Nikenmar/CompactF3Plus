package net.nikenmar.compactf3plus.hud;

/** Number formatting shared by the HUD lines. */
final class Fmt {

    static double round1(double value) {
        return Math.round(value * 10) / 10.0;
    }

    static double round2(double value) {
        return Math.round(value * 100) / 100.0;
    }

    static String twoDigits(long value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    private Fmt() {
    }
}
