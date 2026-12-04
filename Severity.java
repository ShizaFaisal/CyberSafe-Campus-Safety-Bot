package cybersafe.model;

public enum Severity {
    LOW("low", 1), MEDIUM("medium", 2), HIGH("high", 3), URGENT("urgent (immediate danger)", 4);
    public final String label; public final int weight;
    Severity(String l, int w) { label = l; weight = w; }
    public static Severity parse(String s) {
        if (s == null) return MEDIUM;
        s = s.trim().toLowerCase();
        for (Severity v : values()) if (s.startsWith(v.name().toLowerCase())) return v;
        return MEDIUM;
    }
}
