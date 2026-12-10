# OpenEEL App - Keycloak test flow

* ```SCHOOL_ADMIN_PASSWORD```: explicitly set the school admin password to use
* ```SCHOOL_NAME```: explicitly set the school name to use (used in get started screen)
* ```KC_URL```: Keycloak base URL e.g. `http://192.168.1.2:8160` (no trailing `/`)
* ```KC_ADMIN_USER``` / ```KC_ADMIN_PASS```: Keycloak admin username / password
* ```KC_REALM```: Keycloak realm name (case sensitive)


# Using Keycloak for external authentication

A Keycloak server can be started using Docker (see
[Keycloak docker getting started](https://www.keycloak.org/getting-started/getting-started-docker)).

**Running locally**:

Run the steps in this order. The OpenEEL server needs the realm to exist when it starts, and `addschool`
needs the OpenEEL server to be running (use a second terminal for it).

In the commands below:
* 192.168.0.167 is the local (eg laptop) IP address: replace it with yours in every command. The
  phone/emulator must be on the same network.
* 8160 is the port for Keycloak to listen (keycloak is then accessed through `http://192.168.0.167:8160`)
* `openeel-test` is the realm name (case sensitive)

**1. Run keycloak server**

```shell
docker run -p 192.168.0.167:8160:8080 \
-e KC_BOOTSTRAP_ADMIN_USERNAME=admin \
-e KC_BOOTSTRAP_ADMIN_PASSWORD=secret \
quay.io/keycloak/keycloak:26.8.2 start-dev
```

Where admin/secret are the Keycloak admin username/password.
Wait until `http://192.168.0.167:8160` opens in a browser.

**2. Run maestro test command to set realm and client**

```shell
maestro test \
-e KC_URL=http://192.168.0.167:8160 \
-e KC_ADMIN_USER=admin \
-e KC_ADMIN_PASS=secret \
-e KC_REALM=openeel-test \
.maestro/flows/keycloak_setup/kc_setup.yaml
```

**2. Run test server** (leave it running)

```shell
./gradlew app-server:run --args='runserver -P:ktor.deployment.port=8098 -P:ktor.oidc.issuer=http://192.168.0.167:8160/realms/openeel-test -P:ktor.oidc.audience=openeel-app'
```

The audience must match the client ID (`openeel-app`).

**4. Add School** (in a second terminal, while the server is running)

```shell
./gradlew app-server:run --args='addschool --url http://192.168.0.167:8098/ --name OpenEelDemo --adminusername admin --adminpassword secret --openid-issuer http://192.168.0.167:8160/realms/openeel-test --openid-provider-name Keycloak --openid-client-id openeel-app --openid-scope "openid profile email" --openid-redirect-uri org.openeel.oauth:/oauth2redirect --keycloak-user-directory-endpoint http://192.168.0.167:8160/realms/openeel-test'
```

**5. Run Maestro Test**

The test creates its own user in Keycloak (`kc_create_user.js`), then logs in with it.

```shell
maestro test \
-e SCHOOL_URL=http://192.168.0.167:8098/ \
-e SCHOOL_NAME=OpenEelDemo \
-e SCHOOL_ADMIN_PASSWORD=secret \
-e KC_URL=http://192.168.0.167:8160 \
-e KC_ADMIN_USER=admin \
-e KC_ADMIN_PASS=secret \
-e KC_REALM=openeel-test \
.maestro/flows/001_003a_external_user_management_openid_only_test.yaml
```

**Running again**: stop the server, clear the server data (so the school can be added again), and sign users
out in Keycloak (**Sessions**), otherwise Keycloak may skip the login page.