package examples;

import functions.MeosErrorHandler;
import functions.error_handler_fn;

import java.io.*;
import java.sql.*;
import java.time.OffsetDateTime;

import static functions.GeneratedFunctions.*;

/**
 * A simple program that reads AIS data from a CSV file, converts them
 * into temporal values, and stores them in MobilityDB using JDBC.
 *
 * The argument is the connection string of a database with the MobilityDB extension, in the
 * form the C program takes, such as "host=localhost user=postgres dbname=test".
 */
public class N04_AIS_Store {

    /* Number of instants in a batch for printing a marker */
    static final int NO_INSTS_BATCH = 10000;
    /* Number of inserts that are sent in bulk */
    static final int NO_BULK_INSERT = 20;

    static class AISRecord {
        OffsetDateTime T;
        long MMSI;
        double Latitude;
        double Longitude;
        double SOG;
    }

    /**
     * Execute a SQL command
     */
    private static void executeSQL(Connection conn, String sql) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    public static void main(String[] args) throws SQLException, IOException {
        // Get start time
        long startTime = System.currentTimeMillis();

        int noRecords = 0;
        int noNulls = 0;

        try (Connection conn = Database.connect(args)) {
            /***************************************************************************
             * Section 1: Initialize MEOS and open the input AIS file
             ***************************************************************************/

            error_handler_fn errorHandler = new MeosErrorHandler();

            // Initialize MEOS
            meos_initialize_timezone("UTC");
            meos_initialize_error_handler(errorHandler);

            BufferedReader reader = new BufferedReader(
                    new FileReader("data/ais_instants.csv"));

            /***************************************************************************
             * Section 2: Read input file line by line and save each observation as a
             * temporal point in MobilityDB
             ***************************************************************************/

            // Create the table that will hold the data
            System.out.println("Creating the table in the database");
            executeSQL(conn, "DROP TABLE IF EXISTS public.AISInstants");
            executeSQL(conn, "CREATE TABLE public.AISInstants(" +
                    "MMSI integer, " +
                    "location public.tgeogpoint, " +
                    "SOG public.tfloat)");

            // Start a transaction block
            conn.setAutoCommit(false);

            // Read the first line with headers
            String headerLine = reader.readLine();
            if (headerLine == null) {
                System.out.println("Empty file");
                reader.close();
                meos_finalize();
                return;
            }

            System.out.printf("Reading the instants (one '*' marker every %d instants)%n",
                    NO_INSTS_BATCH);

            // Prepare the INSERT statement for batch processing
            StringBuilder insertBuffer = new StringBuilder();
            int batchCount = 0;

            // Continue reading the file
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split(",");

                if (fields.length != 5) {
                    System.out.println("Record with missing values ignored");
                    noNulls++;
                    continue;
                }

                try {
                    AISRecord rec = new AISRecord();
                    rec.T = timestamptz_in(fields[0].trim(), -1);
                    rec.MMSI = Long.parseLong(fields[1].trim());
                    rec.Latitude = Double.parseDouble(fields[2].trim());
                    rec.Longitude = Double.parseDouble(fields[3].trim());
                    rec.SOG = Double.parseDouble(fields[4].trim());

                    noRecords++;
                    if (noRecords % NO_INSTS_BATCH == 0) {
                        System.out.print("*");
                        System.out.flush();
                    }

                    // Create the INSERT command with the values read
                    if (batchCount == 0) {
                        insertBuffer.setLength(0);
                        insertBuffer.append("INSERT INTO public.AISInstants(MMSI, location, SOG) VALUES ");
                    }

                    String tOut = timestamptz_out(rec.T);
                    insertBuffer.append(String.format("(%d, 'SRID=4326;Point(%f %f)@%s', '%f@%s'),",
                            rec.MMSI, rec.Longitude, rec.Latitude, tOut, rec.SOG, tOut));

                    batchCount++;

                    if (batchCount == NO_BULK_INSERT) {
                        // Replace the last comma with a semicolon
                        insertBuffer.setLength(insertBuffer.length() - 1);
                        insertBuffer.append(";");
                        executeSQL(conn, insertBuffer.toString());
                        batchCount = 0;
                    }

                } catch (NumberFormatException e) {
                    System.out.println("Record with invalid values ignored");
                    noNulls++;
                }
            }

            // Close the file
            reader.close();

            // Execute remaining inserts if any
            if (batchCount > 0) {
                insertBuffer.setLength(insertBuffer.length() - 1);
                insertBuffer.append(";");
                executeSQL(conn, insertBuffer.toString());
            }

            System.out.printf("%n%d records read.%n%d incomplete records ignored.%n",
                    noRecords, noNulls);

            // Query the count
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM public.AISInstants")) {
                if (rs.next()) {
                    System.out.printf("Query 'SELECT COUNT(*) FROM public.AISInstants' returned %d%n",
                            rs.getInt(1));
                }
            }

            // Commit the transaction
            conn.commit();
        }

        // Calculate the elapsed time
        long endTime = System.currentTimeMillis();
        double timeTaken = (endTime - startTime) / 1000.0;
        System.out.printf("The program took %f seconds to execute%n", timeTaken);

        // Finalize MEOS
        meos_finalize();
    }
}