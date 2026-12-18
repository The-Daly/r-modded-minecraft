package com.rmodded.military;

/** Stable role identifiers, independent of faction and disposition.
 * Legacy visual kit indices remain unchanged until new assets are integrated.
 */
enum MarineRole {
    RIFLEMAN("rifleman"),
    SCOUT("scout"),
    MARKSMAN("marksman"),
    SNIPER("sniper"),
    HEAVY_GUNNER("heavy_gunner"),
    ELITE_GUARD("elite_guard"),
    OFFICER("officer");

    final String id;
    MarineRole(String id) { this.id=id; }

    static MarineRole fromId(String id, MarineRole fallback) {
        for (var role : values()) if (role.id.equals(id)) return role;
        return fallback;
    }

    static MarineRole legacyKit(int kit) {
        return switch (kit & 3) {
            case 0 -> SCOUT;
            case 1 -> MARKSMAN;
            case 2 -> ELITE_GUARD;
            default -> RIFLEMAN;
        };
    }
}
