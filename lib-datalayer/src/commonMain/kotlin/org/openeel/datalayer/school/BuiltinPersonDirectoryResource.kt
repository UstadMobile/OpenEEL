package org.openeel.datalayer.school

import org.openeel.lib.directory.model.Person
import org.openeel.lib.directory.resources.PersonDirectoryResource
import org.openeel.datalayer.shared.WritableDataSource

interface BuiltinPersonDirectoryResource: PersonDirectoryResource, WritableDataSource<Person> {

    override fun isReadOnly(): Boolean = false

    companion object {

        const val ENDPOINT_NAME = "person"


    }

}
