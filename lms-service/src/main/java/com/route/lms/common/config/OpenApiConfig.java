package com.route.lms.common.config;

import com.route.lms.common.security.AuthUser;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Configuration;

/** Adds the "Authorize" button to Swagger UI: paste the access token there. */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Route LMS API", version = "1.0",
                description = "Log in with POST /api/v1/auth/login, then press Authorize and paste the accessToken."),
        servers = @Server(url = "/"),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {

    static {
        // The logged-in user comes from the token, it is not a request parameter
        SpringDocUtils.getConfig().addRequestWrapperToIgnore(AuthUser.class);
    }
}
