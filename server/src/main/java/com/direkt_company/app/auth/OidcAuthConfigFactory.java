package com.direkt_company.app.auth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.oauth2.sdk.auth.ClientAuthenticationMethod;
import java.util.Optional;
import org.json.*;
import org.pac4j.core.authorization.authorizer.IsAuthenticatedAuthorizer;
import org.pac4j.core.authorization.authorizer.RequireAnyRoleAuthorizer;
import org.pac4j.core.config.Config;
import org.pac4j.core.config.ConfigFactory;
import org.pac4j.oidc.client.OidcClient;
import org.pac4j.oidc.config.OidcConfiguration;

public class OidcAuthConfigFactory implements ConfigFactory {

    private String wellKnownEndpoint;
    private String clientId;
    private String clientSecret;
    private String callbackUrl;
    private String adminRole;

    public OidcAuthConfigFactory(String wellKnownEndpoint, String clientId, String clientSecret, String callbackUrl, String adminRole) {
        this.wellKnownEndpoint = wellKnownEndpoint;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.callbackUrl = callbackUrl;
        this.adminRole = adminRole;
    }

    @Override
    public Config build(Object... arg0) {
        final OidcConfiguration oidcConfig = new OidcConfiguration();

        oidcConfig.setDiscoveryURI(wellKnownEndpoint);
        oidcConfig.setClientId(clientId);
        oidcConfig.setSecret(clientSecret);
        oidcConfig.setUseNonce(true);
        oidcConfig.setScope("openid email profile roles");
        oidcConfig.addCustomParam("prompt", "consent");
        oidcConfig.setClientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST);
        oidcConfig.setPreferredJwsAlgorithm(JWSAlgorithm.RS256);

        final OidcClient oidcClient = new OidcClient(oidcConfig);

        oidcClient.setCallbackUrl(callbackUrl);

        final Config config = new Config(oidcClient);

        oidcClient.setAuthorizationGenerator((ctx, session, profile) -> {
            if (profile.getAttribute("roles") != null) {
                String rolesString = profile.getAttribute("roles").toString();

                if (rolesString.charAt(0) == '[') {
                    try {
                        JSONArray arr = new JSONArray(rolesString);
                        for (int i = 0; i < arr.length(); i++) {
                            profile.addRole(arr.getString(i));
                        }
                    } catch (JSONException e) {}
                } else {
                    profile.addRole(rolesString);
                }
            }
            return Optional.of(profile);
        });

        config.addAuthorizer("isAdmin", new RequireAnyRoleAuthorizer(adminRole));
        config.addAuthorizer("isAuthenticated", new IsAuthenticatedAuthorizer());

        return config;
    }
}
