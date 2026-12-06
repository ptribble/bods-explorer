/*
 * SPDX-License-Identifier: CDDL-1.0
 *
 * This file and its contents are supplied under the terms of the
 * Common Development and Distribution License ("CDDL"), version 1.0.
 * You may only use this file in accordance with the terms of version
 * 1.0 of the CDDL.
 *
 * A full copy of the text of the CDDL should have accompanied this
 * source. A copy of the CDDL is also available via the Internet at
 * http://www.illumos.org/license/CDDL.
 *
 * Copyright 2026 Peter C. Tribble
 */

package uk.co.petertribble.gtfs.timetable;

/**
 * Represents a timetable calendar exception.
 */
public final class GtfsCalendarDate {

    private final String service_id;
    private final String date;
    private final String type;

    public GtfsCalendarDate(final String id,
			    final String cdate,
			    final String ctype) {
	service_id = stripquotes(id);
	date = stripquotes(cdate);
	type = stripquotes(ctype);
    }

    public String getID() {
	return service_id;
    }

    public String getDate() {
	return date;
    }

    public String getType() {
	return type;
    }

    public String getTypeString() {
	String sr = null;
	if ("1".equals(type)) {
	    sr = "added";
	} else if ("2".equals(type)) {
	    sr = "removed";
	} else {
	    sr = "unknown";
	}
	return sr;
    }

    @Override
    public String toString() {
	return service_id + " " + getTypeString()
	    + " on " + date + "\n";
    }

    /*
     * Helper to strip quotes from the incoming strings.
     */
    private String stripquotes(final String instring) {
	return instring.replace("\"", "");
    }
}
