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

package uk.co.petertribble.gtfs.realtime;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

import com.google.transit.realtime.GtfsRealtime.FeedEntity;
import com.google.transit.realtime.GtfsRealtime.FeedMessage;
import com.google.transit.realtime.GtfsRealtime.Position;
import com.google.transit.realtime.GtfsRealtime.VehiclePosition;
import uk.co.petertribble.gtfs.util.SimplePoint;

/**
 * Read a gtfs realtime file.
 */
public final class ReadRealTime {

    /**
     * The canonical name of the feed file.
     */
    private static final String RT_FILE = "gtfsrt.bin";

    /**
     * The feed file we'll get the data from.
     */
    private FeedMessage feed;

    /**
     * Create a realtime reader based on a URL.
     *
     * @param url the URL to read
     */
    public ReadRealTime(final URL url) {
	try {
	    initFeed(url.openStream());
	} catch (IOException ioe) {
	    warn("malformed url");
	}
    }

    /**
     * Create a realtime reader based on a Zip file that contains
     * a gtfsrt.bin file.
     *
     * @param zf the ZipFile to read
     */
    public ReadRealTime(final ZipFile zf) {
	try {
	    final ZipEntry zentry = zf.getEntry(RT_FILE);
	    if (zentry == null) {
		warn("invalid zipfile");
	    }
	    initFeed(zf.getInputStream(zentry));
	} catch (IOException ze) {
	    warn("malformed zipfile");
	}
    }

    /**
     * Create a realtime reader based on an input stream.
     *
     * @param is the stream to read
     */
    public ReadRealTime(final InputStream is) {
	initFeed(is);
    }

    /**
     * Get all the entities from the feed.
     *
     * @return a List of all the Entities in the feed
     */
    public List<FeedEntity> allEntities() {
	return feed.getEntityList();
    }

    /**
     * Get all the alerts from the feed.
     *
     * @return a List of the Entities in the feed that contain an alert
     */
    public List<FeedEntity> allAlerts() {
	final List<FeedEntity> alist = new ArrayList<>();
	for (final FeedEntity entity : allEntities()) {
	    if (entity.hasAlert()) {
		alist.add(entity);
	    }
	}
	return alist;
    }

    /**
     * Get all the trip modifications from the feed.
     *
     * @return a List of the Entities in the feed that contain a trip
     *     modification
     */
    public List<FeedEntity> allTripModifications() {
	final List<FeedEntity> mlist = new ArrayList<>();
	for (final FeedEntity entity : allEntities()) {
	    if (entity.hasTripModifications()) {
		mlist.add(entity);
	    }
	}
	return mlist;
    }

    /**
     * Get all the trip updates from the feed.
     *
     * @return a List of the Entities in the feed that contain a trip
     *     update
     */
    public List<FeedEntity> allTripUpdates() {
	final List<FeedEntity> mlist = new ArrayList<>();
	for (final FeedEntity entity : allEntities()) {
	    if (entity.hasTripUpdate()) {
		mlist.add(entity);
	    }
	}
	return mlist;
    }

    /**
     * Get all the vehicles from the feed.
     *
     * @return a List of the Entities in the feed that contain a vehicle
     */
    public List<FeedEntity> allVehicles() {
	final List<FeedEntity> vlist = new ArrayList<>();
	for (final FeedEntity entity : allEntities()) {
	    if (entity.hasVehicle()) {
		vlist.add(entity);
	    }
	}
	return vlist;
    }

    private void initFeed(final InputStream is) {
	try {
	    feed = FeedMessage.parseFrom(is);
	} catch (IOException ioe) {
	    warn("malformed stream");
	}
    }

    private void printAll() {
	for (final FeedEntity entity : allEntities()) {
	    System.out.println(entity);
	}
    }

    private void printAlert() {
	for (final FeedEntity entity : allAlerts()) {
	    System.out.println(entity.getAlert());
	}
    }

    private void printTripModifications() {
	for (final FeedEntity entity : allTripModifications()) {
	    System.out.println(entity.getTripModifications());
	}
    }

    private void printTripUpdates() {
	for (final FeedEntity entity : allTripUpdates()) {
	    System.out.println(entity.getTripUpdate());
	}
    }

    private void printVehicles() {
	for (final FeedEntity entity : allVehicles()) {
	    System.out.println(entity.getVehicle());
	}
    }

    private void printVehicles(final String route) {
	for (final FeedEntity entity : allVehicles()) {
	    final VehiclePosition vp = entity.getVehicle();
	    if (vp.hasTrip()) {
		if (vp.getTrip().hasRouteId()) {
		    if (vp.getTrip().getRouteId().equals(route)) {
			System.out.println(vp);
		    }
		}
	    }
	}
    }

    private void printVehiclePositions() {
	for (final FeedEntity entity : allVehicles()) {
	    final VehiclePosition vp = entity.getVehicle();
	    if (vp.hasPosition()) {
		final Position p = vp.getPosition();
		final SimplePoint sp = new SimplePoint("a",
						   (double) p.getLatitude(),
						   (double) p.getLongitude());
		System.out.println(sp);
	    }
	}
    }

