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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;

import uk.co.petertribble.gtfs.util.SimplePoint;

/**
 * Analyse stop separation of trips.
 */
public final class StopSeparation {

    /*
     * The bin size in metres.
     */
    private static final double BINSIZE = 20.0;

    /*
     * The number of bins used when collecting the data.
     */
    private static final int NBINS = 100;

    private ReadCalendar calendarReader;
    private ReadRoutes routeReader;
    private ReadStops stopReader;
    private ReadStopTimes stopTimeReader;
    private ReadTrips tripReader;

    /*
     * An array to accululate counts.
     */
    private int[] counter = new int[NBINS];

    private Map<String, SimplePoint> stopMap = new HashMap<>();

    public StopSeparation(final String fname) {
	this(new File(fname));
    }

    public StopSeparation(final File f) {
	calendarReader = new ReadCalendar(f);
	routeReader = new ReadRoutes(f);
	stopReader = new ReadStops(f);
	stopTimeReader = new ReadStopTimes(f);
	tripReader = new ReadTrips(f);

	initStops();
    }

    /*
     * Go through the stops, saving the location of each.
     */
    private void initStops() {
	for (final GtfsStop s : stopReader.allStops()) {
	    stopMap.put(s.getID(), s.getPoint());
	}
    }

    /*
     * Get the separation of two stops.
     */
    private double stopDist(final String stop1, final String stop2) {
	return stopMap.get(stop1).distanceFrom(stopMap.get(stop2));
    }

    /*
     * Prints out the inter-stop separation of all trips.
     *
     * Output is distance in column 1, frequency in column 2.
     */
    private void printSeparation(final String ndate) {
	for (final GtfsTrip t : tripReader.getTripsOn(ndate, calendarReader)) {
	    countSeparations(t);
	}
	for (int i = 0; i < NBINS; i++) {
	    System.out.println((int) (i * BINSIZE) + " " + counter[i]);
	}
    }

    /*
     * Prints out the inter-stop separation of trips along the given route.
     *
     * Output is distance in column 1, frequency in column 2.
     */
    private void printRouteSeparation(final String route, final String ndate) {
	final List<GtfsTrip> tlist = tripReader.getTripsForRoute(route);
	tlist.retainAll(tripReader.getTripsOn(ndate, calendarReader));
	for (final GtfsTrip t : tlist) {
	    countSeparations(t);
	}
	for (int i = 0; i < NBINS; i++) {
	    System.out.println((int) (i * BINSIZE) + " " + counter[i]);
	}
    }

    /*
     * Prints out the inter-stop separation of trips along the routes
     * run by a given operator.
     *
     * Output is distance in column 1, frequency in column 2.
     */
    private void printOperSeparation(final String opname, final String ndate) {
	final List<GtfsTrip> goodtrips
	    = tripReader.getTripsOn(ndate, calendarReader);
	for (final GtfsRoute r : routeReader.getOperatorRoutes(opname)) {
	    final List<GtfsTrip> tlist = tripReader.getTripsForRoute(r.getID());
	    tlist.retainAll(goodtrips);
	    for (final GtfsTrip t : tlist) {
		countSeparations(t);
	    }
	}
	for (int i = 0; i < NBINS; i++) {
	    System.out.println((int) (i * BINSIZE) + " " + counter[i]);
	}
    }

    /*
     * Accumulates the inter-stop separations of a given trip.
     */
    private void countSeparations(final GtfsTrip t) {
	final SortedMap<Integer, GtfsStopTime> stmap
	    = stopTimeReader.getStopTimesForTrip(t.getTripID());
	String oldstop = null;
	for (final GtfsStopTime gst : stmap.values()) {
	    final String stop = gst.getStopID();
	    if (oldstop != null) {
		final double dist = stopDist(stop, oldstop);
		final int i = Double.valueOf(dist / BINSIZE).intValue();
		// ignore stops too far apart
		if (i < NBINS) {
		    counter[i]++;
		}
	    }
	    oldstop = stop;
	}
    }

    private static void usage() {
	System.err.println("Usage: StopSeparation [-o opname|-r route] -d dir");
	System.exit(2);
    }

    private static void usage(final String err) {
	System.err.println("ERROR: " + err);
	usage();
    }

    public static void main(final String[] args) throws Exception {
	/*
	 * Two passes over the arguments. In the first pass we just look
	 * for the mandatory directory name.
	 */
	String fname = null;
	int i = 0;
	while (i < args.length) {
	    if ("-help".equals(args[i]) || "--help".equals(args[i])) {
		usage();
	    }
	    if ("-d".equals(args[i])) {
		if (i + 1 < args.length) {
		    final File ftest = new File(args[i + 1]);
		    if (!ftest.exists()) {
			usage("directory doesn't exist");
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
	final StopSeparation reader = new StopSeparation(fname);

	/*
	 * In the second pass we look for what to print. Skip the -d
	 * we handled earlier.
	 *
	 * Mandatory:
	 * -t show for this date
	 *
	 * Lowercase arg selects specific instances.
	 * -o the operator to show
	 * -r the route to show
	 */
	String ndate = null;
	String route = null;
	String opname = null;
	i = 0;
	while (i < args.length) {
	    if ("-o".equals(args[i])) {
		if (i + 1 < args.length) {
		    if (args[i + 1].startsWith("-")) {
			usage("missing operator");
		    }
		    opname = args[i + 1];
		    i++;
		} else {
		    usage("missing operator");
		}
	    } else if ("-r".equals(args[i])) {
		if (i + 1 < args.length) {
		    if (args[i + 1].startsWith("-")) {
			usage("missing route");
		    }
		    route = args[i + 1];
		    i++;
		} else {
		    usage("missing route");
		}
	    } else if ("-t".equals(args[i])) {
		if (i + 1 < args.length) {
		    if (args[i + 1].startsWith("-")) {
			usage("missing date");
		    }
		    ndate = args[i + 1];
		    i++;
		} else {
		    usage("missing date");
		}
	    } else if ("-d".equals(args[i])) {
		i++;
	    }
	    i++;
	}
	if (ndate == null) {
	    usage("-t date is required");
	}
	if (route != null) {
	    reader.printRouteSeparation(route, ndate);
	} else if (opname != null) {
	    reader.printOperSeparation(opname, ndate);
	} else {
	    reader.printSeparation(ndate);
	}
    }
}
