package TourSystem.Business.ModuleC;

import TourSystem.Domain.ModuleC.UserAccount;
import TourSystem.Domain.ModuleC.Role;

public class SessionContext {
    private static final SessionContext INSTANCE = new SessionContext();
    private final ThreadLocal<SessionState> current = new ThreadLocal<>();

    private SessionContext() {}

    public static synchronized SessionContext getInstance() {
        return INSTANCE;
    }

    public void signIn(UserAccount account, Role role) {
        if (account == null || role == null) throw new IllegalArgumentException("Tài khoản và vai trò không được null");
        current.set(new SessionState(account, role));
    }

    public void signOut() {
        current.remove();
    }

    public UserAccount getCurrentAccount() {
        SessionState state = current.get();
        return state == null ? null : state.account;
    }

    public Role getCurrentRole() {
        SessionState state = current.get();
        return state == null ? null : state.role;
    }

    private static final class SessionState {
        private final UserAccount account;
        private final Role role;

        private SessionState(UserAccount account, Role role) {
            this.account = account;
            this.role = role;
        }
    }
}
