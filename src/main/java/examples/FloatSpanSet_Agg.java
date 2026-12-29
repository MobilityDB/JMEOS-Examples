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

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static functions.GeneratedFunctions.*;

/**
 * A simple program that reads float span sets from a CSV file and aggregates them into a given
 * number of groups.
 */
public class FloatSpanSet_Agg {

    /* Number of groups for accumulating the input span sets */
    static final int NUM_GROUPS = 10;
    /* A record of the file: an integer and a span set between double quotes */
    static final Pattern RECORD = Pattern.compile("(\\d+),\"([^\"]+)\"");

    public static void main(String[] args) throws IOException {
        meos_initialize_timezone("UTC");
        meos_initialize_error_handler(new MeosErrorHandler());
        long startTime = System.currentTimeMillis();

        // State values for aggregating the span sets
        Pointer[] state = new Pointer[NUM_GROUPS];
        int noRecords = 0;
        int noNulls = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader("data/floatspanset.csv"))) {
            // Read the first line of the file with the headers
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                Matcher rec = RECORD.matcher(line);
                if (!rec.matches()) {
                    System.out.println("Record with missing values ignored");
                    noNulls++;
                    continue;
                }
                noRecords++;
                int k = Integer.parseInt(rec.group(1));
                Pointer ss = floatspanset_in(rec.group(2));
                // The state is the aggregate's own: each call gives the one the next call takes
                state[k % NUM_GROUPS] = spanset_union_transfn(state[k % NUM_GROUPS], ss);
                System.out.printf("k: %d, spanset: %s%n", k, spanset_out(ss, 3));
                meos_free(ss);
            }
        }

        System.out.printf("%n%d records read.%n%d incomplete records ignored.%n", noRecords, noNulls);

        // Compute the final result, which takes the state
        for (int i = 0; i < NUM_GROUPS; i++) {
            Pointer result = spanset_union_finalfn(state[i]);
            System.out.println("----------");
            System.out.printf("Group: %d%n", i + 1);
            System.out.println("----------");
            System.out.printf("spanset: %s%n", spanset_out(result, 3));
            meos_free(result);
        }

        System.out.printf("The program took %f seconds to execute%n",
                (System.currentTimeMillis() - startTime) / 1000.0);
        meos_finalize();
    }
}
