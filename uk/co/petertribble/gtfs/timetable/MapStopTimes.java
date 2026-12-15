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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import uk.co.petertribble.gtfs.util.SimplePoint;
import uk.co.petertribble.gtfs.util.SimpleTimes;

/**
 * Creates a heat map of bus stops weighted by service usage.
 */
public final class MapStopTimes {

    private ReadCalendar calendarReader;
    private ReadStops stopReader;
    private ReadStopTimes stopTimesReader;
    private ReadTrips tripReader;

    public MapStopTimes(final String fname) {
	this(new File(fname));
    }

    public MapStopTimes(final File f) {
	calendarReader = new ReadCalendar(f);
	stopReader = new ReadStops(f);
	stopTimesReader = new ReadStopTimes(f);
	tripReader = new ReadTrips(f);
    }

    /*
     * Get the valid stop times
     */
    private List<GtfsStopTime> getStopTimes(final String ndate) {
	/*
	 * Get the list of valid trips, and pull the list of stoptimes
	 * for that trip into the new list.
	 */
	final List<GtfsStopTime> stlist = new ArrayList<>();
	for (final GtfsTrip t : tripReader.getTripsOn(ndate, calendarReader)) {
	    stlist.addAll(stopTimesReader.getStopTimes(t.getTripID()));
	}
	return stlist;
    }

    /*
     * Get the earliest time the stops are used.
     */
    private Map<String, Integer> firstTime(final String ndate) {
	final Map<String, Integer> counter = new HashMap<>();
	for (final GtfsStopTime st : getStopTimes(ndate)) {
	    final String s = st.getStopID();
	    Integer ii = counter.containsKey(s)
		? counter.get(s)
		: Integer.valueOf(100_000);
	    if (st.getArrivalSecs() < ii) {
		ii = st.getArrivalSecs();
	    }
	    counter.put(s, ii);
	}
	return counter;
    }

    /*
     * Get the latest time the stops are used.
     */
    private Map<String, Integer> lastTime(final String ndate) {
	final Map<String, Integer> counter = new HashMap<>();
	for (final GtfsStopTime st : getStopTimes(ndate)) {
	    final String s = st.getStopID();
	    Integer ii = counter.containsKey(s)
		? counter.get(s)
		: Integer.valueOf(0);
	    if (st.getArrivalSecs() > ii) {
		ii = st.getArrivalSecs();
	    }
	    counter.put(s, ii);
	}
	return counter;
    }

    /*
     * Accumulate the number of times a stop is used.
     */
    private Map<String, Integer> accumulate(final String ndate) {
	final Map<String, Integer> counter = new HashMap<>();
	for (final GtfsStopTime st : getStopTimes(ndate)) {
	    final String s = st.getStopID();
	    Integer ii = counter.containsKey(s)
		? counter.get(s)
		: Integer.valueOf(0);
	    ii++;
	    counter.put(s, ii);
	}
	return counter;
    }

    /*
     * Accumulate the number of times a stop is used between the given times.
     */
    private Map<String, Integer> accumulate(final String ndate,
					    final String ltime,
					    final String htime) {
	final int lsecs = SimpleTimes.toSeconds(ltime);
	final int hsecs = SimpleTimes.toSeconds(htime);
	final Map<String, Integer> counter = new HashMap<>();
	for (final GtfsStopTime st : getStopTimes(ndate)) {
	    // arrival or departure time?
	    if (st.departsBetween(lsecs, hsecs)) {
		final String s = st.getStopID();
		Integer ii = counter.containsKey(s)
		    ? counter.get(s)
		    : Integer.valueOf(0);
		ii++;
		counter.put(s, ii);
	    }
	}
	return counter;
    }

    private void printAll() {
	for (final GtfsStop s : stopReader.allStops()) {
	    printStop(s);
	}
    }

