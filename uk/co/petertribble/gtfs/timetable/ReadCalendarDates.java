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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Read the calendar_dates.txt file.
 */
public final class ReadCalendarDates {

    /**
     * The canonical name of the file.
     */
    private static final String CALENDAR_DATES_FILE = "calendar_dates.txt";

    /**
     * This regex will handle a csv file with entries that have embedded
     * commas inside quotes.
     */
    private static final Pattern PCSV
	= Pattern.compile(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");

    private List<GtfsCalendarDate> rlist = new ArrayList<>();
    /*
     * The service_id isn't unique, so we need to accumulate all the
     * exceptions for each one.
     */
    private Map<String, List<GtfsCalendarDate>> rmap = new HashMap<>();

    public ReadCalendarDates(final String fname) {
	this(new File(fname));
    }

    public ReadCalendarDates(final File f) {
	final File f1 = f.isDirectory() ? new File(f, CALENDAR_DATES_FILE) : f;
	try {
	    for (final String line : Files.readAllLines(f1.toPath())) {
		final String[] pstr = PCSV.split(line, 3);
		if (!"service_id".equals(pstr[0])) {
		    final GtfsCalendarDate rtemp
			= new GtfsCalendarDate(pstr[0], pstr[1], pstr[2]);
		    rlist.add(rtemp);
		    // now accumulate all the entries for a given id
		    final List<GtfsCalendarDate> ilist
			= rmap.containsKey(pstr[0])
			? rmap.get(pstr[0])
			: new ArrayList<>();
		    ilist.add(rtemp);
		    if (!rmap.containsKey(pstr[0])) {
			rmap.put(pstr[0], ilist);
		    }
		}
	    }
	} catch (IOException ioe) {
	}
    }

    /**
     * Get all the calendar dates.
     *
     * @return a List of all calendar dates
     */
    public List<GtfsCalendarDate> allCalendarDates() {
	return rlist;
    }

    /**
     * Get the calendar dates for a given id.
     *
     * @param id the String id of the desired calendar date
     *
     * @return A list of calendar dates matching the given id, or null if
     *     there is no such id
     */
    public List<GtfsCalendarDate> getCalendarDate(final String id) {
	return rmap.get(id);
    }

    /**
     * Get some metadata about the calendar_stats file.
     *
     * @return a description of this file
     */
    public String getStats() {
	return "calendar_dates has " + rlist.size() + " exceptions in "
	    + rmap.size() + " entries.";
    }

    private void printAll() {
	for (final GtfsCalendarDate r : rlist) {
	    printCalendar(r);
	}
    }

    private void printCalendar(final String name) {
	System.out.print(rmap.get(name));
    }

    private void printCalendar(final GtfsCalendarDate r) {
	System.out.print(r);
    }

    private static void usage() {
	System.err.println("Usage: ReadCalendarDates [-i id] -d dir");
	System.exit(2);
    }

    private static void usage(final String err) {
	System.err.println("ERROR: " + err);
	usage();
    }

    public static void main(final String[] args) throws Exception {
	String fname = null;
	boolean havewhat = false;
	/*
	 * Two passes over the arguments. In the first pass we just look
	 * for the mandatory file location.
	 */
	int i = 0;
	while (i < args.length) {
	    if ("-help".equals(args[i]) || "--help".equals(args[i])) {
		usage();
	    }
	    if ("-d".equals(args[i])) {
		if (i + 1 < args.length) {
		    final File ftest = new File(args[i + 1], CALENDAR_DATES_FILE);
		    if (!ftest.exists()) {
			usage("file doesn't exist");
		    }
		    fname = ftest.getPath();
		} else {
		    usage();
		}
	    }
	    i++;
	}
	if (fname == null) {
	    usage("missing filename");
	}
	final ReadCalendarDates reader = new ReadCalendarDates(fname);

	/*
	 * In the second pass we look for what to print. Skip the -d
	 * we handled earlier.
	 *
	 * Lowercase arg selects specific instances.
	 * -i just the given id
	 */
	i = 0;
	while (i < args.length) {
	    if ("-i".equals(args[i])) {
		if (i + 1 < args.length) {
		    if (args[i + 1].startsWith("-")) {
			usage("missing id");
		    }
		    reader.printCalendar(args[i + 1]);
		    i++;
		    havewhat = true;
		} else {
		    usage("missing id");
		}
	    } else if ("-d".equals(args[i])) {
		i++;
	    }
	    i++;
	}
	if (!havewhat) {
	    reader.printAll();
	}
    }
}
