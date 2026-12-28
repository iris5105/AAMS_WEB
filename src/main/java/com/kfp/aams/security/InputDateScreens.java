package com.kfp.aams.security;

import java.util.Set;

/** Windows using the company-specific seven-business-day input date. */
public final class InputDateScreens {
    private InputDateScreens() {}

    private static final Set<String> SCREENS = Set.of(
            "ja010d", "ja020c", "ja021a", "ja021e", "ja030f", "ja030h", "ja031k", "ja031m",
            "ja032a", "ja032e_call", "ja032e_put", "ja032o", "ja035b", "ja035b1", "ja035b3",
            "ja035c", "ja035g", "ja035h", "ja035j", "ja035k", "ja035m", "ja035n", "ja036b",
            "ja036c", "ja036j", "ja036j1", "ja050b", "szze370", "sjt1tg",
            "weekly", "run", "shm0hj");

    public static boolean appliesToView(String name) {
        if ("views/internalcontrol/w_ibs20d".equals(name)) return true;
        if (name == null || !name.startsWith("views/")) return false;
        String window = name.substring(name.lastIndexOf('/') + 1);
        return window.startsWith("w_") && SCREENS.contains(window.substring(2));
    }

    static boolean appliesToApi(String uri) {
        if (uri.equals("/api/internalcontrol/save/w_ibs20d")) return true;
        if (uri.equals("/api/shm0hj/save") || uri.equals("/api/shm0hj/generate-interest")) return true;
        if (uri.startsWith("/api/daily/run/") || uri.startsWith("/api/common/run/"))
            return uri.endsWith("/execute-step");
        String[] parts = uri.split("/");
        if (parts.length != 5 || !"api".equals(parts[1]) || !SCREENS.contains(parts[3].replace('-', '_'))) return false;
        return switch (parts[4]) {
            case "save" -> true;
            case "delete-master" -> parts[3].equals("ja032a");
            case "recalculate" -> Set.of("ja032a", "ja032e-call", "ja032e-put").contains(parts[3]);
            case "create-orders" -> Set.of("ja032o", "ja032e-call", "ja032e-put").contains(parts[3]);
            case "import" -> parts[3].equals("ja036j1");
            case "import-ledger", "import-mofund" -> parts[3].equals("szze370");
            default -> false;
        };
    }
}
