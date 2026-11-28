package com.megajobfair.auth;

import com.megajobfair.common.ApiException;
import com.megajobfair.domain.entity.Company;
import com.megajobfair.domain.entity.User;
import com.megajobfair.domain.repository.UserRepository;
import com.megajobfair.security.AuthUser;
import com.megajobfair.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        // Same message for "no such user" and "wrong password", so nobody can discover which emails exist
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid email or password");
        }
        JwtService.IssuedToken issued = jwtService.issue(user);
        Company company = user.getCompany();
        return new LoginResponse(issued.token(), issued.expiresAt(), user.getId(), user.getEmail(), user.getRole(),
                company == null ? null : company.getId(),
                company == null ? null : company.getName());
    }

    @Transactional(readOnly = true)
    public MeResponse me(AuthUser authUser) {
        User user = userRepository.findById(authUser.id())
                .orElseThrow(() -> ApiException.unauthorized("Account not found"));
        Company company = user.getCompany();
        return new MeResponse(user.getId(), user.getEmail(), user.getRole(),
                company == null ? null : company.getId(),
                company == null ? null : company.getName());
    }
}