    private void printOneVehicle(final String id) {
	for (final FeedEntity entity : allVehicles()) {
	    final VehiclePosition vp = entity.getVehicle();
	    if (vp.hasVehicle()) {
		if (vp.getVehicle().hasId()) {
		    if (vp.getVehicle().getId().equals(id)) {
			System.out.println(vp);
		    }
		}
	    }
	}
    }

    /*
     * Use usage when running standalone, as it exits.
     */
    private static void usage() {
	System.err.println("Usage: ReadRealTime [-V|-A|-U|-M|-p|-r route|-v id] -d|-f|-z file");
	System.exit(2);
    }

    private static void usage(final String err) {
	System.err.println("ERROR: " + err);
	usage();
    }

    /*
     * Use warn when being called in wider applications.
     */
    private static void warn(final String err) {
	System.err.println("ERROR: " + err);
    }

    /**
     * Run the main application to read a real time gtfs feed file.
     *
     * <p>Supply one of -f, -d, -z to define the source.
     * The -f argument specifies a file to read.
     * The -d argument specifies a directory to look in.
     * The -z argument specifies a zipfile containing the feed file.
     *
     * <p>The type of entry can be selected; most entries will be Vehicles.
     * -A Alerts
     * -M Trip Modifications
     * -U Trip Updates
     * -V Vehicles
     *
     * <p>Some instances can filter on specific routes or vehicles.
     * -r routeid
     * -v vehicle id
     * -p just positions
     *
     * @param args the command arguments
     *
     * @throws Exception if reading the feed fails
     */
    public static void main(final String[] args) throws Exception {
	/*
	 * Two passes over the arguments. In the first pass we just look
	 * for the mandatory filename.
	 */
	String fname = null;
	ZipEntry zentry = null;
	ZipFile zfile = null;
	int i = 0;
	while (i < args.length) {
	    if ("-help".equals(args[i]) || "--help".equals(args[i])) {
		usage();
	    }
	    if ("-d".equals(args[i])) {
		if (i + 1 < args.length) {
		    final File ftest = new File(args[i + 1], RT_FILE);
		    if (!ftest.exists()) {
			usage("file doesn't exist");
		    }
		    fname = ftest.getPath();
		} else {
		    usage();
		}
	    }
	    if ("-f".equals(args[i])) {
		if (i + 1 < args.length) {
		    fname = args[i + 1];
		    final File ftest = new File(fname);
		    if (!ftest.exists()) {
			usage("file doesn't exist");
		    }
		} else {
		    usage();
		}
	    }
	    if ("-z".equals(args[i])) {
		if (i + 1 < args.length) {
		    fname = args[i + 1];
		    final File ftest = new File(fname);
		    if (!ftest.exists()) {
			usage("zipfile doesn't exist");
		    }
		    try {
			zfile = new ZipFile(ftest);
			zentry = zfile.getEntry(RT_FILE);
			if (zentry == null) {
			    usage("invalid zipfile");
			}
		    } catch (ZipException ze) {
			usage("malformed zipfile");
		    }
		} else {
		    usage();
		}
	    }
	    i++;
	}
	if (fname == null) {
	    usage("missing filename");
	}
	final ReadRealTime reader = zentry == null
	    ? new ReadRealTime(new URL("file:///" + fname))
	    : new ReadRealTime(zfile);

	/*
	 * In the second pass we look for what to print. Skip the -f/-d/-z
	 * we handled earlier.
	 */
	boolean havewhat = false;
	i = 0;
	while (i < args.length) {
	    if ("-A".equals(args[i])) {
		reader.printAlert();
		havewhat = true;
	    } else if ("-M".equals(args[i])) {
		reader.printTripModifications();
		havewhat = true;
	    } else if ("-U".equals(args[i])) {
		reader.printTripUpdates();
		havewhat = true;
	    } else if ("-V".equals(args[i])) {
		reader.printVehicles();
		havewhat = true;
	    } else if ("-p".equals(args[i])) {
		reader.printVehiclePositions();
		havewhat = true;
	    } else if ("-r".equals(args[i])) {
		if (i + 1 < args.length) {
		    if (args[i + 1].startsWith("-")) {
			usage("missing route");
		    }
		    reader.printVehicles(args[i + 1]);
		    i++;
		    havewhat = true;
		} else {
		    usage("missing route");
		}
	    } else if ("-v".equals(args[i])) {
		if (i + 1 < args.length) {
		    if (args[i + 1].startsWith("-")) {
			usage("missing id");
		    }
		    reader.printOneVehicle(args[i + 1]);
		    i++;
		    havewhat = true;
		} else {
		    usage("missing id");
		}
	    } else if ("-d".equals(args[i])) {
		i++;
	    } else if ("-f".equals(args[i])) {
		i++;
	    } else if ("-z".equals(args[i])) {
		i++;
	    }
	    i++;
	}
	if (!havewhat) {
	    reader.printAll();
	}
    }
}
