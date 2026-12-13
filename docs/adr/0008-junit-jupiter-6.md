# ADR 0008 — JUnit Jupiter 6 plutôt que JUnit 5

- Statut : **acceptée** (validée le 14/12/2026)

## Contexte
Le cahier des charges impose « JUnit 5 — Jupiter » et demande de vérifier que la version utilisée est bien JUnit 5. Spring Boot 4.2 (version stable retenue) gère **JUnit Jupiter 6.1.3** : c'est la version que Spring Framework 7 utilise et teste.

JUnit 6 est la suite directe de JUnit 5 : même moteur Jupiter, mêmes packages (`org.junit.jupiter.api`), mêmes annotations (`@Test`, `@DisplayName`, `@Nested`, `@ParameterizedTest`). Les principaux changements sont une base Java 17 et le retrait d'API dépréciées.

## Décision
Garder la version gérée par Spring Boot (Jupiter 6.x). Toutes les conventions du cahier des charges restent appliquées à l'identique : `@DisplayName` en français, `@Nested`, AssertJ, Mockito, Given / When / Then.

Forcer JUnit 5.x obligerait à surcharger la version gérée par Spring Boot, au risque d'incompatibilités avec `spring-test`.

## Conséquences
- Le texte « JUnit 5 » du cahier des charges est à lire comme « JUnit Jupiter ».
- Si la contrainte JUnit 5 est maintenue, il faudra redescendre sur une version de Spring Boot qui gère encore JUnit 5 (Spring Boot 3.5, Spring Framework 6).

## Autres constats de la phase 1
- `micrometer-observation` arrive en dépendance transitive de Spring Framework 7. Aucune métrique n'est collectée ni exposée : pas d'Actuator, pas de registre Micrometer, conformément au cahier des charges.
- Le contrôle de disponibilité est un simple endpoint `GET /api/v1/health` (sans Actuator, pour la même raison).
