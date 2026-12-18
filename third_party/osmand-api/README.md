# OsmAnd API files

The trip meter widgets on the OsmAnd map talk to OsmAnd through its AIDL service. The files below come from
[osmandapp/OsmAnd](https://github.com/osmandapp/OsmAnd), module `OsmAnd-api`, commit
`a29130c0c94fe7a941e2328bc90285bf50c5fbb9` (17 December 2026). OsmAnd's code is copyright OsmAnd BV and licensed
under the **GNU General Public License, version 3**, as the `LICENSE` file of that repository says. The text of that
licence is in [GPL-3.0.txt](GPL-3.0.txt) in this folder.

Copied unchanged:

| Here | In OsmAnd |
|---|---|
| `androidApp/src/main/java/net/osmand/aidlapi/AidlParams.java` | `OsmAnd-api/src/net/osmand/aidlapi/AidlParams.java` |
| `androidApp/src/main/java/net/osmand/aidlapi/mapwidget/*.java` (4 files) | `OsmAnd-api/src/net/osmand/aidlapi/mapwidget/` |
| `androidApp/src/main/aidl/net/osmand/aidlapi/mapwidget/*.aidl` (4 files) | `OsmAnd-api/src/net/osmand/aidlapi/mapwidget/` |

Cut down for RallyAdvisor in December 2026:

| Here | In OsmAnd |
|---|---|
| `androidApp/src/main/aidl/net/osmand/aidlapi/IOsmAndAidlInterface.aidl` | `OsmAnd-api/src/net/osmand/aidlapi/IOsmAndAidlInterface.aidl` |

Only the three widget calls are kept. The file says how their positions, which are the binder call numbers, are
preserved.

Nothing else in RallyAdvisor is taken from OsmAnd. The code that uses these files is in
`androidApp/src/main/kotlin/com/kazimirau/rallyadvisor/android/osmand/`; the rest of the app reaches it only through
the `TripMeterDisplay` interface.

The maintainer of RallyAdvisor agreed on 17 December 2026 that these files are part of the Android build. They are not
RallyAdvisor's own code and stay under the GPL version 3, not under the licence of the rest of the project. The iOS app
does not contain them.
