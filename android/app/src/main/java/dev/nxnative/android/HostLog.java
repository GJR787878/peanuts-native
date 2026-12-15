package dev.nxnative.android;

/** PEANUTS: a line in the host's log for classes outside this package (the display request, dev.peanuts.display). */
public final class HostLog {
    private HostLog() {}

    public static void tell(String line) { Native.note(line); }
}
