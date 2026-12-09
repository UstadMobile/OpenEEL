# Keycloak setup


## 1. Start Keycloak server


docker run --name openeel-keycloak \
-p 0.0.0.0:8080:8080 \
-e KC_BOOTSTRAP_ADMIN_USERNAME=admin \
-e KC_BOOTSTRAP_ADMIN_PASSWORD=password \
quay.io/keycloak/keycloak:26.8.0 start-dev \
--hostname=http://ipaddress:8080

[official Keycloak Docker guide](https://www.keycloak.org/getting-started/getting-started-docker)

Open `http://ipaddress:8080/admin` and sign in with  admin and the password you set.

## 2. Set up Keycloak

In the admin console
- Create a realm called .
- Create a public OpenID Connect client . Enable standard flow and add `org.openeel.oauth:/oauth2redirect` as a valid redirect URI.
- Create a user and password. Use this account to sign in
- Add an Audience mapper that puts `respect-api` in the access token's `aud` claim. The OpenEel server uses it to validate tokens.


## 3. Start OpenEel and add a school

first run server
```
./gradlew app-server:run 
```

In another terminal, register a school with Keycloak sign-in and user management enabled:

```
./gradlew app-server:run
 --args=‘addschool
 --url http://192.168.1.55:8098/ 
--name DevSchool
 --adminusername admin
 --adminpassword admin 
 --openid-issuer http://192.168.1.55:8080/realms/Respect 
 --openid-provider-name Keycloak 
 --openid-client-id respect-android 
 --openid-scope “openid profile email” 
 --openid-redirect-uri org.openeel.oauth:/oauth2redirect
 --keycloak-user-directory-endpoint http://192.168.1.55:8080/realms/Respect’
```


- --openid-issuer is the Keycloak realm’s issuer URL. It must match the realm and the issuer configured on the OpenEel server.
- --openid-provider-name is the sign-in option’s label in the app.
- --openid-client-id must match a client ID configured in the Respect realm.
- --openid-scope requests the user’s basic OpenID profile details.
- --openid-redirect-uri is the callback address the app uses to receive the sign-in response.
- --keycloak-user-directory-endpoint connects the school’s user directory to that Keycloak realm
