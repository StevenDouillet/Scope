package com.scope.workitems;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Étiquettes automatiques")
class TagIndexTest {

    /** Libellés réels de l'utilisateur (repris de {@code domain/__fixtures__.ts}, sans les sous-tâches). */
    private static final List<String> SAMPLE_TITLES = Arrays.stream("""
            Site TireBreakerz
            Site SweetDanses
            Dashboard perso chrome
            Site et mod Ghost asseto corsa
            Site système de gestion d'agents skills etc IA
            Site StevenDouillet avec x projets etc
            Projet Boitier led clignotantes tunning
            Application visualisation OBD
            Plugin MC backpack
            Plugin MC waystone
            Plugin MC tombe
            Plugin MC
            Jeux switch ?
            Simulation réglages jantes site
            Check remboursement Higgfields
            Check kdo pas recu
            Montage pneu audi tt
            Prendre un VPS
            Check les cadeaux de noel
            Faire les docs emmenagement nouvelle locataire
            Préparer la déclaration LMNP
            Chercher un job
            Annuler RDV job vendredi
            Répondre sur LinkedIn
            Kdo tee shirts
            Extension amortisseurs
            Kit frein TT ? et carter d'huile
            Tester vidéo montage couture
            Contacter K par K
            TT Clignotant
            TT sondes + frein
            TT filtre carburant
            Planches cuisine
            Poncer et finir meuble brigitte
            Remove ancienne mutuelle
            Vidéo récap drift 2027
            Jeux UNO melenchon
            Kdo parents de chat""".split("\n")).map(String::strip).toList();

    private final TagIndex index = TagIndex.build(SAMPLE_TITLES);

    @Nested
    @DisplayName("Construction de l'index")
    class Build {

        @Test
        @DisplayName("Déduit les préfixes partagés, sans les verbes")
        void shouldDeriveSharedPrefixesWithoutVerbs() {
            assertThat(index.labels().values()).containsExactlyInAnyOrder("Jeux", "Kdo", "Plugin", "Site", "TT");
        }

        @Test
        @DisplayName("Garde la casse la plus fréquente")
        void shouldKeepMostFrequentCasing() {
            // Given
            var mixed = TagIndex.build(List.of("tt a", "TT b", "TT c"));

            // Then
            assertThat(mixed.labels()).containsEntry("tt", "TT");
        }

        @Test
        @DisplayName("Ignore les nombres et les accents dans la clé")
        void shouldIgnoreNumbersAndNormalizeAccents() {
            // Given
            var built = TagIndex.build(List.of("2027 a", "2027 b", "Été a", "ete b"));

            // Then
            assertThat(built.labels()).containsOnlyKeys("ete");
        }
    }

    @Nested
    @DisplayName("Étiquettes d'un texte")
    class TagsOf {

        @Test
        @DisplayName("Reconnaît une étiquette connue ailleurs dans le texte")
        void shouldRecognizeKnownTagAnywhere() {
            assertThat(index.tagsOf("Montage pneu audi tt")).containsExactly("tt");
            assertThat(index.tagsOf("Check kdo pas recu")).containsExactly("kdo");
            assertThat(index.tagsOf("Prendre un VPS")).isEmpty();
        }

        @Test
        @DisplayName("Accepte les #étiquettes explicites")
        void shouldAcceptExplicitTags() {
            assertThat(index.tagsOf("Acheter du pain #courses")).containsExactly("courses");
            assertThat(index.labels()).containsEntry("courses", "courses");
        }

        @Test
        @DisplayName("Ne répète pas une étiquette")
        void shouldNotRepeatTag() {
            assertThat(index.tagsOf("TT tt #TT")).containsExactly("tt");
        }
    }
}
