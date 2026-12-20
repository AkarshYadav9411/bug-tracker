package com.bugtracker.bugflow.config;

import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import com.bugtracker.bugflow.security.JwtStompChannelInterceptor;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
	private final String[] allowedOrigins;
	private final JwtStompChannelInterceptor jwtStompChannelInterceptor;

	public WebSocketConfig(@Value("${app.cors.allowed-origins:http://localhost:5173}") String origins,
			JwtStompChannelInterceptor jwtStompChannelInterceptor) {
		this.allowedOrigins = Arrays.stream(origins.split(",")).map(String::trim).toArray(String[]::new);
		this.jwtStompChannelInterceptor = jwtStompChannelInterceptor;
	}

	@Override
	public void configureMessageBroker(MessageBrokerRegistry registry) {
		registry.enableSimpleBroker("/queue");
		registry.setUserDestinationPrefix("/user");
		registry.setApplicationDestinationPrefixes("/app");
	}

	@Override
	public void configureClientInboundChannel(ChannelRegistration registration) {
		registration.interceptors(jwtStompChannelInterceptor);
	}

	@Override
	public void registerStompEndpoints(StompEndpointRegistry registry) {
		registry.addEndpoint("/ws").setAllowedOriginPatterns(allowedOrigins);
	}
}
