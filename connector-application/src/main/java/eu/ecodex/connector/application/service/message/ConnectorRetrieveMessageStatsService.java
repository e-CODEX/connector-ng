/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.message;

import eu.ecodex.connector.application.port.api.message.ConnectorRetrieveMessageStats;
import eu.ecodex.connector.application.port.query.filter.ConnectorDateRangeFilter;
import eu.ecodex.connector.application.port.query.stats.ConnectorMessageStats;
import eu.ecodex.connector.application.port.spi.ConnectorMessageStatsRepository;
import lombok.NonNull;
import org.springframework.stereotype.Service;

/**
 * Default implementation of {@link ConnectorRetrieveMessageStats}.
 */
@Service
public class ConnectorRetrieveMessageStatsService implements ConnectorRetrieveMessageStats {
    private final ConnectorMessageStatsRepository statsRepository;

    public ConnectorRetrieveMessageStatsService(ConnectorMessageStatsRepository statsRepository) {
        this.statsRepository = statsRepository;
    }

    @Override
    public ConnectorMessageStats execute(
        @NonNull ConnectorDateRangeFilter dateFilter,
        String businessDomain) {
        return statsRepository.findAll(dateFilter, businessDomain);
    }
}
