package org.openeel.datalayer.school

import org.openeel.datalayer.school.model.Report
import org.openeel.lib.directory.LocalModelDataSource

interface ReportDataSourceLocal: ReportDataSource, LocalModelDataSource<Report>
