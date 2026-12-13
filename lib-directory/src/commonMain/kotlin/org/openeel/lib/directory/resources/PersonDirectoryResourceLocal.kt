package org.openeel.lib.directory.resources

import org.openeel.lib.directory.model.Person
import org.openeel.lib.directory.LocalModelDataSource

interface PersonDirectoryResourceLocal: PersonDirectoryResource, LocalModelDataSource<Person> {

    override fun isReadOnly(): Boolean = false
}
