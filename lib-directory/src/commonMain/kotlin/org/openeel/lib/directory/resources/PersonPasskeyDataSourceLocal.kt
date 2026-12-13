package org.openeel.lib.directory.resources

import org.openeel.lib.directory.LocalModelDataSource
import org.openeel.lib.directory.model.PersonPasskey

interface PersonPasskeyDataSourceLocal: PersonPasskeyDataSource, LocalModelDataSource<PersonPasskey>
