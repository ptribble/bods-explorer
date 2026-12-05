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

import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import uk.co.petertribble.gtfs.util.SimplePoint;

/**
 * Represents a shape.
 *
 * <p>The bods data I have seen doesn't include a shape_dist_traveled,
 * so we ignore that for now. We then represent a shape as a list
 * of points.
 */
public final class GtfsShape {

    private final String shape_id;

    private List<SimplePoint> points = new ArrayList<>();

    private SimplePoint spoint;
    private SimplePoint epoint;
    private double slength;

    /**
     * Create a new GtfsShape.
     *
     * @param sid the id of this shape
     */
    public GtfsShape(final String sid) {
	shape_id = stripquotes(sid);
    }

    /**
     * Add an entry, which has latitude, longitude, and a sequence id.
     *
     * @param seq the sequence of the point within this shape
     * @param lat the latitude of this point
     * @param lon the longitude of this point
     */
    public void addEntry(final String seq, final String lat, final String lon) {
	points.add(new SimplePoint(seq, lat, lon));
    }

    /**
     * Get this shape's id.
     *
     * @return the id of this shape
     */
    public String getShapeID() {
	return shape_id;
    }

    /**
     * Get the points contained in this shape.
     *
     * @return a Map of the points in this shape, sorted according to
     *     their sequence id
     */
    public SortedMap<Integer, SimplePoint> getPoints() {
	final SortedMap<Integer, SimplePoint> pmap = new TreeMap<>();
	for (final SimplePoint point : points) {
	    pmap.put(Integer.parseInt(point.getID()), point);
	}
	return pmap;
    }

    /**
     * Calculate the length of this shape, by adding up the lengths
     * of all the segments it contains.
     *
     * @return the length of this shape in metres
     */
    public double getLength() {
	if (spoint == null) {
	    doCalc();
	}
	return slength;
    }

    /**
     * Calculate the separation of this shape, simply the straight line
     * distance between its two ends.
     *
     * @return the distance between this shape's endpoints in metres
     */
    public double getSeparation() {
	if (spoint == null) {
	    doCalc();
	}
	return epoint.distanceFrom(spoint);
    }

    /**
     * Calculate the directness of this shape, defined as the ratio of the
     * straight line separation of its two ends to the total length.
     *
     * @return the distance between this shape's endpoints in metres
     */
    public double getDirectness() {
	return getSeparation() / getLength();
    }

    /*
     * calculate the length and separation, save the calculation
     * so we only have to do it once.
     */
    private void doCalc() {
	// the current point
	SimplePoint ppoint = null;
	double d = 0.0;
	for (final SimplePoint point : getPoints().values()) {
	    if (ppoint == null) {
		// first time through, save the start point
		spoint = point;
	    } else {
		d += point.distanceFrom(ppoint);
	    }
	    ppoint = point;
	}
	// save the end point
	epoint = ppoint;
	slength = d;
    }

    @Override
    public String toString() {
	return shape_id + "\n";
    }

    /*
     * Helper to strip quotes from the incoming strings.
     */
    private String stripquotes(final String instring) {
	return instring.replace("\"", "");
    }
}
