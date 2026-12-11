# OpenEEL App Maestro tests

## Development environment setup:
* Complete development environment setup as per main [README](../README.md)
* Install [Maestro CLI](https://github.com/mobile-dev-inc/Maestro/releases).

## Quick run an individual test:

* Build the project as per the main [README](../README.md)
* Start app-server and add a school as per the main project README.
* Install the APK on the Android Emulator or device being used to run tests
  e.g. run project using Android Studio, drag/drop file onto Android emulator, or install using adb command:
```
adb install ./app-android/build/outputs/apk/debug/app-android-debug.apk
```

* Run the server with e2e artifact upload enabled

```
./gradlew app-server:run --args='runserver -P:ktor.e2eartifactupload.enabled=true'
```

* Run test using Maestro CLI (specify the school URL and admin password):
```
maestro test \
    -e SCHOOL_URL=http://192.168.1.2:8094/ \
    -e SCHOOL_ADMIN_PASSWORD=adminpassword \
    -e SCHOOL_NAME=TestSchool \
    .maestro/flows/flow_name.yaml
```

Where:
* ```SCHOOL_URL``` is the URL for the school as used with the addschool command as  as per the main
  [README](../README.md)
* ```SCHOOL_ADMIN_PASSWORD``` is the password for the admin user for the school (also as per addschool command)
* ```SCHOOL_NAME``` is the name of the school (also as per addschool command)


## Run multiple tests (suite)

Running multiple tests with Maestro requires a blank server installation for each test.
[TestServerController](https://github.com/UstadMobile/TestServerController) is used to start/stop a new blank server instance on a free port as
required.

```
export TESTSERVER_CONTROLLER_URL=http://192.168.1.2:8094/
./ci-run-e2e-tests.sh
```

Where:
* 192.168.1.2 is the local IP of the developer's laptop

Note: You can filter which tests to run by setting the environment variable ```MAESTRO_INCLUDE_TAGS```
with arguments as per [Maestro test discovery and tags](https://docs.maestro.dev/maestro-flows/workspace-management/test-discovery-and-tags)
e.g.

```
export TESTSERVER_CONTROLLER_URL=http://192.168.1.2:8094/
export MAESTRO_INCLUDE_TAGS=basic
./ci-run-e2e-tests.sh
```

In Jenkins, add `MAESTRO_INCLUDE_TAGS=smoke` to the job's Properties Content. To run all flows, comment it out
(`#MAESTRO_INCLUDE_TAGS=smoke`) or leave it out.

or set a particular test to run using ```MAESTRO_FLOW``` arg

```
export TESTSERVER_CONTROLLER_URL=http://192.168.1.2:8094/
export MAESTRO_FLOW=./maestro/flows/flow_name.yaml
./ci-run-e2e-tests.sh
```

# Maestro flow environment variables:
* ```TESTCONTROLLER_URL```: sets the [TestServerController](https://github.com/UstadMobile/TestServerController) 
  URL for testserver controller that will create new blank server instance as required. If set, the 
  school url, admin password, and school name will be received from the test server controller
  if not otherwise specified. This is **required** to run more than one test.
* ```SCHOOL_URL```: explicitly set the scohol url to use
* ```SCHOOL_ADMIN_PASSWORD```: explicitly set the school admin password to use
* ```SCHOOL_NAME```: explicitly set the school name to use (used in get started screen)
* ```URL_SUBSTITUTION``` when there is a reverse proxy setup (e.g. to handle HTTPS) then it will 
  replace _PORT_ with the port number created by the test server e.g. https://_PORT_.ustadtesting.ustadmobile.com/
* ```TEST_APP_URL```: A launchable app publication URL (used with 002_browse_lessons_test and 
  assignment tests.

# Using Keycloak for external authentication

A Keycloak server can be started using Docker (see
[Keycloak docker getting started](https://www.keycloak.org/getting-started/getting-started-docker)).

**Running locally**:
```shell
docker run -p 192.168.1.2:8160:8080 \
-e KC_BOOTSTRAP_ADMIN_USERNAME=admin \
-e KC_BOOTSTRAP_ADMIN_PASSWORD=secret \
quay.io/keycloak/keycloak:26.8.2 start-dev
```

Where:
* admin/secret are the username/password
* 192.168.1.2 is the local (eg laptop) IP address
* 8160 is the port for Keycloak to listen (e.g. keycloak would then be accessed through
  `http://192.168.1.2:8160`) 

**Running on continuous integration server (with reverse proxy)**:
```shell
docker run -p 127.0.0.1:8160:8080 \
-e KC_BOOTSTRAP_ADMIN_USERNAME=admin \
-e KC_BOOTSTRAP_ADMIN_PASSWORD=secret \
-e KC_PROXY_HEADERS=xforwarded \
-e KC_HOSTNAME=8160.ustadtesting.ustadmobile.com \
quay.io/keycloak/keycloak:26.8.2 start-dev
```

Where:
* admin/secret are the username/password
* 8160 is the host port that Keycloak will connect using
* The hostname has an Apache configuration that will forward to localhost eg.

Reverse proxy Apache config:
```
<IfModule mod_ssl.c>
<VirtualHost *:443>
        # The ServerName directive sets the request scheme, hostname and port that
        # the server uses to identify itself. This is used when creating
        # redirection URLs. In the context of virtual hosts, the ServerName
        # specifies what hostname must appear in the request's Host: header to
        # match this virtual host. For the default virtual host (this file) this
        # value is not decisive as it is used as a last resort host regardless.
        # However, you must set it for any further virtual host explicitly.
        ServerName 8160.ustadtesting.ustadmobile.com

        ServerAdmin webmaster@localhost
        DocumentRoot /var/www/html

        # Available loglevels: trace8, ..., trace1, debug, info, notice, warn,
        # error, crit, alert, emerg.
        # It is also possible to configure the loglevel for particular
        # modules, e.g.
        #LogLevel info ssl:warn

        ErrorLog ${APACHE_LOG_DIR}/error.log
        CustomLog ${APACHE_LOG_DIR}/access.log combined

        # For most configuration files from conf-available/, which are
        # enabled or disabled at a global level, it is possible to
        # include a line for only one particular virtual host. For example the
        # following line enables the CGI configuration for this host only
        # after it has been globally disabled with "a2disconf".
        #Include conf-available/serve-cgi-bin.conf


SSLCertificateFile /etc/letsencrypt/live/ustadtesting.ustadmobile.com/fullchain.pem
SSLCertificateKeyFile /etc/letsencrypt/live/ustadtesting.ustadmobile.com/privkey.pem
Include /etc/letsencrypt/options-ssl-apache.conf

AllowEncodedSlashes On
ProxyPass / http://localhost:8160/
ProxyPassReverse / http://localhost:8160/

SSLProxyEngine On
ProxyPreserveHost On
RequestHeader set X-Forwarded-Proto https

</VirtualHost>
</IfModule>
```

# running keycloak in test server 
when we run./ci-run-e3e-test.sh it shart the openeel-keycloak server and crate the 'openeel' realm
,admin username admin and admin password 123456  aand  test user testuser with password 123456

The server also needs `ktor.oidc.issuer` and `ktor.oidc.audience` configured to validate Keycloak
access tokens.


## Online/offline scenarios

Before finishing a test stage (and clearing the app for the next stage) the app normally needs to 
wait for any data that has been updated locally to be written to the remote server. This only takes
a fraction of a second, but if one does not wait for this, tests can become flakey. 
[AppBar.kt](../lib-appui-compose/src/commonMain/kotlin/org/openeel/app/app/AppBar.kt)
has spacer elements with specific IDs to indicate if there are any items pending sync. If sync
is pending there will be an element with the id `sync_pending`, if sync is completed, there will be 
an element with the id `sync_complete`.

e.g.
```yaml
- extendedWaitUntil:
    visible:
      id: "sync_complete"
      optional: true
    timeout: 10000
```

Enabling and disabling airplane mode can take time to take effect (particularly disabling airplane)
mode. A test that requires connectivity to be active should not proceed until the connection is 
actually active again. When the [connectivity status](https://developer.android.com/training/monitoring-device-state/connectivity-status-type) 
indicates that connectivity is available, there will be a Spacer element with the id 
`connectivity_connected`. If the device is offline, there will be an element with the id 
`connectivity_disconnected`.

e.g.
```yaml
- extendedWaitUntil:
    visible:
      id: "connectivity_connected"
      optional: true
    timeout: 10000
```

Important: 26/Nov/26: locating these elements has some flakiness, the visible command should be 
optional until this is eliminated.

## Available test flows
---
### 001_001_invite_users_using_qr_code_or_link_test

1. Admin generates invite link (QR/link) for teacher
2. Teacher joins using QR/link → creates account
3. Teacher creates class and generates invite code for student
4. Student joins using invite code → waits for approval
5. Teacher approves student → student joins class
6. Teacher generates parent invite link to join class
7. Parent joins using link → adds child to class
---
### 001_002_add_user_direct_test

1. Admin logs into the app
2. Admin adds a new user directly (Parent user)
3. Verify "Family member" field is not visible when role is changed to Teacher
4. Validate "Edit" button functionality
5. Validate mandatory fields and input constraints
6. Add child user via Family member → Add person screen
7. Create account for Parent user (username, password)
8. Create account for Child user (username, assign/manage QR code badge, set password)
9. Create a student user for QR code validation
10. Validate login, password change, and child mode access
11. Verify QR-based login for student
---
### 001_003a_external_user_management_openid_only_test

1. A Keycloak test user is created by the test (requires the `KC_` variables)
2. User opens app via school link
3. Keycloak sign in page is shown
4. User signs in with the Keycloak username and password
5. Verify successful access to the app
---
### 001_003b_external_user_management_multiple_options_test

1. A Keycloak test user is created by the test (requires the `KC_` variables)
2. User opens app via school link and signs in using the built-in login (admin)
3. App is reset
4. User opens app via school link and chooses to continue with Keycloak
5. User signs in with the Keycloak username and password
6. Verify successful access to the app
---
### 001_005_add_school_self_registration_test

1. User adds a new school from login screen
2. Selects host and registers school
3. Creates system administrator account
4. Logs into newly created school
5. Verifies profile and logout/login flow
---
### 002_browse_lessons_test

1. Admin logs in to the App
2. Adds app using external manifest link
3. Verifies app is added successfully
4. Opens app and browses lessons
5. Opens and validates a lesson content
---
### 003_admin_user_assigns_assignment_to_a_class_test

1. Admin setup includes app, class and teacher creation
2. Teacher logs in and accesses class
3. Teacher creates a new assignment
4. Assignment is linked with lesson content
5. Assignment is saved and verified in class
---

