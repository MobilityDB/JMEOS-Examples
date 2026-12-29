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

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * The connection of the programs that store their data in a MobilityDB database.
 */
final class Database {

    private Database() {
    }

    /**
     * Connects to the database of the connection string given as argument, in the keyword=value
     * form of libpq that the C programs take. Only the names of the system catalog are read
     * without their schema.
     */
    static Connection connect(String[] args) throws SQLException {
        String conninfo = args.length > 0 ? args[0] : "host=localhost user=postgres dbname=test";
        Map<String, String> of = new HashMap<>();
        for (String pair : conninfo.trim().split("\\s+")) {
            int at = pair.indexOf('=');
            if (at < 0) {
                throw new IllegalArgumentException("not a keyword=value pair: " + pair);
            }
            of.put(pair.substring(0, at), pair.substring(at + 1));
        }
        String user = of.getOrDefault("user", System.getProperty("user.name"));
        Properties login = new Properties();
        login.setProperty("user", user);
        if (of.containsKey("password")) {
            login.setProperty("password", of.get("password"));
        }
        Connection conn = DriverManager.getConnection("jdbc:postgresql://"
                + of.getOrDefault("host", "localhost") + ":" + of.getOrDefault("port", "5432") + "/"
                + of.getOrDefault("dbname", user), login);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("SET search_path = ''");
        }
        return conn;
    }
}
