package cybersafe.service;

import cybersafe.model.CaseType;
import cybersafe.model.Severity;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI layer. Uses the Google Gemini REST API when GEMINI_API_KEY is set; otherwise (or if the
 * request fails) a built-in keyword engine answers, so the app always works offline in the viva.
 */
public class AIService {
    public record Result(CaseType type, Severity severity, String summary, String source) {}

    private static final String MODEL = System.getenv().getOrDefault("GEMINI_MODEL", "gemini-2.0-flash");
    private final String key = System.getenv("GEMINI_API_KEY");
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    public boolean online() { return key != null && !key.isBlank(); }

    // ---------- 1. classify a complaint ----------
    public Result classify(String text) {
        if (online()) {
            StringBuilder types = new StringBuilder();
            for (CaseType t : CaseType.values()) types.append(t.name()).append(", ");
            String prompt = "You triage cyberbullying and harassment complaints at a university. Read the complaint and reply "
                    + "with exactly three lines and nothing else:\nTYPE=<one of: " + types + ">\nSEVERITY=<low|medium|high|urgent>\n"
                    + "SUMMARY=<one neutral sentence>\n\nComplaint: " + text;
            String out = callGemini(prompt);
            if (out != null) {
                Matcher t = Pattern.compile("TYPE\\s*=\\s*([A-Z_]+)").matcher(out);
                Matcher s = Pattern.compile("SEVERITY\\s*=\\s*(\\w+)").matcher(out);
                Matcher m = Pattern.compile("SUMMARY\\s*=\\s*(.+)").matcher(out);
                if (t.find() && s.find()) {
                    try {
                        return new Result(CaseType.valueOf(t.group(1)), Severity.parse(s.group(1)),
                                m.find() ? m.group(1).trim() : "", "Gemini");
                    } catch (IllegalArgumentException ignored) { /* fall through to offline engine */ }
                }
            }
        }
        return offlineClassify(text);
    }

    // ---------- 2. help chat ----------
    public String chat(String msg) {
        if (online()) {
            String out = callGemini("You are CyberSafe, a calm, supportive assistant for university students in Pakistan facing "
                    + "cyberbullying or online harassment. Give practical steps in under 90 words. Mention NCCIA helpline 1799 for "
                    + "serious cases, never give legal guarantees. If the user mentions self-harm, urge them to contact a trusted "
                    + "person or emergency services. Student says: " + msg);
            if (out != null) return out.trim();
        }
        return offlineChat(msg);
    }

    // ---------- Gemini call (no external libraries) ----------
    private String callGemini(String prompt) {
        try {
            String body = "{\"contents\":[{\"parts\":[{\"text\":\"" + jsonEscape(prompt) + "\"}]}]}";
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://generativelanguage.googleapis.com/v1beta/models/"
                            + MODEL + ":generateContent?key=" + key))
                    .timeout(Duration.ofSeconds(20)).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) return null;
            Matcher m = Pattern.compile("\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(res.body());
            return m.find() ? jsonUnescape(m.group(1)) : null;
        } catch (Exception e) { return null; }
    }
    private static String jsonEscape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "").replace("\t", " ");
    }
    private static String jsonUnescape(String s) {
        return s.replace("\\n", "\n").replace("\\\"", "\"").replace("\\\\", "\\");
    }

    // ---------- Offline engine ----------
    private static boolean has(String t, String regex) { return Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(t).find(); }

    Result offlineClassify(String t) {
        CaseType type = CaseType.OTHER;
        if (has(t, "blackmail|sextort|leak.*(photo|pic)|send.*money|pay.*or"))             type = CaseType.BLACKMAIL;
        else if (has(t, "deepfake|edited (photo|image|picture)|ai.?(edited|generated)|morph")) type = CaseType.DEEPFAKE;
        else if (has(t, "teacher|professor|supervisor|lecturer|marks depend|grades? depend")) type = CaseType.STAFF_HARASSMENT;
        else if (has(t, "fake (account|profile|id)|impersonat|pretend"))                   type = CaseType.FAKE_PROFILE;
        else if (has(t, "hack|password|account (was )?(taken|stolen)"))                    type = CaseType.HACKING;
        else if (has(t, "scam|fraud|payment|easypaisa|jazzcash"))                          type = CaseType.FRAUD;
        else if (has(t, "stalk|follow(s|ing)? (me|my)|tracking"))                          type = CaseType.STALKING;
        else if (has(t, "address|phone number|doxx|personal (info|details) (leaked|shared)")) type = CaseType.DOXXING;
        else if (has(t, "threat|kill|hurt|beat|hate"))                                     type = CaseType.THREATS;
        else if (has(t, "ragging|hazing|seniors? (force|make)"))                           type = CaseType.RAGGING;
        else if (has(t, "confession|meme page|anonymous page"))                            type = CaseType.PAGE_ABUSE;
        else if (has(t, "mock|bully|insult|laugh|joke|humiliat|group chat"))               type = CaseType.CYBERBULLYING;
        else if (has(t, "harass|abusive|keeps messaging|unwanted message"))                type = CaseType.HARASSMENT;

        int score = type.weight;
        if (has(t, "daily|every day|again and again|keeps|still"))   score += 1;
        if (has(t, "kill|suicid|unsafe|afraid|scared|know where i live|immediately")) score += 3;
        Severity sv = score >= 9 ? Severity.URGENT : score >= 6 ? Severity.HIGH : score >= 3 ? Severity.MEDIUM : Severity.LOW;
        String first = t.trim().split("[.!?]")[0];
        if (first.length() > 120) first = first.substring(0, 117) + "...";
        return new Result(type, sv, first, "Offline engine");
    }

    String offlineChat(String m) {
        if (has(m, "suicid|self.?harm|kill myself|end my life"))
            return "I'm really sorry you're feeling this way. You matter and you don't have to face it alone. Please reach out to someone you trust right now, or contact local emergency services if you are in danger.";
        if (has(m, "blackmail|sextort|threaten.*(photo|pic)|pay"))
            return "Don't pay and don't send anything more. Save the chats, stop contact, and report to NCCIA (1799) immediately. Submit your case here as urgent.";
        if (has(m, "teacher|professor|supervisor|sir\\b|ma.?am|marks|grades"))
            return "Keep every message and note the dates. You can go to the Harassment Inquiry Committee; HEC's policy protects you against reprisal. Submit a case here and choose 'inform my university'.";
        if (has(m, "ragging|hazing|senior|batch|confession|meme"))
            return "Please don't join in or forward the content. Save the group chat or page, screenshots and names, then tell Student Affairs / Proctor.";
        if (has(m, "fake|impersonat"))
            return "Collect the profile link and screenshots, ask friends to report it, and use the platform's impersonation form. IT / Cyber Cell can help with takedown.";
        if (has(m, "hack|password"))
            return "Reset your password, turn on two-factor authentication, log out of other sessions and use the platform's account recovery.";
        return "I'm sorry this is happening. Save screenshots with dates, block the account, and submit a case here so it can be tracked. If you feel in danger, call NCCIA on 1799.";
    }
}
