package TourSystem.Business.Contracts;

public interface IAuthorizationService {
    void ensurePermission(String permissionCode);
    boolean isCurrentPerson(String personId);
}
