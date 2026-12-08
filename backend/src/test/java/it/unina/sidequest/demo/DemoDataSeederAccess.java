package it.unina.sidequest.demo;

/** Espone ai test di altri package i valori package-private del seeder. */
public final class DemoDataSeederAccess {

    private DemoDataSeederAccess() {
    }

    public static String demoPassword() {
        return DemoDataSeeder.DEMO_PASSWORD;
    }

    public static long accountCount() {
        return DemoDataSeeder.ACCOUNTS.size();
    }
}
