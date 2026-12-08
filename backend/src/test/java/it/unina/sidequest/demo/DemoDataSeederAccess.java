package it.unina.sidequest.demo;

/** Espone ai test di altri package i valori package-private del seeder. */
public final class DemoDataSeederAccess {

    private DemoDataSeederAccess() {
    }

    /** Valore di default di sidequest.demo.password (application.yml), documentato nel README. */
    public static String demoPassword() {
        return "SideQuest!2026";
    }

    public static long accountCount() {
        return DemoDataSeeder.ACCOUNTS.size();
    }
}
