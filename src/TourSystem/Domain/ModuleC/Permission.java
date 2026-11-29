package TourSystem.Domain.ModuleC;

import TourSystem.Domain.Common.BaseEntity;

public class Permission extends BaseEntity {
    private final String Code;
    private String Description;

    public Permission(String Code, String Description) {
        super();
        if (Code == null || Code.isBlank()) {
            throw new IllegalArgumentException("Mã quyền không được để trống");
        }
        this.Code = Code;
        this.Description = Description;
    }

    /*Getter & Setter */
    public String getCode() {
        return Code;
    }

    public String getDescription() {
        return Description;
    }

    public void setDescription(String description) {
        this.Description = description;
        touch();
    }

    public boolean Matches(String Code){
        if (Code == null) return false;
        return this.Code.equalsIgnoreCase(Code.trim());
    }
}
