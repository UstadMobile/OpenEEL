# Set up Keycloak for OpenEel

OpenID Connect lets users sign in to OpenEel with their Keycloak account. 
Keycloak verifies them and sends OpenEel a login token.

## 1. Start Keycloak

See the [official Keycloak Docker guide](https://www.keycloak.org/getting-started/getting-started-docker).

```
docker run --name openeel-keycloak \
  -p 0.0.0.0:8080:8080 \
  -e KC_BOOTSTRAP_ADMIN_USERNAME=admin \
  -e KC_BOOTSTRAP_ADMIN_PASSWORD=password \
  quay.io/keycloak/keycloak:26.8.0 start-dev \
  --hostname=http://ipaddress:8080
```

If the container already exists and is stopped, start it instead of running `docker run` again:

```
docker start openeel-keycloak
```

If it is already running, skip this command.

Open `http://ipaddress/admin` and sign in with username `admin` and password `password`.

## 2. Create a realm

In the Keycloak Admin Console:

1. Sign in with the admin username and password above.
2. In the left menu, click Manage realms.
3. Click Create realm.
4. Enter realm name in Realm name, then click Create.

## 3. Create the Realm client

1. Check that the current realm.
2. In the left menu, click Clients, then click Create client.
3. Leave Client type as OpenID Connect. Enter id for Client ID, then click Next.(whaterver we add we
   must match the value after --openid-client-id in the addschool command.)
4. Turn Client authentication off and make sure Standard flow is on. Click Next.
5. Under Login settings, enter `org.openeel.oauth:/oauth2redirect` in Valid redirect URIs, then click Save.
  . Use the same full URI for `--openid-redirect-uri` in the add school command.

## 4. Create a Keycloak user

1. In the left menu, click Users, then click Create new user.
2. Enter a username and click Create.
3. Open the user's Credentials tab and click Set password.
4. Enter and confirm a password, turn Temporary off, then save.

This username and password will be used to sign in to OpenEel.

## 5. Add an audience mapper

OpenEel checks the audience value in Keycloak's sign-in token. For this example, enter `openeel-api` 
in the mapper and use `openeel-api` in the OpenEel server command below. This setting is for starting the server

1. In the left menu, click Clients, then click the client ID you created in step 3.
2. Open the Client scopes tab and click the dedicated scope for that client.
3. Open Mappers, click Add mapper, then By configuration.
4. Select Audience.
5. Enter `OpenEel API audience mapper` in Name. This is just a label for the mapper.
6. Leave Included Client Audience empty. Enter your chosen audience value in Included Custom Audience.
7. Turn Add to access token on, then click Save.

## 6. Start OpenEel

Start the server in one terminal:

```
./gradlew app-server:run  --args='runserver -P:ktor.deployment.port=8098 -P:ktor.oidc.issuer=http://192.168.1.55:8080/realms/openeel -P:ktor.oidc.audience=openeel-api'
```

## 7. Add a school

In another terminal, add a school connected to the realm:

```sh
./gradlew app-server:run \
  --args="addschool \
    --url http://192.168.1.55:8098/ \
    --name OpenEelDemo \
    --adminusername admin \
    --adminpassword admin \
    --openid-issuer http://192.168.1.55:8080/realms/openeel \
    --openid-provider-name Keycloak \
    --openid-client-id openeel-android \
    --openid-scope 'openid profile email' \
    --openid-redirect-uri org.openeel.oauth:/oauth2redirect \
    --keycloak-user-directory-endpoint http://192.168.1.55:8080/realms/openeel"
```

`openid profile email`: they pass the three scopes as one value to the command.
`openid` enables OpenID Connect sign-in. `profile` asks Keycloak for the user's given and family names,
which OpenEel needs to create their account. `email` asks Keycloak for an email address; it is optional for sign-in.
OpenID Connect Core specification, §5.4 (https://openid.net/specs/openid-connect-core-1_0.html#ScopeClaims) 

