package caminhos.client;

/** When Ars Nouveau's Sky Block was last drawn, shared by the two mixins in caminhos.ars.mixins.json. Render thread only. */
public final class SkyweaveUse {
    private static final long KEEP_NANOS = 2_000_000_000L;
    private static long last;
    private static boolean seen;

    private SkyweaveUse() {
    }

    public static void mark() {
        last = System.nanoTime();
        seen = true;
    }

    public static boolean recent() {
        return seen && System.nanoTime() - last < KEEP_NANOS;
    }
}
