package org.openeel.lib.directory.resources

import org.openeel.lib.directory.model.Invite2
import org.openeel.lib.directory.LocalModelDataSource

interface InviteResourceLocal: InviteResource, LocalModelDataSource<Invite2>
