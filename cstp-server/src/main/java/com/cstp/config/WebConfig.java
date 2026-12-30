package com.cstp.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/** 本地文件静态访问：/upload/** -> data 根目录（avatar/、goods/ 为其子目录）。 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String dataDir;

    public WebConfig(@Value("${cstp.upload.data-dir:${user.dir}/data}") String dataDir) {
        this.dataDir = dataDir;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Path.of(dataDir).toUri().toString();
        registry.addResourceHandler("/upload/**").addResourceLocations(location);
    }
}
