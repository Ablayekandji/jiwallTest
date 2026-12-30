package com.example.jiwalltest.identity.services;

import com.example.jiwalltest.identity.entities.User;
import com.example.jiwalltest.identity.entities.UserProjectAssignment;
import com.example.jiwalltest.identity.repositories.UserProjectAssignmentRepository;
import com.example.jiwalltest.identity.repositories.UserRepository;
import com.example.jiwalltest.identity.security.JiwallUserDetails;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class JiwallUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final UserProjectAssignmentRepository assignmentRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String rawPhone) throws UsernameNotFoundException {
        String phone = normalizeOrFail(rawPhone);
        User user = userRepository.findByPhone(phone)
                .orElseThrow(() -> new UsernameNotFoundException("Téléphone ou mot de passe incorrect."));
        return buildUserDetails(user);
    }

    @Transactional(readOnly = true)
    public JiwallUserDetails loadUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable."));
        return buildUserDetails(user);
    }

    private JiwallUserDetails buildUserDetails(User user) {
        Set<Long> projectIds = assignmentRepository.findByUserId(user.getId()).stream()
                .map(UserProjectAssignment::getProjectId)
                .collect(Collectors.toSet());

        return new JiwallUserDetails(
                user.getId(),
                user.getPhone(),
                user.getFullName(),
                user.getPasswordHash(),
                user.getRole(),
                user.getOrganizationId(),
                projectIds,
                user.isEnabled()
        );
    }

    private String normalizeOrFail(String rawPhone) {
        try {
            return PhoneNormalizer.normalize(rawPhone);
        } catch (IllegalArgumentException exception) {
            throw new UsernameNotFoundException("Téléphone ou mot de passe incorrect.", exception);
        }
    }
}