    /*
     * Print out all the bus stops inside the given box.
     * Includes the number of times it's stopped at.
     */
    private void printBox(final String ndate,
			  final String sy1,
			  final String sy2,
			  final String sx1,
			  final String sx2,
			  final String stime,
			  final String etime) {
	/*
	 * We need the actual positions of the 4 edges, we can get this
	 * by looking at two opposite corners.
	 */
	final SimplePoint sp1 = new SimplePoint("dummy1", sy1, sx1);
	final SimplePoint sp2 = new SimplePoint("dummy2", sy2, sx2);
	final double dy1 = sp1.getY();
	final double dy2 = sp2.getY();
	final double dx1 = sp1.getX();
	final double dx2 = sp2.getX();
	final Map<String, Integer> scount = (stime == null && etime == null)
	    ? accumulate(ndate)
	    : accumulate(ndate, stime, etime);
	for (final GtfsStop s : stopReader.allStops()) {
	    final SimplePoint sp = s.getPoint();
	    if (sp.getY() > dy1 && sp.getY() < dy2
		    && sp.getX() > dx1 && sp.getX() < dx2) {
		if (scount.containsKey(s.getID())) {
		    System.out.println(sp + " @ " + scount.get(s.getID()));
		}
	    }
	}
    }

    /*
     * Print out all the bus stops inside the given box.
     * Includes the first and last service time.
     * Output is
     * ID count @ start - end = duration
     */
    private void printHoursBox(final String ndate,
			       final String sy1,
			       final String sy2,
			       final String sx1,
			       final String sx2) {
	/*
	 * We need the actual positions of the 4 edges, we can get this
	 * by looking at two opposite corners.
	 */
	final SimplePoint sp1 = new SimplePoint("dummy1", sy1, sx1);
	final SimplePoint sp2 = new SimplePoint("dummy2", sy2, sx2);
	final double dy1 = sp1.getY();
	final double dy2 = sp2.getY();
	final double dx1 = sp1.getX();
	final double dx2 = sp2.getX();
	final Map<String, Integer> tfirst = firstTime(ndate);
	final Map<String, Integer> tlast = lastTime(ndate);
	final Map<String, Integer> scount = accumulate(ndate);
	for (final GtfsStop s : stopReader.allStops()) {
	    final SimplePoint sp = s.getPoint();
	    if (sp.getY() > dy1 && sp.getY() < dy2
		    && sp.getX() > dx1 && sp.getX() < dx2) {
		if (tfirst.containsKey(s.getID())) {
		    final int is = tfirst.get(s.getID());
		    final int il = tlast.get(s.getID());
		    final int id = il - is;
		    System.out.println(s.getID()
				       + " "
				       + scount.get(s.getID())
				       + " @ "
				       + is
				       + " - "
				       + il
				       + " = "
				       + id);
		}
	    }
	}
    }

    /*
     * Plot the density of bus stops inside the given box as a heat map.
     */
    private void plotBox(final String ndate,
			 final String sy1,
			 final String sy2,
			 final String sx1,
			 final String sx2,
			 final String stime,
			 final String etime) {
	/*
	 * We need the actual positions of the 4 edges, we can get this
	 * by looking at two opposite corners.
	 */
	final SimplePoint sp1 = new SimplePoint("dummy1", sy1, sx1);
	final SimplePoint sp2 = new SimplePoint("dummy2", sy2, sx2);
	final double dy1 = sp1.getY();
	final double dy2 = sp2.getY();
	final double dx1 = sp1.getX();
	final double dx2 = sp2.getX();
	// make more flexible later
	final int irange = 128;
	final int[][] values = new int[128][128];
	final Map<String, Integer> scount = (stime == null && etime == null)
	    ? accumulate(ndate)
	    : accumulate(ndate, stime, etime);
	for (final GtfsStop s : stopReader.allStops()) {
	    final SimplePoint sp = s.getPoint();
	    if (sp.getY() > dy1 && sp.getY() < dy2
		    && sp.getX() > dx1 && sp.getX() < dx2) {
		final int ix
		    = (int) (irange * ((sp.getX() - dx1) / (dx2 - dx1)));
		final int iy
		    = (int) (irange * ((sp.getY() - dy1) / (dy2 - dy1)));
		// System.out.println(iy + " - " + ix);
		/*
		 * We think of [latitude,longitude]
		 * but the graph is [x,y]=[longitude,latitude]
		 *
		 * Ignore any stops that aren't used.
		 */
		if (scount.containsKey(s.getID())) {
		    values[ix][iy] += scount.get(s.getID());
		}
	    }
	}
	new HeatFrame(128, 5, 1, values);
    }

