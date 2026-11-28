package me.giobyte8.galleries.scanner.context;

import me.giobyte8.galleries.scanner.dto.ScanRequest;

import java.util.Objects;

/** Request and statistics associated with one scoped scan. */
public final class ScanContext {
    private static final ScopedValue<ScanContext> CURRENT =
            ScopedValue.newInstance();

    private final ScanRequest scanReq;
    private final Stats stats;

    public ScanContext(ScanRequest scanReq) {
        this.scanReq = Objects.requireNonNull(scanReq,
                "scanReq must not be null");
        this.stats = new Stats(scanReq);
    }

    public ScanRequest scanReq() { return scanReq; }

    public Stats stats() { return stats; }

    /** Returns the bound context, or fails if there is no active scan. */
    public static ScanContext current() {
        if (!CURRENT.isBound()) {
            throw new IllegalStateException(
                    "No ScanContext bound to current scope");
        }
        return CURRENT.get();
    }

    /** Standalone scanner calls default to the normal scan behavior. */
    public static boolean shouldRefreshMetadata() {
        return CURRENT.isBound() && CURRENT.get().scanReq().refreshMetadata();
    }

    public static void runWith(ScanContext context, Runnable runnable) {
        ScopedValue.where(CURRENT, Objects.requireNonNull(context))
                .run(Objects.requireNonNull(runnable));
    }
}
