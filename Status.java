package cybersafe.model;

public enum Status {
    SUBMITTED, UNDER_REVIEW, FORWARDED_TO_NCCIA, RESOLVED, CLOSED;
    @Override public String toString() { return this == FORWARDED_TO_NCCIA ? "forwarded_to_NCCIA" : name().toLowerCase(); }
}
