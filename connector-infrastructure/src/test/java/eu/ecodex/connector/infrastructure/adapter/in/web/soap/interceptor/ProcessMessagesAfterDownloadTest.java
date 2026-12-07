/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.soap.interceptor;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import eu.ecodex.connector.application.port.api.transport.ConnectorSetMessagesTransportStepToPull;
import java.util.ArrayList;
import java.util.List;
import org.apache.cxf.interceptor.Fault;
import org.apache.cxf.message.Message;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ProcessMessagesAfterDownload")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
class ProcessMessagesAfterDownloadTest {
    private final ConnectorSetMessagesTransportStepToPull service =
        mock(ConnectorSetMessagesTransportStepToPull.class);

    @Test
    void should_pull_only_the_steps_of_the_response() {
        var identifiers = List.of("step-1", "step-2");

        new ProcessMessagesAfterDownload("backend", identifiers, service)
            .handleMessage(mock(Message.class));

        verify(service).execute("backend", identifiers);
    }

    @Test
    void should_not_be_changed_by_the_list_it_was_given() {
        var identifiers = new ArrayList<>(List.of("step-1"));
        var interceptor = new ProcessMessagesAfterDownload("backend", identifiers, service);
        identifiers.add("step-2");

        interceptor.handleMessage(mock(Message.class));

        verify(service).execute("backend", List.of("step-1"));
    }

    @Test
    void should_report_a_fault_when_the_steps_cannot_be_updated() {
        doThrow(new IllegalStateException("database down")).when(service).execute(any(), any());
        var interceptor = new ProcessMessagesAfterDownload("backend", List.of("step-1"), service);

        assertThatThrownBy(() -> interceptor.handleMessage(mock(Message.class)))
            .isInstanceOf(Fault.class);
    }
}
