package com.helpdesk.service;

import com.helpdesk.domain.entity.AppUser;
import com.helpdesk.domain.repository.AppUserRepository;
import com.helpdesk.security.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminUserService {

    private final AppUserRepository appUserRepository;

    public AdminUserService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    public List<AppUser> findAll() {
        return appUserRepository.findAll();
    }

    public List<AppUser> findByRole(Role role) {
        return appUserRepository.findAll().stream()
                .filter(u -> u.getRole() == role)
                .toList();
    }

    @Transactional
    public void updateRole(Long id, Role role) {
        AppUser user = appUserRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Користувача не знайдено"));
        user.setRole(role);
    }

    @Transactional
    public void deleteUser(Long id) {
        appUserRepository.deleteById(id);
    }
}
