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
 * Read the trips.txt file.
 */
public final class ReadTrips {

    /**
     * The canonical name of the file.
     */
    private static final String TRIPS_FILE = "trips.txt";

    /**
     * This regex will handle a csv file with entries that have embedded
     * commas inside quotes.
     */
    private static final Pattern PCSV
	= Pattern.compile(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");

    private List<GtfsTrip> slist = new ArrayList<>();

    /**
     * A Map of trip_id to the trip.
     */
    private Map<String, GtfsTrip> smap = new HashMap<>();

    /**
     * A Map of routes with the List of trips for each route.
     */
    private Map<String, List<GtfsTrip>> rmap = new HashMap<>();

    public ReadTrips(final String fname) {
	this(new File(fname));
    }

    public ReadTrips(final File f) {
	final File f1 = f.isDirectory() ? new File(f, TRIPS_FILE) : f;
	try {
	    for (final String line : Files.readAllLines(f1.toPath())) {
		final String[] pstr = PCSV.split(line, 9);
		if (!"route_id".equals(pstr[0])) {
		    final GtfsTrip stemp
			= new GtfsTrip(pstr[0], pstr[1], pstr[2], pstr[3],
				       pstr[4], pstr[5], pstr[6], pstr[7],
				       pstr[8]);
		    slist.add(stemp);
		    smap.put(pstr[2], stemp);
		    // now accumulate all the trips for a given route
		    final List<GtfsTrip> ilist = rmap.containsKey(pstr[0])
			? rmap.get(pstr[0])
			: new ArrayList<>();
		    ilist.add(stemp);
		    if (!rmap.containsKey(pstr[0])) {
			rmap.put(pstr[0], ilist);
		    }
		}
	    }
	} catch (IOException ioe) {
	}
    }

    /**
     * Get all the trips.
     *
     * @return a List of all trips
     */
    public List<GtfsTrip> allTrips() {
	return slist;
    }

    /**
     * Get the trips that run on the given date.
     *
     * @param ndate the date of interest
     * @param calendarReader for the source of calendars
     *
     * @return the matching list of trips
     */
    public List<GtfsTrip> getTripsOn(final String ndate,
				     final ReadCalendar calendarReader) {
	/*
	 * First get the list of calendars matching the date. All we
	 * want to know is whether the service_id of the trip matches
	 * the name of the calendar entry, so save into a list and use
	 * presence to check validity.
	 */
	final List<String> calmap = new ArrayList<>();
	for (final GtfsCalendar cal : calendarReader.calendarsForDate(ndate)) {
	    calmap.add(cal.getID());
	}
	/*
	 * Now loop over all trips, if the trip's service_id is in
	 * the above list then it runs on that day.
	 */
	final List<GtfsTrip> dlist = new ArrayList<>();
	for (final GtfsTrip t : slist) {
	    if (calmap.contains(t.getServiceID())) {
		dlist.add(t);
	    }
	}
	return dlist;
    }

    /**
     * This gives a mapping of lists of trips to routes.
     *
     * @return a map of lists of trips keyed by route id
     */
    public Map<String, List<GtfsTrip>> getRouteMap() {
	final Map<String, List<GtfsTrip>> routemap = new HashMap<>();
	for (final GtfsTrip t : slist) {
	    final String rid = t.getRouteID();
	    final List<GtfsTrip> tlist = routemap.containsKey(rid)
		? routemap.get(rid)
		: new ArrayList<>();
	    tlist.add(t);
	    if (!routemap.containsKey(rid)) {
		routemap.put(rid, tlist);
	    }
	}
	return routemap;
    }

    /**
     * Get a given trip.
     *
     * @param id the String id of the desired trip
     *
     * @return the trip matching the given id, or null if there is no
     *     such trip
     */
    public GtfsTrip getTripById(final String id) {
	return smap.get(id);
    }

    /**
     * Get all trips for a given route.
     *
     * @param route the String id of the desired route
     *
     * @return the List of trips on the given route, or null if there is no
     *     such route
     */
    public List<GtfsTrip> getTripsForRoute(final String route) {
	return rmap.get(route);
    }

    /**
     * Get some metadata about the trips file.
     *
     * @return a description of this file
     */
    public String getStats() {
	return "trips has " + slist.size() + " entries in "
	       + rmap.size() + " routes.";
    }

    private void printAll() {
	for (final GtfsTrip s : slist) {
	    printTrip(s);
	}
    }

    private void printRoute(final String route) {
	if (rmap.containsKey(route)) {
	    for (final GtfsTrip s : rmap.get(route)) {
		printTrip(s);
	    }
	} else {
	    System.err.println("Invalid route");
	}
    }

    private void printShort() {
	for (final GtfsTrip s : slist) {
	    System.out.println(s.getServiceID() + " = " + s.getHeadsign());
	}
    }

    private void printTrip(final String name) {
	System.out.println(smap.get(name));
    }

    private void printTrip(final GtfsTrip s) {
	System.out.println(s);
    }

    private static void usage() {
	System.err.println("Usage: ReadTrips [-r route|-s|-t trip] -d dir");
	System.exit(2);
    }

    private static void usage(final String err) {
	System.err.println("ERROR: " + err);
	usage();
    }

    public static void main(final String[] args) throws Exception {
	/*
	 * Two passes over the arguments. In the first pass we just look
	 * for the mandatory file location.
	 */
	String fname = null;
	int i = 0;
	while (i < args.length) {
	    if ("-help".equals(args[i]) || "--help".equals(args[i])) {
		usage();
	    }
	    if ("-d".equals(args[i])) {
		if (i + 1 < args.length) {
		    final File ftest = new File(args[i + 1], TRIPS_FILE);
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
	final ReadTrips reader = new ReadTrips(fname);

	/*
	 * In the second pass we look for what to print. Skip the -d
	 * we handled earlier.
	 *
	 * Lowercase arg selects specific instances.
	 * -r show trips for the given route
	 * -s short list, id + headsign
	 * -t show the trip of the given id.
	 */
	boolean havewhat = false;
	i = 0;
	while (i < args.length) {
	    if ("-t".equals(args[i])) {
		if (i + 1 < args.length) {
		    if (args[i + 1].startsWith("-")) {
			usage("missing trip");
		    }
		    reader.printTrip(args[i + 1]);
		    i++;
		    havewhat = true;
		} else {
		    usage("missing trip");
		}
	    } else if ("-r".equals(args[i])) {
		if (i + 1 < args.length) {
		    if (args[i + 1].startsWith("-")) {
			usage("missing route");
		    }
		    reader.printRoute(args[i + 1]);
		    i++;
		    havewhat = true;
		} else {
		    usage("missing trip");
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
