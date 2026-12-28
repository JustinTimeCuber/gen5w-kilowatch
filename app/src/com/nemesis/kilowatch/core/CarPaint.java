package com.nemesis.kilowatch.core;

/**
 * The car picture in the owner's colour (Nick, 2026-12-27; the makers' own colours 2026-12-28). The pictures are grey; a mask
 * (tools/car_masks.py) says where the paint is, and there the grey's light and shade go onto the colour. Glass, cabin, wheels and
 * lights stay as they are. The Ioniq 5's and the EV6's lists are the paints of 2022 to 2024, by the names on their price lists. Nobody
 * publishes a screen value for them: these are matched by eye, as the paint looks in even daylight. Any other car gets plain colours.
 */
public final class CarPaint {
    private CarPaint() { }

    private static final int SHINY = 0, MATTE = 1;

    public static final class Paint {
        /** saved in settings and backups: never change one */
        public final String id;
        public final String name;
        /** in daylight, opaque */
        public final int color;
        public final boolean matte;

        Paint(String id, String name, int color, int finish) { this.id = id; this.name = name; this.color = 0xFF000000 | color; matte = finish == MATTE; }
    }

    /** the picture as it comes */
    private static final Paint GRAY = new Paint("gray", "Gray", 0x6D6E70, SHINY);

    private static final Paint[] IONIQ5 = { GRAY,
        new Paint("atlas-white", "Atlas White", 0xECEEEE, SHINY),
        new Paint("cyber-gray", "Cyber Gray", 0x97999B, SHINY),
        new Paint("shooting-star", "Shooting Star", 0x74777A, MATTE),
        new Paint("gravity-gold", "Gravity Gold", 0xAA9F8C, MATTE),
        new Paint("phantom-black", "Phantom Black", 0x171A20, SHINY),
        new Paint("abyss-black", "Abyss Black", 0x0F1012, SHINY),
        new Paint("digital-teal", "Digital Teal", 0x1F5666, SHINY),
        new Paint("lucid-blue", "Lucid Blue", 0x3A5876, SHINY),
        new Paint("mystic-olive", "Mystic Olive", 0x50543F, SHINY) };

    private static final Paint[] EV6 = { GRAY,
        new Paint("snow-white", "Snow White Pearl", 0xEEEEEB, SHINY),
        new Paint("glacier", "Glacier", 0xD6D8D2, SHINY),
        new Paint("steel-gray", "Steel Gray", 0x8E959B, SHINY),
        new Paint("steel-matte", "Steel Matte Gray", 0x80868B, MATTE),   // Moonscape in some countries
        new Paint("interstellar-gray", "Interstellar Gray", 0x44484C, SHINY),
        new Paint("aurora-black", "Aurora Black", 0x121317, SHINY),
        new Paint("gravity-blue", "Gravity Blue", 0x1E3252, SHINY),
        new Paint("yacht-blue", "Yacht Blue", 0x1F6391, SHINY),
        new Paint("runway-red", "Runway Red", 0xA31F28, SHINY) };

    private static final Paint[] OTHER = { GRAY,
        new Paint("white", "White", 0xE8EBED, SHINY),
        new Paint("silver", "Silver", 0xA2AAB0, SHINY),
        new Paint("black", "Black", 0x15181C, SHINY),
        new Paint("navy", "Navy", 0x28446E, SHINY),
        new Paint("blue", "Blue", 0x346AAC, SHINY),
        new Paint("teal", "Teal", 0x245C5C, SHINY),
        new Paint("green", "Green", 0x4A6C55, SHINY),
        new Paint("gold", "Gold", 0xA78D60, SHINY),
        new Paint("red", "Red", 0xB73339, SHINY) };

    /** the choices for a picture (DashView.carFile) */
    public static Paint[] list(String carFile) {
        return carFile.endsWith("ev6.png") ? EV6 : carFile.endsWith("ioniq6.png") ? OTHER : IONIQ5;
    }

    /** which one an id is; anything not in the list is the picture as it comes */
    public static int index(Paint[] list, String id) {
        for (int i = 1; i < list.length; i++) if (list[i].id.equals(id)) return i;
        return 0;
    }

