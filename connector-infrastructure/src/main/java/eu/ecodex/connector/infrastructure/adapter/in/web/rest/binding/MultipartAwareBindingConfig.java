/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.binding;

import java.util.List;
import org.springframework.boot.webmvc.autoconfigure.WebMvcRegistrations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.ServletRequestDataBinder;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.annotation.InitBinderDataBinderFactory;
import org.springframework.web.method.support.InvocableHandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;
import org.springframework.web.servlet.mvc.method.annotation.ServletRequestDataBinderFactory;

/**
 * Makes Spring MVC bind multipart requests with {@link MultipartAwareServletRequestDataBinder}.
 */
@Configuration(proxyBeanMethods = false)
public class MultipartAwareBindingConfig {
    /**
     * Registers a request mapping handler adapter whose binders see the files of a multipart
     * request when they look for the values of a nested record.
     *
     * @return the registrations
     */
    @Bean
    public WebMvcRegistrations multipartAwareBindingRegistrations() {
        return new WebMvcRegistrations() {
            @Override
            public RequestMappingHandlerAdapter getRequestMappingHandlerAdapter() {
                return new RequestMappingHandlerAdapter() {
                    @Override
                    protected InitBinderDataBinderFactory createDataBinderFactory(
                        List<InvocableHandlerMethod> binderMethods) {
                        return new ServletRequestDataBinderFactory(
                            binderMethods, getWebBindingInitializer()) {
                            @Override
                            protected ServletRequestDataBinder createBinderInstance(
                                Object target, String objectName, NativeWebRequest request) {
                                return new MultipartAwareServletRequestDataBinder(
                                    target, objectName);
                            }
                        };
                    }
                };
            }
        };
    }
}
