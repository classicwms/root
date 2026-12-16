package com.mnrclara.spark.core.util;

import org.apache.spark.SparkConf;
import org.apache.spark.sql.SparkSession;

public class SparkSessionUtil {

//    public static SparkSession createSparkSession() {
//        // Spark Configuration
//        SparkConf conf = new SparkConf()
//                .setAppName("SparkSession")
//                .setMaster("local")
//                .set("spark.executor.memory", "4g")
//                .set("spark.executor.cores", "4")
//                .set("spark.driver.memory", "4g")
//                .set("spark.sql.shuffle.partitions", "16");
//
//        // SparkSession
//        return SparkSession.builder()
//                .appName("SparkSession")
//                .config(conf)
//                .getOrCreate();
//    }

    public static SparkSession createSparkSession() {
        // Spark Configuration
        SparkConf conf = new SparkConf()
                .setAppName("SparkSession")

                // Use 4 threads instead of 1, so concurrent requests run in parallel.
                // Set to about half the server's CPU cores.
                .setMaster("local[4]")

                // Small data: few partitions = little scheduling overhead
                .set("spark.sql.shuffle.partitions", "4")
                .set("spark.default.parallelism", "4")
                .set("spark.sql.adaptive.enabled", "true")

                // Concurrent requests share Spark fairly instead of queuing
                .set("spark.scheduler.mode", "FAIR")

                // No web UI in production; keep only a small query history in memory
                .set("spark.ui.enabled", "false")
                .set("spark.ui.retainedJobs", "50")
                .set("spark.ui.retainedStages", "50")
                .set("spark.ui.retainedTasks", "500")
                .set("spark.sql.ui.retainedExecutions", "50")

                // Regular cleanup of Spark's unused internal data
                .set("spark.cleaner.periodicGC.interval", "5min")

                // Faster internal serialization
                .set("spark.serializer", "org.apache.spark.serializer.KryoSerializer");

        // SparkSession (getOrCreate returns the same shared session on every call)
        SparkSession spark = SparkSession.builder()
                .config(conf)
                .getOrCreate();
        spark.sparkContext().setLogLevel("WARN");
        return spark;
    }
}
