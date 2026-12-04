package cybersafe.service;

import cybersafe.ds.*;
import cybersafe.model.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Core engine. Where each data structure is used:
 *   MaxHeap (Priority Queue) -> triage queue: most urgent case is handled first
 *   BST                      -> case register keyed by reference: fast lookup, sorted listing
 *   LinkedStack (x2)         -> undo stack for admin changes + audit log (newest first)
 *   CircularQueue            -> fixed-size alert inbox for every user
 *   Graph (ReferralGraph)    -> escalation routes between offices
 */
public class CaseManager {
    public static final String ADMIN_EMAIL = "admin@cybersafe.pk";

    private record UndoAction(String ref, Status oldStatus, String oldNote, String oldNccia, String text) {}

    private final Map<String, User> users = new HashMap<>();
    private final BST<CaseFile> register = new BST<>();
    private final MaxHeap<CaseFile> triage = new MaxHeap<>((a, b) -> {
        int c = Integer.compare(a.priority(), b.priority());
        return c != 0 ? c : Long.compare(b.seq, a.seq);          // older case wins a tie
    });
    private final LinkedStack<UndoAction> undo = new LinkedStack<>();
    private final LinkedStack<String> audit = new LinkedStack<>();
    private final Map<String, CircularQueue<String>> inbox = new HashMap<>();
    private final Random rnd = new Random();
    private long seq = 0;
    public final ReferralGraph referrals = new ReferralGraph();

    public CaseManager() {
        users.put(ADMIN_EMAIL, new User("Admin", ADMIN_EMAIL, "", "CyberSafe", "Administration", "Admin", "Admin@123"));
        seed();
    }

    // ---------------- users ----------------
    public String register(User u) {
        if (users.containsKey(u.email)) return "That email is already registered.";
        users.put(u.email, u);
        return null;
    }
    public User login(String email, String pass) {
        User u = users.get(email.trim().toLowerCase());
        return (u != null && u.checkPassword(pass)) ? u : null;
    }

    // ---------------- cases ----------------
    public CaseFile submit(User u, CaseType t, String platform, Severity sv, String desc, boolean ongoing,
                           String affected, String accused, String evidence, boolean wantUni, boolean anon, String aiNote) {
        CaseFile c = new CaseFile(newRef(), ++seq, u, t, platform, sv, desc, ongoing, affected, accused, evidence, wantUni, anon);
        c.aiSummary = aiNote == null ? "" : aiNote;
        register.insert(c.ref, c);              // BST insert
        c.inQueue = true; triage.insert(c);     // heap insert
        log(u.name, "Case " + c.ref + " submitted (" + t + ", " + sv + ")");
        notifyUser(ADMIN_EMAIL, "New case " + c.ref + " from " + u.name + " | priority " + c.priority());
        notifyUser(u.email, "Your case " + c.ref + " was received and placed in the priority queue.");
        return c;
    }

    /** Admin takes the highest-priority waiting case (Priority Queue extractMax). */
    public CaseFile processNext(User admin) {
        while (!triage.isEmpty()) {
            CaseFile c = triage.extractMax();
            c.inQueue = false;
            if (c.withdrawn || c.status != Status.SUBMITTED) continue;      // lazy deletion of stale entries
            undo.push(new UndoAction(c.ref, c.status, c.note, c.nccia, "Took " + c.ref + " from the queue"));
            c.status = Status.UNDER_REVIEW;
            log(admin.name, "Took case " + c.ref + " from priority queue -> under_review");
            notifyUser(c.ownerEmail, "Your case " + c.ref + " is now under review.");
            return c;
        }
        return null;
    }
    public CaseFile peekNext() {
        for (CaseFile c : triage.sortedList()) if (!c.withdrawn && c.status == Status.SUBMITTED) return c;
        return null;
    }
    public List<CaseFile> queueView() {
        List<CaseFile> out = new ArrayList<>();
        for (CaseFile c : triage.sortedList()) if (!c.withdrawn && c.status == Status.SUBMITTED) out.add(c);
        return out;
    }

    public CaseFile find(String ref) { return register.find(ref.trim().toUpperCase()); }       // BST search

    public String updateCase(User admin, String ref, Status st, String note, String nccia) {
        CaseFile c = find(ref);
        if (c == null) return "No case with reference " + ref;
        undo.push(new UndoAction(c.ref, c.status, c.note, c.nccia, "Changed " + c.ref + " from " + c.status));
        c.status = st; c.note = note; c.nccia = nccia;
        log(admin.name, "Case " + c.ref + " -> " + st + (note.isEmpty() ? "" : " | note: " + note));
        notifyUser(c.ownerEmail, "Case " + c.ref + " is now '" + st + "'." + (note.isEmpty() ? "" : " Admin note: " + note));
        return null;
    }

    /** Stack pop: reverses the most recent admin action. */
    public String undoLast(User admin) {
        if (undo.isEmpty()) return null;
        UndoAction a = undo.pop();
        CaseFile c = find(a.ref());
        if (c == null) return null;
        c.status = a.oldStatus(); c.note = a.oldNote(); c.nccia = a.oldNccia();
        if (c.status == Status.SUBMITTED && !c.inQueue) { c.inQueue = true; triage.insert(c); }   // back into the queue
        log(admin.name, "UNDO: " + a.text());
        notifyUser(c.ownerEmail, "Case " + c.ref + " status was corrected to '" + c.status + "'.");
        return a.text();
    }
    public int undoDepth() { return undo.size(); }

