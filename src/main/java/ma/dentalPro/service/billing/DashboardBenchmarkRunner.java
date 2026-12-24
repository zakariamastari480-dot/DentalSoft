package ma.dentalPro.service.billing;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.function.Supplier;

public final class DashboardBenchmarkRunner {

    private static final long SEUIL_MS = 3000L;

    private DashboardBenchmarkRunner() {
    }

    public static <T> long executerEtMesurer(String nomScenario, Supplier<T> action) {
        Instant debut = Instant.now();
        T resultat = action.get();
        long dureeMs = Duration.between(debut, Instant.now()).toMillis();

        System.out.printf("[PERF][%s] Temps : %d ms | Résultat présent : %s%n",
                nomScenario, dureeMs, resultat != null);

        if (dureeMs >= SEUIL_MS) {
            System.out.printf("[ALERTE][%s] Dépassement du seuil de %d ms (%d ms).%n",
                    nomScenario, SEUIL_MS, dureeMs);
        }
        return dureeMs;
    }

    public static void main(String[] args) {
        executerEtMesurer("Simulation 10 000 factures", () -> {
            BigDecimal cumul = BigDecimal.ZERO;
            for (int i = 0; i < 10_000; i++) {
                cumul = cumul.add(BigDecimal.valueOf(100));
            }
            return cumul;
        });
    }
}