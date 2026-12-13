package org.openeel.lib.directory.resources

import org.openeel.lib.directory.model.PersonQrBadge
import org.openeel.lib.directory.LocalModelDataSource

interface PersonQrCodeBadgeDataSourceLocal: PersonQrBadgeDataSource, LocalModelDataSource<PersonQrBadge>