package net.osmand.aidlapi;

import net.osmand.aidlapi.mapwidget.AddMapWidgetParams;
import net.osmand.aidlapi.mapwidget.RemoveMapWidgetParams;
import net.osmand.aidlapi.mapwidget.UpdateMapWidgetParams;

// A copy of OsmAnd's IOsmAndAidlInterface.aidl, cut down for RallyAdvisor in December 2026. Copyright OsmAnd BV,
// GNU General Public License version 3; third_party/osmand-api/README.md says where it comes from.
//
// A binder call is numbered by its position in this file, and OsmAnd only ever adds calls at the end of its own.
// RallyAdvisor needs calls 4 to 6. Calls 1 to 3 keep their places as stand-ins without parameters (they are never
// made), and everything after call 6 is left out.
interface IOsmAndAidlInterface {

    // 1: boolean addMapMarker(in AddMapMarkerParams params);
    boolean notUsed1();

    // 2: boolean removeMapMarker(in RemoveMapMarkerParams params);
    boolean notUsed2();

    // 3: boolean updateMapMarker(in UpdateMapMarkerParams params);
    boolean notUsed3();

    /**
     * Add map widget to the right side of the main screen.
     * Note: any specified icon should exist in OsmAnd app resources.
     */
    boolean addMapWidget(in AddMapWidgetParams params);

    /**
     * Remove map widget.
     */
    boolean removeMapWidget(in RemoveMapWidgetParams params);

    /**
     * Update map widget.
     * Note: any specified icon should exist in OsmAnd app resources.
     */
    boolean updateMapWidget(in UpdateMapWidgetParams params);
}
