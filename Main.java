package cybersafe;

import cybersafe.model.*;
import cybersafe.service.*;
import java.util.*;

/** CyberSafe Campus - DSA Edition (console application). */
public class Main {
    static final Scanner in = new Scanner(System.in);
    static final CaseManager cm = new CaseManager();
    static final AIService ai = new AIService();
    static User me;

    static final String[] PLATFORMS = {"Class / society group chat", "University portal / LMS", "University email", "Instagram",
            "Facebook", "WhatsApp", "TikTok", "Snapchat", "X (Twitter)", "YouTube", "Email / SMS", "Gaming platform", "Other"};
    static final String[] ACCUSED = {"Classmate / batchmate", "Senior / junior", "Teacher / supervisor", "Staff / administration",
            "Society / club member", "Not a university member", "Unknown"};
    static final String[][] RISK = {{"They are threatening to share private photos or information", "3"}, {"They are demanding money or more content", "3"},
            {"I fear for my physical safety", "4"}, {"It happens every day or many times a day", "2"}, {"Multiple people or new accounts are involved", "2"},
            {"Content has already been posted publicly", "3"}, {"The person knows where I live, study or work", "3"},
            {"A teacher, supervisor or senior controls my grades, degree or attendance", "3"}, {"Classmates, batch groups or campus pages are sharing it", "2"},
            {"It is affecting my sleep, studies or work", "1"}, {"The affected person is under 18", "2"}};
    static final String[][] OFFICES = {
            {"Harassment Inquiry Committee / Focal Persons", "Handles harassment complaints, including online harassment (HEC policy)."},
            {"Student Affairs / Proctor Office", "Discipline, class and society conflicts, ragging and bullying between students."},
            {"Counselling Centre", "Confidential emotional support if you feel anxious, scared or overwhelmed."},
            {"IT / Cyber Cell", "Hacked portal / LMS / email accounts, fake pages using the university name, technical evidence."},
            {"Class Advisor / Department Head", "Problems with a teacher or supervisor, or when harassment affects grades or attendance."},
            {"Campus Security", "Immediate physical safety, or someone threatening you on campus."}};

    static class Quit extends RuntimeException { private static final long serialVersionUID = 1L; }

    public static void main(String[] args) {
        System.out.println("==============================================");
        System.out.println("   CyberSafe Campus  -  DSA Edition (Java)");
        System.out.println("   AI engine: " + (ai.online() ? "Google Gemini (online)" : "offline keyword engine (set GEMINI_API_KEY for Gemini)"));
        System.out.println("==============================================");
        try {
            while (true) { if (me == null) startMenu(); else if (me.isAdmin()) adminMenu(); else userMenu(); }
        } catch (Quit q) { System.out.println("\nGoodbye. Stay safe!"); }
    }

