package TourSystem.Domain.ModuleC;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Enums.RoleType;
import java.util.ArrayList;
import java.util.List;

public class Role extends BaseEntity {
    private final RoleType Name;
    private final List<Permission> permissions;

    public Role(RoleType Name) {
        super();
        if (Name == null) {
            throw new IllegalArgumentException("RoleType không được null");
        }
        this.Name = Name;
        this.permissions = new ArrayList<>();
    }

    /* Getter */
    public RoleType getName() {
        return Name;
    }

    public List<Permission> getPermissions() {
        return List.copyOf(permissions);
    }

    /* Business Methods */
    public boolean HasPermission(String code) {
        if (code == null || code.isBlank()) return false;
        return permissions.stream().anyMatch(p -> p.Matches(code));
    }

    public void GrantPermission(Permission p) {
        if (p == null) {
            throw new IllegalArgumentException("Permission không được null");
        }

        if (!HasPermission(p.getCode())) {
            this.permissions.add(p);
            touch();
        }
    }
}