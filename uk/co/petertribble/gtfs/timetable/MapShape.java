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

/**
 * Plots a map of a given shape.
 */
public final class MapShape {

    private ReadShapes shapeReader;
    private ReadTrips tripReader;

    public MapShape(final String fname) {
	this(new File(fname));
    }

    public MapShape(final File f) {
	shapeReader = new ReadShapes(f);
	tripReader = new ReadTrips(f);
    }

    /*
     * Plot the given shape.
     */
    private void plotShape(final String sid) {
	final GtfsShape shape = shapeReader.getShape(sid);
	new ShapeFrame(640, shape);
    }

    /*
     * Plot the given trip.
     */
    private void plotTrip(final String tid) {
	final GtfsTrip trip = tripReader.getTripById(tid);
	if (trip == null) {
	    System.err.println("invalid trip");
	} else {
	    plotShape(trip.getShape());
	}
    }

    private static void usage() {
	System.err.println("Usage: MapShape -i shape -d dir");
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
		    final File ftest = new File(args[i + 1]);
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
	final MapShape mapper = new MapShape(fname);

	/*
	 * Now we look for a shape being specified.
	 *
	 * -i id of the shape to map
	 * -t id of a trip to map
	 */

	i = 0;
	while (i < args.length) {
	    if ("-i".equals(args[i])) {
		if (i + 1 < args.length) {
		    mapper.plotShape(args[i + 1]);
		    i++;
		    havewhat = true;
		} else {
		    usage("missing shape");
		}
	    } else if ("-t".equals(args[i])) {
		if (i + 1 < args.length) {
		    mapper.plotTrip(args[i + 1]);
		    i++;
		    havewhat = true;
		} else {
		    usage("missing trip");
		}
	    } else if ("-d".equals(args[i])) {
		i++;
	    }
	    i++;
	}
	if (!havewhat) {
	    usage("missing shape");
	}
    }
}
