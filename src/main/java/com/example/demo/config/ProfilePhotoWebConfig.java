package com.example.demo.config;

import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ProfilePhotoWebConfig implements WebMvcConfigurer {

    @Value("${app.upload.profile-dir:uploads/profile-photos}")
    private String profilePhotoDirectory;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        Path uploadPath = Paths.get(profilePhotoDirectory)
                .toAbsolutePath()
                .normalize();

        registry.addResourceHandler("/uploads/profile-photos/**")
                .addResourceLocations(uploadPath.toUri().toString());
    }
}