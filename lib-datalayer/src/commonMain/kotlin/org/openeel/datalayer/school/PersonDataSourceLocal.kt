package org.openeel.datalayer.school

import org.openeel.lib.directory.model.Person
import org.openeel.lib.directory.LocalModelDataSource
import org.openeel.lib.directory.resources.PersonDirectoryResource

interface PersonDataSourceLocal: PersonDirectoryResource, LocalModelDataSource<Person> {

    override fun isReadOnly(): Boolean = false
}
