package com.hasalp.ctoulel_user_service.service;

import com.hasalp.ctoulel_user_service.client.TenantServiceClient;
import com.hasalp.ctoulel_user_service.dao.UserDao;
import com.hasalp.ctoulel_user_service.dto.CreateTenantAdminRequest;
import com.hasalp.ctoulel_user_service.dto.MembershipResponse;
import com.hasalp.ctoulel_user_service.dto.UserResponseDTO;
import com.hasalp.ctoulel_user_service.exception.ResourceExistsException;
import com.hasalp.ctoulel_user_service.exception.ResourceNotFoundException;
import com.hasalp.ctoulel_user_service.mapper.UserMapper;
import com.hasalp.ctoulel_user_service.model.Membership;
import com.hasalp.ctoulel_user_service.model.MembershipStatus;
import com.hasalp.ctoulel_user_service.model.Role;
import com.hasalp.ctoulel_user_service.model.User;
import com.hasalp.ctoulel_user_service.repository.MembershipRepository;
import com.hasalp.ctoulel_user_service.repository.RoleRepository;
import com.hasalp.ctoulel_user_service.security.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Operations reservees a la console super admin pour gerer l'admin d'un
 * tenant. Contrairement aux flux self-service (login, onboarding), ces
 * requetes n'ont pas de X-Tenant-Id (le super admin n'appartient a aucun
 * tenant) : TenantContext doit donc etre pose/nettoye manuellement autour
 * de chaque acces a une entite TenantAware, comme dans OnboardingService.
 *
 * Volontairement PAS @Transactional : Hibernate resout et met en cache le
 * tenant courant a la creation de la Session (premiere requete, meme sur une
 * entite non-TenantAware comme User/Role), pas lazily au premier acces a une
 * entite @TenantId. Avec @Transactional, existsByEmail()/adminRole() (avant
 * TenantContext.set) partageraient la meme Session que le save() du
 * Membership plus loin, figeant le tenant a "aucun tenant" pour toute la
 * methode - meme bug que celui documente dans OnboardingService, memes
 * causes. Chaque appel repository garde donc sa propre Session courte,
 * exactement comme OnboardingService.
 */
@Service
@RequiredArgsConstructor
public class SuperAdminService {

    private final UserDao userDao;
    private final RoleRepository roleRepository;
    private final MembershipRepository membershipRepository;
    private final PasswordEncoder passwordEncoder;
    private final TenantServiceClient tenantServiceClient;
    private final UserMapper mapper;

    public UserResponseDTO createTenantAdmin(UUID tenantId, CreateTenantAdminRequest request) {
        if (userDao.existsByEmail(request.email())) {
            throw new ResourceExistsException("Email déjà utilisé");
        }
        Role adminRole = adminRole();

        User user = new User();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(adminRole);
        user = userDao.save(user);

        upsertActiveAdminMembership(tenantId, user.getUserId(), adminRole);
        tenantServiceClient.updateOwner(tenantId, user.getUserId());

        return mapper.toDTO(user);
    }

    public UserResponseDTO assignExistingUserAsAdmin(UUID tenantId, Long userId) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable: " + userId));

        upsertActiveAdminMembership(tenantId, userId, adminRole());
        tenantServiceClient.updateOwner(tenantId, userId);

        return mapper.toDTO(user);
    }

    public MembershipResponse updateAdminMembershipStatus(UUID tenantId, Long userId, MembershipStatus status) {
        TenantContext.set(tenantId);
        try {
            Membership membership = membershipRepository.findByTenantIdAndUserId(tenantId, userId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Aucun membership pour l'utilisateur " + userId + " sur ce tenant"));
            membership.setStatus(status);
            return MembershipResponse.from(membershipRepository.save(membership));
        } finally {
            TenantContext.clear();
        }
    }

    private Role adminRole() {
        return roleRepository.findByName("ADMIN")
                .orElseThrow(() -> new ResourceNotFoundException("Role ADMIN introuvable"));
    }

    private void upsertActiveAdminMembership(UUID tenantId, Long userId, Role adminRole) {
        TenantContext.set(tenantId);
        try {
            Membership membership = membershipRepository.findByTenantIdAndUserId(tenantId, userId)
                    .orElse(new Membership());
            membership.setUserId(userId);
            membership.setRole(adminRole);
            membership.setStatus(MembershipStatus.ACTIVE);
            membershipRepository.save(membership);
        } finally {
            TenantContext.clear();
        }
    }
}
