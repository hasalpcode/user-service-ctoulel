package com.hasalp.ctoulel_user_service.service;

import com.hasalp.ctoulel_user_service.dto.MembershipRequest;
import com.hasalp.ctoulel_user_service.dto.MembershipResponse;
import com.hasalp.ctoulel_user_service.exception.ResourceExistsException;
import com.hasalp.ctoulel_user_service.exception.ResourceNotFoundException;
import com.hasalp.ctoulel_user_service.exception.RoleQuotaExceededException;
import com.hasalp.ctoulel_user_service.model.Membership;
import com.hasalp.ctoulel_user_service.model.MembershipStatus;
import com.hasalp.ctoulel_user_service.model.Role;
import com.hasalp.ctoulel_user_service.repository.MembershipRepository;
import com.hasalp.ctoulel_user_service.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MembershipServiceImpl implements MembershipService {

    /**
     * Limites par tenant demandees explicitement par le client : au-dela,
     * la gestion des roles devient difficile a suivre pour une petite
     * association. Purement une regle metier, pas une contrainte technique.
     */
    private static final Map<String, Integer> ROLE_QUOTAS = Map.of(
            "COMPTABLE", 3,
            "ADMIN", 2
    );

    private final MembershipRepository membershipRepository;
    private final RoleRepository roleRepository;

    @Override
    @Transactional
    public MembershipResponse create(MembershipRequest request) {
        if (membershipRepository.existsByTenantIdAndUserId(request.tenantId(), request.userId())) {
            throw new ResourceExistsException(
                    "Un membership existe deja pour cet utilisateur dans ce tenant");
        }
        Role role = roleRepository.findById(request.roleId())
                .orElseThrow(() -> new ResourceNotFoundException("Role introuvable: " + request.roleId()));

        enforceRoleQuota(request.tenantId(), role.getName(), null);

        Membership membership = new Membership();
        membership.setTenantId(request.tenantId());
        membership.setUserId(request.userId());
        membership.setRole(role);
        membership.setStatus(MembershipStatus.ACTIVE);

        return MembershipResponse.from(membershipRepository.save(membership));
    }

    @Override
    public List<MembershipResponse> findByUserId(Long userId) {
        return membershipRepository.findByUserId(userId).stream()
                .map(MembershipResponse::from)
                .toList();
    }

    @Override
    public List<MembershipResponse> findByTenantId(UUID tenantId) {
        return membershipRepository.findByTenantId(tenantId).stream()
                .map(MembershipResponse::from)
                .toList();
    }

    @Override
    public Optional<MembershipResponse> findByTenantIdAndUserId(UUID tenantId, Long userId) {
        return membershipRepository.findByTenantIdAndUserId(tenantId, userId)
                .map(MembershipResponse::from);
    }

    @Override
    @Transactional
    public MembershipResponse updateRole(UUID tenantId, Long userId, Long roleId) {
        Membership membership = membershipRepository.findByTenantIdAndUserId(tenantId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucun membership pour l'utilisateur " + userId + " sur ce tenant"));

        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role introuvable: " + roleId));

        enforceRoleQuota(tenantId, role.getName(), membership.getUserId());

        membership.setRole(role);
        return MembershipResponse.from(membershipRepository.save(membership));
    }

    /**
     * excludeUserId : lors d'un changement de role, le membership qu'on
     * est en train de modifier ne doit pas se compter lui-meme (sinon
     * repasser un COMPTABLE deja existant au role COMPTABLE echouerait a
     * tort une fois le quota atteint).
     */
    private void enforceRoleQuota(UUID tenantId, String roleName, Long excludeUserId) {
        Integer max = ROLE_QUOTAS.get(roleName.toUpperCase());
        if (max == null) {
            return;
        }

        long current = membershipRepository.findByTenantId(tenantId).stream()
                .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                .filter(m -> excludeUserId == null || !m.getUserId().equals(excludeUserId))
                .filter(m -> roleName.equalsIgnoreCase(m.getRole().getName()))
                .count();

        if (current >= max) {
            throw new RoleQuotaExceededException(
                    "Limite de " + max + " " + roleName + " atteinte pour ce tenant");
        }
    }
}
