package com.bkap.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // ← Cho phép dùng @PreAuthorize trên method
public class WebConfiguration {

	@Autowired
	private JwtAuthFilter jwtAuthFilter;

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
				// Dùng CORS config bên dưới thay vì @CrossOrigin rải rác
				.cors(cors -> cors.configurationSource(corsConfigurationSource()))

				// Tắt CSRF vì dùng JWT stateless (không dùng session/cookie)
				.csrf(csrf -> csrf.disable())

				// Không tạo session — mỗi request tự mang token
				.sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

				.authorizeHttpRequests(auth -> auth
						// Auth endpoints: ai cũng gọi được
						.requestMatchers("/api/v1/login").permitAll().requestMatchers("/api/v1/usersRegister")
						.permitAll().requestMatchers("/api/v1/moodle/**").permitAll()

						// GET courses: ai cũng xem được (không cần đăng nhập)
						.requestMatchers(HttpMethod.GET, "/api/v1/courses/**").permitAll()

						// Cho phép ai cũng có thể lấy danh sách danh mục để hiển thị lên Menu/Filter
						.requestMatchers(HttpMethod.GET, "/api/v1/categories/**").permitAll()

						// POST, PUT, DELETE courses: chỉ ADMIN
						.requestMatchers(HttpMethod.POST, "/api/v1/courses/**").hasRole("ADMIN")
						.requestMatchers(HttpMethod.PUT, "/api/v1/courses/**").hasRole("ADMIN")
						.requestMatchers(HttpMethod.DELETE, "/api/v1/courses/**").hasRole("ADMIN")

						// Còn lại phải đăng nhập
						.anyRequest().authenticated())

				// Gắn filter JWT vào trước filter mặc định của Spring Security
				.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

		return http.build();
	}

	// CORS config tập trung — thay thế addCorsMappings cũ
	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOrigins(List.of("http://localhost:3001"));
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Origin", "X-Requested-With"));
		config.setAllowCredentials(false);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		return source;
	}
}