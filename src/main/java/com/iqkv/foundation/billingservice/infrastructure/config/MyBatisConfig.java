package com.iqkv.foundation.billingservice.infrastructure.config;

import java.util.UUID;
import javax.sql.DataSource;

import com.iqkv.foundation.mybatis.util.UuidTypeHandler;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * MyBatis configuration: registers type handlers and configures mapper locations.
 */
@Configuration
@MapperScan(
    basePackages = {
        "com.iqkv.foundation.billingservice.plan",
        "com.iqkv.foundation.billingservice.settings",
        "com.iqkv.foundation.billingservice.subscription",
        "com.iqkv.foundation.billingservice.tenancy",
        "com.iqkv.foundation.billingservice.usage",
        "com.iqkv.foundation.billingservice.userbilling",
        "com.iqkv.foundation.billingservice.webhook"
    },
    annotationClass = Mapper.class
)
public class MyBatisConfig {

  @Bean
  public SqlSessionFactory sqlSessionFactory(final DataSource dataSource) throws Exception {
    final SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
    factory.setDataSource(dataSource);
    factory.setMapperLocations(
        new PathMatchingResourcePatternResolver()
            .getResources("classpath:mappers/**/*.xml")
    );

    final org.apache.ibatis.session.Configuration config =
        new org.apache.ibatis.session.Configuration();
    config.setMapUnderscoreToCamelCase(true);
    config.getTypeHandlerRegistry().register(UUID.class, UuidTypeHandler.class);
    factory.setConfiguration(config);

    return factory.getObject();
  }
}
