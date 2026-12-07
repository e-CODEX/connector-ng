/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.query.stats.report.summary;

import java.util.List;

/**
 * Represents the message reporting data for a single calendar year.
 *
 * @param year   the calendar year
 * @param months the monthly reports for the year, typically ordered by month
 */
public record YearReportSummary(
        int year,
        List<MonthReportSummary> months
) {
}
