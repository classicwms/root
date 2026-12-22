package com.tekclover.wms.api.transaction.config.dynamicConfig;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.beans.PropertyVetoException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(basePackages = "com.tekclover.wms.api.transaction",entityManagerFactoryRef = "entityManager", transactionManagerRef = "multiTransactionManager")
public class DataSourceConfig {

    @Bean
    public DataSource dataSource() {

        DataSource wk = wkDataSource();
        DataSource mdu = mduDataSource();
        DataSource cmp = cmpDataSource();
        DataSource chn = chnDataSource();
        DataSource vga = vgaDataSource();
        DataSource ccl = cclDataSource();
        DataSource hyd = hydDataSource();
        DataSource ahm = ahmDataSource();
        DataSource mub = mubDataSource();
        DataSource ngp1 = ngp1DataSource();
        DataSource ngp2 = ngp2DataSource();
        DataSource mys = mysDataSource();
        DataSource knp = knpDataSource();
        DataSource ctc = ctcDataSource();
        DataSource bdg = bdgDataSource();
        DataSource pune = puneDataSource();


        Map<Object, Object> targetDataSources = new HashMap<>();
        targetDataSources.put("WK", wk);
        targetDataSources.put("MDU", mdu);
        targetDataSources.put("CMP", cmp);
        targetDataSources.put("CHN", chn);
        targetDataSources.put("VGA", vga);
        targetDataSources.put("CCL", ccl);
        targetDataSources.put("HYD", hyd);
        targetDataSources.put("AHM", ahm);
        targetDataSources.put("MUB", mub);
        targetDataSources.put("NGP1", ngp1);
        targetDataSources.put("NGP2", ngp2);
        targetDataSources.put("MYS", mys);
        targetDataSources.put("KNP", knp);
        targetDataSources.put("CTC", ctc);
        targetDataSources.put("BDG", bdg);
        targetDataSources.put("PUNE", pune);


        DynamicDataSource ds = new DynamicDataSource();
        ds.setTargetDataSources(targetDataSources);
        ds.setDefaultTargetDataSource(wk); // reuse same pool

        return ds;

//        Map<Object, Object> targetDataSources = new HashMap<>();
//        targetDataSources.put("WK", wkDataSource());
//        targetDataSources.put("MDU", mduDataSource());
//        targetDataSources.put("CMP", cmpDataSource());
//
//        DynamicDataSource ds = new DynamicDataSource();
//        ds.setTargetDataSources(targetDataSources);
//        ds.setDefaultTargetDataSource(wkDataSource());
//
//        return ds;
    }

    private DataSource wkDataSource() {
        return buildDataSource(
                "WK",
                "jdbc:sqlserver://10.10.6.49;databaseName=WMS_WK",
                "sa",
                "PeNw7BcPqLH3C6p57x6lYx"
        );
    }
    private DataSource mduDataSource() {
        return buildDataSource(
                "MDU",
                "jdbc:sqlserver://10.20.0.34;databaseName=WMS_WK_PRD",
                "sa",
                "JpMeGBR84nxvyJx6EPpoOsL8M"
        );
    }

    private DataSource cmpDataSource() {
        return buildDataSource(
                "CMP",
                "jdbc:sqlserver://10.20.0.19;databaseName=WMS_CBE",
                "sa",
                "TvHcGBR84nxvyJx6EPpoOsL5V"
        );
    }

    private DataSource chnDataSource() {
        return buildDataSource(
                "CHN",
                "jdbc:sqlserver://5xOluTfQ6JYa3E5vvFQX;databaseName=WMS_CHN",
                "sa",
                "5xOluTfQ6JYa3E5vvFQX"
        );
    }

    private DataSource vgaDataSource() {
        return buildDataSource(
                "VGA",
                "jdbc:sqlserver://10.20.0.34;databaseName=WMS_VGA",
                "sa",
                "JpMeGBR84nxvyJx6EPpoOsL8M"
        );
    }

    private DataSource cclDataSource() {
        return buildDataSource(
                "CCL",
                "jdbc:sqlserver://10.20.0.19;databaseName=WMS_CCL",
                "sa",
                "TvHcGBR84nxvyJx6EPpoOsL5V"
        );
    }

    private DataSource hydDataSource() {
        return buildDataSource(
                "HYD",
                "jdbc:sqlserver://10.20.0.34;databaseName=WMS_HYD",
                "sa",
                "JpMeGBR84nxvyJx6EPpoOsL8M"
        );
    }

