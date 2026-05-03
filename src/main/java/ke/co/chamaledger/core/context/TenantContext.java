package ke.co.chamaledger.core.context;

import ke.co.chamaledger.core.model.Tenant;

public final class TenantContext {

    private static final ThreadLocal<Tenant> CONTEXT = new ThreadLocal<>();

    private TenantContext() {}

    public static void set(Tenant tenant) {
        CONTEXT.set(tenant);
    }

    public static Tenant get() {
        return CONTEXT.get();
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