    private void printStop(final GtfsStop s) {
	System.out.println(s.getPoint());
    }

    private static void usage() {
	System.err.println("Usage: MapStopTimes [-x minlong -X maxlong -y minlat -Y maxlat [-t starttime -T endtime] [-G|-H]] -n date -d dir");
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
	final MapStopTimes mapper = new MapStopTimes(fname);

	/*
	 * Now we look for a range being specified.
	 * Note that the values could be negative (for anything west of
	 * greenwich or south of the equator).
	 *
	 * Mandatory:
	 * -n show for this date
	 *
	 * Optional:
	 * -x - left edge longitude
	 * -X - right edge longitude
	 * -y - lower edge latitude
	 * -Y - upper edge latitude
	 * -t - start time
	 * -T - end time
	 *
	 * -G - plot graph
	 * -H - print operating hours
	 */
	boolean havewhat = false;
	boolean dograph = false;
	boolean dohours = false;
	/*
	 * The possible range of latitude(y) and longitude(x)
	 */
	String sy1 = null;
	String sy2 = null;
	String sx1 = null;
	String sx2 = null;
	/*
	 * The possible range of start and end time
	 */
	String stime = null;
	String etime = null;
	/*
	 * The date of interest.
	 */
	String ndate = null;
	i = 0;
	while (i < args.length) {
	    if ("-y".equals(args[i])) {
		if (i + 1 < args.length) {
		    sy1 = args[i + 1];
		    i++;
		    havewhat = true;
		} else {
		    usage("missing ymin");
		}
	    } else if ("-Y".equals(args[i])) {
		if (i + 1 < args.length) {
		    sy2 = args[i + 1];
		    i++;
		    havewhat = true;
		} else {
		    usage("missing ymax");
		}
	    } else if ("-x".equals(args[i])) {
		if (i + 1 < args.length) {
		    sx1 = args[i + 1];
		    i++;
		    havewhat = true;
		} else {
		    usage("missing xmin");
		}
	    } else if ("-X".equals(args[i])) {
		if (i + 1 < args.length) {
		    sx2 = args[i + 1];
		    i++;
		    havewhat = true;
		} else {
		    usage("missing xmax");
		}
	    } else if ("-t".equals(args[i])) {
		if (i + 1 < args.length) {
		    stime = args[i + 1];
		    i++;
		    havewhat = true;
		} else {
		    usage("missing tmin");
		}
	    } else if ("-T".equals(args[i])) {
		if (i + 1 < args.length) {
		    etime = args[i + 1];
		    i++;
		    havewhat = true;
		} else {
		    usage("missing tmax");
		}
	    } else if ("-n".equals(args[i])) {
		if (i + 1 < args.length) {
		    if (args[i + 1].startsWith("-")) {
			usage("missing date");
		    }
		    ndate = args[i + 1];
		    i++;
		} else {
		    usage("missing date");
		}
	    } else if ("-G".equals(args[i])) {
		dograph = true;
	    } else if ("-H".equals(args[i])) {
		dohours = true;
	    } else if ("-d".equals(args[i])) {
		i++;
	    }
	    i++;
	}
	if (havewhat) {
	    if (ndate == null) {
		usage("-n date is required");
	    }
	    if (sy1 != null && sy2 != null & sx1 != null & sx2 != null) {
		if (dograph) {
		    mapper.plotBox(ndate, sy1, sy2, sx1, sx2, stime, etime);
		} else if (dohours) {
		    mapper.printHoursBox(ndate, sy1, sy2, sx1, sx2);
		} else {
		    mapper.printBox(ndate, sy1, sy2, sx1, sx2, stime, etime);
		}
	    } else {
		usage("missing range");
	    }
	} else {
	    mapper.printAll();
	}
    }
}