    // ================= input helpers =================
    static String ask(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) throw new Quit();
        return in.nextLine().trim();
    }
    static boolean yes(String prompt) { return ask(prompt + " (y/n): ").toLowerCase().startsWith("y"); }
    static int pick(String title, Object[] opts) {
        System.out.println(title);
        for (int i = 0; i < opts.length; i++) System.out.printf("  %2d) %s%n", i + 1, opts[i]);
        while (true) {
            try { int n = Integer.parseInt(ask("Choose: ")); if (n >= 1 && n <= opts.length) return n - 1; } catch (NumberFormatException ignored) {}
            System.out.println("  Please enter a number from the list.");
        }
    }
    static void line() { System.out.println("----------------------------------------------"); }
    static void wrap(String s, String indent) {
        StringBuilder row = new StringBuilder(indent);
        for (String w : s.split(" ")) {
            if (row.length() + w.length() > 78) { System.out.println(row); row = new StringBuilder(indent); }
            row.append(w).append(' ');
        }
        System.out.println(row);
    }
    static void caseRow(CaseFile c) {
        System.out.printf("%-8s p=%-3d %-14s %-18s %s%n", c.ref, c.priority(), c.severity.name().toLowerCase(), c.status, c.type);
    }
    static void caseDetail(CaseFile c, boolean admin) {
        line();
        System.out.println("Reference : " + c.ref + "   (" + c.when() + ")");
        System.out.println("Type      : " + c.type + "  |  Platform: " + c.platform);
        System.out.println("Severity  : " + c.severity.label + "  |  Status: " + c.status + "  |  Ongoing: " + (c.ongoing ? "yes" : "no"));
        System.out.println("Accused   : " + c.accusedRole + "  |  Affected: " + c.affected);
        System.out.println("Priority  : " + c.explain());
        if (admin) System.out.println("Reporter  : " + c.ownerName + " <" + c.ownerEmail + ">" + (c.anonymous ? "  (asked to stay anonymous to the accused)" : ""));
        System.out.println("Details   :"); wrap(c.description, "   ");
        if (!c.aiSummary.isEmpty()) System.out.println("AI summary: " + c.aiSummary);
        if (!c.note.isEmpty()) System.out.println("Admin note: " + c.note);
        if (!c.nccia.isEmpty()) System.out.println("NCCIA no. : " + c.nccia);
        showRoute(c.type);
    }
    static void showRoute(CaseType t) {
        List<String> r = cm.referrals.cheapestRoute(t);
        System.out.println("Suggested escalation route (Graph, Dijkstra, effort " + cm.referrals.g.cost(r) + "):");
        System.out.println("   " + String.join("  ->  ", r));
    }

    // ================= start menu =================
    static void startMenu() {
        System.out.println();
        int c = pick("MAIN MENU", new String[]{"Login (user or admin)", "Register", "Emergency helplines", "Exit"});
        switch (c) {
            case 0 -> login();
            case 1 -> register();
            case 2 -> helplines();
            default -> throw new Quit();
        }
    }
    static void login() {
        String e = ask("Email: "), p = ask("Password: ");
        User u = cm.login(e, p);
        if (u == null) { System.out.println("Wrong email or password. (Demo admin: admin@cybersafe.pk / Admin@123, demo user: ayesha@gmail.com / demo123)"); return; }
        me = u;
        System.out.println("Welcome, " + u.name + (u.isAdmin() ? " (Admin)" : "") + ".");
        int n = cm.unread(u.email);
        if (n > 0) System.out.println("You have " + n + " new alert(s). Open 'Alerts' to read them.");
    }
    static void register() {
        String name = ask("Full name: "), phone = ask("Phone (e.g. 0300-1234567): "), uni = ask("University: "), dept = ask("Department / program: ");
        String role = new String[]{"Student", "Faculty", "Staff"}[pick("I am a:", new String[]{"Student", "Faculty", "Staff"})];
        String email = ask("University email: ").toLowerCase();
        String pass = ask("Password (min 6 characters): ");
        if (name.isEmpty() || !email.contains("@") || pass.length() < 6) { System.out.println("Name, a valid email and a 6+ character password are required."); return; }
        String err = cm.register(new User(name, email, phone, uni, dept, role, pass));
        System.out.println(err == null ? "Registered. You can log in now." : err);
    }

    // ================= user menu =================
    static void userMenu() {
        System.out.println();
        int unread = cm.unread(me.email);
        int c = pick("USER MENU - " + me.name + (unread > 0 ? "   [" + unread + " new alert(s)]" : ""),
                new String[]{"Report a new case (AI-assisted)", "My cases", "Withdraw a case", "Alerts", "Quick risk check", "Safety guide",
                        "Campus support offices", "Escalation route finder", "Emergency helplines", "Help chat (AI)", "Logout"});
        switch (c) {
            case 0 -> report();
            case 1 -> myCases();
            case 2 -> { String r = ask("Reference to withdraw: "); String e = cm.withdraw(me, r); System.out.println(e == null ? "Case withdrawn." : e); }
            case 3 -> alerts();
            case 4 -> riskCheck();
            case 5 -> guide();
            case 6 -> campus();
            case 7 -> routeFinder();
            case 8 -> helplines();
            case 9 -> chat();
            default -> me = null;
        }
    }

    static void report() {
        System.out.println("\nREPORT A NEW CASE. Cases are handled confidentially.");
        String desc = ask("What happened? (dates, what was said or done, how often):\n> ");
        if (desc.isEmpty()) { System.out.println("Please describe what happened."); return; }
        AIService.Result r = ai.classify(desc);
        System.out.println("\n[AI - " + r.source() + "] Suggested type: " + r.type() + "  |  severity: " + r.severity().label);
        if (!r.summary().isEmpty()) System.out.println("[AI] Summary: " + r.summary());
        CaseType type = r.type(); Severity sv = r.severity();
        if (!yes("Accept the AI suggestion?")) {
            type = CaseType.values()[pick("Type of incident:", CaseType.values())];
            sv = Severity.values()[pick("Severity:", Severity.values())];
        }
        System.out.println("Advice: " + type.advice);
        String platform = PLATFORMS[pick("Platform:", PLATFORMS)];
        boolean ongoing = yes("Is the harassment still ongoing?");
        String affected = new String[]{"Myself", "A classmate / friend", "Someone else"}[pick("Who is affected?", new String[]{"Myself", "A classmate / friend", "Someone else"})];
        String accused = ACCUSED[pick("The accused is a...", ACCUSED)];
        String evidence = ask("Evidence links (Drive / screenshot URLs, optional): ");
        boolean uni = yes("Also inform my university (Harassment Inquiry Committee / Student Affairs)?");
        boolean anon = yes("Hide my name from the accused in any follow-up?");
        CaseFile c = cm.submit(me, type, platform, sv, desc, ongoing, affected, accused, evidence, uni, anon, r.summary());
        System.out.println("\nSubmitted. Your reference: " + c.ref);
        System.out.println("Priority score: " + c.explain());
        showRoute(type);
    }

    static void myCases() {
        List<CaseFile> l = cm.casesOf(me.email);
        if (l.isEmpty()) { System.out.println("No cases yet."); return; }
        System.out.println("\nRef      prio  severity       status             type");
        l.forEach(Main::caseRow);
        String r = ask("\nEnter a reference to open it (or press Enter): ");
        if (!r.isEmpty()) {
            CaseFile c = cm.find(r);
            if (c == null || !c.ownerEmail.equals(me.email)) System.out.println("Not found."); else caseDetail(c, false);
        }
    }

    static void alerts() {
        List<String> l = cm.readAlerts(me.email);
        System.out.println(l.isEmpty() ? "No new alerts." : "ALERTS (oldest first, inbox keeps the latest 8):");
        l.forEach(a -> System.out.println("  * " + a));
    }

    static void riskCheck() {
        System.out.println("\nTick everything that applies. This is a general idea only, not a proper review.");
        int s = 0;
        for (String[] q : RISK) if (yes(q[0] + "?")) s += Integer.parseInt(q[1]);
        String lvl, adv;
        if (s >= 9) { lvl = "CRITICAL"; adv = "Contact NCCIA (1799) or the police now, and campus security if you feel unsafe on campus. Keep all evidence and tell a trusted person. Submit your case as urgent."; }
        else if (s >= 5) { lvl = "HIGH"; adv = "Report to the platform and to NCCIA soon, and consider informing the Harassment Inquiry Committee or Student Affairs."; }
        else if (s >= 2) { lvl = "MODERATE"; adv = "Block, save evidence and report to the platform. Submit a case here so it can be tracked."; }
        else { lvl = "LOW"; adv = "Keep evidence, block the account and watch for changes. Reach out if it escalates."; }
        System.out.println("\nRisk level: " + lvl + " (score " + s + ")"); wrap(adv, "  ");
    }

    static void guide() {
        System.out.println("\nSAFETY GUIDE - what to do");
        String[] steps = {"Don't reply or retaliate.", "Save evidence (screenshots with username, date and time; do not delete the originals).",
                "Block and report the account on the platform.", "Secure your accounts: new passwords, two-factor authentication, private profile.",
                "Tell someone you trust: a friend, family member, class advisor or counsellor.", "Submit a case here so it can be reviewed and tracked.",
                "Report to your university (Harassment Inquiry Committee or Student Affairs).", "File an official complaint with NCCIA (1799)."};
        for (int i = 0; i < steps.length; i++) System.out.println("  " + (i + 1) + ". " + steps[i]);
        if (yes("\nShow quick advice for every case type?")) for (CaseType t : CaseType.values()) { System.out.println("\n* " + t); wrap(t.advice, "    "); }
        System.out.println("\nGeneral guidance only, not legal advice. PECA 2016 covers cyber stalking, offences against dignity and misuse of identity.");
    }

    static void campus() {
        System.out.println("\nCAMPUS SUPPORT - who to contact (details differ per university; see your university website)");
        for (String[] o : OFFICES) { System.out.println("\n* " + o[0]); wrap(o[1], "    "); }
    }

    static void routeFinder() {
        List<String> nodes = new ArrayList<>(cm.referrals.g.nodes());
        nodes.remove(ReferralGraph.YOU);
        String dst = nodes.get(pick("Where do you want to take your complaint?", nodes.toArray()));
        List<String> fewest = cm.referrals.shortestRoute(dst), cheapest = cm.referrals.g.dijkstraPath(ReferralGraph.YOU, dst);
        System.out.println("\nFewest steps (BFS)      : " + String.join(" -> ", fewest));
        System.out.println("Lowest effort (Dijkstra): " + String.join(" -> ", cheapest) + "   [effort " + cm.referrals.g.cost(cheapest) + "]");
    }

    static void helplines() {
        System.out.println("\nEMERGENCY HELPLINES (confirm numbers on official websites, they can change)");
        System.out.println("  1799        NCCIA cybercrime helpline (24/7)");
        System.out.println("  15          Police helpline, linked with NCCIA for cyber complaints");
        System.out.println("  0800-39393  Digital Rights Foundation cyber harassment helpline");
        System.out.println("  1098        Madadgar child helpline");
        System.out.println("  1122        Emergency rescue (where available)");
        System.out.println("Feeling unsafe or overwhelmed? Talk to a trusted person today. If you are in immediate danger, call local emergency services.");
    }

    static void chat() {
        System.out.println("\nHELP CHAT (" + (ai.online() ? "Gemini" : "offline engine") + "). Type 'back' to leave.");
        while (true) {
            String m = ask("You: ");
            if (m.equalsIgnoreCase("back") || m.isEmpty()) return;
            System.out.print("CyberSafe: "); wrap(ai.chat(m), "");
        }
    }

    // ================= admin menu =================
    static void adminMenu() {
        System.out.println();
        int unread = cm.unread(me.email);
        int c = pick("ADMIN PANEL" + (unread > 0 ? "   [" + unread + " new alert(s)]" : ""),
                new String[]{"Dashboard", "View priority queue", "Process NEXT case (highest priority)", "Open case by reference (BST search)",
                        "Keyword search", "Update a case", "Undo last change (stack)", "Audit log", "Alerts", "Escalation route finder", "Logout"});
        switch (c) {
            case 0 -> dashboard();
            case 1 -> queue();
            case 2 -> next();
            case 3 -> { CaseFile f = cm.find(ask("Reference: ")); if (f == null) System.out.println("Not found."); else caseDetail(f, true); }
            case 4 -> { List<CaseFile> l = cm.search(ask("Keyword: ")); System.out.println(l.size() + " match(es)."); l.forEach(Main::caseRow); }
            case 5 -> update();
            case 6 -> { String t = cm.undoLast(me); System.out.println(t == null ? "Nothing to undo." : "Undone: " + t); }
            case 7 -> { List<String> a = cm.auditLog(); System.out.println(a.isEmpty() ? "No changes yet." : "AUDIT LOG (newest first)"); a.forEach(x -> System.out.println("  " + x)); }
            case 8 -> alerts();
            case 9 -> routeFinder();
            default -> me = null;
        }
    }

    static void dashboard() {
        System.out.println("\nDASHBOARD");
        System.out.println("Total cases: " + cm.totalCases() + "   |   waiting in queue: " + cm.queueView().size()
                + "   |   BST height: " + cm.treeHeight() + "   |   undo steps available: " + cm.undoDepth());
        System.out.println("\nBy status:"); cm.statusCounts().forEach((k, v) -> System.out.printf("  %-20s %s %d%n", k, "#".repeat(v), v));
        System.out.println("\nBy type:");   cm.typeCounts().forEach((k, v) -> System.out.printf("  %-45s %s %d%n", k, "#".repeat(v), v));
    }

    static void queue() {
        List<CaseFile> q = cm.queueView();
        if (q.isEmpty()) { System.out.println("The queue is empty."); return; }
        System.out.println("\nPRIORITY QUEUE (most urgent first)\nRef      prio  severity       status             type");
        q.forEach(Main::caseRow);
    }

    static void next() {
        CaseFile c = cm.processNext(me);
        if (c == null) { System.out.println("No cases are waiting."); return; }
        System.out.println("Highest-priority case taken from the queue and set to under_review:");
        caseDetail(c, true);
    }

    static void update() {
        CaseFile c = cm.find(ask("Case reference: "));
        if (c == null) { System.out.println("Not found."); return; }
        System.out.println("Current status: " + c.status);
        Status st = Status.values()[pick("New status:", Status.values())];
        String note = ask("Admin note (Enter to keep '" + c.note + "'): ");
        String nccia = st == Status.FORWARDED_TO_NCCIA ? ask("NCCIA complaint number (optional): ") : c.nccia;
        String err = cm.updateCase(me, c.ref, st, note.isEmpty() ? c.note : note, nccia);
        System.out.println(err == null ? "Case updated. The reporter has been alerted." : err);
    }
}
