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
import uk.co.petertribble.gtfs.util.SimplePoint;

/**
 * Read the shapes.txt file.
 */
public final class ReadShapes {

    /**
     * The canonical name of the file.
     */
    private static final String SHAPES_FILE = "shapes.txt";

    /*
     * The shape_id isn't unique, we accumulate all the entries for each
     * one in its GtfsShape.
     */
    private Map<String, GtfsShape> rmap = new HashMap<>();

    public ReadShapes(final String fname) {
	this(new File(fname));
    }

    public ReadShapes(final File f) {
	final File f1 = f.isDirectory() ? new File(f, SHAPES_FILE) : f;
	try {
	    for (final String line : Files.readAllLines(f1.toPath())) {
		// naive split is faster, no quoted strings here
		final String[] pstr = line.split(",", 5);
		if (!"shape_id".equals(pstr[0])) {
		    // if we've seen the id before, use that, otherwise
		    // it's a new shape
		    final GtfsShape shape = rmap.containsKey(pstr[0])
			? rmap.get(pstr[0])
			: new GtfsShape(pstr[0]);
		    shape.addEntry(pstr[3], pstr[1], pstr[2]);
		    if (!rmap.containsKey(pstr[0])) {
			rmap.put(pstr[0], shape);
		    }
		}
	    }
	} catch (IOException ioe) {
	}
    }

    /**
     * Get all the shapes.
     *
     * @return a List of all shapes
     */
    public List<GtfsShape> allShapes() {
	return new ArrayList<>(rmap.values());
    }

    /**
     * Get the shape for a given id.
     *
     * @param id the String id of the desired shape
     *
     * @return the shape matching the given id, or null if there is no such id
     */
    public GtfsShape getShape(final String id) {
	return rmap.get(id);
    }

    /**
     * Get some metadata about the shapes file.
     *
     * @return a description of this file
     */
    public String getStats() {
	return "shapes has " + rmap.size() + " entries.";
    }

    private void printAll() {
	for (final GtfsShape r : rmap.values()) {
	    printShape(r);
	}
    }

    private void printShape(final String name) {
	System.out.print(rmap.get(name));
    }

    private void printShape(final GtfsShape r) {
	System.out.print(r);
    }

    private void printFullShape(final String name) {
	final GtfsShape shape = rmap.get(name);
	if (shape == null) {
	    usage("invalid shape");
	}
	System.out.print(shape);
	// the start point
	SimplePoint spoint = null;
	// the current point
	SimplePoint ppoint = null;
	double d = 0.0;
	for (final SimplePoint point : shape.getPoints().values()) {
	    System.out.println(point);
	    if (ppoint == null) {
		// first time through, save the start point
		spoint = point;
	    } else {
		final double nd = point.distanceFrom(ppoint);
		d += nd;
		System.out.println("  distance " + nd + "/" + d);
	    }
	    ppoint = point;
	}
	final double sd = ppoint.distanceFrom(spoint);
	System.out.println("    separation " + sd);
	/*
	 * the directness measure is the ratio of the direct distance
	 * between the end points and the distance travelled, should be
	 * between 0 and 1, with higher values being more direct routes
	 */
	System.out.println("    directness " + sd / d);
    }

    private void printDirectness() {
	for (final GtfsShape r : rmap.values()) {
	    printDirectness(r);
	}
    }

    private void printDirectness(final GtfsShape shape) {
	// the start point
	SimplePoint spoint = null;
	// the current point
	SimplePoint ppoint = null;
	double d = 0.0;
	for (final SimplePoint point : shape.getPoints().values()) {
	    if (ppoint == null) {
		// first time through, save the start point
		spoint = point;
	    } else {
		d += point.distanceFrom(ppoint);
	    }
	    ppoint = point;
	}
	final double sd = ppoint.distanceFrom(spoint);
	/*
	 * the directness measure is the ratio of the direct distance
	 * between the end points and the distance travelled, should be
	 * between 0 and 1, with higher values being more direct routes
	 *
	 * Produce a list that can be processed and graphed.
	 * id, length, directness
	 */
	System.out.println(shape.getShapeID() + " " + d + " " + sd / d);
    }

    private static void usage() {
	System.err.println("Usage: ReadShapes [-i|-v id|-V] -d dir");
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
		    final File ftest = new File(args[i + 1], SHAPES_FILE);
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
	final ReadShapes reader = new ReadShapes(fname);

	/*
	 * In the second pass we look for what to print. Skip the -d
	 * we handled earlier.
	 *
	 * Lowercase arg selects specific instances.
	 * -i just the given id
	 * -v just the given id, verbosely
	 * -V all directness measures
	 */
	i = 0;
	while (i < args.length) {
	    if ("-i".equals(args[i])) {
		if (i + 1 < args.length) {
		    if (args[i + 1].startsWith("-")) {
			usage("missing id");
		    }
		    reader.printShape(args[i + 1]);
		    i++;
		    havewhat = true;
		} else {
		    usage("missing id");
		}
	    } else if ("-v".equals(args[i])) {
		if (i + 1 < args.length) {
		    if (args[i + 1].startsWith("-")) {
			usage("missing id");
		    }
		    reader.printFullShape(args[i + 1]);
		    i++;
		    havewhat = true;
		} else {
		    usage("missing id");
		}
	    } else if ("-V".equals(args[i])) {
		reader.printDirectness();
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
