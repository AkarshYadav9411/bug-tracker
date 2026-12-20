package com.bugtracker.bugflow.security;

import io.jsonwebtoken.JwtException;
import java.util.List;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

@Component
public class JwtStompChannelInterceptor implements ChannelInterceptor {
	private final JwtService jwtService;
	private final UserDetailsService userDetailsService;

	public JwtStompChannelInterceptor(JwtService jwtService, UserDetailsService userDetailsService) {
		this.jwtService = jwtService;
		this.userDetailsService = userDetailsService;
	}

	@Override
	public Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
		if (accessor == null) {
			return message;
		}
		if (StompCommand.CONNECT.equals(accessor.getCommand())) {
			List<String> authorization = accessor.getNativeHeader("Authorization");
			if (authorization == null || authorization.isEmpty() || !authorization.getFirst().startsWith("Bearer ")) {
				throw new IllegalArgumentException("A bearer token is required for WebSocket connections");
			}
			String token = authorization.getFirst().substring(7).trim();
			try {
				UserDetails user = userDetailsService.loadUserByUsername(jwtService.extractUsername(token));
				if (!jwtService.isTokenValid(token, user)) {
					throw new IllegalArgumentException("Invalid WebSocket bearer token");
				}
				accessor.setUser(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
			} catch (JwtException | IllegalArgumentException exception) {
				throw new IllegalArgumentException("Invalid WebSocket bearer token", exception);
			}
		} else if (accessor.getUser() == null) {
			throw new IllegalArgumentException("Authenticated WebSocket session required");
		} else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())
				&& !"/user/queue/notifications".equals(accessor.getDestination())) {
			throw new IllegalArgumentException("Subscription is not allowed");
		} else if (StompCommand.SEND.equals(accessor.getCommand())) {
			throw new IllegalArgumentException("Client messages are not accepted");
		}
		return message;
	}
}
