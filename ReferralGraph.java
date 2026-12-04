package cybersafe.service;

import cybersafe.ds.Graph;
import cybersafe.model.CaseType;
import java.util.List;

/** Graph of the offices a complaint can travel through (edge cost = rough effort / waiting time). */
public class ReferralGraph {
    public static final String YOU = "You (complainant)";
    public static final String PLATFORM = "Platform report / block";
    public static final String ADVISOR = "Class Advisor / Department Head";
    public static final String AFFAIRS = "Student Affairs / Proctor";
    public static final String COUNSEL = "Counselling Centre";
    public static final String IT = "IT / Cyber Cell";
    public static final String COMMITTEE = "Harassment Inquiry Committee";
    public static final String SECURITY = "Campus Security";
    public static final String POLICE = "Police (15)";
    public static final String NCCIA = "NCCIA (1799)";
    public static final String COURT = "Court / legal action";

    public final Graph g = new Graph();

    public ReferralGraph() {
        g.addEdge(YOU, PLATFORM, 1);  g.addEdge(YOU, ADVISOR, 1);  g.addEdge(YOU, AFFAIRS, 2);
        g.addEdge(YOU, COUNSEL, 1);   g.addEdge(YOU, IT, 2);       g.addEdge(YOU, SECURITY, 1);
        g.addEdge(YOU, NCCIA, 3);
        g.addEdge(PLATFORM, IT, 1);   g.addEdge(PLATFORM, NCCIA, 3);
        g.addEdge(ADVISOR, AFFAIRS, 1); g.addEdge(ADVISOR, COMMITTEE, 2);
        g.addEdge(AFFAIRS, COMMITTEE, 1); g.addEdge(AFFAIRS, IT, 1);
        g.addEdge(IT, NCCIA, 2);
        g.addEdge(COMMITTEE, NCCIA, 2); g.addEdge(COMMITTEE, COURT, 6);
        g.addEdge(SECURITY, POLICE, 1); g.addEdge(POLICE, NCCIA, 1);
        g.addEdge(NCCIA, COURT, 5);
    }

    /** Office that normally owns this kind of case. */
    public String targetFor(CaseType t) {
        switch (t) {
            case BLACKMAIL: case DEEPFAKE: case FRAUD: case STALKING: case THREATS: return NCCIA;
            case STAFF_HARASSMENT: case HARASSMENT: return COMMITTEE;
            case HACKING: case FAKE_PROFILE: case DOXXING: return IT;
            case RAGGING: case PAGE_ABUSE: case CYBERBULLYING: return AFFAIRS;
            default: return ADVISOR;
        }
    }
    public List<String> cheapestRoute(CaseType t) { return g.dijkstraPath(YOU, targetFor(t)); }
    public List<String> shortestRoute(String target) { return g.bfsPath(YOU, target); }
}
