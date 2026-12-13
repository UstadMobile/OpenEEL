package org.openeel.lib.directory.resources

import org.openeel.lib.directory.model.PersonPassword
import org.openeel.lib.directory.LocalModelDataSource

interface PersonPasswordDataSourceLocal: PersonPasswordDataSource, LocalModelDataSource<PersonPassword>
