package com.hasalp.ctoulel_user_service.controller;

import com.hasalp.ctoulel_user_service.dto.RoleResponseDTO;
import com.hasalp.ctoulel_user_service.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Liste les roles disponibles (table globale, non specifique a un tenant).
 * Permet au client de resoudre un role_id par nom plutot que de le coder en
 * dur - un role_id code en dur avait deja cause un bug en prod (nouveaux
 * membres crees en ADMIN au lieu de USER car role_id=1 n'est pas USER sur
 * toutes les bases).
 */
@RestController
@RequestMapping("/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleRepository roleRepository;

    @GetMapping
    public List<RoleResponseDTO> getAll() {
        return roleRepository.findAll().stream()
                .map(r -> new RoleResponseDTO(r.getRoleid(), r.getName()))
                .toList();
    }
}
