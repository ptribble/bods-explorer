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
 * Read the agency.txt file.
 */
public final class ReadAgency {

    /**
     * The canonical name of the file.
     */
    private static final String AGENCY_FILE = "agency.txt";

    /**
     * This regex will handle a csv file with entries that have embedded
     * commas inside quotes.
     */
    private static final Pattern PCSV = Pattern.compile(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");

    private List<GtfsAgency> alist = new ArrayList<>();
    private Map<String, GtfsAgency> amap = new HashMap<>();

    public ReadAgency(final String fname) {
	this(new File(fname));
    }

    public ReadAgency(final File f) {
	final File f1 = f.isDirectory() ? new File(f, AGENCY_FILE) : f;
	try {
	    for (final String line : Files.readAllLines(f1.toPath())) {
		final String[] pstr = PCSV.split(line, 7);
		if (!"agency_id".equals(pstr[0])) {
		    final GtfsAgency atemp = new GtfsAgency(pstr[0], pstr[1], pstr[2],
					    pstr[3], pstr[4], pstr[5], pstr[6]);
		    alist.add(atemp);
		    amap.put(pstr[0], atemp);
		}
	    }
	} catch (IOException ioe) {
	}
    }

    /**
     * Get all the agencies.
     *
     * @return a List of all agencies
     */
    public List<GtfsAgency> allAgencies() {
	return alist;
    }

    /**
     * Get a given agency.
     *
     * @param id the String id of the desired agency
     *
     * @return the agency matching the given id, or null if there is no
     *     such agency
     */
    public GtfsAgency getAgencyById(final String id) {
	return amap.get(id);
    }

    /**
     * Get all the agencies whose name matches the requested name.
     *
     * @param sname the name to match
     *
     * @return a List of matching agencies
     */
    public List<GtfsAgency> matchAgenciesByName(final String sname) {
	final String lname = sname.toLowerCase();
	final List<GtfsAgency> tlist = new ArrayList<>();
	for (final GtfsAgency operator : alist) {
	    if (operator.getNAME().toLowerCase().contains(lname)) {
		tlist.add(operator);
	    }
	}
	return tlist;
    }

    /**
     * Get some metadata about the agency file.
     *
     * @return a description of this file
     */
    public String getStats() {
	return "agency has " + alist.size() + " entries.";
    }

    private void printAll() {
	for (final GtfsAgency operator : alist) {
	    printOperator(operator);
	}
    }

    private void printShort() {
	for (final GtfsAgency operator : alist) {
	    System.out.println(operator.getID() + " = " + operator.getNAME());
	}
    }

    private void printMatchingOperators(final String name) {
	for (final GtfsAgency operator : matchAgenciesByName(name)) {
	    printOperator(operator);
	}
    }

    private void printOperator(final String name) {
	System.out.println(amap.get(name));
    }

    private void printOperator(final GtfsAgency operator) {
	System.out.println(operator);
    }

    private static void usage() {
	System.err.println("Usage: ReadAgency [-n name|-o operator_id|-s] -d dir");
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
		    final File ftest = new File(args[i + 1], AGENCY_FILE);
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
	final ReadAgency reader = new ReadAgency(fname);

	/*
	 * In the second pass we look for what to print. Skip the -d
	 * we handled earlier.
	 *
	 * Lowercase arg selects specific instances.
	 * -n operator, by substring match on name
	 * -o operator, by id
	 * -s short list, id + name
	 */
	i = 0;
	while (i < args.length) {
	    if ("-o".equals(args[i])) {
		if (i + 1 < args.length) {
		    if (args[i + 1].startsWith("-")) {
			usage("missing operator");
		    }
		    reader.printOperator(args[i + 1]);
		    i++;
		    havewhat = true;
		} else {
		    usage("missing operator");
		}
	    } else if ("-n".equals(args[i])) {
		if (i + 1 < args.length) {
		    if (args[i + 1].startsWith("-")) {
			usage("missing name");
		    }
		    reader.printMatchingOperators(args[i + 1]);
		    i++;
		    havewhat = true;
		} else {
		    usage("missing name");
		}
	    } else if ("-s".equals(args[i])) {
		reader.printShort();
		havewhat = true;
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
