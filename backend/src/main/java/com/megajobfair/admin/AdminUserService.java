package com.megajobfair.admin;

import com.megajobfair.admin.dto.PasswordRequest;
import com.megajobfair.admin.dto.UserCreateRequest;
import com.megajobfair.admin.dto.UserResponse;
import com.megajobfair.common.ApiException;
import com.megajobfair.common.Text;
import com.megajobfair.domain.entity.Company;
import com.megajobfair.domain.entity.User;
import com.megajobfair.domain.enums.Role;
import com.megajobfair.domain.repository.CompanyRepository;
import com.megajobfair.domain.repository.UserRepository;
import com.megajobfair.security.AuthUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Admin: create and manage logins (admins, company logins, help desk volunteers). */
@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserService(UserRepository userRepository,
                            CompanyRepository companyRepository,
                            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list(Role role) {
        List<User> users = role == null
                ? userRepository.findAllByOrderByRoleAscEmailAsc()
                : userRepository.findByRoleOrderByEmailAsc(role);
        return users.stream().map(this::toResponse).toList();
    }

    @Transactional
    public UserResponse create(UserCreateRequest r) {
        Company company = null;
        if (r.role() == Role.COMPANY) {
            if (r.companyId() == null) {
                throw ApiException.badRequest("companyId is required for a COMPANY login");
            }
            company = companyRepository.findById(r.companyId())
                    .orElseThrow(() -> ApiException.notFound("Company not found"));
        } else if (r.companyId() != null) {
            throw ApiException.badRequest("Only COMPANY logins belong to a company");
        }
        String email = Text.normalizeEmail(r.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("A login with email " + email + " already exists");
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(r.password()));
        user.setRole(r.role());
        user.setCompany(company);
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse resetPassword(Long id, PasswordRequest r) {
        User user = load(id);
        user.setPasswordHash(passwordEncoder.encode(r.password()));
        return toResponse(user);
    }

    /** Help desk volunteers who made replacements stay in the change log, so their login cannot be deleted. */
    @Transactional
    public void delete(Long id, AuthUser current) {
        User user = load(id);
        if (user.getId().equals(current.id())) {
            throw ApiException.conflict("You cannot delete your own login");
        }
        if (user.getRole() == Role.ADMIN && userRepository.countByRole(Role.ADMIN) <= 1) {
            throw ApiException.conflict("The last admin login cannot be deleted");
        }
        userRepository.delete(user);
        userRepository.flush();
    }

    private User load(Long id) {
        return userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
    }

    private UserResponse toResponse(User u) {
        Company c = u.getCompany();
        return new UserResponse(u.getId(), u.getEmail(), u.getRole(),
                c == null ? null : c.getId(), c == null ? null : c.getName());
    }
}
