
package org.openeel


import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import com.ustadmobile.core.domain.storage.GetOfflineStorageOptionsUseCase
import com.ustadmobile.libcache.CachePathsProvider
import com.ustadmobile.libcache.UstadCache
import com.ustadmobile.libcache.UstadCacheBuilder
import com.ustadmobile.libcache.connectivitymonitor.ConnectivityMonitor
import com.ustadmobile.libcache.connectivitymonitor.ConnectivityMonitorAndroid
import com.ustadmobile.libcache.db.ClearNeighborsCallback
import com.ustadmobile.libcache.db.UstadCacheDb
import com.ustadmobile.libcache.db.migrations.addCacheDbMigrations
import com.ustadmobile.libcache.downloader.EnqueueRunDownloadJobUseCase
import com.ustadmobile.libcache.downloader.EnqueueRunDownloadJobUseCaseAndroid
import com.ustadmobile.libcache.downloader.PinPublicationPrepareUseCase
import com.ustadmobile.libcache.downloader.RunDownloadJobUseCase
import com.ustadmobile.libcache.downloader.RunDownloadJobUseCaseImpl
import com.ustadmobile.libcache.logging.NapierLoggingAdapter
import com.ustadmobile.libcache.okhttp.UstadCacheInterceptor
import com.ustadmobile.libcache.webview.OkHttpWebViewClient
import io.github.aakira.napier.Napier
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.Url
import io.ktor.serialization.kotlinx.json.json
import io.michaelrocks.libphonenumber.android.PhoneNumberUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import nl.adaptivity.xmlutil.serialization.XML
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.openeel.app.BuildConfig
import org.openeel.app.domain.e2eartifactupload.GetDbFilesForE2EArtifactUploadUseCaseAndroid
import org.openeel.callback.AddDirectoriesFromPropertiesUseCase
import org.openeel.callback.AddSchoolDirectoryCallback
import org.openeel.callback.migrate6to8AddDirectories
import org.openeel.credentials.passkey.CheckPasskeySupportUseCase
import org.openeel.credentials.passkey.CheckPasskeySupportUseCaseAndroidImpl
import org.openeel.credentials.passkey.CreatePasskeyUseCase
import org.openeel.credentials.passkey.CreatePasskeyUseCaseAndroidChannelHost
import org.openeel.credentials.passkey.CreatePasskeyUseCaseAndroidImpl
import org.openeel.credentials.passkey.GetCredentialUseCase
import org.openeel.credentials.passkey.GetCredentialUseCaseAndroidImpl
import org.openeel.credentials.passkey.VerifyDomainUseCase
import org.openeel.credentials.passkey.VerifyDomainUseCaseImpl
import org.openeel.credentials.passkey.password.SavePasswordUseCase
import org.openeel.credentials.passkey.request.CreatePublicKeyCredentialCreationOptionsJsonUseCase
import org.openeel.credentials.passkey.request.CreatePublicKeyCredentialRequestOptionsJsonUseCase
import org.openeel.credentials.passkey.request.EncodeUserHandleUseCase
import org.openeel.credentials.passkey.request.GetPasskeyProviderInfoUseCase
import org.openeel.credentials.password.SavePasswordUseCaseAndroidImpl
import org.openeel.datalayer.AuthTokenProvider
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.datalayer.SchoolDataSource
import org.openeel.datalayer.SchoolDataSourceLocal
import org.openeel.datalayer.SchoolDirectoryDataSource
import org.openeel.datalayer.UidNumberMapper
import org.openeel.datalayer.db.APP_MIGRATION_8_9_CLIENT
import org.openeel.datalayer.db.OpenEelDirectoryDb
import org.openeel.datalayer.db.SchoolDataSourceDb
import org.openeel.datalayer.db.SchoolDatabase
import org.openeel.datalayer.db.SchoolDirectoryDataSourceDb
import org.openeel.datalayer.db.SchoolDirectoryDatabase
import org.openeel.datalayer.db.addCommonMigrations
import org.openeel.datalayer.db.networkvalidation.ExtendedDataSourceValidationHelperImpl
import org.openeel.datalayer.db.school.auth.GetAuthenticatedPersonUseCase
import org.openeel.datalayer.db.school.auth.GetAuthenticatedXapiAgentsUseCaseDbImpl
import org.openeel.datalayer.db.school.auth.GetXapiAuthorityActorUseCaseDbImpl
import org.openeel.datalayer.db.school.domain.CheckPersonPermissionUseCaseDbImpl
import org.openeel.datalayer.db.school.opds.OpdsFeedDataSourceDb
import org.openeel.datalayer.db.school.opds.OpdsPublicationDataSourceDb
import org.openeel.datalayer.db.school.opds.crawlpublications.CrawlPublicationQueueDbImpl
import org.openeel.datalayer.db.school.writequeue.RemoteWriteQueueDbImpl
import org.openeel.datalayer.db.school.xapi.XapiResourceDb
import org.openeel.datalayer.db.school.xapi.writequeue.XapiRemoteWriteQueueDbImpl
import org.openeel.datalayer.db.shared.PullSyncTrackerDbImpl
import org.openeel.datalayer.ext.useTokenProvider
import org.openeel.datalayer.http.SchoolDataSourceHttpClient
import org.openeel.datalayer.http.SchoolDirectoryDataSourceHttp
import org.openeel.datalayer.http.ext.schoolDirectoryEntryOrNull
import org.openeel.datalayer.http.school.opds.OpdsFeedDataSourceHttpClient
import org.openeel.datalayer.http.school.opds.OpdsPublicationDataSourceHttpClient
import org.openeel.datalayer.http.school.xapi.XapiResourceHttpClient
import org.openeel.datalayer.networkvalidation.ExtendedDataSourceValidationHelper
import org.openeel.datalayer.repository.OpenEelDirectoryRepository
import org.openeel.datalayer.repository.SchoolDataSourceRepository
import org.openeel.datalayer.repository.SchoolDirectoryResourceRepository
import org.openeel.datalayer.repository.opds.OpdsFeedActivityProfileMediator
import org.openeel.datalayer.repository.opds.OpdsFeedDataSourceRepository
import org.openeel.datalayer.repository.opds.OpdsPublicationDataSourceRepository
import org.openeel.datalayer.repository.school.opds.crawlpublications.EnqueueCrawlPublicationCollectionUseCaseAndroidImpl
import org.openeel.datalayer.repository.school.pullsync.EnqueueRunPullSyncUseCaseAndroidImpl
import org.openeel.datalayer.repository.school.pullsync.RunPullSyncUseCase
import org.openeel.datalayer.repository.school.qrbadge.EnqueueSavePersonQrBadgeUseCaseAndroidImpl
import org.openeel.datalayer.repository.school.qrbadge.SavePersonQrBadgeUseCase
import org.openeel.datalayer.repository.school.writequeue.DrainRemoteWriteQueueUseCase
import org.openeel.datalayer.repository.school.writequeue.EnqueueDrainRemoteWriteQueueUseCaseAndroidImpl
import org.openeel.datalayer.repository.school.writequeue.EnqueueDrainXapiRemoteWriteQueueUseCaseAndroidImpl
import org.openeel.datalayer.repository.school.xapi.XapiResourceRepository
import org.openeel.datalayer.respect.model.KeycloakDirectoryConfig
import org.openeel.datalayer.respect.model.OpenEELDirectoryConfig
import org.openeel.datalayer.respect.model.SchoolDirectoryEntry
import org.openeel.datalayer.school.domain.CheckPersonPermissionUseCase
import org.openeel.datalayer.school.domain.GetWritableRolesListUseCase
import org.openeel.datalayer.school.domain.GetWritableRolesListUseCaseImpl
import org.openeel.datalayer.school.opds.OpdsFeedDataSource
import org.openeel.datalayer.school.opds.OpdsFeedDataSourceLocal
import org.openeel.datalayer.school.opds.OpdsPublicationDataSource
import org.openeel.datalayer.school.opds.OpdsPublicationDataSourceLocal
import org.openeel.datalayer.school.opds.crawlpublications.CrawlPublicationCollectionsUseCase
import org.openeel.datalayer.school.opds.crawlpublications.CrawlPublicationQueue
import org.openeel.datalayer.school.opds.crawlpublications.EnqueueCrawlPublicationCollectionUseCase
import org.openeel.datalayer.school.writequeue.EnqueueDrainRemoteWriteQueueUseCase
import org.openeel.datalayer.school.writequeue.EnqueueRunPullSyncUseCase
import org.openeel.datalayer.school.writequeue.EnqueueSavePersonQrBadgeUseCase
import org.openeel.datalayer.school.writequeue.RemoteWriteQueue
import org.openeel.datalayer.schooldirectory.SchoolDirectoryResourceLocal
import org.openeel.datalayer.shared.XXHashUidNumberMapper
import org.openeel.datalayer.shared.pullsync.PullSyncTracker
import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.OpenEelDirectoryLocal
import org.openeel.lib.directory.keycloak.KeycloakPersonDirectoryResource
import org.openeel.lib.directory.openeel.http.OpenEelDirectoryHttpClient
import org.openeel.lib.directory.resources.PersonDirectoryResource
import org.openeel.lib.primarykeygen.PrimaryKeyGenerator
import org.openeel.lib.xapi.XapiResourceProvider
import org.openeel.lib.xapi.auth.GetAuthenticatedXapiAgentsUseCase
import org.openeel.lib.xapi.auth.GetXapiAuthorityActorUseCase
import org.openeel.lib.xapi.nanohttpd.XapiNanoHttpdApp
import org.openeel.lib.xapi.remotewritequeue.DrainXapiRemoteWriteQueueUseCase
import org.openeel.lib.xapi.remotewritequeue.EnqueueDrainXapiRemoteWriteQueueUseCase
import org.openeel.lib.xapi.remotewritequeue.XapiRemoteWriteQueue
import org.openeel.lib.xapi.resources.XapiResource
import org.openeel.lib.xapi.resources.local.XapiResourceLocal
import org.openeel.libutil.ext.sanitizedForFilename
import org.openeel.libxxhash.XXHasher64Factory
import org.openeel.libxxhash.XXStringHasher
import org.openeel.libxxhash.jvmimpl.XXHasher64FactoryCommonJvm
import org.openeel.libxxhash.jvmimpl.XXStringHasherCommonJvm
import org.openeel.shared.domain.account.AppAccountManager
import org.openeel.shared.domain.account.TokenManager
import org.openeel.shared.domain.account.UserAccount
import org.openeel.shared.domain.account.UserAccountSchoolScopeLink
import org.openeel.shared.domain.account.authenticatepassword.AuthenticatePasswordUseCase
import org.openeel.shared.domain.account.authwithopenid.GetTokenAndUserProfileWithOpenIdUseCase
import org.openeel.shared.domain.account.authwithopenid.LaunchOpenIdAuthorizationUseCase
import org.openeel.shared.domain.account.child.AddChildAccountUseCase
import org.openeel.shared.domain.account.child.AddChildAccountUseCaseClient
import org.openeel.shared.domain.account.gettokenanduser.GetTokenAndUserProfileWithCredentialUseCase
import org.openeel.shared.domain.account.gettokenanduser.GetTokenAndUserProfileWithCredentialUseCaseClient
import org.openeel.shared.domain.account.invite.ApproveOrDeclineInviteRequestUseCase
import org.openeel.shared.domain.account.invite.GetInviteInfoUseCase
import org.openeel.shared.domain.account.invite.GetInviteInfoUseCaseClient
import org.openeel.shared.domain.account.invite.RedeemInviteUseCase
import org.openeel.shared.domain.account.invite.RedeemInviteUseCaseClient
import org.openeel.shared.domain.account.login.GoToLoginUseCase
import org.openeel.shared.domain.account.passkey.EncodeUserHandleUseCaseImpl
import org.openeel.shared.domain.account.passkey.GetActivePersonPasskeysClient
import org.openeel.shared.domain.account.passkey.GetActivePersonPasskeysUseCase
import org.openeel.shared.domain.account.passkey.GetPasskeyProviderInfoUseCaseImpl
import org.openeel.shared.domain.account.passkey.LoadAaguidJsonUseCase
import org.openeel.shared.domain.account.passkey.LoadAaguidJsonUseCaseAndroid
import org.openeel.shared.domain.account.passkey.RevokePasskeyUseCase
import org.openeel.shared.domain.account.passkey.RevokePasskeyUseCaseClient
import org.openeel.shared.domain.account.passkey.VerifyPasskeyUseCase
import org.openeel.shared.domain.account.setpassword.EncryptPersonPasswordUseCase
import org.openeel.shared.domain.account.setpassword.EncryptPersonPasswordUseCaseImpl
import org.openeel.shared.domain.account.shareddevice.enableshareddevicemode.EnableSharedDeviceModeUseCase
import org.openeel.shared.domain.account.shareddevice.isshareddevice.CheckIsSharedDeviceUseCase
import org.openeel.shared.domain.account.username.UsernameSuggestionUseCase
import org.openeel.shared.domain.account.username.UsernameSuggestionUseCaseClient
import org.openeel.shared.domain.account.username.checkusernameunique.CheckUsernameUniqueUseCase
import org.openeel.shared.domain.account.username.checkusernameunique.CheckUsernameUniqueUseCaseClient
import org.openeel.shared.domain.account.username.filterusername.FilterUsernameUseCase
import org.openeel.shared.domain.account.username.validateusername.ValidateUsernameUseCase
import org.openeel.shared.domain.account.validatepassword.ValidatePasswordUseCase
import org.openeel.shared.domain.account.validateqrbadge.ValidateQrCodeUseCase
import org.openeel.shared.domain.activitycontextjobprocessor.EnqueueActivityContextJobUseCase
import org.openeel.shared.domain.appversioninfo.GetAppVersionInfoUseCase
import org.openeel.shared.domain.appversioninfo.GetAppVersionInfoUseCaseAndroid
import org.openeel.shared.domain.biometric.BiometricAuthUseCase
import org.openeel.shared.domain.biometric.BiometricAuthUseCaseAndroidImpl
import org.openeel.shared.domain.bookmark.AddBookmarkUseCase
import org.openeel.shared.domain.bookmark.RemoveBookmarkUseCase
import org.openeel.shared.domain.catalog.PinOpdsFeedUseCase
import org.openeel.shared.domain.catalog.adaptfeedforcollections.MakePlaylistOpdsFeedUseCase
import org.openeel.shared.domain.catalog.checkcanwritefeedusecase.CheckCanWriteFeedUseCase
import org.openeel.shared.domain.catalog.deleteopdsfeed.DeleteOpdsFeedUseCase
import org.openeel.shared.domain.catalog.makecollectionurl.MakeCollectionUrlUseCase
import org.openeel.shared.domain.catalog.prefetchopdsfeedvisitor.PrefetchOpdsFeedVisitor
import org.openeel.shared.domain.catalog.saveopdsfeed.SaveOpdsFeedUseCase
import org.openeel.shared.domain.catalog.unpinopdsfeedusecase.UnpinOpdsFeedUseCase
import org.openeel.shared.domain.clipboard.SetClipboardStringUseCase
import org.openeel.shared.domain.clipboard.SetClipboardStringUseCaseAndroid
import org.openeel.shared.domain.crawlpublicationsforuser.CrawlPublicationsForUserUseCase
import org.openeel.shared.domain.crawlpublicationsforuser.EnqueueCrawlPublicationForUserUseCase
import org.openeel.shared.domain.crawlpublicationsforuser.EnqueueCrawlPublicationForUserUseCaseAndroidImpl
import org.openeel.shared.domain.createclass.CreateClassUseCase
import org.openeel.shared.domain.createlink.CreateInviteLinkUseCase
import org.openeel.shared.domain.devmode.GetDevModeEnabledUseCase
import org.openeel.shared.domain.devmode.SetDevModeEnabledUseCase
import org.openeel.shared.domain.e2eartifactupload.E2EArtifactUploadUseCase
import org.openeel.shared.domain.e2eartifactupload.E2EArtifactUploadUseCaseClient
import org.openeel.shared.domain.e2eartifactupload.GetDbFilesForE2EArtifactUploadUseCase
import org.openeel.shared.domain.enrollments.UpdateClazzStudentXapiGroupUseCase
import org.openeel.shared.domain.externallink.ExtractWebPageMetadataUseCase
import org.openeel.shared.domain.externallink.ExtractWebPageMetadataUseCaseAndroid
import org.openeel.shared.domain.geolookup.GetCountryForUrlUseCase
import org.openeel.shared.domain.geolookup.GetCountryForUrlUseCaseImpl
import org.openeel.shared.domain.getdeviceinfo.GetDeviceInfoUseCase
import org.openeel.shared.domain.getdeviceinfo.GetDeviceInfoUseCaseAndroid
import org.openeel.shared.domain.geticonforxapiactivity.GetPublicationForXapiActivityUseCase
import org.openeel.shared.domain.getlanguageendonym.GetLanguageEndonymUseCase
import org.openeel.shared.domain.getwarnings.GetWarningsUseCase
import org.openeel.shared.domain.getwarnings.GetWarningsUseCaseAndroid
import org.openeel.shared.domain.launchapp.GetAndroidPackageIdForLaunchableAppUseCase
import org.openeel.shared.domain.launchapp.LaunchAppUseCase
import org.openeel.shared.domain.launchapp.LaunchAppUseCaseAndroid
import org.openeel.shared.domain.launchapp.getlaunchoptionsforpublication.GetLaunchOptionsForPublicationUseCase
import org.openeel.shared.domain.launchapp.getxapilaunchparams.GetXapiLaunchParamsUseCase
import org.openeel.shared.domain.launchapp.getxapilaunchparams.GetXapiLaunchParamsUseCaseAndroid
import org.openeel.shared.domain.launchapp.gotoappstore.GoToAppStoreUseCase
import org.openeel.shared.domain.launchapp.gotoappstore.GoToAppStoreUseCaseAndroid
import org.openeel.shared.domain.launchapp.openpublication.OpenPublicationUseCase
import org.openeel.shared.domain.launchers.LaunchSendWhatsAppUseCase
import org.openeel.shared.domain.launchers.LaunchSendWhatsAppUseCaseAndroid
import org.openeel.shared.domain.launchers.OpenExternalLinkUseCaseAndroid
import org.openeel.shared.domain.license.GetLicenseLabelUseCase
import org.openeel.shared.domain.license.GetLicenseLabelUseCaseAndroid
import org.openeel.shared.domain.navigation.deeplink.CustomDeepLinkToUrlUseCase
import org.openeel.shared.domain.navigation.deeplink.InitDeepLinkUriProviderUseCase
import org.openeel.shared.domain.navigation.deeplink.InitDeepLinkUriProviderUseCaseAndroid
import org.openeel.shared.domain.navigation.deeplink.UrlToCustomDeepLinkUseCase
import org.openeel.shared.domain.navigation.deferreddeeplink.GetDeferredDeepLinkUseCase
import org.openeel.shared.domain.navigation.deferreddeeplink.GetDeferredDeepLinkUseCaseAndroid
import org.openeel.shared.domain.navigation.onaccountcreated.NavigateOnAccountCreatedUseCase
import org.openeel.shared.domain.navigation.onappstart.NavigateOnAppStartUseCase
import org.openeel.shared.domain.onboarding.ShouldShowOnboardingUseCase
import org.openeel.shared.domain.opds.getxapiactivityid.GetXapiActivityForPublicationUseCase
import org.openeel.shared.domain.openexternallink.OpenExternalLinkUseCase
import org.openeel.shared.domain.permissions.CheckSchoolPermissionsUseCase
import org.openeel.shared.domain.phonenumber.IPhoneNumberUtil
import org.openeel.shared.domain.phonenumber.IPhoneNumberUtilAndroid
import org.openeel.shared.domain.phonenumber.OnClickPhoneNumUseCase
import org.openeel.shared.domain.phonenumber.OnClickPhoneNumberUseCaseAndroid
import org.openeel.shared.domain.phonenumber.PhoneNumValidatorAndroid
import org.openeel.shared.domain.phonenumber.PhoneNumValidatorUseCase
import org.openeel.shared.domain.report.formatter.CreateGraphFormatterUseCase
import org.openeel.shared.domain.report.query.MockRunReportUseCaseClientImpl
import org.openeel.shared.domain.report.query.RunReportUseCase
import org.openeel.shared.domain.school.GetSchoolNameUseCase
import org.openeel.shared.domain.school.LaunchCustomTabUseCase
import org.openeel.shared.domain.school.LaunchCustomTabUseCaseAndroid
import org.openeel.shared.domain.school.LaunchSchoolSelfRegistrationUseCase
import org.openeel.shared.domain.school.SchoolDbPath
import org.openeel.shared.domain.school.SchoolPath
import org.openeel.shared.domain.school.SchoolPrimaryKeyGenerator
import org.openeel.shared.domain.sendinvite.LaunchSendEmailAndroid
import org.openeel.shared.domain.sendinvite.LaunchSendSmsAndroid
import org.openeel.shared.domain.sendinvite.LaunchShareLinkAndroid
import org.openeel.shared.domain.sharelink.LaunchSendEmailUseCase
import org.openeel.shared.domain.sharelink.LaunchSendSmsUseCase
import org.openeel.shared.domain.sharelink.LaunchShareLinkUseCase
import org.openeel.shared.domain.storage.CachePathsProviderAndroid
import org.openeel.shared.domain.storage.GetAndroidSdCardDirUseCase
import org.openeel.shared.domain.storage.GetOfflineStorageOptionsUseCaseAndroid
import org.openeel.shared.domain.storage.GetOfflineStorageSettingUseCase
import org.openeel.shared.domain.urltonavcommand.ResolveUrlToNavCommandUseCase
import org.openeel.shared.domain.usagereporting.GetUsageReportingEnabledUseCase
import org.openeel.shared.domain.usagereporting.GetUsageReportingEnabledUseCaseAndroid
import org.openeel.shared.domain.usagereporting.SetUsageReportingEnabledUseCase
import org.openeel.shared.domain.usagereporting.SetUsageReportingEnabledUseCaseAndroid
import org.openeel.shared.domain.validateemail.ValidateEmailUseCase
import org.openeel.shared.domain.xapi.xapinanohttpd.XapiResourceProviderAndroid
import org.openeel.shared.navigation.NavResultReturner
import org.openeel.shared.navigation.NavResultReturnerImpl
import org.openeel.shared.util.di.SchoolDirectoryEntryScopeId
import org.openeel.shared.util.di.UserAccountScopeId
import org.openeel.shared.viewmodel.acknowledgement.AcknowledgementViewModel
import org.openeel.shared.viewmodel.app.appstate.SnackBarDispatcher
import org.openeel.shared.viewmodel.app.appstate.SnackBarFlowDispatcher
import org.openeel.shared.viewmodel.apps.detail.AppsDetailViewModel
import org.openeel.shared.viewmodel.apps.enterlink.EnterLinkViewModel
import org.openeel.shared.viewmodel.apps.launcher.AppLauncherViewModel
import org.openeel.shared.viewmodel.apps.list.AppListViewModel
import org.openeel.shared.viewmodel.apps.list.DefaultAppCatalog
import org.openeel.shared.viewmodel.assignment.detail.AssignmentDetailViewModel
import org.openeel.shared.viewmodel.assignment.edit.AssignmentEditViewModel
import org.openeel.shared.viewmodel.assignment.list.AssignmentListViewModel
import org.openeel.shared.viewmodel.catalog.bookmark.BookmarkListViewModel
import org.openeel.shared.viewmodel.catalog.opdsfeeddetail.OpdsFeedDetailViewModel
import org.openeel.shared.viewmodel.catalog.opdsfeededit.OpdsFeedEditViewModel
import org.openeel.shared.viewmodel.catalog.opdsfeededitaddlink.OpdsFeedEditAddLinkViewModel
import org.openeel.shared.viewmodel.catalog.opdsfeedlist.OpdsFeedListViewModel
import org.openeel.shared.viewmodel.catalog.opdsfeedlistpinusinglink.OpdsFeedListPinUsingLinkViewModel
import org.openeel.shared.viewmodel.catalog.opdsfeedshare.OpdsFeedShareViewModel
import org.openeel.shared.viewmodel.catalog.opdssearch.OpdsSearchViewModel
import org.openeel.shared.viewmodel.catalog.publicationdetail.PublicationDetailViewModel
import org.openeel.shared.viewmodel.clazz.detail.ClazzDetailViewModel
import org.openeel.shared.viewmodel.clazz.edit.ClazzEditViewModel
import org.openeel.shared.viewmodel.clazz.list.ClazzListViewModel
import org.openeel.shared.viewmodel.enrollment.edit.EnrollmentEditViewModel
import org.openeel.shared.viewmodel.enrollment.list.EnrollmentListViewModel
import org.openeel.shared.viewmodel.manageuser.acceptinvite.AcceptInviteViewModel
import org.openeel.shared.viewmodel.manageuser.accountlist.AccountListViewModel
import org.openeel.shared.viewmodel.manageuser.enterinvitecode.EnterInviteCodeViewModel
import org.openeel.shared.viewmodel.manageuser.enterpasswordsignup.EnterPasswordSignupViewModel
import org.openeel.shared.viewmodel.manageuser.getstarted.GetStartedViewModel
import org.openeel.shared.viewmodel.manageuser.howpasskeywork.HowPasskeyWorksViewModel
import org.openeel.shared.viewmodel.manageuser.learningspace.ConnectToExistingLearningSpaceViewModel
import org.openeel.shared.viewmodel.manageuser.learningspace.CreateNewLearningSpaceViewModel
import org.openeel.shared.viewmodel.manageuser.learningspace.EnterHostLinkViewModel
import org.openeel.shared.viewmodel.manageuser.learningspace.HostListConfig
import org.openeel.shared.viewmodel.manageuser.login.LoginViewModel
import org.openeel.shared.viewmodel.manageuser.otheroptionsignup.OtherOptionsSignupViewModel
import org.openeel.shared.viewmodel.manageuser.profile.SignupViewModel
import org.openeel.shared.viewmodel.manageuser.sharefeedback.ShareFeedbackViewModel
import org.openeel.shared.viewmodel.manageuser.signup.CreateAccountViewModel
import org.openeel.shared.viewmodel.manageuser.termsandcondition.TermsAndConditionViewModel
import org.openeel.shared.viewmodel.manageuser.waitingforapproval.WaitingForApprovalViewModel
import org.openeel.shared.viewmodel.onboarding.OnboardingViewModel
import org.openeel.shared.viewmodel.person.changepassword.ChangePasswordViewModel
import org.openeel.shared.viewmodel.person.copycode.CopyInviteCodeViewModel
import org.openeel.shared.viewmodel.person.detail.PersonDetailViewModel
import org.openeel.shared.viewmodel.person.edit.PersonEditViewModel
import org.openeel.shared.viewmodel.person.inviteperson.InvitePersonViewModel
import org.openeel.shared.viewmodel.person.list.PersonListViewModel
import org.openeel.shared.viewmodel.person.manageaccount.ManageAccountViewModel
import org.openeel.shared.viewmodel.person.passkeylist.PasskeyListViewModel
import org.openeel.shared.viewmodel.person.qrcode.InviteQrViewModel
import org.openeel.shared.viewmodel.person.setusernameandpassword.CreateAccountSetPasswordViewModel
import org.openeel.shared.viewmodel.person.setusernameandpassword.CreateAccountSetUserNameViewModel
import org.openeel.shared.viewmodel.scanqrcode.ScanQRCodeViewModel
import org.openeel.shared.viewmodel.schooldirectory.edit.SchoolDirectoryEditViewModel
import org.openeel.shared.viewmodel.schooldirectory.list.SchoolDirectoryListViewModel
import org.openeel.shared.viewmodel.settings.main.SettingsViewModel
import org.openeel.shared.viewmodel.settings.school.SchoolSettingsViewModel
import org.openeel.shared.viewmodel.settings.sharedschooldevices.SharedDevicesSettingsViewModel
import org.openeel.shared.viewmodel.sharedschooldevice.TeacherPinConfirmationViewModel
import org.openeel.shared.viewmodel.sharedschooldevice.login.LoginSelectClassViewModel
import org.openeel.shared.viewmodel.sharedschooldevice.login.LoginSelectStudentViewModel
import org.openeel.shared.viewmodel.statement.detail.RawStatementViewModel
import org.openeel.shared.viewmodel.statement.detail.StatementDetailViewModel
import org.openeel.shared.viewmodel.statement.list.StatementListViewModel
import org.openeel.sharedse.domain.account.authenticatepassword.AuthenticatePasswordUseCaseDbImpl
import java.io.File


