package org.chivqsss.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.chivqsss.domains.Post;
import org.chivqsss.repository.PostRepository;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Фільтр автентифікації IoT-пристроїв за ключем поста (заголовок X-Device-Key).
 * Ключ порівнюється за SHA-256 хешем, що зберігається в реєстрі постів.
 */
@Component
public class DeviceAuthFilter extends OncePerRequestFilter {

    private static final String HEADER = "X-Device-Key";

    private final PostRepository postRepository;

    public DeviceAuthFilter(PostRepository postRepository) {
        this.postRepository = postRepository;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String deviceKey = request.getHeader(HEADER);
        if (deviceKey != null && !deviceKey.isBlank()
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            authenticate(deviceKey);
        }
        filterChain.doFilter(request, response);
    }

    private void authenticate(String deviceKey) {
        String hash = DeviceKeys.sha256(deviceKey);
        Optional<Post> postOpt = postRepository.findByDeviceKeyHash(hash);
        if (postOpt.isEmpty()) {
            return;
        }
        Post post = postOpt.get();
        AuthPrincipal.Device principal = new AuthPrincipal.Device(post.getId(), post.getTenantId());
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_DEVICE"));
        var authentication = new UsernamePasswordAuthenticationToken(principal, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
