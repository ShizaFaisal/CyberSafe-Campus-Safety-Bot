package cybersafe.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class CaseFile {
    public final String ref, ownerEmail, ownerName;
    public final CaseType type;
    public final String platform, description, affected, accusedRole, evidence;
    public final boolean ongoing, wantsUniversity, anonymous;
    public final long seq;                  // arrival order, used as FIFO tie-break
    public final LocalDateTime created = LocalDateTime.now();
    public Severity severity;
    public Status status = Status.SUBMITTED;
    public String note = "", nccia = "", aiSummary = "";
    public boolean inQueue, withdrawn;      // bookkeeping for the priority queue

    public CaseFile(String ref, long seq, User owner, CaseType type, String platform, Severity severity,
                    String description, boolean ongoing, String affected, String accusedRole,
                    String evidence, boolean wantsUniversity, boolean anonymous) {
        this.ref = ref; this.seq = seq; this.ownerEmail = owner.email; this.ownerName = owner.name;
        this.type = type; this.platform = platform; this.severity = severity; this.description = description;
        this.ongoing = ongoing; this.affected = affected; this.accusedRole = accusedRole;
        this.evidence = evidence; this.wantsUniversity = wantsUniversity; this.anonymous = anonymous;
    }

    /** Priority score: severity dominates, then case type, ongoing harm and abuse of authority. */
    public int priority() {
        int p = severity.weight * 100 + type.weight * 10;
        if (ongoing) p += 15;
        String r = accusedRole.toLowerCase();
        if (r.contains("teacher") || r.contains("staff")) p += 10;   // power imbalance
        return p;
    }
    public String explain() {
        return String.format("severity %d x100 + type %d x10%s%s = %d", severity.weight, type.weight,
                ongoing ? " + 15 (ongoing)" : "",
                (accusedRole.toLowerCase().contains("teacher") || accusedRole.toLowerCase().contains("staff")) ? " + 10 (authority)" : "",
                priority());
    }
    public String when() { return created.format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")); }
}
