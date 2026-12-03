package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.UserRepository;
import es.uclm.esi.iso2.c5.dto.PermissionResponseDTO;
import es.uclm.esi.iso2.c5.dto.RoleCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.RoleResponseDTO;
import es.uclm.esi.iso2.c5.dto.RoleUpdateRequestDTO;
import es.uclm.esi.iso2.c5.model.PermissionEntity;
import es.uclm.esi.iso2.c5.model.RoleEntity;
import es.uclm.esi.iso2.c5.exception.ProtectedRoleException;
import es.uclm.esi.iso2.c5.exception.ResourceNotFoundException;
import es.uclm.esi.iso2.c5.exception.RoleAlreadyExistsException;
import es.uclm.esi.iso2.c5.exception.RoleInUseException;
import es.uclm.esi.iso2.c5.repository.PermissionRepository;
import es.uclm.esi.iso2.c5.repository.RoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class RoleServiceImpl implements IRoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;

    public RoleServiceImpl(RoleRepository roleRepository,
                           PermissionRepository permissionRepository,
                           UserRepository userRepository) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleResponseDTO> getAllRoles(Boolean active) {
        List<RoleEntity> roles;
        if (active != null) {
            roles = roleRepository.findByActive(active);
        } else {
            roles = roleRepository.findAll();
        }
        return roles.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public RoleResponseDTO getRoleById(Long id) {
        RoleEntity role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el rol con ID: " + id));
        return toDTO(role);
    }

    @Override
    public RoleResponseDTO createRole(RoleCreateRequestDTO dto) {
        if (roleRepository.existsByName(dto.getName())) {
            throw new RoleAlreadyExistsException("Ya existe un rol registrado con el nombre: " + dto.getName());
        }

        Set<Long> uniqueIds = new HashSet<>(dto.getPermissionIds());
        List<PermissionEntity> permissions = permissionRepository.findAllById(uniqueIds);
        if (permissions.size() != uniqueIds.size()) {
            throw new ResourceNotFoundException("Uno o más identificadores de permisos no existen en el catálogo");
        }

        RoleEntity entity = new RoleEntity(dto.getName(), dto.getDescription(), true, false);
        entity.setPermissions(new HashSet<>(permissions));

        RoleEntity saved = roleRepository.save(entity);
        return toDTO(saved);
    }

    @Override
    public RoleResponseDTO updateRole(Long id, RoleUpdateRequestDTO dto) {
        RoleEntity role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el rol con ID: " + id));

        if (dto.getDescription() != null) {
            role.setDescription(dto.getDescription());
        }
        if (dto.getActive() != null) {
            role.setActive(dto.getActive());
        }
        if (dto.getPermissionIds() != null && !dto.getPermissionIds().isEmpty()) {
            List<PermissionEntity> permissions = permissionRepository.findAllById(dto.getPermissionIds());
            if (permissions.size() != dto.getPermissionIds().size()) {
                throw new ResourceNotFoundException("Uno o más identificadores de permisos no existen en el catálogo");
            }
            role.setPermissions(new HashSet<>(permissions));
        }

        RoleEntity updated = roleRepository.save(role);
        return toDTO(updated);
    }

    @Override
    public void deleteRole(Long id) {
        RoleEntity role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el rol con ID: " + id));

        if (role.isProtected()) {
            throw new ProtectedRoleException("No está permitido eliminar un rol protegido del sistema (" + role.getName() + ")");
        }

        if (userRepository.existsByRole(role.getName())) {
            throw new RoleInUseException("No se puede eliminar el rol porque se encuentra asignado a uno o más usuarios activos");
        }

        roleRepository.delete(role);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PermissionResponseDTO> getAllPermissions() {
        return permissionRepository.findAll().stream()
                .map(this::toPermissionDTO)
                .collect(Collectors.toList());
    }

    @Override
    public void assignRoleToUser(Long userId, Long roleId) {
        RoleEntity role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("El rol con ID " + roleId + " no existe"));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el usuario con ID: " + userId));

        user.setRole(role.getName());
        userRepository.save(user);
    }

    private RoleResponseDTO toDTO(RoleEntity entity) {
        List<PermissionResponseDTO> perms = entity.getPermissions().stream()
                .map(this::toPermissionDTO)
                .sorted(Comparator.comparing(PermissionResponseDTO::getId))
                .collect(Collectors.toList());

        return new RoleResponseDTO(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                entity.isActive(),
                entity.isProtected(),
                perms
        );
    }

    private PermissionResponseDTO toPermissionDTO(PermissionEntity entity) {
        return new PermissionResponseDTO(
                entity.getId(),
                entity.getKey(),
                entity.getName(),
                entity.getModule()
        );
    }
}
