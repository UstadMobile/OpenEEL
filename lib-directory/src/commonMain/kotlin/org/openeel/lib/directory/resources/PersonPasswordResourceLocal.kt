package org.openeel.lib.directory.resources

import org.openeel.lib.directory.model.PersonPassword
import org.openeel.lib.directory.LocalModelDataSource

interface PersonPasswordResourceLocal: PersonPasswordResource, LocalModelDataSource<PersonPassword>
