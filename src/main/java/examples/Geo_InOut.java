/*****************************************************************************
 *
 * This MobilityDB code is provided under The PostgreSQL License.
 * Copyright (c) 2020-2026, Université libre de Bruxelles and MobilityDB
 * contributors
 *
 * Permission to use, copy, modify, and distribute this software and its
 * documentation for any purpose, without fee, and without a written
 * agreement is hereby granted, provided that the above copyright notice and
 * this paragraph and the following two paragraphs appear in all copies.
 *
 * IN NO EVENT SHALL UNIVERSITE LIBRE DE BRUXELLES BE LIABLE TO ANY PARTY FOR
 * DIRECT, INDIRECT, SPECIAL, INCIDENTAL, OR CONSEQUENTIAL DAMAGES, INCLUDING
 * LOST PROFITS, ARISING OUT OF THE USE OF THIS SOFTWARE AND ITS DOCUMENTATION,
 * EVEN IF UNIVERSITE LIBRE DE BRUXELLES HAS BEEN ADVISED OF THE POSSIBILITY
 * OF SUCH DAMAGE.
 *
 * UNIVERSITE LIBRE DE BRUXELLES SPECIFICALLY DISCLAIMS ANY WARRANTIES,
 * INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY
 * AND FITNESS FOR A PARTICULAR PURPOSE. THE SOFTWARE PROVIDED HEREUNDER IS ON
 * AN "AS IS" BASIS, AND UNIVERSITE LIBRE DE BRUXELLES HAS NO OBLIGATIONS TO
 * PROVIDE MAINTENANCE, SUPPORT, UPDATES, ENHANCEMENTS, OR MODIFICATIONS.
 *
 *****************************************************************************/

package examples;

import functions.MeosErrorHandler;
import jnr.ffi.Pointer;

import static functions.GeneratedFunctions.*;

/**
 * A simple program that writes geometries in several formats and reads them back.
 */
public class Geo_InOut {

    /* The SRID of the geometries, the one a GeoJSON geometry is in */
    static final int SRID = 4326;
    /* The big-endian byte order, WKB_XDR of meos_geo.h */
    static final byte WKB_XDR = 0x10;

    /**
     * Reports a geometry read back from a format that is not the one written, and releases it.
     */
    private static void check(Pointer geo, Pointer back, String format, String wkt, String written) {
        if (!geo_same(geo, back)) {
            System.out.printf("ERROR: Distinct input and output geometries in %s%n%s%n%s%n",
                    format, wkt, written);
        }
        meos_free(back);
    }

    /**
     * Writes the geometry as text, GeoJSON and HexEWKB, reads each back, and prints them under the
     * title.
     */
    private static void inOut(String title, String wkt) {
        Pointer geo = geo_from_text(wkt, SRID);

        // WKT does not state the SRID, which is given again to read it back
        String text = geo_as_text(geo, 6);
        check(geo, geo_from_text(text, SRID), "WKT", wkt, text);
        String geojson = geo_as_geojson(geo, 1, 6, null);
        check(geo, geo_from_geojson(geojson), "GeoJSON", wkt, geojson);
        String hexwkb = geo_as_hexewkb(geo, WKB_XDR);
        check(geo, geom_from_hexewkb(hexwkb), "HexEWKB", wkt, hexwkb);

        String rule = "-".repeat(title.length() + 3);
        System.out.printf("%n%s%n| %s |%n%s%n%n", rule, title, rule);
        System.out.printf("WKT:%n----%n%s%n%n", wkt);
        System.out.printf("Text:%n-----%n%s%n%n", text);
        System.out.printf("GeoJSON:%n--------%n%s%n", geojson);
        System.out.printf("HexWKB:%n-------%n%s%n", hexwkb);
        meos_free(geo);
    }

    public static void main(String[] args) {
        meos_initialize_timezone("UTC");
        meos_initialize_error_handler(new MeosErrorHandler());

        inOut("Point", "POINT(1 1)");
        inOut("Linestring", "Linestring(1 1,2 2,1 1)");
        inOut("Polygon", "Polygon((1 1,1 2,2 2,2 1,1 1))");

        meos_finalize();
    }
}
