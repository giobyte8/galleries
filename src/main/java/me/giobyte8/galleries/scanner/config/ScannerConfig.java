package me.giobyte8.galleries.scanner.config;

import me.giobyte8.galleries.scanner.config.properties.Neo4jProps;
import org.neo4j.driver.AuthToken;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Config;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.neo4j.autoconfigure.ConfigBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ScannerConfig {

    private final Neo4jProps neo4jProps;

    public ScannerConfig(Neo4jProps neo4jProps) {
        this.neo4jProps = neo4jProps;
    }

    @Bean( destroyMethod = "")
    public Driver neo4jDriver(
            ObjectProvider<ConfigBuilderCustomizer> configBuilderCustomizers
    ) {
        AuthToken auth = AuthTokens.basic(
                neo4jProps.getUsername(),
                neo4jProps.getPassword()
        );

        var configBuilder = Config.builder();
        configBuilderCustomizers.orderedStream()
                .forEach(customizer -> customizer.customize(configBuilder));

        Driver driver = GraphDatabase.driver(
                neo4jProps.getUri(),
                auth,
                configBuilder.build()
        );
        driver.verifyConnectivity();

        return driver;
    }
}
