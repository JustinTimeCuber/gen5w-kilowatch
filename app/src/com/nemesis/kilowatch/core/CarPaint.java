package com.nemesis.kilowatch.core;

/**
 * The car picture in the owner's colour (Nick, 2026-12-27, for 0.2.1). The pictures are grey; a mask (tools/car_masks.py) says where
 * the paint is, and there the grey's light and shade go onto the colour. Glass, cabin, wheels and lights stay as they are.
 * Plain names, not a maker's paint names. The colours are as the car looks in the app's dim light, and none is close to the ones that
 * say what the car is doing (cyan charging, amber fast charging or warming).
 */
public final class CarPaint {
    private CarPaint() { }

    /** ids are saved in settings and backups: never change one */
    public static final String[] IDS = { "gray", "white", "silver", "black", "navy", "blue", "teal", "green", "gold", "red" };
    public static final String[] NAMES = { "Gray", "White", "Silver", "Black", "Navy", "Blue", "Teal", "Green", "Gold", "Red" };
    /** the colour on the bonnet; the first is the picture as it comes */
    public static final int[] COLORS = { 0xFF5D5E60, 0xFFC2C7CB, 0xFF8A9196, 0xFF20242A, 0xFF223A5E, 0xFF2C5A92, 0xFF22666A, 0xFF3F5C48, 0xFF8E7852, 0xFF9C2B30 };

    /** which one an id is; anything unknown is the picture as it comes */
    public static int index(String id) {
        for (int i = 1; i < IDS.length; i++) if (IDS[i].equals(id)) return i;
        return 0;
    }

    /**
     * Paints car (ARGB, not premultiplied) in place. mask: the same size, any of its colour channels 0-255.
     * base: how bright the bonnet is in the picture; a pixel that bright gets the colour as it is.
     */
    public static void paint(int[] car, int[] mask, int color, float base) {
        float r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
        // a dark colour hides the shape, so its lights are lifted; a light one shows every shadow anyway
        float dark = Math.max(0, 1 - (0.299f * r + 0.587f * g + 0.114f * b) / 90f);
        for (int i = 0; i < car.length; i++) {
            int m = mask[i] >> 8 & 255, p = car[i];
            if (m == 0 || p >>> 24 == 0) continue;
            float pr = p >> 16 & 255, pg = p >> 8 & 255, pb = p & 255;
            float k = (0.299f * pr + 0.587f * pg + 0.114f * pb) / base;
            float shade = Math.min(k, 1.18f), shine = dark * (26 * Math.max(0, k - 0.72f) + 60 * Math.max(0, k - 1.02f));
            float a = m / 255f;
            car[i] = p & 0xFF000000 | mix(pr, r * shade + shine, a) << 16 | mix(pg, g * shade + shine, a) << 8 | mix(pb, b * shade + shine, a);
        }
    }

    private static int mix(float from, float to, float a) { return Math.max(0, Math.min(255, Math.round(from + (to - from) * a))); }

    /** how bright the bonnet is: the middle of its pixels (the same place in every picture) */
    public static float base(int[] car, int w) {
        int[] n = new int[256];
        int all = 0;
        for (int y = 100; y < 250; y += 2) for (int x = 40; x < 140; x += 2) {
            int p = car[y * w + x];
            n[(int) (0.299f * (p >> 16 & 255) + 0.587f * (p >> 8 & 255) + 0.114f * (p & 255))]++; all++;
        }
        int seen = 0;
        for (int i = 0; i < 256; i++) { seen += n[i]; if (seen * 2 >= all) return Math.max(1, i); }
        return 255;
    }
}
