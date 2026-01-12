package com.campost.dmp.config;

import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.referentiel.repository.UtilisateurRepository;
import com.campost.dmp.security.service.TokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final TokenService tokenService;
    private final UtilisateurRepository userRepo;

    public JwtAuthenticationFilter(TokenService tokenService, UtilisateurRepository userRepo) {
        this.tokenService = tokenService;
        this.userRepo = userRepo;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            Long userId = tokenService.resolveUserId(token);

            if (userId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                Utilisateur user = userRepo.findWithGroupesById(userId).orElse(null);

                if (user != null && Boolean.TRUE.equals(user.getActive())) {
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    user,
                                    null,
                                    Collections.emptyList() // tu peux mettre les authorities ici si nécessaire
                            );
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
        }

        filterChain.doFilter(request, response);
    }
}
