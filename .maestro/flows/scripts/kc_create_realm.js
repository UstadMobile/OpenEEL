/*
 * Creates a Keycloak realm, plus the app client and its audience mapper, through the admin
 * REST API. Anything that already exists is left unchanged.
 *
 * Input variables:
 * KC_URL, KC_ADMIN_USER, KC_ADMIN_PASS: Keycloak settings
 * KC_REALM: name of the realm to create (case sensitive)
 * KC_CLIENT_ID: client to create (default openeel-app)
 * KC_REDIRECT_URI: redirect URI of the client (default org.openeel.oauth:/oauth2redirect)
 */
function isSetString(value) {
    return typeof value == "string" && value.length > 0 && value != "undefined";
}

if(!isSetString(KC_URL) || !isSetString(KC_ADMIN_PASS) || !isSetString(KC_REALM)) {
    throw "kc_create_realm.js needs KC_URL, KC_ADMIN_PASS, KC_REALM";
}
const base = KC_URL.replace(/\/+$/, "");
const adminUser = isSetString(KC_ADMIN_USER) ? KC_ADMIN_USER : "admin";
const clientId = isSetString(KC_CLIENT_ID) ? KC_CLIENT_ID : "openeel-app";
const redirectUri = isSetString(KC_REDIRECT_URI) ? KC_REDIRECT_URI : "org.openeel.oauth:/oauth2redirect";

const tokenRes = http.post(base + "/realms/master/protocol/openid-connect/token", {
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: "grant_type=password&client_id=admin-cli&username=" + encodeURIComponent(adminUser) +
        "&password=" + encodeURIComponent(KC_ADMIN_PASS)
});
if(tokenRes.status != 200) {
    throw "Keycloak admin login failed: " + tokenRes.status + " " + tokenRes.body;
}
const headers = {
    "Authorization": "Bearer " + json(tokenRes.body).access_token,
    "Content-Type": "application/json"
};

// 201 = created, 409 = already exists
function checkCreated(res, what) {
    if(res.status != 201 && res.status != 409) {
        throw "Create " + what + " failed: " + res.status + " " + res.body;
    }
    console.log(what + " status: " + res.status);
}

const realmUrl = base + "/admin/realms/" + encodeURIComponent(KC_REALM);

checkCreated(
    http.post(base + "/admin/realms", {
        headers: headers,
        body: JSON.stringify({ realm: KC_REALM, enabled: true })
    }),
    "realm " + KC_REALM
);

checkCreated(
    http.post(realmUrl + "/clients", {
        headers: headers,
        body: JSON.stringify({
            clientId: clientId,
            enabled: true,
            publicClient: true,
            standardFlowEnabled: true,
            redirectUris: [redirectUri]
        })
    }),
    "client " + clientId
);

// Look up the client's internal id (needed for the mapper)
const clientsRes = http.get(realmUrl + "/clients?clientId=" + encodeURIComponent(clientId), { headers: headers });
const clientUuid = json(clientsRes.body)[0].id;

// Adds the client id to the access token audience (checked by the OpenEEL server)
checkCreated(
    http.post(realmUrl + "/clients/" + clientUuid + "/protocol-mappers/models", {
        headers: headers,
        body: JSON.stringify({
            name: "openeel-audience",
            protocol: "openid-connect",
            protocolMapper: "oidc-audience-mapper",
            config: {
                "included.client.audience": clientId,
                "access.token.claim": "true"
            }
        })
    }),
    "audience mapper"
);