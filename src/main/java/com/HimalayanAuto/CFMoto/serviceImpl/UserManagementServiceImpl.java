package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.UserMapper;
import com.HimalayanAuto.CFMoto.model.identity.Role;
import com.HimalayanAuto.CFMoto.model.identity.User;
import com.HimalayanAuto.CFMoto.repository.identity.RoleRepository;
import com.HimalayanAuto.CFMoto.repository.identity.UserRepository;
import com.HimalayanAuto.CFMoto.service.UserManagementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class UserManagementServiceImpl implements UserManagementService {

    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final UserMapper mapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public MiscDtos.UserManagementResponse create(MiscDtos.CreateUserRequest req, UserPrincipal actor) {
        if (userRepo.existsByEmailAndDeletedAtIsNull(req.email())) {
            throw new BusinessException("DUPLICATE_EMAIL", "Email already in use: " + req.email());
        }
        User user = new User();
        user.setEmail(req.email());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setFullName(req.fullName());
        user.setPhone(req.phone());
        user.setIsActive(true);
        user.setFailedLoginCount(0);
        if (req.roleIds() != null) {
            Set<Role> roles = new HashSet<>(roleRepo.findAllById(req.roleIds()));
            user.setRoles(roles);
        }
        user = userRepo.save(user);
        log.info("User created: {} by {}", user.getEmail(), actor.getEmail());
        return mapper.toManagementResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public MiscDtos.UserManagementResponse getById(UUID id) {
        return mapper.toManagementResponse(userRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id)));
    }

    @Override
    public MiscDtos.UserManagementResponse update(UUID id, MiscDtos.UpdateUserRequest req, UserPrincipal actor) {
        User user = userRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
        if (req.fullName() != null) user.setFullName(req.fullName());
        if (req.phone() != null) user.setPhone(req.phone());
        if (req.isActive() != null) user.setIsActive(req.isActive());
        if (req.roleIds() != null) {
            Set<Role> roles = new HashSet<>(roleRepo.findAllById(req.roleIds()));
            user.setRoles(roles);
        }
        user = userRepo.save(user);
        return mapper.toManagementResponse(user);
    }

    @Override
    public void deactivate(UUID id, UserPrincipal actor) {
        User user = userRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
        if (user.getId().equals(actor.getId())) {
            throw new BusinessException("CANNOT_DEACTIVATE_SELF", "You cannot deactivate your own account");
        }
        user.setIsActive(false);
        user.setDeletedAt(Instant.now());
        userRepo.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MiscDtos.UserManagementResponse> list() {
        return userRepo.findAll().stream()
                .map(mapper::toManagementResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MiscDtos.RoleResponse> listRoles() {
        return roleRepo.findAll().stream()
                .map(mapper::toRoleResponse).toList();
    }
}
