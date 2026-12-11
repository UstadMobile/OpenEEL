# Set up Keycloak for OpenEel

OpenID Connect lets users sign in to OpenEel with their Keycloak account. 
Keycloak verifies them and sends OpenEel a login token.
Use your laptop's IP in place of `10.1.2.3` in the commands below.

## 1. Start Keycloak

See the [official Keycloak Docker guide](https://www.keycloak.org/getting-started/getting-started-docker).

```
docker run --rm \
  -p 10.1.2.3:8080:8080 \
  -e KC_BOOTSTRAP_ADMIN_USERNAME=admin \
  -e KC_BOOTSTRAP_ADMIN_PASSWORD=password \
  quay.io/keycloak/keycloak:26.8.0 start-dev \
  --hostname=http://10.1.2.3:8080
```

In `-p 10.1.2.3:8080:8080`, the first `8080` is the laptop port and the second is the container port.
Press Ctrl+C to stop Keycloak. `--rm` removes its container and data, so you can run the command again.

Open `http://10.1.2.3:8080/admin` and sign in with username `admin` and password `password`.

## 2. Create a realm

In the Keycloak Admin Console:

1. Sign in with the admin username and password above.
2. In the left menu, click Manage realms.
3. Click Create realm.
4. Enter `openeel` in Realm name, then click Create.

## 3. Create the Realm client

1. Make sure the current realm is `openeel`.
2. In the left menu, click Clients, then click Create client.
3. Leave Client type as OpenID Connect. Enter `openeel-android` as the Client ID; Name is optional. Click Next.
4. Turn Client authentication off and make sure Standard flow is on. Click Next.
5. Under Login settings, enter `org.openeel.oauth:/oauth2redirect` in Valid redirect URIs, then click Save.

Use the same Client ID and redirect URI in the `addschool` command below.

## 4. Create a Keycloak user

1. In the left menu, click Users, then click Create new user.
2. Enter `testuser` as the username, `Test` as the first name, `User` as the last name, and `testuser@example.com` as the email. Click Create.
3. Open the user's Credentials tab and click Set password.
4. Enter and confirm `testpassword`, turn Temporary off, then save.

Use `testuser` and `testpassword` to sign in to OpenEel through Keycloak.

## 5. Add an audience mapper

OpenEel checks the audience in the access token. Use `openeel-api` as the audience here and in the OpenEel server command below.

1. In the left menu, click Clients, then click `openeel-android`.
2. Open the Client scopes tab and click the dedicated scope for that client.
3. Open Mappers, click Add mapper, then By configuration.
4. Select Audience.
5. Enter `OpenEel API audience mapper` in Name. This is a label for the mapper.
6. Leave Included Client Audience empty. Enter `openeel-api` in Included Custom Audience.
7. Turn Add to access token on, then click Save.

## 6. Start OpenEel

Start the server in one terminal:

```
./gradlew app-server:run --args='runserver -P:ktor.deployment.port=8098 -P:ktor.oidc.issuer=http://10.1.2.3:8080/realms/openeel -P:ktor.oidc.audience=openeel-api'
```

## 7. Add a school

In another terminal, add a school connected to the realm:

```sh
./gradlew app-server:run \
  --args='addschool
    --url http://10.1.2.3:8098/
    --name OpenEelDemo
    --adminusername admin
    --adminpassword password
    --openid-issuer http://10.1.2.3:8080/realms/openeel
    --openid-provider-name Keycloak
    --openid-client-id openeel-android
    --openid-scope "openid profile email"
    --openid-redirect-uri org.openeel.oauth:/oauth2redirect
    --keycloak-user-directory-endpoint http://10.1.2.3:8080/realms/openeel'
```

The school admin `admin`/`password` is separate from the Keycloak admin `admin`/`password` and Keycloak user `testuser`/`testpassword`.

`openid profile email` is passed as one value:
`openid` enables OpenID Connect sign-in. `profile` asks Keycloak for the user's given and family names,
which OpenEel needs to create their account. `email` asks Keycloak for an email address; it is optional for sign-in.
OpenID Connect Core specification, §5.4 (https://openid.net/specs/openid-connect-core-1_0.html#ScopeClaims)

