package com.mnrclara.spark.core.util;

import java.util.Properties;


public class DatabaseConnectionUtil {

    // ALM DEV
    public static Properties getDatabaseConnectionProperties() {
        Properties connProp = new Properties();
        connProp.put("user", "sa");
        connProp.put("password", "4V7lOXaxgAi3i6mgJL7qBUSPM");
        connProp.put("driver", "com.microsoft.sqlserver.jdbc.SQLServerDriver");
        return connProp;
    }


    // DB CONNECTION
    public static String getJdbcUrl() {
        return "jdbc:sqlserver://10.10.10.61;databaseName=WMS_FAHAHEEL";
    }

    //============================================ WMS Walkaroo PROD V3================================
//    public static String getWalkarooCoreJdbcUrl() {
//        return "jdbc:sqlserver://10.0.1.96;databaseName=WMS_WK_PRD";
//    }

//    public static Properties getWalkarooCoreDatabaseConnectionProperties() {
//        Properties connProp = new Properties();
//        connProp.put("user", "sa");
//        connProp.put("password", "P@$$w0rd$%%_ert_77809");
//        connProp.put("driver", "com.microsoft.sqlserver.jdbc.SQLServerDriver");
//        return connProp;
//    }
}
