package com.github.laxika.magicalvibes.carddata;

import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.CardScanner;
import com.github.laxika.magicalvibes.cards.CardSet;
import com.github.laxika.magicalvibes.cards.c.CurseclothWrappings;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HuntmasterOfTheFells;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.r.RavagerOfTheFells;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.OracleData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CardRegistryOnDemandTest {

    private CardRegistry registry;

    @BeforeEach
    void clearOracleData() {
        Card.clearOracleRegistry();
    }

    @AfterEach
    void closeRegistry() {
        if (registry != null) {
            registry.close();
        }
        Card.clearOracleRegistry();
    }

    @Test
    void loadsOnlySetsRequestedByCardConstructionOrCatalogLookup() {
        RecordingLoader loader = new RecordingLoader();
        registry = new CardRegistry(loader, OracleLoadMode.ON_DEMAND);
        registry.load();

        assertThat(loader.loadedSetCodes).isEmpty();

        Pacifism first = new Pacifism();
        Pacifism second = new Pacifism();

        // Which of Pacifism's printings the registry prefers is not this test's subject, and it
        // moves every time the card gains a reprint in a newly added set. Both constructions must
        // resolve through one set, loaded once.
        assertThat(loader.loadedSetCodes).hasSize(1);
        String preferredSet = loader.loadedSetCodes.getFirst();
        String collectorNumber = CardScanner.collectorNumberOf(Pacifism.class, preferredSet).orElseThrow();
        // The printing marker rides on the card text rather than the name, because the registry
        // now rejects oracle data whose name does not match the class it is being registered on.
        assertThat(first.getCardText()).isEqualTo(preferredSet + " #" + collectorNumber);
        assertThat(second.getCardText()).isEqualTo(preferredSet + " #" + collectorNumber);

        // The catalog lookup below only proves anything if it names a set construction did not load.
        assertThat(preferredSet).isNotEqualTo(CardSet.SET_10E.getCode());

        registry.findByCollectorNumber(CardSet.SET_10E, "31");
        registry.findByCollectorNumber(CardSet.SET_10E, "31");

        assertThat(loader.loadedSetCodes).containsExactly(preferredSet, "10E");
    }

    @Test
    void createsCardsOnlyForImplementedPrintings() {
        RecordingLoader loader = new RecordingLoader();
        registry = new CardRegistry(loader, OracleLoadMode.ON_DEMAND);
        registry.load();

        Card pacifism = registry.createCardIfImplemented("10E", "31");

        assertThat(pacifism).isInstanceOf(Pacifism.class);
        assertThat(pacifism.getSetCode()).isEqualTo("10E");
        assertThat(pacifism.getCollectorNumber()).isEqualTo("31");
        assertThat(pacifism.getCardText()).isEqualTo("10E #31");
        assertThat(registry.createCardIfImplemented("NOPE", "1")).isNull();
        assertThat(registry.createCardIfImplemented("10E", "9999")).isNull();
        assertThat(loader.loadedSetCodes).containsExactly("10E");
    }

    @Test
    void findsPrintingsByNameOnlyAmongLoadedCards() {
        RecordingLoader loader = new RecordingLoader();
        registry = new CardRegistry(loader, OracleLoadMode.ON_DEMAND);
        registry.load();

        new Pacifism();
        String loadedSet = loader.loadedSetCodes.getFirst();

        CardPrinting printing = registry.findLoadedPrintingByName("Pacifism").orElseThrow();
        assertThat(printing.cardClassName()).isEqualTo(Pacifism.class.getName());
        assertThat(printing.setCode()).isEqualTo(loadedSet);
        assertThat(CardScanner.collectorNumberOf(CurseclothWrappings.class, loadedSet)).isEmpty();
        assertThat(registry.findLoadedPrintingByName("CurseclothWrappings")).isEmpty();
        assertThat(loader.loadedSetCodes).containsExactly(loadedSet);
    }

    @Test
    void findPrintingsLoadsMissingDataAndGivesEachMatchingClassItsFirstPrinting() {
        RecordingLoader loader = new RecordingLoader();
        registry = new CardRegistry(loader, OracleLoadMode.ON_DEMAND);
        registry.load();

        List<CardPrinting> matches = registry.findPrintings(oracle -> "Pacifism".equals(oracle.name())
                && oracle.hasType(CardType.ENCHANTMENT) && oracle.manaValue() == 2);

        // Nothing was loaded before the call, so a match proves the call loaded the data. Which set
        // gave Pacifism its data depends on which other class's load reached a Pacifism set first.
        String firstSet = setsPrinting(Pacifism.class).getFirst().getCode();
        assertThat(matches).singleElement().satisfies(printing -> {
            assertThat(printing.cardClassName()).isEqualTo(Pacifism.class.getName());
            assertThat(printing.setCode()).isEqualTo(firstSet);
        });
        assertThat(loader.loadedSetCodes).doesNotHaveDuplicates();
    }

    @Test
    void catalogEntryCarriesTheBackFaceDataWithoutBuildingTheFront() {
        RecordingLoader loader = new RecordingLoader();
        registry = new CardRegistry(loader, OracleLoadMode.ON_DEMAND);
        registry.load();

        assertThat(registry.getEntries())
                .filteredOn(entry -> entry.printing().cardClassName().equals(HuntmasterOfTheFells.class.getName()))
                .singleElement()
                .satisfies(entry -> {
                    assertThat(entry.oracle().name()).isEqualTo("HuntmasterOfTheFells");
                    assertThat(entry.backFace().name()).isEqualTo("Ravager of the Fells");
                });
        assertThat(registry.getEntries())
                .filteredOn(entry -> entry.printing().cardClassName().equals(Pacifism.class.getName()))
                .singleElement()
                .satisfies(entry -> assertThat(entry.backFace()).isNull());
    }

    @Test
    void findPrintingsInExplicitModeMatchesOnlyClassesWithLoadedData() {
        RecordingLoader loader = new RecordingLoader();
        registry = new CardRegistry(loader, OracleLoadMode.EXPLICIT);
        registry.load();
        registry.ensureCardDataLoaded(List.of(Pacifism.class));
        List<String> loadedBefore = List.copyOf(loader.loadedSetCodes);
        assertThat(loadedBefore).noneMatch(setCode ->
                CardScanner.collectorNumberOf(CurseclothWrappings.class, setCode).isPresent());

        assertThat(registry.findPrintings(oracle -> "Pacifism".equals(oracle.name()))).hasSize(1);
        assertThat(registry.findPrintings(oracle -> "CurseclothWrappings".equals(oracle.name()))).isEmpty();
        assertThat(loader.loadedSetCodes).isEqualTo(loadedBefore);
    }

    @Test
    void missingPreferredPrintingFallsBackToAnotherRegisteredSet() {
        List<CardSet> cardSets = Arrays.stream(CardSet.values())
                .filter(set -> CardScanner.collectorNumberOf(Pacifism.class, set.getCode()).isPresent())
                .sorted(Comparator.comparingInt(CardSet::ordinal).reversed())
                .toList();
        RecordingLoader loader = new RecordingLoader();
        loader.omittedPrintings.add(cardSets.getFirst().getCode() + " #"
                + CardScanner.collectorNumberOf(Pacifism.class, cardSets.getFirst().getCode()).orElseThrow());
        registry = new CardRegistry(loader, OracleLoadMode.ON_DEMAND);
        registry.load();

        Pacifism first = new Pacifism();
        Pacifism second = new Pacifism();

        assertThat(first.getName()).isEqualTo("Pacifism");
        assertThat(first.getManaCost()).isEqualTo("{1}{W}");
        assertThat(first.getCardText()).startsWith(cardSets.get(1).getCode() + " #");
        assertThat(second.getCardText()).isEqualTo(first.getCardText());
        assertThat(loader.loadedSetCodes)
                .containsExactly(cardSets.getFirst().getCode(), cardSets.get(1).getCode());
    }

    @Test
    void explicitModeLoadsOnlyCardsRequestedThroughTheRegistry() {
        RecordingLoader loader = new RecordingLoader();
        registry = new CardRegistry(loader, OracleLoadMode.EXPLICIT);
        registry.load();

        assertThat(loader.loadedSetCodes).isEmpty();
        assertThat(new Pacifism().getName()).isNull();

        registry.ensureCardDataLoaded(List.of(Pacifism.class));

        assertThat(loader.loadedSetCodes).hasSize(1);
        assertThat(new Pacifism().getName()).isEqualTo("Pacifism");
    }

    @Test
    void groupedCardLoadChoosesSetsCoveringTheMostCards() {
        RecordingLoader loader = new RecordingLoader();
        registry = new CardRegistry(loader, OracleLoadMode.EXPLICIT);
        registry.load();

        registry.ensureCardDataLoaded(List.of(Pacifism.class, GrizzlyBears.class,
                CurseclothWrappings.class));

        assertThat(loader.loadedSetCodes).hasSize(2);
        String sharedSet = loader.loadedSetCodes.getFirst();
        assertThat(CardScanner.collectorNumberOf(Pacifism.class, sharedSet)).isPresent();
        assertThat(CardScanner.collectorNumberOf(GrizzlyBears.class, sharedSet)).isPresent();
        assertThat(loader.loadedSetCodes.getLast()).isEqualTo("DFT");
        assertThat(new Pacifism().getName()).isEqualTo("Pacifism");
        assertThat(new GrizzlyBears().getName()).isEqualTo("GrizzlyBears");
        assertThat(new CurseclothWrappings().getName()).isEqualTo("CurseclothWrappings");
    }

    @Test
    void explicitCardLoadRejectsClassesWithoutRegisteredPrintings() {
        RecordingLoader loader = new RecordingLoader();
        registry = new CardRegistry(loader, OracleLoadMode.EXPLICIT);
        registry.load();

        assertThatThrownBy(() -> registry.ensureCardDataLoaded(List.of(UnregisteredCard.class)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(UnregisteredCard.class.getName());
        assertThat(loader.loadedSetCodes).isEmpty();
    }

    @Test
    void failedLoadsRemainRetryableAndBackFaceOnlyClassesResolveThroughTheirFrontPrinting() {
        RecordingLoader loader = new RecordingLoader();
        // Back-face-only classes use their front's first set in registry order, which can change
        // when a reprint is added.
        String frontSet = Arrays.stream(CardSet.values())
                .filter(set -> CardScanner.collectorNumberOf(HuntmasterOfTheFells.class, set.getCode()).isPresent())
                .findFirst().orElseThrow().getCode();
        loader.failNextLoadOf(frontSet);
        registry = new CardRegistry(loader, OracleLoadMode.ON_DEMAND);
        registry.load();

        assertThatThrownBy(RavagerOfTheFells::new)
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining(frontSet);

        RavagerOfTheFells ravager = new RavagerOfTheFells();

        assertThat(ravager.getName()).isEqualTo("Ravager of the Fells");
        assertThat(loader.loadedSetCodes).containsExactly(frontSet, frontSet);
    }

    private static List<CardSet> setsPrinting(Class<? extends Card> cardClass) {
        return Arrays.stream(CardSet.values())
                .filter(set -> CardScanner.collectorNumberOf(cardClass, set.getCode()).isPresent())
                .toList();
    }

    /**
     * Serves each printing the name of the class it is registered on — anything else is rejected as
     * a misfiled registration — and identifies the printing the data came from in the card text.
     */
    private static final class RecordingLoader implements OracleLoader {

        private final List<String> loadedSetCodes = new ArrayList<>();
        private final Set<String> setsFailingNextLoad = new HashSet<>();
        private final Set<String> omittedPrintings = new HashSet<>();
        private final Map<CardSet, List<CardPrinting>> printings = CardScanner.scan();

        void failNextLoadOf(String setCode) {
            setsFailingNextLoad.add(setCode);
        }

        @Override
        public SetOracleData loadSet(String setCode, Set<String> implementedCollectorNumbers) {
            loadedSetCodes.add(setCode);
            if (setsFailingNextLoad.remove(setCode)) {
                throw new RuntimeException("Failed to load " + setCode);
            }

            Map<String, OracleData> fronts = new HashMap<>();
            Map<String, OracleData> backs = new HashMap<>();
            for (CardPrinting printing : printings.get(CardSet.findByCode(setCode))) {
                if (implementedCollectorNumbers.contains(printing.collectorNumber())
                        && !omittedPrintings.contains(setCode + " #" + printing.collectorNumber())) {
                    fronts.put(printing.collectorNumber(), oracle(printing.simpleCardClassName(),
                            setCode + " #" + printing.collectorNumber()));
                    if (printing.cardClassName().equals(HuntmasterOfTheFells.class.getName())) {
                        backs.put(printing.collectorNumber(), oracle("Ravager of the Fells", null));
                    }
                }
            }

            return new SetOracleData(setCode, implementedCollectorNumbers.size(),
                    Map.of(), fronts, backs, Map.of());
        }

        private static OracleData oracle(String name, String cardText) {
            return new OracleData(name, CardType.ENCHANTMENT, Set.of(), "{1}{W}", null, List.of(),
                    List.of(), Set.of(), List.of(), cardText, null, null, Set.of(), null, null, null);
        }
    }

    private static final class UnregisteredCard extends Card {
    }
}
