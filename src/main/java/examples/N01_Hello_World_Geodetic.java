package examples;

import functions.MeosErrorHandler;
import functions.error_handler_fn;

import java.sql.SQLException;

import types.TGeogPoint;
import types.Temporal;

import static functions.GeneratedFunctions.*;

public class N01_Hello_World_Geodetic {


    public static void main(String[] args) throws SQLException {

        error_handler_fn errorHandler = new MeosErrorHandler();

        // Initialize meos
        meos_initialize_timezone("UTC");
        meos_initialize_error_handler(errorHandler);

        String srs = "EPSG:4326";
        String inst_wkt = "POINT(1 1)@2000-01-01";
        String seq_disc_wkt = "{POINT(1 1)@2000-01-01, POINT(2 2)@2000-01-02}";
        String seq_linear_wkt = "[POINT(1 1)@2000-01-01, POINT(2 2)@2000-01-02]";
        String seq_step_wkt = "Interp=Step;[POINT(1 1)@2000-01-01, POINT(2 2)@2000-01-02]";
        String ss_linear_wkt = "{[POINT(1 1)@2000-01-01, POINT(2 2)@2000-01-02],"
                + "[POINT(3 3)@2000-01-03, POINT(3 3)@2000-01-04]}";
        String ss_step_wkt = "Interp=Step;{[POINT(1 1)@2000-01-01, POINT(2 2)@2000-01-02],"
                + "[POINT(3 3)@2000-01-03, POINT(3 3)@2000-01-04]}";


        Temporal inst = TGeogPoint.fromText(inst_wkt);
        Temporal seq_disc = TGeogPoint.fromText(seq_disc_wkt);
        Temporal seq_linear = TGeogPoint.fromText(seq_linear_wkt);
        Temporal seq_step = TGeogPoint.fromText(seq_step_wkt);
        Temporal ss_linear = TGeogPoint.fromText(ss_linear_wkt);
        Temporal ss_step = TGeogPoint.fromText(ss_step_wkt);


        /* Convert result to MF-JSON */
        String inst_mfjson = inst.asMFJSON(1, 3, 6, srs);
        System.out.printf("\n" +
                "--------------------\n" +
                "| Temporal Instant |\n" +
                "--------------------\n\n" +
                "WKT:\n" +
                "----\n%s\n\n" +
                "MF-JSON:\n" +
                "--------\n%s\n", inst_wkt, inst_mfjson);
        String seq_disc_mfjson = seq_disc.asMFJSON(1, 3, 6, srs);
        System.out.printf("\n" +
                "-------------------------------------------------\n" +
                "| Temporal Sequence with Discrete Interpolation |\n" +
                "-------------------------------------------------\n" +
                "WKT:\n" +
                "----\n%s\n\n" +
                "MF-JSON:\n" +
                "--------\n%s\n", seq_disc_wkt, seq_disc_mfjson);
        String seq_linear_mfjson = seq_linear.asMFJSON(1, 3, 6, srs);
        System.out.printf("\n" +
                "-----------------------------------------------\n" +
                "| Temporal Sequence with Linear Interpolation |\n" +
                "-----------------------------------------------\n" +
                "WKT:\n" +
                "----\n%s\n\n" +
                "MF-JSON:\n" +
                "--------\n%s\n", seq_linear_wkt, seq_linear_mfjson);
        String seq_step_mfjson = seq_step.asMFJSON(1, 3, 6, srs);
        System.out.printf("\n" +
                "--------------------------------------------\n" +
                "| Temporal Sequence with Step Interpolation |\n" +
                "--------------------------------------------\n" +
                "WKT:\n" +
                "----\n%s\n\n" +
                "MF-JSON:\n" +
                "--------\n%s\n", seq_step_wkt, seq_step_mfjson);
        String ss_linear_mfjson = ss_linear.asMFJSON(1, 3, 6, srs);
        System.out.printf("\n" +
                "---------------------------------------------------\n" +
                "| Temporal Sequence Set with Linear Interpolation |\n" +
                "---------------------------------------------------\n" +
                "WKT:\n" +
                "----\n%s\n\n" +
                "MF-JSON:\n" +
                "--------\n%s\n", ss_linear_wkt, ss_linear_mfjson);
        String ss_step_mfjson = ss_step.asMFJSON(1, 3, 6, srs);
        System.out.printf("\n" +
                "------------------------------------------------\n" +
                "| Temporal Sequence Set with Step Interpolation |\n" +
                "------------------------------------------------\n" +
                "WKT:\n" +
                "----\n%s\n\n" +
                "MF-JSON:\n" +
                "--------\n%s\n", ss_step_wkt, ss_step_mfjson);

        meos_finalize();
    }

}