const val SHARED_PREF_SETTINGS_NAME = "respect_settings3_"
const val TAG_TMP_DIR = "tmpDir"

val appKoinModule = module {
    single<Json> {
        Json {
            encodeDefaults = false
            ignoreUnknownKeys = true
        }
    }

    single<PhoneNumberUtil> {
        PhoneNumberUtil.createInstance(androidContext())
    }

    single<IPhoneNumberUtil> {
        IPhoneNumberUtilAndroid(phoneNumberUtil = get<PhoneNumberUtil>())
    }

    single<XXStringHasher> {
        XXStringHasherCommonJvm()
    }
    single<LaunchSendSmsUseCase> {
        LaunchSendSmsAndroid(androidContext())
    }
    single<LaunchSendEmailUseCase> {
        LaunchSendEmailAndroid(androidContext())
    }

    single<GetDeferredDeepLinkUseCase>(createdAtStart = true) {
        GetDeferredDeepLinkUseCaseAndroid(
            context = androidContext(),
            settings = get()
        )
    }

    single<LaunchShareLinkUseCase> {
        LaunchShareLinkAndroid(androidContext())
    }
    single<UidNumberMapper> {
        XXHashUidNumberMapper(xxStringHasher = get())
    }

    single<ConnectivityMonitor>(createdAtStart = true) {
        ConnectivityMonitorAndroid(androidContext())
    }

    single<OkHttpClient> {
        val cachePathProvider: CachePathsProvider = get()

        OkHttpClient.Builder()
            .dispatcher(
                Dispatcher().also {
                    //Increase max requests per host to speed up parallel downloading a bit
                    //MaxRequests itself will remain at the default - 64
                    it.maxRequestsPerHost = 10
                }
            )
            .addInterceptor(
                UstadCacheInterceptor(
                    cache = get(),
                    tmpDirProvider = { File(cachePathProvider().tmpWorkPath.toString()) },
                    logger = NapierLoggingAdapter(),
                    json = get(),
                    connectivityMonitor = get(),
                )
            )
            .build()
    }

    single<HttpClient> {
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(json = get())
            }

            install(HttpRequestRetry)

            engine {
                preconfigured = get()
            }
        }
    }
    single<ExtractWebPageMetadataUseCase> {
        ExtractWebPageMetadataUseCaseAndroid(
            httpClient = get()
        )
    }

    BuildConfig.GEOLOCATION_API_ENDPOINT.takeIf { it.isNotEmpty() }?.also { geoIpEndpoint ->
        single<GetCountryForUrlUseCase> {
            GetCountryForUrlUseCaseImpl(
                httpClient = get(),
                geolocationEndpoint = Url(geoIpEndpoint),
            )
        }
    }

    viewModelOf(::OnboardingViewModel)
    viewModelOf(::AppsDetailViewModel)
    viewModelOf(::AppLauncherViewModel)
    viewModelOf(::EnterLinkViewModel)
    viewModelOf(::EnterHostLinkViewModel)
    viewModelOf(::AppListViewModel)
    viewModelOf(::ClazzListViewModel)
    viewModelOf(::ClazzEditViewModel)
    viewModelOf(::ClazzDetailViewModel)
    viewModelOf(::OpdsFeedDetailViewModel)
    viewModelOf(::OpdsSearchViewModel)
    viewModelOf(::PublicationDetailViewModel)
    viewModelOf(::AcknowledgementViewModel)
    viewModelOf(::EnterInviteCodeViewModel)
    viewModelOf(::LoginViewModel)
    viewModelOf(::AcceptInviteViewModel)
    viewModelOf(::SignupViewModel)
    viewModelOf(::TermsAndConditionViewModel)
    viewModelOf(::WaitingForApprovalViewModel)
    viewModelOf(::CreateAccountViewModel)
    viewModelOf(::GetStartedViewModel)
    viewModelOf(::PasskeyListViewModel)
    viewModelOf(::HowPasskeyWorksViewModel)
    viewModelOf(::CreateNewLearningSpaceViewModel)
    viewModelOf(::ConnectToExistingLearningSpaceViewModel)
    viewModelOf(::OtherOptionsSignupViewModel)
    viewModelOf(::EnterPasswordSignupViewModel)
    viewModelOf(::AccountListViewModel)
    viewModelOf(::ShareFeedbackViewModel)
    viewModelOf(::ManageAccountViewModel)
    viewModelOf(::PersonListViewModel)
    viewModelOf(::InvitePersonViewModel)
    viewModelOf(::CopyInviteCodeViewModel)
    viewModelOf(::PersonEditViewModel)
    viewModelOf(::PersonDetailViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::ScanQRCodeViewModel)
    viewModelOf(::CreateAccountSetUserNameViewModel)
    viewModelOf(::ChangePasswordViewModel)
    viewModelOf(::SchoolDirectoryListViewModel)
    viewModelOf(::SchoolDirectoryEditViewModel)
    viewModelOf(::AssignmentListViewModel)
    viewModelOf(::AssignmentEditViewModel)
    viewModelOf(::AssignmentDetailViewModel)
    viewModelOf(::EnrollmentListViewModel)
    viewModelOf(::EnrollmentEditViewModel)
    viewModelOf(::InviteQrViewModel)
    viewModelOf(::CreateAccountSetPasswordViewModel)
    viewModelOf(::OpdsFeedListViewModel)
    viewModelOf(::OpdsFeedEditViewModel)
    viewModelOf(::OpdsFeedEditAddLinkViewModel)
    viewModelOf(::OpdsFeedListPinUsingLinkViewModel)
    viewModelOf(::OpdsFeedShareViewModel)

    viewModelOf(::StatementListViewModel)
    viewModelOf(::StatementDetailViewModel)
    viewModelOf(::RawStatementViewModel)
    viewModelOf(::BookmarkListViewModel)
    viewModelOf(::SchoolSettingsViewModel)
    viewModelOf(::SharedDevicesSettingsViewModel)
    viewModelOf(::TeacherPinConfirmationViewModel)
    viewModelOf(::LoginSelectClassViewModel)
    viewModelOf(::LoginSelectStudentViewModel)

    single<LaunchSendWhatsAppUseCase> {
        LaunchSendWhatsAppUseCaseAndroid(androidContext())
    }

    single<OpenExternalLinkUseCase> {
        OpenExternalLinkUseCaseAndroid(androidContext())
    }

    single<GetOfflineStorageOptionsUseCase> {
        GetOfflineStorageOptionsUseCaseAndroid(
            getAndroidSdCardDirUseCase = get()
        )
    }

    single<GetAndroidSdCardDirUseCase> {
        GetAndroidSdCardDirUseCase(
            appContext = androidContext().applicationContext
        )
    }

    single<GetOfflineStorageSettingUseCase> {
        GetOfflineStorageSettingUseCase(
            getOfflineStorageOptionsUseCase = get(),
            settings = get(),
        )
    }

    single<CachePathsProvider> {
        CachePathsProviderAndroid(
            appContext = androidContext().applicationContext,
            getAndroidSdCardPathUseCase = get(),
            getOfflineStorageSettingUseCase = get(),
        )
    }

    single<Settings> {
        SharedPreferencesSettings(
            delegate = androidContext().getSharedPreferences(
                SHARED_PREF_SETTINGS_NAME,
                Context.MODE_PRIVATE
            )
        )
    }

    single<UstadCacheDb> {
        Room.databaseBuilder(
            androidContext().applicationContext,
            UstadCacheDb::class.java,
            UstadCacheBuilder.DEFAULT_DB_NAME
        ).addCallback(ClearNeighborsCallback())
            .addCacheDbMigrations()
            .build()
    }

    single<UstadCache> {
        UstadCacheBuilder(
            appContext = androidContext().applicationContext,
            storagePath = Path(
                File(androidContext().filesDir, "httpfiles").absolutePath
            ),
            sizeLimit = { 100_000_000L },
            db = get(),
        ).build()
    }

    single<OkHttpWebViewClient> {
        OkHttpWebViewClient(
            okHttpClient = get()
        )
    }
    single(named(TAG_TMP_DIR)) {
        File(androidContext().applicationContext.cacheDir, "tmp").apply { mkdirs() }
    }

    single<AppAccountManager> {
        AppAccountManager(
            settings = get(),
            json = get(),
            tokenManager = get(),
            appDataSource = get(),
        )
    }

    single<TokenManager> {
        TokenManager(
            settings = get(),
            json = get(),
        )
    }
    single<ValidateUsernameUseCase> {
        ValidateUsernameUseCase()
    }

    single<FilterUsernameUseCase> {
        FilterUsernameUseCase()
    }

    single<EncodeUserHandleUseCase> {
        EncodeUserHandleUseCaseImpl()
    }
    single {
        CreatePublicKeyCredentialRequestOptionsJsonUseCase()
    }

    single<GetCredentialUseCase> {
        GetCredentialUseCaseAndroidImpl(
            json = get(),
            createPublicKeyCredentialRequestOptionsJsonUseCase = get()
        )
    }
    single<VerifyDomainUseCase> {
        VerifyDomainUseCaseImpl(
            context = androidApplication()
        )
    }

    single<SavePasswordUseCase> {
        SavePasswordUseCaseAndroidImpl(
            enqueueActivityContextJobUseCase = get(),
        )
    }

    single<SchoolDirectoryResourceLocal> {
        org.openeel.datalayer.db.schooldirectory.SchoolDirectoryResourceDb(
            respectAppDb = get(),
            xxStringHasher = get()
        )
    }

    single<AddDirectoriesFromPropertiesUseCase>{
        AddDirectoriesFromPropertiesUseCase(
            xxStringHasher = get()
        )
    }

    single<SchoolDirectoryDatabase> {
        val appContext = androidContext().applicationContext
        Room.databaseBuilder<SchoolDirectoryDatabase>(
            appContext, appContext.getDatabasePath("respect_3_app.db").absolutePath
        ).setDriver(BundledSQLiteDriver())
            .addCallback(AddSchoolDirectoryCallback(addDirectoriesFromPropertiesUseCase = get()))
            .addCommonMigrations()
            .addMigrations(migrate6to8AddDirectories(addDirectoriesFromPropertiesUseCase = get()))
            .addMigrations(APP_MIGRATION_8_9_CLIENT)
            .build()
    }

    single {
        HostListConfig(defaultUrl = Url(BuildConfig.DEFAULT_HOST_LIST))
    }

    single<SchoolDirectoryDataSource> {
        SchoolDirectoryResourceRepository(
            local = SchoolDirectoryDataSourceDb(
                schoolDirectoryDatabase = get(),
                json = get(),
                xxStringHasher = get(),
            ),
            remote = SchoolDirectoryDataSourceHttp(
                local = SchoolDirectoryDataSourceDb(
                    schoolDirectoryDatabase = get(),
                    json = get(),
                    xxStringHasher = get(),
                ),
                httpClient = get(),
            )
        )
    }

    single<NavResultReturner> {
        NavResultReturnerImpl()
    }

    single<VerifyPasskeyUseCase> {
        VerifyPasskeyUseCase(
            httpClient = get(),
            json = get()
        )
    }
    single<XXHasher64Factory> {
        XXHasher64FactoryCommonJvm()
    }

    single<ExtendedDataSourceValidationHelper> {
        ExtendedDataSourceValidationHelperImpl(
            respectAppDb = get(),
            xxStringHasher = get(),
            xxHasher64Factory = get(),
        )
    }

    single<SetClipboardStringUseCase> {
        SetClipboardStringUseCaseAndroid(androidContext().applicationContext)
    }
    single<LaunchCustomTabUseCase> {
        LaunchCustomTabUseCaseAndroid(androidContext().applicationContext)
    }
    single<LaunchSchoolSelfRegistrationUseCase> {
        LaunchSchoolSelfRegistrationUseCase(
            launchCustomTabUseCase = get(),
            getAppVersionInfoUseCase = get(),
        )
    }
    single<ShouldShowOnboardingUseCase> {
        ShouldShowOnboardingUseCase(settings = get())
    }

    single<GetUsageReportingEnabledUseCase> {
        GetUsageReportingEnabledUseCaseAndroid(androidContext())
    }

    single<SetUsageReportingEnabledUseCase> {
        SetUsageReportingEnabledUseCaseAndroid(androidContext())
    }

    single<GetDeviceInfoUseCase> {
        GetDeviceInfoUseCaseAndroid(androidContext())
    }

    single<GetDbFilesForE2EArtifactUploadUseCase> {
        GetDbFilesForE2EArtifactUploadUseCaseAndroid(
            context = androidContext(),
        )
    }

    single<E2EArtifactUploadUseCase> {
        E2EArtifactUploadUseCaseClient(
            httpClient = get(),
            getDbFilesForE2EArtifactUploadUseCase = get(),
            connectivityMonitor = get(),
        )
    }


    single<CreatePasskeyUseCaseAndroidChannelHost> {
        CreatePasskeyUseCaseAndroidChannelHost()
    }

    factory<LoadAaguidJsonUseCase> {
        LoadAaguidJsonUseCaseAndroid(
            appContext = androidContext().applicationContext,
            json = get(),
        )
    }

    factory<GetPasskeyProviderInfoUseCase> {
        GetPasskeyProviderInfoUseCaseImpl(
            json = get(),
            loadAaguidJsonUseCase = get()
        )
    }

    single<GetAppVersionInfoUseCase> {
        GetAppVersionInfoUseCaseAndroid(
            context = androidContext()
        )
    }

    single<GetWarningsUseCase> {
        GetWarningsUseCaseAndroid()
    }

    single<GetLicenseLabelUseCase> {
        GetLicenseLabelUseCaseAndroid(
            context = androidContext(),
            json = get(),
        )
    }

    single<EncryptPersonPasswordUseCase> {
        EncryptPersonPasswordUseCaseImpl()
    }

    single<ValidatePasswordUseCase> {
        ValidatePasswordUseCase()
    }

    single<SnackBarFlowDispatcher> {
        SnackBarFlowDispatcher()
    }

    single<SnackBarDispatcher> {
        get<SnackBarFlowDispatcher>()
    }

    single<ResolveUrlToNavCommandUseCase> {
        ResolveUrlToNavCommandUseCase()
    }

    single<InitDeepLinkUriProviderUseCaseAndroid> {
        InitDeepLinkUriProviderUseCaseAndroid()
    }

    single<InitDeepLinkUriProviderUseCase> {
        get<InitDeepLinkUriProviderUseCaseAndroid>()
    }

    single<PhoneNumValidatorUseCase> {
        PhoneNumValidatorAndroid(iPhoneNumberUtil = get())
    }

    single<OnClickPhoneNumUseCase> {
        OnClickPhoneNumberUseCaseAndroid(androidContext())
    }

    single<PinPublicationPrepareUseCase> {
        PinPublicationPrepareUseCase(
            httpClient = get(),
            db = get(),
            cache = get(),
            enqueueRunDownloadJobUseCase = get(),
            xml = get(),
        )
    }

    single<EnqueueRunDownloadJobUseCase> {
        EnqueueRunDownloadJobUseCaseAndroid(androidContext())
    }

    single<RunDownloadJobUseCase> {
        RunDownloadJobUseCaseImpl(
            okHttpClient = get(),
            db = get(),
            httpCache = get(),
        )
    }

    single<GetDevModeEnabledUseCase> {
        GetDevModeEnabledUseCase(settings = get())
    }

    single<SetDevModeEnabledUseCase> {
        SetDevModeEnabledUseCase(settings = get())
    }
    single<UrlToCustomDeepLinkUseCase> {
        UrlToCustomDeepLinkUseCase(customProtocol = androidApplication().packageName)
    }

    single<CustomDeepLinkToUrlUseCase> {
        CustomDeepLinkToUrlUseCase(customProtocol = androidApplication().packageName)
    }

    single {
        BiometricAuthUseCaseAndroidImpl()
    }

    single<BiometricAuthUseCase> {
        get<BiometricAuthUseCaseAndroidImpl>()
    }

    single<NavigateOnAppStartUseCase> {
        NavigateOnAppStartUseCase(
            accountManager = get(),
            initDeepLinkUriProvider = get(),
            getDeferredDeepLinkUseCase = get(),
            customDeepLinkToUrlUseCase = get(),
            resolveUrlToNavCommandUseCase = get(),
            settings = get(),
        )
    }

    single<XapiNanoHttpdApp>(createdAtStart = true) {
        XapiNanoHttpdApp(
            port = 0,
            json = get(),
            xapiResourceProvider = get(),
        ).also { nanoHttpdApp ->
            GlobalScope.launch(Dispatchers.IO) {
                nanoHttpdApp.start()
                Napier.i("NanoHttpdXapi started")
            }
        }
    }

    single<XapiResourceProvider> {
        XapiResourceProviderAndroid()
    }

    single<GetXapiActivityForPublicationUseCase> {
        GetXapiActivityForPublicationUseCase(
            xml = get(),
            httpClient = get(),
        )
    }

    single<XML> {
        XML.v1 {
            recommended_1_0_0()
        }
    }

    single<EnqueueActivityContextJobUseCase> {
        EnqueueActivityContextJobUseCase()
    }

    single {
        GetTokenAndUserProfileWithOpenIdUseCase(
            httpClient = get(),
        )
    }

    single {
        HandleOpenIdAuthorizationResultUseCaseAndroid(
            context = androidContext().applicationContext,
            getTokenAndUserProfileWithOpenIdUseCase = get(),
            accountManager = get(),
            tokenManager = get(),
        )
    }

    single<GoToAppStoreUseCase> {
        GoToAppStoreUseCaseAndroid(
            appContext = androidApplication(),
        )
    }

    single<GetLanguageEndonymUseCase> {
        GetLanguageEndonymUseCase()
    }

    single<GetAndroidPackageIdForLaunchableAppUseCase> {
        GetAndroidPackageIdForLaunchableAppUseCase()
    }

    single<CheckIsSharedDeviceUseCase> {
        CheckIsSharedDeviceUseCase(settings = get())
    }

    single<DefaultAppCatalog> {
        DefaultAppCatalog(url = Url(BuildConfig.DEFAULT_APP_LIST))
    }

    /**
     * The SchoolDirectoryEntry scope might be one instance per school url or one instance per account
     * per url.
     *
     * ScopeId is set as per SchoolDirectoryEntryScopeId
     *
     * If the upstream server provides a list of grants/permission rules then the school database
     * can be shared
     */
    scope<SchoolDirectoryEntry> {
        scoped<GetSchoolNameUseCase> {
            GetSchoolNameUseCase(
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
                schoolDirectoryDataSource = get(),
            )
        }

        scoped<LaunchOpenIdAuthorizationUseCase> {
            LaunchOpenIdAuthorizationUseCaseAndroid(
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
                enqueueActivityContextJobUseCase = get(),
            )
        }

        scoped<GoToLoginUseCase> {
            GoToLoginUseCase(
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
                launchOpenIdAuthorizationUseCase = get(),
            )
        }

        scoped<GetTokenAndUserProfileWithCredentialUseCase> {
            GetTokenAndUserProfileWithCredentialUseCaseClient(
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
                httpClient = get(),
                getDeviceInfoUseCase = get(),
            )
        }

        scoped<SchoolPath> {
            SchoolPath(
                path = Path(
                    File(
                        androidContext().filesDir,
                        SchoolDirectoryEntryScopeId.parse(id).schoolUrl.sanitizedForFilename()
                    ).absolutePath
                )
            )
        }

        scoped<SchoolDbPath> {
            SchoolDbPath.forSchoolUrl(SchoolDirectoryEntryScopeId.parse(id).schoolUrl)
        }

        scoped<SchoolDatabase> {
            Room.databaseBuilder<SchoolDatabase>(
                androidContext(),
                get<SchoolDbPath>().filename
            )
                .addCommonMigrations()
                .build()
        }

        scoped<CrawlPublicationQueue> {
            CrawlPublicationQueueDbImpl(schoolDb = get())
        }

        scoped<SchoolPrimaryKeyGenerator> {
            SchoolPrimaryKeyGenerator(
                primaryKeyGenerator = PrimaryKeyGenerator(SchoolPrimaryKeyGenerator.TABLE_IDS)
            )
        }

        scoped<RedeemInviteUseCase> {
            RedeemInviteUseCaseClient(
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
                httpClient = get(),
                accountManager = get()
            )
        }
        scoped<GetInviteInfoUseCase> {
            GetInviteInfoUseCaseClient(
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
                schoolDirectoryEntryResource = get<SchoolDirectoryDataSource>().schoolDirectoryEntryResource,
                httpClient = get(),
            )
        }
        scoped<CreateInviteLinkUseCase> {
            CreateInviteLinkUseCase(
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
            )
        }
        scoped<UsernameSuggestionUseCase> {
            UsernameSuggestionUseCaseClient(
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
                schoolDirectoryEntryResource = get<SchoolDirectoryDataSource>().schoolDirectoryEntryResource,
                httpClient = get(),
            )
        }

        scoped<CheckUsernameUniqueUseCase> {
            CheckUsernameUniqueUseCaseClient(
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
                schoolDirectoryEntryResource = get<SchoolDirectoryDataSource>().schoolDirectoryEntryResource,
                httpClient = get(),
            )
        }

        scoped<CreatePasskeyUseCase> {
            CreatePasskeyUseCaseAndroidImpl(
                sender = get(),
                json = get(),
                createPublicKeyJsonUseCase = get(),
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
                uidNumberMapper = get(),
                getPasskeyProviderInfoUseCase = get(),
            )
        }

        scoped<CreatePublicKeyCredentialCreationOptionsJsonUseCase> {
            CreatePublicKeyCredentialCreationOptionsJsonUseCase(
                encodeUserHandleUseCase = get(),
                appName = {
                    "FFS" //getString(Res.string.app_name)
                },
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl
            )
        }

        scoped<CheckPasskeySupportUseCase> {
            CheckPasskeySupportUseCaseAndroidImpl(
                verifyDomainUseCase = get(),
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
                schoolDirectoryDataSource = get(),
            )
        }

        scoped<AuthenticatePasswordUseCase> {
            AuthenticatePasswordUseCaseDbImpl(
                schoolDb = get(),
                encryptPersonPasswordUseCase = get(),
                uidNumberMapper = get(),
            )
        }
        scoped<ValidateQrCodeUseCase> {
            ValidateQrCodeUseCase(
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl
            )
        }

        scoped<NavigateOnAccountCreatedUseCase> {
            NavigateOnAccountCreatedUseCase(
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl
            )
        }

        scoped<EnableSharedDeviceModeUseCase> {
            EnableSharedDeviceModeUseCase(
                accountManager = get(),
                settings = get(),
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
            )
        }
    }
    /**
     * ScopeId is set as per [UserAccountScopeId]
     *
     * The UserAccount scope will be linked to SchoolDirectoryEntry (the parent) scope.
     */
    scope<UserAccount> {
        scoped<UserAccountSchoolScopeLink> {
            val accountScopeId = UserAccountScopeId.parse(id)
            val schoolDirectoryScope = SchoolDirectoryEntryScopeId(
                schoolUrl = accountScopeId.schoolUrl,
                accountPrincipalId = null,
            )

            linkTo(
                getKoin().getOrCreateScope<SchoolDirectoryEntry>(
                    schoolDirectoryScope.scopeId
                )
            )

            UserAccountSchoolScopeLink(accountScopeId.schoolUrl)
        }


        scoped<AuthTokenProvider> {
            get<TokenManager>().providerFor(id)
        }

        scoped<KeycloakPersonDirectoryResource> {
            val account = get<AppAccountManager>().accounts.value.firstOrNull()
            val config = account?.directoryConfig as? KeycloakDirectoryConfig
                ?: error(" directory is not configured ")
            KeycloakPersonDirectoryResource(
                config = config,
                httpClient = get(),
                tokenProvider = get(),
            )
        }

        scoped<PersonDirectoryResource> {
            val account = get<AppAccountManager>().accounts.value.firstOrNull()
            if (account?.directoryConfig is KeycloakDirectoryConfig) {
                get<KeycloakPersonDirectoryResource>()
            } else {
                get<OpenEelDirectory>().personDirectoryResource
            }
        }

        scoped<RemoteWriteQueue> {
            get<UserAccountSchoolScopeLink>()
            val accountScopeId = UserAccountScopeId.parse(id)

            RemoteWriteQueueDbImpl(
                schoolDb = get(),
                account = AuthenticatedUserPrincipalId(requireNotNull(accountScopeId.accountPrincipalId).guid),
                enqueueDrainRemoteWriteQueueUseCase = get(),
            )
        }

        scoped<XapiRemoteWriteQueue> {
            get<UserAccountSchoolScopeLink>()
            val accountScopeId = UserAccountScopeId.parse(id)

            XapiRemoteWriteQueueDbImpl(
                schoolDb = get(),
                account = AuthenticatedUserPrincipalId(requireNotNull(accountScopeId.accountPrincipalId).guid),
                enqueueDrainRemoteWriteQueueUseCase = get(),
            )
        }

        scoped<GetActivePersonPasskeysUseCase> {
            GetActivePersonPasskeysClient(
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
                httpClient = get(),
            )
        }
        scoped<RevokePasskeyUseCase> {
            RevokePasskeyUseCaseClient(
                schoolUrl = SchoolDirectoryEntryScopeId.parse(id).schoolUrl,
                httpClient = get(),
            )
        }
        scoped<EnqueueDrainRemoteWriteQueueUseCase> {
            EnqueueDrainRemoteWriteQueueUseCaseAndroidImpl(
                context = androidContext().applicationContext,
                scopeId = id,
                scopeClass = UserAccount::class,
            )
        }

        scoped<EnqueueCrawlPublicationCollectionUseCase> {
            EnqueueCrawlPublicationCollectionUseCaseAndroidImpl(
                context = androidContext().applicationContext,
                scopeId = id,
                scopeClass = UserAccount::class,
                crawlPublicationQueue = get(),
            )
        }

        scoped<EnqueueCrawlPublicationForUserUseCase> {
            EnqueueCrawlPublicationForUserUseCaseAndroidImpl(
                context = androidContext().applicationContext,
                scopeId = id,
                scopeClass = UserAccount::class,
            )
        }

        factory<CrawlPublicationCollectionsUseCase.OpdsFeedVisitor> {
            PrefetchOpdsFeedVisitor(httpClient = get(), cache = get())
        }

        scoped<CrawlPublicationsForUserUseCase> {
            CrawlPublicationsForUserUseCase(
                xapiResource = get(),
                opdsPublicationDataSource = get(),
                enqueueCrawlPublicationCollectionUseCase = get(),
            )
        }

        scoped<EnqueueSavePersonQrBadgeUseCase> {
            EnqueueSavePersonQrBadgeUseCaseAndroidImpl(
                context = androidContext().applicationContext,
                scopeId = id,
                scopeClass = UserAccount::class,
            )
        }

        scoped<SavePersonQrBadgeUseCase> {
            SavePersonQrBadgeUseCase(
                personQrBadgeResource = requireNotNull(get<OpenEelDirectory>().personQrBadgeResource),
            )
        }

        scoped<EnqueueDrainXapiRemoteWriteQueueUseCase> {
            EnqueueDrainXapiRemoteWriteQueueUseCaseAndroidImpl(
                context = androidContext().applicationContext,
                scopeId = id,
                scopeClass = UserAccount::class,
            )
        }

        scoped<DrainRemoteWriteQueueUseCase> {
            DrainRemoteWriteQueueUseCase(
                remoteWriteQueue = get(),
                openEelDirectory = get(),
            )
        }

        scoped<DrainXapiRemoteWriteQueueUseCase> {
            DrainXapiRemoteWriteQueueUseCase(
                xapiRemoteWriteQueue = get(),
                remoteDataSource = get<XapiResourceHttpClient>(),
                localDataSource = get<XapiResourceLocal>(),
            )
        }

        scoped<SchoolDataSourceLocal> {
            val accountScopeId = UserAccountScopeId.parse(id)

            SchoolDataSourceDb(
                schoolDb = get(),
                uidNumberMapper = get(),
                authenticatedUser = AuthenticatedUserPrincipalId(
                    requireNotNull(accountScopeId.accountPrincipalId).guid
                ),
                json = get(),
                defaultAppCatalogUrl = BuildConfig.DEFAULT_APP_LIST,
                schoolUrl = accountScopeId.schoolUrl,
            )
        }

        scoped<OpenEelDirectoryLocal> {
            val accountScopeId = UserAccountScopeId.parse(id)

            OpenEelDirectoryDb(
                schoolDb = get(),
                uidNumberMapper = get(),
                authenticatedUser = AuthenticatedUserPrincipalId(
                    requireNotNull(accountScopeId.accountPrincipalId).guid
                ),
                checkPersonPermissionUseCase = get(),
            )
        }

        scoped<SchoolDataSourceRepository> {
            val schoolUrl = get<UserAccountSchoolScopeLink>()
            val localDs = get<SchoolDataSourceLocal>()

            SchoolDataSourceRepository(
                local = localDs,
                remote = SchoolDataSourceHttpClient(
                    schoolUrl = schoolUrl.url,
                    schoolDirectoryEntryResource = get<SchoolDirectoryDataSource>().schoolDirectoryEntryResource,
                    httpClient = get(),
                    tokenProvider = get(),
                    validationHelper = get(),
                    json = get(),
                    defaultAppCatalogUrl = BuildConfig.DEFAULT_APP_LIST,
                    opdsFeedValidationHelper = get<OpdsFeedDataSourceLocal>(),
                    opdsPublicationValidationHelper = get<OpdsPublicationDataSourceLocal>()
                        .publicationNetworkValidationHelper
                ),
                xapiRemoteWriteQueue = get(),
                json = get(),
            )
        }

        scoped<GetAuthenticatedXapiAgentsUseCase> {
            GetAuthenticatedXapiAgentsUseCaseDbImpl(
                getAuthenticatedPersonUseCase = get(),
                schoolUrl = UserAccountScopeId.parse(id).schoolUrl
            )
        }

        scoped<XapiResourceLocal> {
            get<UserAccountSchoolScopeLink>()

            val userAccount = get<AppAccountManager>().requireUserAccountByScopeId(
                UserAccountScopeId.parse(id)
            )

            XapiResourceDb(
                schoolDb = get(),
                uidNumberMapper = get(),
                authenticatedUser = AuthenticatedUserPrincipalId(
                    userAccount.userGuid
                ),
                json = get(),
                schoolUrl = userAccount.schoolUrl,
                getAuthenticatedXapiAgentsUseCase = get(),
            )
        }

        scoped<XapiResourceHttpClient> {
            get<UserAccountSchoolScopeLink>()

            val userAccount = get<AppAccountManager>().requireUserAccountByScopeId(
                UserAccountScopeId.parse(id)
            )

            XapiResourceHttpClient(
                xapiUrl = {
                    userAccount.xapiConfig.apiUrl
                },
                httpClient = get(),
                tokenProvider = get(),
                json = get(),
            )
        }

        scoped<XapiResource> {
            get<UserAccountSchoolScopeLink>()

            XapiResourceRepository(
                local = get<XapiResourceLocal>(),
                remote = get<XapiResourceHttpClient>(),
                json = get(),
                remoteWriteQueue = get(),
            )

        }

        scoped<OpenEelDirectoryRepository> {
            get<UserAccountSchoolScopeLink>()

            val userAccount = get<AppAccountManager>().requireUserAccountByScopeId(
                UserAccountScopeId.parse(id)
            )
            val directoryConfig = userAccount.directoryConfig
            val tokenProvider = get<AuthTokenProvider>()

            OpenEelDirectoryRepository(
                local = get<OpenEelDirectoryLocal>(),
                remote = when(directoryConfig) {
                    is OpenEELDirectoryConfig -> {
                        OpenEelDirectoryHttpClient(
                            apiUrl = directoryConfig.apiUrl,
                            httpClient = get(),
                            configureRequest = {
                                useTokenProvider(tokenProvider)
                            },
                        )
                    }
                    is KeycloakDirectoryConfig -> {
                        TODO("Add a keycloak directory client here")
                    }
                },
                validationHelper = get(),
                remoteWriteQueue = get(),
            )
        }

        scoped<OpenEelDirectory> {
            get<OpenEelDirectoryRepository>()
        }

        scoped<SchoolDataSource> {
            get<SchoolDataSourceRepository>()
        }

        scoped<ApproveOrDeclineInviteRequestUseCase> {
            ApproveOrDeclineInviteRequestUseCase(
                openEelDirectory = get(),
                updateClazzStudentXapiGroupUseCase = get(),
            )
        }

        scoped<AddChildAccountUseCase> {
            AddChildAccountUseCaseClient(
                schoolUrl = UserAccountScopeId.parse(id).schoolUrl,
                authTokenProvider = get(),
                httpClient = get(),
                schoolDirectoryEntryResource = get<SchoolDirectoryDataSource>().schoolDirectoryEntryResource,
                openEelDirectoryLocal = get(),
            )
        }

        scoped<GetAuthenticatedPersonUseCase> {
            val accountScopeId = UserAccountScopeId.parse(id)
            GetAuthenticatedPersonUseCase(
                authenticatedUserPrincipalId = AuthenticatedUserPrincipalId(
                    requireNotNull(accountScopeId.accountPrincipalId).guid
                ),
                schoolDb = get(),
                uidNumberMapper = get(),
            )
        }

        scoped<CheckPersonPermissionUseCase> {
            val accountScopeId = UserAccountScopeId.parse(id)

            CheckPersonPermissionUseCaseDbImpl(
                schoolDb = get(),
                authenticatedUser = AuthenticatedUserPrincipalId(
                    requireNotNull(accountScopeId.accountPrincipalId).guid
                ),
                uidNumberMapper = get(),
            )
        }

        scoped<CheckSchoolPermissionsUseCase> {
            CheckSchoolPermissionsUseCase(
                openEelDirectory = get(),
            )
        }

        scoped<PullSyncTracker> {
            val accountScopeId = UserAccountScopeId.parse(id)

            PullSyncTrackerDbImpl(
                schoolDb = get(),
                authenticatedUser = AuthenticatedUserPrincipalId(
                    requireNotNull(accountScopeId.accountPrincipalId).guid
                ),
                uidNumberMapper = get(),
            )
        }

        scoped<EnqueueRunPullSyncUseCase> {
            EnqueueRunPullSyncUseCaseAndroidImpl(
                context = androidApplication(),
                scopeId = id,
                scopeClass = UserAccount::class,
            )
        }

        scoped<RunPullSyncUseCase> {
            RunPullSyncUseCase(
                pullSyncTracker = get(),
                openEelDirectory = get(),
                authenticatedUser = requireNotNull(
                    UserAccountScopeId.parse(id).accountPrincipalId
                ),
            )
        }

        scoped<GetWritableRolesListUseCase> {
            GetWritableRolesListUseCaseImpl()
        }

        scoped<CreateClassUseCase> {
            CreateClassUseCase(openEelDirectory = get())
        }

        scoped<LaunchAppUseCase> {
            LaunchAppUseCaseAndroid(
                appContext = androidContext().applicationContext,
                ustadCache = get(),
                getLaunchOptionsForPublicationUseCase = get(),
                getXapiLaunchParamsUseCase = get(),
                json = get(),
                opdsPublicationDataSource = get(),
                getAndroidPackageIdForLaunchableAppUseCase = get(),
            )
        }

        scoped<OpenPublicationUseCase> {
            OpenPublicationUseCase(
                launchAppUseCase = get(),
                goToAppStoreUseCase = get(),
                opdsPublicationDataSource = get(),
            )
        }

        scoped<GetLaunchOptionsForPublicationUseCase> {
            GetLaunchOptionsForPublicationUseCase(
                httpClient = get(),
                xml = get(),
                opdsPublicationDataSource = get(),
            )
        }

        scoped<GetXapiLaunchParamsUseCase> {
            val accountScopeId = UserAccountScopeId.parse(id)

            GetXapiLaunchParamsUseCaseAndroid(
                nanoHttpdApp = get(),
                schoolUrl = accountScopeId.schoolUrl,
                authenticatedUser = requireNotNull(requireNotNull(accountScopeId.accountPrincipalId)),
                accountManager = get(),
                uidNumberMapper = get(),
                schoolDb = get(),
            )
        }

        scoped<UpdateClazzStudentXapiGroupUseCase> {
            val accountScopeId = UserAccountScopeId.parse(id)

            UpdateClazzStudentXapiGroupUseCase(
                openEelDirectory = get(),
                xapiResource = get(),
                authenticatedUserPrincipalId = requireNotNull(accountScopeId.accountPrincipalId),
                schoolUrl = accountScopeId.schoolUrl,
            )
        }

        scoped<AddBookmarkUseCase> {
             AddBookmarkUseCase(
                 xapiResource = get(),
             )
         }

         scoped<RemoveBookmarkUseCase> {
             RemoveBookmarkUseCase(
                 xapiResource = get(),
             )
         }

         scoped<GetPublicationForXapiActivityUseCase> {
             GetPublicationForXapiActivityUseCase(
                 opdsPublicationDataSource = get(),
             )
         }

         scoped<MakePlaylistOpdsFeedUseCase> {
             val accountScopeId = UserAccountScopeId.parse(id)
             MakePlaylistOpdsFeedUseCase(
                 schoolUrl = accountScopeId.schoolUrl,
             )
         }

        scoped<MakeCollectionUrlUseCase> {
            MakeCollectionUrlUseCase(
                schoolUrl = UserAccountScopeId.parse(id).schoolUrl,
                schoolDirectoryEntryResource = get<SchoolDirectoryDataSource>().schoolDirectoryEntryResource,
            )
        }

        scoped<SaveOpdsFeedUseCase> {
            SaveOpdsFeedUseCase(
                xapiActivityProfileResource = get<XapiResource>().activityProfile,
                pinOpdsFeedUseCase = get(),
                opdsFeedDataSourceLocal = get(),
                json = get(),
            )
        }

        scoped<DeleteOpdsFeedUseCase> {
            DeleteOpdsFeedUseCase(
                xapiActivityProfileResource = get<XapiResource>().activityProfile,
                opdsFeedDataSourceLocal = get(),
                unpinOpdsFeedUseCase = get(),
            )
        }

        scoped<PinOpdsFeedUseCase> {
            PinOpdsFeedUseCase(
                statementsResource = get<XapiResource>().statements,
                getXapiAuthorityActorUseCase = get(),
            )
        }

        scoped<UnpinOpdsFeedUseCase> {
            UnpinOpdsFeedUseCase(
                xapiResource = get<XapiResource>(),
                getXapiAuthorityActorUseCase = get(),
            )
        }

        scoped<GetXapiAuthorityActorUseCase> {
            GetXapiAuthorityActorUseCaseDbImpl(
                getAuthenticatedPersonUseCase = get(),
                schoolUrl = UserAccountScopeId.parse(id).schoolUrl,
            )
        }

        scoped<CheckCanWriteFeedUseCase> {
            val schoolUrl = UserAccountScopeId.parse(id).schoolUrl
            val schoolDirectoryEntryResource = get<SchoolDirectoryDataSource>()
                .schoolDirectoryEntryResource

            CheckCanWriteFeedUseCase(
                getAuthenticatedPersonUseCase = get(),
                xapiUrl = {
                    schoolDirectoryEntryResource.schoolDirectoryEntryOrNull(schoolUrl)?.xapi
                        ?: throw IllegalStateException("SchoolUrl $schoolUrl has no XAPI URL")
                }
            )
        }

        scoped<OpdsPublicationDataSourceLocal> {
            OpdsPublicationDataSourceDb(
                schoolDatabase = get(),
                json = get(),
                uidNumberMapper = get(),
                primaryKeyGenerator = get<SchoolPrimaryKeyGenerator>().primaryKeyGenerator,
            )
        }

        scoped<OpdsFeedDataSourceLocal> {
            OpdsFeedDataSourceDb(
                schoolDb = get(),
                uidNumberMapper = get(),
                json = get(),
                primaryKeyGenerator = get<SchoolPrimaryKeyGenerator>().primaryKeyGenerator,
            )
        }

        scoped<OpdsPublicationDataSource> {
            OpdsPublicationDataSourceRepository(
                local = get(),
                remote = OpdsPublicationDataSourceHttpClient(
                    httpClient = get(),
                    publicationValidationHelper = get<OpdsPublicationDataSourceLocal>()
                        .publicationNetworkValidationHelper,
                    json = get(),
                ),
            )
        }

        scoped<OpdsFeedDataSource> {
            val schoolUrl = UserAccountScopeId.parse(id).schoolUrl
            val schoolDirectoryEntryResource = get<SchoolDirectoryDataSource>()
                .schoolDirectoryEntryResource

            val opdsFeedDsLocal = get<OpdsFeedDataSourceLocal>()

            OpdsFeedActivityProfileMediator(
                opdsLocal = opdsFeedDsLocal,
                opdsRepo = OpdsFeedDataSourceRepository(
                    local = opdsFeedDsLocal,
                    remote = OpdsFeedDataSourceHttpClient(
                        httpClient = get(),
                    ),
                ),
                activityProfileRepo = get<XapiResource>().activityProfile,
                json = get(),
                xapiUrl = {
                    schoolDirectoryEntryResource.schoolDirectoryEntryOrNull(schoolUrl)?.xapi
                        ?: throw IllegalStateException("SchoolUrl $schoolUrl has no XAPI URL")
                }
            )
        }

        scoped<CrawlPublicationCollectionsUseCase> {
            get<UserAccountSchoolScopeLink>()
            CrawlPublicationCollectionsUseCase(
                queue = get(),
                opdsFeedDataSource = get(),
            )
        }
    }

    single<RunReportUseCase> {
        MockRunReportUseCaseClientImpl()
    }
    single<ValidateEmailUseCase>{
        ValidateEmailUseCase()
    }
    single<CreateGraphFormatterUseCase> {
        CreateGraphFormatterUseCase()
    }
}
