package com.example.jiwalltest.bootstrap;

import com.example.jiwalltest.identity.entities.Organization;
import com.example.jiwalltest.identity.entities.OrganizationType;
import com.example.jiwalltest.identity.entities.Trade;
import com.example.jiwalltest.identity.entities.User;
import com.example.jiwalltest.identity.entities.UserProjectAssignment;
import com.example.jiwalltest.identity.entities.UserRole;
import com.example.jiwalltest.identity.repositories.OrganizationRepository;
import com.example.jiwalltest.identity.repositories.UserProjectAssignmentRepository;
import com.example.jiwalltest.identity.repositories.UserRepository;
import com.example.jiwalltest.identity.services.PhoneNormalizer;
import com.example.jiwalltest.project.entities.Lot;
import com.example.jiwalltest.project.entities.Project;
import com.example.jiwalltest.project.entities.ProjectOrganization;
import com.example.jiwalltest.project.repositories.LotRepository;
import com.example.jiwalltest.project.repositories.ProjectOrganizationRepository;
import com.example.jiwalltest.project.repositories.ProjectRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
public class DataSeeder implements ApplicationRunner {

    private static final String JIWALL = "Jiwall";
    private static final String PLOMBERIE_MOUSSA = "Plomberie Moussa";
    private static final String PLOMBERIE_IBRAHIMA = "Plomberie Ibrahima";

    private static final String ALOE = "ALOE";
    private static final String BAOBAB = "BAOBAB";

    private static final List<String> ALOE_LOTS = List.of("A201", "A202", "A301", "A302");
    private static final List<String> BAOBAB_LOTS = List.of("B201", "B202", "B301", "B302");

    private static final String PHONE_ADMIN = "221770000000";
    private static final String PHONE_AMADOU = "221770000001";
    private static final String PHONE_FATOU = "221770000002";
    private static final String PHONE_MOUSSA = "221770000003";
    private static final String PHONE_IBRAHIMA = "221770000004";

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final UserProjectAssignmentRepository userProjectAssignmentRepository;
    private final ProjectRepository projectRepository;
    private final LotRepository lotRepository;
    private final ProjectOrganizationRepository projectOrganizationRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;
    private final String userPassword;

    public DataSeeder(
            OrganizationRepository organizationRepository,
            UserRepository userRepository,
            UserProjectAssignmentRepository userProjectAssignmentRepository,
            ProjectRepository projectRepository,
            LotRepository lotRepository,
            ProjectOrganizationRepository projectOrganizationRepository,
            PasswordEncoder passwordEncoder,
            @Value("${jiwall.seed.admin-password}") String adminPassword,
            @Value("${jiwall.seed.user-password}") String userPassword
    ) {
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.userProjectAssignmentRepository = userProjectAssignmentRepository;
        this.projectRepository = projectRepository;
        this.lotRepository = lotRepository;
        this.projectOrganizationRepository = projectOrganizationRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
        this.userPassword = userPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Map<String, Organization> organizations = seedOrganizations();
        Map<String, Project> projects = seedProjects();
        seedLots(projects);
        seedProjectOrganizations(projects, organizations);
        Map<String, User> users = seedUsers(organizations);
        seedAssignments(users, projects);
        log.info("Vérification des données de démarrage terminée.");
    }

    private Map<String, Organization> seedOrganizations() {
        Map<String, Organization> organizations = organizationRepository.findAll().stream()
                .collect(Collectors.toMap(Organization::getName, Function.identity()));
        List<Organization> toCreate = new ArrayList<>();

        addOrganizationIfMissing(organizations, toCreate, JIWALL, OrganizationType.INTERNAL, null);
        addOrganizationIfMissing(organizations, toCreate, PLOMBERIE_MOUSSA, OrganizationType.EXTERNAL, Trade.PLUMBING);
        addOrganizationIfMissing(organizations, toCreate, PLOMBERIE_IBRAHIMA, OrganizationType.EXTERNAL, Trade.PLUMBING);

        if (!toCreate.isEmpty()) {
            organizationRepository.saveAll(toCreate)
                    .forEach(organization -> organizations.put(organization.getName(), organization));
        }
        return organizations;
    }

    private void addOrganizationIfMissing(
            Map<String, Organization> organizations,
            List<Organization> toCreate,
            String name,
            OrganizationType type,
            Trade trade
    ) {
        if (organizations.containsKey(name)) {
            return;
        }
        Organization organization = new Organization();
        organization.setName(name);
        organization.setType(type);
        organization.setTrade(trade);
        toCreate.add(organization);
    }

    private Map<String, Project> seedProjects() {
        Map<String, Project> projects = projectRepository.findAll().stream()
                .collect(Collectors.toMap(Project::getCode, Function.identity()));
        List<Project> toCreate = new ArrayList<>();

        addProjectIfMissing(projects, toCreate, ALOE, "Aloe");
        addProjectIfMissing(projects, toCreate, BAOBAB, "Baobab");

        if (!toCreate.isEmpty()) {
            projectRepository.saveAll(toCreate)
                    .forEach(project -> projects.put(project.getCode(), project));
        }
        return projects;
    }

    private void addProjectIfMissing(
            Map<String, Project> projects,
            List<Project> toCreate,
            String code,
            String name
    ) {
        if (projects.containsKey(code)) {
            return;
        }
        Project project = new Project();
        project.setCode(code);
        project.setName(name);
        toCreate.add(project);
    }

