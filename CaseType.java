package cybersafe.model;

/** The 14 incident types from the CyberSafe web app, each with advice and a priority weight (0-9). */
public enum CaseType {
    CYBERBULLYING("Cyberbullying", 3, "Don't respond. Save screenshots, block the account and report it to the platform. If classmates are involved, tell your class advisor or Student Affairs."),
    HARASSMENT("Online harassment / abusive messages", 4, "Block the sender, keep every message, and report the profile. Repeated or threatening messages can be reported to NCCIA."),
    BLACKMAIL("Blackmail / sextortion", 9, "Don't pay or send more content. Save the chats, stop contact, and report to NCCIA immediately. Paying usually leads to more demands."),
    FAKE_PROFILE("Fake profile / impersonation", 5, "Collect the profile link and screenshots, ask friends to report it, and use the platform's impersonation report form."),
    STALKING("Cyber stalking", 6, "Document every instance, lock down privacy settings, turn off location sharing, and report repeated tracking or contact."),
    DEEPFAKE("Non-consensual images / deepfakes", 9, "Don't engage. Save links (not the images if possible), use platform takedown tools, and report to NCCIA."),
    THREATS("Hate speech / threats", 8, "Screenshot the content with the date and profile. Threats of violence should go to the police or NCCIA at once."),
    DOXXING("Doxxing / privacy leak", 6, "Request removal from the platform, change exposed passwords and numbers, and inform your family about the leak."),
    HACKING("Account hacking", 5, "Reset passwords, enable 2FA, log out other sessions, and use the platform's account recovery. Report if data or money was taken."),
    FRAUD("Online fraud / scam", 5, "Stop all payments, keep receipts and chats, inform your bank immediately, and report to NCCIA."),
    STAFF_HARASSMENT("Harassment by teacher / supervisor / staff", 8, "Keep every message and note the dates. Go to your university's Harassment Inquiry Committee or focal person. HEC's policy includes protection against reprisal."),
    RAGGING("Ragging / hazing online", 4, "Don't join in or forward humiliating content. Save the group chat, screenshots and names, and report to Student Affairs / Proctor."),
    PAGE_ABUSE("Anonymous confession / meme page abuse", 3, "Screenshot the post and the page name, report it to the platform, and tell Student Affairs."),
    OTHER("Other", 1, "Describe what happened in as much detail as you can and attach any evidence.");

    public final String label; public final int weight; public final String advice;
    CaseType(String l, int w, String a) { label = l; weight = w; advice = a; }
    @Override public String toString() { return label; }
}
