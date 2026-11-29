package com.lostlink.common.event;

public final class JmsDestinations {

    private JmsDestinations() {}

    // Queue names
    public static final String REPORT_CREATED = "lostlink.report.created";
    public static final String MATCH_FOUND = "lostlink.match.found";
    public static final String ITEM_RETURNED = "lostlink.item.returned";

    // Keys inside the messages
    public static final String KEY_EVENT_TYPE = "eventType";
    public static final String KEY_REPORT_ID = "reportId";
    public static final String KEY_MATCH_ID = "matchId";
}