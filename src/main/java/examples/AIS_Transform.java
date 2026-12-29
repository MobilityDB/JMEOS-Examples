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
 * A simple program that transforms a few points of an AIS trip from SRID 4326 to SRID 25832.
 */
public class AIS_Transform {

    public static void main(String[] args) {
        meos_initialize_timezone("UTC");
        meos_initialize_error_handler(new MeosErrorHandler());

        // Input trip in SRID 4326
        String tripStr =
                "SRID=4326;[POINT(6.369747 55.209627)@2023-01-08 18:21:44+01,"
                + "POINT(6.368953 55.210777)@2023-01-08 18:22:55+01,"
                + "POINT(6.368603 55.211165)@2023-01-08 18:23:15+01,"
                + "POINT(6.367535 55.212192)@2023-01-08 18:23:44+01,"
                + "POINT(6.36672 55.21301)@2023-01-08 18:24:05+01,"
                + "POINT(6.355373 55.22781)@2023-01-08 18:30:15+01,"
                + "POINT(6.35513 55.228128)@2023-01-08 18:30:25+01,"
                + "POINT(6.352437 55.23207)@2023-01-08 18:32:54+01,"
                + "POINT(6.352097 55.232548)@2023-01-08 18:33:15+01,"
                + "POINT(6.351793 55.23299)@2023-01-08 18:33:34+01]";
        Pointer trip = tgeompoint_in(tripStr);
        System.out.println("----------------------------");
        System.out.println(" Original trip in SRID 4326");
        System.out.println("----------------------------");
        System.out.println(tspatial_as_ewkt(trip, 6));

        Pointer transformed = tspatial_transform(trip, 25832);
        System.out.println("--------------------------------");
        System.out.println(" Transformed trip in SRID 25832");
        System.out.println("--------------------------------");
        System.out.println(tspatial_as_ewkt(transformed, 6));

        meos_free(trip);
        meos_free(transformed);
        meos_finalize();
    }
}
