package com.direkt_company.app.routes;

import java.util.Optional;

import org.pac4j.core.config.Config;
import org.pac4j.core.context.WebContext;
import org.pac4j.core.engine.CallbackLogic;
import org.pac4j.core.engine.DefaultCallbackLogic;
import org.pac4j.core.exception.http.RedirectionAction;
import org.pac4j.core.profile.ProfileManager;
import org.pac4j.core.profile.UserProfile;
import org.pac4j.jee.context.session.JEESessionStore;
import org.pac4j.oidc.client.OidcClient;
import org.pac4j.sparkjava.CallbackRoute;
import org.pac4j.sparkjava.LogoutRoute;
import org.pac4j.sparkjava.SecurityFilter;
import org.pac4j.sparkjava.SparkHttpActionAdapter;
import org.pac4j.sparkjava.SparkWebContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.direkt_company.app.DbHandler;

import static spark.Spark.before;
import static spark.Spark.get;
import static spark.Spark.post;
import static spark.Spark.redirect;

public class AuthRoutes {
    private static final Logger log = LoggerFactory.getLogger(AuthRoutes.class);

    public static void registerRoutes(DbHandler db, Config authConfig, String appHomeUrl) {

        final CallbackRoute callback = new CallbackRoute(authConfig, null, true);

        CallbackLogic customCallbackLogic = (
                webContext,
                sessionStore,
                config,
                httpActionAdapter,
                inputDefaultUrl,
                inputRenewSession,
                defaultClient) -> {
            DefaultCallbackLogic defaultCallbackLogic = new DefaultCallbackLogic();
            Object result = defaultCallbackLogic.perform(
                    webContext,
                    sessionStore,
                    config,
                    httpActionAdapter,
                    inputDefaultUrl,
                    inputRenewSession,
                    defaultClient);

            return result;
        };

        callback.setCallbackLogic(customCallbackLogic);
        get("/login-callback", callback);
        post("/login-callback", callback);

        // global auth check
        before((req, res) -> {
            final WebContext context = new SparkWebContext(req, res);
            final ProfileManager manager = new ProfileManager(context, JEESessionStore.INSTANCE);
            final Optional<UserProfile> profile = manager.getProfile();
            req.attribute("loggedIn", profile.isPresent());
            req.attribute("profile", profile.orElse(null));
            if (profile.isPresent()) {
                if(profile.get().getAttributes().containsKey("verified")) {
                    req.attribute("verified", profile.get().getAttributes().get("verified").equals("true"));
                    log.debug("User verified=true for {}", profile.get().getId());
                } else {
                    log.debug("User verified=false for {}", profile.get().getId());
                    req.attribute("verified", false);
                }
                req.attribute("userId", profile.get().getId());
            }
        });

        before("/login", new SecurityFilter(authConfig, null));
        redirect.get("/login", "/");

        final LogoutRoute logoutRoute = new LogoutRoute(authConfig);
        logoutRoute.setDefaultUrl(appHomeUrl);
        logoutRoute.setLogoutUrlPattern(appHomeUrl + "/.*");
        logoutRoute.setLocalLogout(true);
        logoutRoute.setCentralLogout(true);
        logoutRoute.setDestroySession(true);
        get("/logout", logoutRoute);

        get("/updateprofile", (req, res) -> {
            final WebContext context = new SparkWebContext(req, res);
            OidcClient oidcClient = (OidcClient) authConfig.getClients().findClient("OidcClient").get();
            oidcClient.getConfiguration().addCustomParam("kc_action", "UPDATE_PROFILE");
            RedirectionAction action = oidcClient.getRedirectionAction(context, JEESessionStore.INSTANCE).get();
            oidcClient.getConfiguration().getCustomParams().remove("kc_action");
            SparkHttpActionAdapter.INSTANCE.adapt(action, context);
            return null;
        });

        get("/updatepassword", (req, res) -> {
            final WebContext context = new SparkWebContext(req, res);
            OidcClient oidcClient = (OidcClient) authConfig.getClients().findClient("OidcClient").get();
            oidcClient.getConfiguration().addCustomParam("kc_action", "UPDATE_PASSWORD");
            RedirectionAction action = oidcClient.getRedirectionAction(context, JEESessionStore.INSTANCE).get();
            oidcClient.getConfiguration().getCustomParams().remove("kc_action");
            SparkHttpActionAdapter.INSTANCE.adapt(action, context);
            return null;
        });
    }

}
