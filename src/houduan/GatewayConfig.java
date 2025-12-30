package houduan;

import com.campus.gateway.filter.AuthFilter;
import com.campus.gateway.filter.RateLimitFilter;
import com.campus.gateway.filter.LoggingFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class GatewayConfig {

    private final AuthFilter authFilter;
    private final RateLimitFilter rateLimitFilter;
    private final LoggingFilter loggingFilter;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // 用户服务路由
                .route("user-service", r -> r
                        .path("/api/user/**", "/api/auth/**")
                        .filters(f -> f
                                .filter(rateLimitFilter)
                                .filter(authFilter)
                                .filter(loggingFilter)
                                .stripPrefix(1))
                        .uri("lb://user-service"))

                // 活动服务路由
                .route("activity-service", r -> r
                        .path("/api/activity/**")
                        .filters(f -> f
                                .filter(rateLimitFilter)
                                .filter(loggingFilter)
                                .stripPrefix(1))
                        .uri("lb://activity-service"))

                // 报名服务路由
                .route("registration-service", r -> r
                        .path("/api/registration/**")
                        .filters(f -> f
                                .filter(rateLimitFilter)
                                .filter(authFilter)
                                .filter(loggingFilter)
                                .stripPrefix(1))
                        .uri("lb://registration-service"))

                // 统计服务路由
                .route("stats-service", r -> r
                        .path("/api/stats/**")
                        .filters(f -> f
                                .filter(rateLimitFilter)
                                .filter(authFilter)
                                .filter(loggingFilter)
                                .stripPrefix(1))
                        .uri("lb://monitor-service"))

                // 管理后台路由
                .route("admin-service", r -> r
                        .path("/api/admin/**")
                        .filters(f -> f
                                .filter(rateLimitFilter)
                                .filter(authFilter)
                                .filter(loggingFilter)
                                .stripPrefix(1))
                        .uri("lb://user-service"))

                .build();
    }
}
