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
import java.util.List;
import java.util.SortedMap;

/**
 * Analyse speeds of trips.
 */
public final class TripSpeed {

    private ReadCalendar calendarReader;
    private ReadRoutes routeReader;
    private ReadShapes shapeReader;
    private ReadStopTimes stopTimeReader;
    private ReadTrips tripReader;

    public TripSpeed(final String fname) {
	this(new File(fname));
    }

    public TripSpeed(final File f) {
	calendarReader = new ReadCalendar(f);
	routeReader = new ReadRoutes(f);
	shapeReader = new ReadShapes(f);
	stopTimeReader = new ReadStopTimes(f);
	tripReader = new ReadTrips(f);
    }

    /*
     * Prints out the speeds of all trips on the given date.
     */
    private void printSpeeds(final String ndate) {
	for (final GtfsTrip t : tripReader.getTripsOn(ndate, calendarReader)) {
	    printSpeed(t);
	}
    }

    /*
     * Prints out the speeds of the trips run by the given operator
     * on the given date.
     */
    private void printOperSpeeds(final String opname, final String ndate) {
	for (final GtfsRoute r : routeReader.getOperatorRoutes(opname)) {
	    printRouteSpeeds(r.getID(), ndate);
	}
    }

    /*
     * Prints out the speeds of the trips along the given route that operates
     * on the give ndate.
     */
    private void printRouteSpeeds(final String route, final String ndate) {
	final List<GtfsTrip> tlist = tripReader.getTripsForRoute(route);
	tlist.retainAll(tripReader.getTripsOn(ndate, calendarReader));
	for (final GtfsTrip t : tlist) {
	    printSpeed(t);
	}
    }

    /*
     * Prints out the speeds of a given trip.
     */
    private void printSpeed(final GtfsTrip t) {
	// get shape and distance
	// if this trip has no shape, ignore it
	final GtfsShape shape = shapeReader.getShape(t.getShape());
	if (shape != null) {
	    final SortedMap<Integer, GtfsStopTime> stmap
		= stopTimeReader.getStopTimesForTrip(t.getTripID());
	    // get start and stop times
	    final GtfsStopTime st1 = stmap.get(stmap.firstKey());
	    final GtfsStopTime st2 = stmap.get(stmap.lastKey());
	    final int triptime = st2.getArrivalSecs() - st1.getDepartureSecs();
	    final double dist = shape.getLength();
	    final double stopdist = dist / (stmap.size() - 1);
	    final double speed = dist / triptime;
	    /*
	     * Output format is 6 columns: id, distance, time,
	     * number of stops, speed, distance per stop
	     */
	    System.out.println(t.getTripID()
			       + " " + dist
			       + " " + triptime
			       + " " + stmap.size()
			       + " " + speed
			       + " " + stopdist);
	}
    }

    private static void usage() {
	System.err.println("Usage: TripSpeed [-o opname|-r route] -t date -d dir");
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
	final TripSpeed reader = new TripSpeed(fname);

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
	    reader.printRouteSpeeds(route, ndate);
	} else if (opname != null) {
	    reader.printOperSpeeds(opname, ndate);
	} else {
	    reader.printSpeeds(ndate);
	}
    }
}
