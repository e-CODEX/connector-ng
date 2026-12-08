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

import jakarta.servlet.ServletRequest;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.web.multipart.MultipartRequest;
import org.springframework.web.servlet.support.ExtendedServletRequestDataBinder;
import org.springframework.web.util.WebUtils;

/**
 * Binds a multipart request to a record whose nested records hold only files.
 *
 * <p>To build a nested record, Spring first looks for request values below its name. It only looks
 * at the request parameters, not at the files of a multipart request, so a nested record whose
 * values are all files is never built: the request fails with a binding error, unless it also sends
 * a plain parameter below the same name.
 *
 * <p>This binder adds the names of the files to the names it looks at, and leaves everything else
 * to Spring.
 */
public class MultipartAwareServletRequestDataBinder extends ExtendedServletRequestDataBinder {
    /**
     * Creates a binder.
     *
     * @param target     the object to bind onto, or {@code null} if the binder is only used to
     *                   convert a plain value
     * @param objectName the name of the target object
     */
    public MultipartAwareServletRequestDataBinder(Object target, String objectName) {
        super(target, objectName);
    }

    @Override
    public void construct(ServletRequest request) {
        var resolver = createValueResolver(request);
        var multipartRequest = WebUtils.getNativeRequest(request, MultipartRequest.class);

        construct(new ValueResolver() {
            @Override
            public Object resolveValue(String name, Class<?> type) {
                return resolver.resolveValue(name, type);
            }

            @Override
            public Set<String> getNames() {
                var names = new LinkedHashSet<>(resolver.getNames());

                if (multipartRequest != null) {
                    names.addAll(multipartRequest.getMultiFileMap().keySet());
                }

                return names;
            }
        });
    }
}