    private void seedLots(Map<String, Project> projects) {
        Set<String> existingKeys = lotRepository.findAll().stream()
                .map(lot -> key(lot.getProjectId(), lot.getCode()))
                .collect(Collectors.toSet());
        List<Lot> toCreate = new ArrayList<>();

        addLotsIfMissing(toCreate, existingKeys, projects.get(ALOE).getId(), ALOE_LOTS);
        addLotsIfMissing(toCreate, existingKeys, projects.get(BAOBAB).getId(), BAOBAB_LOTS);

        if (!toCreate.isEmpty()) {
            lotRepository.saveAll(toCreate);
        }
    }

    private void addLotsIfMissing(
            List<Lot> toCreate,
            Set<String> existingKeys,
            Long projectId,
            List<String> codes
    ) {
        for (String code : codes) {
            if (!existingKeys.add(key(projectId, code))) {
                continue;
            }
            Lot lot = new Lot();
            lot.setProjectId(projectId);
            lot.setCode(code);
            toCreate.add(lot);
        }
    }

    private void seedProjectOrganizations(
            Map<String, Project> projects,
            Map<String, Organization> organizations
    ) {
        Set<String> existingKeys = projectOrganizationRepository.findAll().stream()
                .map(link -> key(link.getProjectId(), link.getOrganizationId()))
                .collect(Collectors.toSet());
        List<ProjectOrganization> toCreate = new ArrayList<>();

        addProjectOrganizationIfMissing(
                toCreate,
                existingKeys,
                projects.get(ALOE).getId(),
                organizations.get(PLOMBERIE_MOUSSA).getId()
        );
        addProjectOrganizationIfMissing(
                toCreate,
                existingKeys,
                projects.get(BAOBAB).getId(),
                organizations.get(PLOMBERIE_IBRAHIMA).getId()
        );

        if (!toCreate.isEmpty()) {
            projectOrganizationRepository.saveAll(toCreate);
        }
    }

    private void addProjectOrganizationIfMissing(
            List<ProjectOrganization> toCreate,
            Set<String> existingKeys,
            Long projectId,
            Long organizationId
    ) {
        if (!existingKeys.add(key(projectId, organizationId))) {
            return;
        }
        ProjectOrganization link = new ProjectOrganization();
        link.setProjectId(projectId);
        link.setOrganizationId(organizationId);
        toCreate.add(link);
    }

    private Map<String, User> seedUsers(Map<String, Organization> organizations) {
        Map<String, User> users = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getPhone, Function.identity()));
        List<SeedUser> definitions = List.of(
                new SeedUser(PHONE_ADMIN, "Administrateur Jiwall", UserRole.ADMIN, JIWALL, adminPassword),
                new SeedUser(PHONE_AMADOU, "Amadou", UserRole.INTERNAL_ENGINEER, JIWALL, userPassword),
                new SeedUser(PHONE_FATOU, "Fatou", UserRole.INTERNAL_ENGINEER, JIWALL, userPassword),
                new SeedUser(PHONE_MOUSSA, "Moussa", UserRole.EXTERNAL_PROVIDER, PLOMBERIE_MOUSSA, userPassword),
                new SeedUser(PHONE_IBRAHIMA, "Ibrahima", UserRole.EXTERNAL_PROVIDER, PLOMBERIE_IBRAHIMA, userPassword)
        );
        List<User> toCreate = new ArrayList<>();

        for (SeedUser definition : definitions) {
            String phone = PhoneNormalizer.normalize(definition.phone());
            if (users.containsKey(phone)) {
                continue;
            }
            User user = new User();
            user.setPhone(phone);
            user.setFullName(definition.fullName());
            user.setPasswordHash(passwordEncoder.encode(definition.rawPassword()));
            user.setRole(definition.role());
            user.setOrganizationId(organizations.get(definition.organizationName()).getId());
            user.setEnabled(true);
            toCreate.add(user);
        }

        if (!toCreate.isEmpty()) {
            userRepository.saveAll(toCreate).forEach(user -> users.put(user.getPhone(), user));
        }
        return users;
    }

    private void seedAssignments(Map<String, User> users, Map<String, Project> projects) {
        Set<String> existingKeys = userProjectAssignmentRepository.findAll().stream()
                .map(assignment -> key(assignment.getUserId(), assignment.getProjectId()))
                .collect(Collectors.toSet());
        List<UserProjectAssignment> toCreate = new ArrayList<>();

        addAssignmentIfMissing(
                toCreate,
                existingKeys,
                users.get(PHONE_AMADOU).getId(),
                projects.get(ALOE).getId()
        );
        addAssignmentIfMissing(
                toCreate,
                existingKeys,
                users.get(PHONE_AMADOU).getId(),
                projects.get(BAOBAB).getId()
        );
        addAssignmentIfMissing(
                toCreate,
                existingKeys,
                users.get(PHONE_FATOU).getId(),
                projects.get(ALOE).getId()
        );
        addAssignmentIfMissing(
                toCreate,
                existingKeys,
                users.get(PHONE_MOUSSA).getId(),
                projects.get(ALOE).getId()
        );
        addAssignmentIfMissing(
                toCreate,
                existingKeys,
                users.get(PHONE_IBRAHIMA).getId(),
                projects.get(BAOBAB).getId()
        );

        if (!toCreate.isEmpty()) {
            userProjectAssignmentRepository.saveAll(toCreate);
        }
    }

    private void addAssignmentIfMissing(
            List<UserProjectAssignment> toCreate,
            Set<String> existingKeys,
            Long userId,
            Long projectId
    ) {
        if (!existingKeys.add(key(userId, projectId))) {
            return;
        }
        UserProjectAssignment assignment = new UserProjectAssignment();
        assignment.setUserId(userId);
        assignment.setProjectId(projectId);
        toCreate.add(assignment);
    }

    private static String key(Object first, Object second) {
        return first + ":" + second;
    }

    private record SeedUser(
            String phone,
            String fullName,
            UserRole role,
            String organizationName,
            String rawPassword
    ) {
    }
}