    /** the app's light is dimmer than day: a white car shouldn't glare at night */
    private static final float DAY = 0.85f;

    /**
     * Paints car (ARGB, not premultiplied) in place. mask: the same size, any of its colour channels 0-255.
     * base: how bright the bonnet is in the picture; a pixel that bright gets the colour as it is, in the app's light.
     */
    public static void paint(int[] car, int[] mask, Paint paint, float base) {
        float r = (paint.color >> 16 & 255) * DAY, g = (paint.color >> 8 & 255) * DAY, b = (paint.color & 255) * DAY;
        // a dark colour hides the shape, and a black car would be gone on a dark page, so its lights are lifted; a light one shows every shadow anyway
        float dark = Math.max(0, 1 - (0.299f * r + 0.587f * g + 0.114f * b) / 90f);
        for (int i = 0; i < car.length; i++) {
            int m = mask[i] >> 8 & 255, p = car[i];
            if (m == 0 || p >>> 24 == 0) continue;
            float pr = p >> 16 & 255, pg = p >> 8 & 255, pb = p & 255;
            float k = (0.299f * pr + 0.587f * pg + 0.114f * pb) / base;
            if (paint.matte && k > 0.8f) k = 0.8f + (k - 0.8f) * 0.6f + 0.08f * Math.min(1, (k - 0.8f) / 0.2f);   // no bright spots, the bonnet as it was
            float shade = Math.min(k, 1.18f), shine = 14 * Math.max(0, 2 * dark - 1) * Math.min(1, k) + dark * (26 * Math.max(0, k - 0.72f) + 60 * Math.max(0, k - 1.02f));
            float a = m / 255f;
            car[i] = p & 0xFF000000 | mix(pr, r * shade + shine, a) << 16 | mix(pg, g * shade + shine, a) << 8 | mix(pb, b * shade + shine, a);
        }
    }

    /** how hard a car in this paint is to tell from the page, 0-1: a dark one on a dark page, a light one on a light theme */
    static float need(Paint paint, boolean lightPage) {
        float l = (0.299f * (paint.color >> 16 & 255) + 0.587f * (paint.color >> 8 & 255) + 0.114f * (paint.color & 255)) * DAY;
        return Math.max(0, Math.min(1, lightPage ? (l - 140) / 50 : (62 - l) / 44));
    }

    private static final int REACH = 4;   // how far in from the outline, in the picture's pixels

    /**
     * A thin line of light just inside the car's outline, as far as the paint needs one (dark, on a light theme): fading inwards, so it reads as light
     * on the bodywork (Nick, 2026-12-28; a glow behind the car looked like an effect). In place, after paint.
     */
    public static void edge(int[] car, int w, Paint paint, boolean lightPage) {
        float need = need(paint, lightPage);
        if (need <= 0) return;
        int h = car.length / w, n = 2 * REACH + 1;
        int[] in = new int[car.length], row = new int[car.length];   // how much of what is around is the car: less near its outline. Its soft edge counts in part, or the line comes out dotted; its shadow not
        for (int i = 0; i < car.length; i++) in[i] = Math.max(0, Math.min(64, ((car[i] >>> 24) - 90) / 2));
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int c = 0; for (int d = Math.max(0, x - REACH); d <= Math.min(w - 1, x + REACH); d++) c += in[y * w + d]; row[y * w + x] = c; }
        float lr = lightPage ? 0x3A : 0xA6, lg = lightPage ? 0x46 : 0xB4, lb = lightPage ? 0x50 : 0xBF;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int i = y * w + x, p = car[i];
            if (p >>> 24 == 0) continue;
            int c = 0;
            for (int d = Math.max(0, y - REACH); d <= Math.min(h - 1, y + REACH); d++) c += row[d * w + x];
            if (in[i] == 0) continue;
            float out = Math.min(1, (1 - c / (float) (64 * n * n)) * 2.1f), a = 0.62f * need * in[i] / 64f * (float) Math.pow(out, 1.7);
            if (a <= 0.01f) continue;
            car[i] = p & 0xFF000000 | mix(p >> 16 & 255, lr, a) << 16 | mix(p >> 8 & 255, lg, a) << 8 | mix(p & 255, lb, a);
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