    public String withdraw(User u, String ref) {
        CaseFile c = find(ref);
        if (c == null || !c.ownerEmail.equals(u.email)) return "You have no case with that reference.";
        if (c.status != Status.SUBMITTED) return "Only cases that are still 'submitted' can be withdrawn.";
        c.withdrawn = true;
        register.delete(c.ref);                 // BST delete
        log(u.name, "Case " + c.ref + " withdrawn by the user");
        return null;
    }

    public List<CaseFile> casesOf(String email) {
        List<CaseFile> out = new ArrayList<>();
        for (CaseFile c : register.inOrder()) if (c.ownerEmail.equals(email)) out.add(c);      // sorted by ref
        return out;
    }
    public List<CaseFile> all() { return register.inOrder(); }

    public List<CaseFile> search(String keyword) {
        String k = keyword.toLowerCase();
        List<CaseFile> out = new ArrayList<>();
        for (CaseFile c : register.inOrder())
            if ((c.ref + " " + c.ownerName + " " + c.ownerEmail + " " + c.type + " " + c.platform + " " + c.description + " " + c.status)
                    .toLowerCase().contains(k)) out.add(c);
        return out;
    }

    public Map<String, Integer> statusCounts() {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (Status s : Status.values()) m.put(s.toString(), 0);
        for (CaseFile c : register.inOrder()) m.merge(c.status.toString(), 1, Integer::sum);
        return m;
    }
    public Map<String, Integer> typeCounts() {
        Map<String, Integer> m = new TreeMap<>();
        for (CaseFile c : register.inOrder()) m.merge(c.type.label, 1, Integer::sum);
        return m;
    }
    public int totalCases() { return register.size(); }
    public int treeHeight() { return register.height(); }

    // ---------------- alerts (circular queue) + audit log (stack) ----------------
    public void notifyUser(String email, String msg) {
        inbox.computeIfAbsent(email, k -> new CircularQueue<>(8))
             .enqueueOverwrite(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) + "  " + msg);
    }
    public List<String> readAlerts(String email) {
        CircularQueue<String> q = inbox.get(email);
        List<String> out = q == null ? new ArrayList<>() : q.toList();
        if (q != null) q.clear();
        return out;
    }
    public int unread(String email) { CircularQueue<String> q = inbox.get(email); return q == null ? 0 : q.size(); }

    private void log(String who, String what) {
        audit.push(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "  " + who + ": " + what);
    }
    public List<String> auditLog() { List<String> l = new ArrayList<>(); for (String s : audit) l.add(s); return l; }

    // ---------------- helpers ----------------
    private String newRef() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789", ref;
        do {
            StringBuilder sb = new StringBuilder("CS-");
            for (int i = 0; i < 4; i++) sb.append(chars.charAt(rnd.nextInt(chars.length())));
            ref = sb.toString();
        } while (register.find(ref) != null);      // random keys keep the BST fairly balanced
        return ref;
    }

    private void seed() {
        String[][] p = {{"Ayesha Khan","ayesha@gmail.com"},{"Sana Malik","sana.malik@gmail.com"},{"Hina Raza","hina.raza@gmail.com"},
                {"Fatima Ali","fatima.ali@gmail.com"},{"Zainab Shah","zainab.shah@gmail.com"},{"Bilal Ahmed","bilal.ahmed@gmail.com"}};
        for (String[] x : p) users.put(x[1], new User(x[0], x[1], "0300-0000000", "Sample University", "BS Computer Science", "Student", "demo123"));
        Object[][] s = {
            {0, CaseType.CYBERBULLYING, "Class / society group chat", Severity.MEDIUM, "A student is mocked in the batch WhatsApp group. Edited photos and insulting jokes are posted daily.", true, "Classmate / batchmate"},
            {1, CaseType.STAFF_HARASSMENT, "WhatsApp", Severity.HIGH, "A supervisor sends late-night personal messages and hints that project marks depend on replying.", true, "Teacher / supervisor"},
            {2, CaseType.BLACKMAIL, "Snapchat", Severity.URGENT, "A student is threatened that private photos will be sent to the whole batch unless money is paid.", true, "Not a university member"},
            {3, CaseType.FAKE_PROFILE, "Instagram", Severity.HIGH, "A fake account uses a student's photos and name and messages her classmates and teachers.", true, "Unknown"},
            {4, CaseType.PAGE_ABUSE, "Instagram", Severity.MEDIUM, "An anonymous university confession page posts rumours and names of students.", true, "Unknown"},
            {5, CaseType.HACKING, "University portal / LMS", Severity.HIGH, "Portal account was accessed from another city and the password was changed.", false, "Unknown"}};
        for (Object[] r : s) {
            User u = users.get(p[(Integer) r[0]][1]);
            CaseFile c = new CaseFile(newRef(), ++seq, u, (CaseType) r[1], (String) r[2], (Severity) r[3], (String) r[4],
                    (Boolean) r[5], "Myself", (String) r[6], "screenshots saved", false, false);
            register.insert(c.ref, c); c.inQueue = true; triage.insert(c);
        }
    }
}
