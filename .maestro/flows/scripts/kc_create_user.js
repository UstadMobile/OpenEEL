/*
 * Creates a user in Keycloak through the admin REST API, so each test can set up
 * its own users. Run after school_init.js.
 *
 * Input variables:
 * KC_URL, KC_ADMIN_USER, KC_ADMIN_PASS, KC_REALM: Keycloak settings
 * KC_NEW_USERNAME: username to create
 * KC_NEW_PASSWORD: password for the user (not temporary)
 */
function isSetString(value) {
    return typeof value == "string" && value.length > 0 && value != "undefined";
}

if(!isSetString(KC_URL) || !isSetString(KC_ADMIN_PASS) || !isSetString(KC_NEW_USERNAME) || !isSetString(KC_NEW_PASSWORD)) {
    throw "kc_create_user.js needs KC_URL, KC_ADMIN_PASS, KC_NEW_USERNAME, KC_NEW_PASSWORD";
}
const base = KC_URL.replace(/\/+$/, "");
const realm = isSetString(KC_REALM) ? KC_REALM : "OpenEEL-test";
const adminUser = isSetString(KC_ADMIN_USER) ? KC_ADMIN_USER : "admin";

const tokenRes = http.post(base + "/realms/master/protocol/openid-connect/token", {
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: "grant_type=password&client_id=admin-cli&username=" + encodeURIComponent(adminUser) +
        "&password=" + encodeURIComponent(KC_ADMIN_PASS)
});
if(tokenRes.status != 200) {
    throw "Keycloak admin login failed: " + tokenRes.status + " " + tokenRes.body;
}

// The password is set in the same request that creates the user
const createRes = http.post(base + "/admin/realms/" + encodeURIComponent(realm) + "/users", {
    headers: {
        "Authorization": "Bearer " + json(tokenRes.body).access_token,
        "Content-Type": "application/json"
    },
    body: JSON.stringify({
        username: KC_NEW_USERNAME,
        enabled: true,
        emailVerified: true,
        email: KC_NEW_USERNAME + "@example.com",
        firstName: "Test",
        lastName: "User",
        credentials: [{ type: "password", value: KC_NEW_PASSWORD, temporary: false }]
    })
});

// 409 = the user already exists (e.g. test run before): nothing to do
if(createRes.status != 201 && createRes.status != 409) {
    throw "Create Keycloak user failed: " + createRes.status + " " + createRes.body;
}
console.log("Keycloak user " + KC_NEW_USERNAME + " status: " + createRes.status);