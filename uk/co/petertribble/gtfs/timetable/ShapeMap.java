/*
 * SPDX-License-Identifier: CDDL-1.0
 *
 * CDDL HEADER START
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
 * CDDL HEADER END
 *
 * Copyright 2026 Peter Tribble
 *
 */

package uk.co.petertribble.gtfs.timetable;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import javax.swing.JPanel;

import uk.co.petertribble.gtfs.util.SimplePoint;

/**
 * The main panel to show a shape map.
 */
public final class ShapeMap extends JPanel {

    private static final long serialVersionUID = 1L;

    /**
     * The size of the map.
     */
    private final int boardSize;

    /**
     * The shape to map.
     */
    private final GtfsShape shape;

    /**
     * The list of stops.
     */
    private final List<SimplePoint> stoplist;

    /**
     * The min x value.
     */
    private double xmin;

    /**
     * The max x value.
     */
    private double xmax;

    /**
     * The min y value.
     */
    private double ymin;

    /**
     * The max y value.
     */
    private double ymax;

    /**
     * Construct a new ShapeMap instance of the given size.
     * The map is assumed to be square
     *
     * @param nboardSize the size of the board
     * @param nshape the shape to draw a map of
     * @param slist the list of stops
     */
    public ShapeMap(final int nboardSize,
		    final GtfsShape nshape,
		    final List<SimplePoint> slist) {
	super();
	boardSize = nboardSize;
	shape = nshape;
	stoplist = slist;

	final Dimension dboard = new Dimension(boardSize, boardSize);
	setSize(dboard);
	setMinimumSize(dboard);
	setPreferredSize(dboard);
	setBackground(Color.BLACK.brighter());

	setranges();
	repaint();
    }

    /*
     * Calculate the range of the data.
     */
    private void setranges() {
	xmin = Double.MAX_VALUE;
	xmax = -Double.MAX_VALUE;
	ymin = Double.MAX_VALUE;
	ymax = -Double.MAX_VALUE;
	for (final SimplePoint point : shape.getPoints().values()) {
	    final double tx = point.getX();
	    final double ty = point.getY();
	    if (tx > xmax) {
		xmax = tx;
	    }
	    if (tx < xmin) {
		xmin = tx;
	    }
	    if (ty > ymax) {
		ymax = ty;
	    }
	    if (ty < ymin) {
		ymin = ty;
	    }
	}
	/*
	 * Then scale those to a square box.
	 */
	final double xrange = xmax - xmin;
	final double yrange = ymax - ymin;
	if (xrange > yrange) {
	    xmax += 0.05 * xrange;
	    xmin -= 0.05 * xrange;
	    final double ycenter = ymin + 0.5 * yrange;
	    ymax = ycenter + 0.55 * xrange;
	    ymin = ycenter - 0.55 * xrange;
	} else {
	    ymax += 0.05 * yrange;
	    ymin -= 0.05 * yrange;
	    final double xcenter = xmin + 0.5 * xrange;
	    xmax = xcenter + 0.55 * yrange;
	    xmin = xcenter - 0.55 * yrange;
	}
    }

    @Override
    public void paint(final Graphics g) {
	final Graphics2D gr2 = (Graphics2D) g;
	final Dimension d = getSize();
	// fill the background
	gr2.setPaint(Color.BLACK.brighter());
	gr2.fill(new Rectangle2D.Double(0.0d, 0.0d, d.width, d.height));
	// get the range of x and y
	final double xrange = xmax - xmin;
	final double yrange = ymax - ymin;
	// loop over the points
	// save the previous point
	SimplePoint ppoint = null;
	final double dw = d.width / xrange;
	final double dh = d.height / yrange;
	gr2.setPaint(Color.GREEN);
	for (final SimplePoint point : shape.getPoints().values()) {
	    if (ppoint != null) {
		/*
		 * x increases to the right
		 * y increases downwards
		 * so plot x-xmin vs ymax -y
		 */
		final double x1 = dw * (ppoint.getX() - xmin);
		final double y1 = dh * (ymax - ppoint.getY());
		final double x2 = dw * (point.getX() - xmin);
		final double y2 = dh * (ymax - point.getY());
		gr2.drawLine((int) x1, (int) y1, (int) x2, (int) y2);
		// System.out.println(x1 + ", " + y1 + "; " + x2 + ", " + y2);
	    }
	    ppoint = point;
	}
	// now the stops
	if (stoplist != null) {
	    gr2.setPaint(Color.BLUE);
	    for (final SimplePoint point : stoplist) {
		/*
		 * x increases to the right
		 * y increases downwards
		 * so plot x-xmin vs ymax -y
		 */
		final double x1 = dw * (point.getX() - xmin);
		final double y1 = dh * (ymax - point.getY());
		gr2.drawRect((int) x1, (int) y1, 1, 1);
	    }
	}
    }
}