    private DataSource ahmDataSource() {
        return buildDataSource(
                "AHM",
                "jdbc:sqlserver://10.20.0.34;databaseName=WMS_AHM",
                "sa",
                "JpMeGBR84nxvyJx6EPpoOsL8M"
        );
    }

    private DataSource mubDataSource() {
        return buildDataSource(
                "MUB",
                "jdbc:sqlserver://10.10.10.61;databaseName=WMS_MUB",
                "sa",
                "4V7lOXaxgAi3i6mgJL7qBUSPM"
        );
    }

    private DataSource ngp1DataSource() {
        return buildDataSource(
                "NGP1",
                "jdbc:sqlserver://10.10.8.10;databaseName=WMS_NGP1",
                "sa",
                "6U8KGDw2JoioVlEyx4926cP"
        );
    }

    private DataSource ngp2DataSource() {
        return buildDataSource(
                "NGP2",
                "jdbc:sqlserver://10.10.10.61;databaseName=WMS_NGP2",
                "sa",
                "4V7lOXaxgAi3i6mgJL7qBUSPM"
        );
    }

    private DataSource mysDataSource() {
        return buildDataSource(
                "MYS",
                "jdbc:sqlserver://10.20.0.34;databaseName=WMS_MYS",
                "sa",
                "JpMeGBR84nxvyJx6EPpoOsL8M"
        );
    }

    private DataSource knpDataSource() {
        return buildDataSource(
                "KNP",
                "jdbc:sqlserver://10.10.6.49;databaseName=WMS_KNP",
                "sa",
                "PeNw7BcPqLH3C6p57x6lYx"
        );
    }


    private DataSource ctcDataSource() {
        return buildDataSource(
                "CTC",
                "jdbc:sqlserver://10.20.0.19;databaseName=WMS_CTC",
                "sa",
                "TvHcGBR84nxvyJx6EPpoOsL5V"
        );
    }

    private DataSource bdgDataSource() {
        return buildDataSource(
                "BDG",
                "jdbc:sqlserver://10.20.0.34;databaseName=WMS_BDG",
                "sa",
                "JpMeGBR84nxvyJx6EPpoOsL8M"
        );
    }

    private DataSource puneDataSource() {
        return buildDataSource(
                "PUNE",
                "jdbc:sqlserver://10.10.10.61;databaseName=WMS_PUNE",
                "sa",
                "4V7lOXaxgAi3i6mgJL7qBUSPM"
        );
    }

    private DataSource buildDataSource(String poolName, String jdbcUrl, String username, String password) {

        HikariConfig config = new HikariConfig();
        config.setPoolName("HIKARI-" + poolName);
        config.setDriverClassName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(username);
        config.setPassword(password);
//        config.setUsername("sa");
//        config.setPassword("PeNw7BcPqLH3C6p57x6lYx");

        // SAFE POOL SIZE (PER DB)
        config.setMaximumPoolSize(25); //
        config.setMinimumIdle(10); //
        config.setConnectionTimeout(70000);
        config.setIdleTimeout(300000);
        config.setMaxLifetime(1800000);
//        config.setAutoCommit(false);
//        config.setLeakDetectionThreshold(30000); //

        // SQL Server recommended
        config.addDataSourceProperty("encrypt", "false");
        config.addDataSourceProperty("trustServerCertificate", "true");

        return new HikariDataSource(config);
    }

    // ================= ENTITY MANAGER =================
    @Bean(name = "entityManager")
    public LocalContainerEntityManagerFactoryBean entityManager() {

        LocalContainerEntityManagerFactoryBean emf =
                new LocalContainerEntityManagerFactoryBean();

        emf.setDataSource(dataSource());
        emf.setPackagesToScan("com.tekclover.wms.api.transaction.model");
        emf.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        emf.setJpaProperties(hibernateProperties());

        return emf;
    }

    @Bean(name = "multiTransactionManager")
    public PlatformTransactionManager transactionManager() {
        JpaTransactionManager tm = new JpaTransactionManager();
        tm.setEntityManagerFactory(entityManager().getObject());
        return tm;
    }

    // ================= HIBERNATE PROPS =================
    private Properties hibernateProperties() {
        Properties props = new Properties();
        props.put("hibernate.dialect", "org.hibernate.dialect.SQLServer2012Dialect");
        props.put("hibernate.show_sql", "false");
        props.put("hibernate.format_sql", "false");
        props.put("hibernate.jdbc.batch_size", "50");
        props.put("hibernate.order_inserts", "true");
        props.put("hibernate.order_updates", "true");
        return props;
    }


}
