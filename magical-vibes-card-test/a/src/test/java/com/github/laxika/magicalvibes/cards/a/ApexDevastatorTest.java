package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AcidicSlime.class, ApexDevastator.class, ArcaneDenial.class, BloodbraidElf.class, Forest.class,
        GrizzlyBears.class})
class ApexDevastatorTest extends BaseCardTest {

    @Test
    @DisplayName("Apex Devastator has four independent cascade triggers")
    void cascadesFourTimes() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.setLibrary(player1, List.of(
                new Forest(),
                new GrizzlyBears(),
                new GrizzlyBears(),
                new GrizzlyBears(),
                new GrizzlyBears()));
        harness.setHand(player1, List.of(new ApexDevastator()));
        harness.addMana(player1, ManaColor.COLORLESS, 8);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);

        for (int i = 0; i < 4; i++) {
            harness.passBothPriorities();

            assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                    .params().cards())
                    .extracting("name")
                    .containsExactly("Grizzly Bears");

            harness.handleCardChosen(player1, -1);
        }

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
    }

    @Test
    @DisplayName("Each cascade instance goes on the stack as a separate triggered ability")
    void putsFourSeparateTriggersAboveTheSpell() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new ApexDevastator()));
        harness.addMana(player1, ManaColor.COLORLESS, 8);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(5);
    }

    @Test
    @DisplayName("Cascade can cast its hit without spending any mana")
    void castsHitWithoutPayingMana() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        GrizzlyBears hit = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new Forest(), hit));
        harness.setHand(player1, List.of(new ApexDevastator()));
        harness.addMana(player1, ManaColor.COLORLESS, 8);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.handleCardChosen(player1, 0);

        assertThat(gd.stack.stream().anyMatch(entry -> entry.getCard().getId().equals(hit.getId()))
                || gd.playerBattlefields.get(player1.getId()).stream()
                .anyMatch(permanent -> permanent.getCard().getId().equals(hit.getId()))).isTrue();
        assertThat(gd.playerDecks.get(player1.getId())).noneMatch(card -> card.getId().equals(hit.getId()));
    }

    @Test
    @DisplayName("An empty library does not prevent Apex Devastator from resolving")
    void resolvesWithEmptyLibrary() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new ApexDevastator()));
        harness.addMana(player1, ManaColor.COLORLESS, 8);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);

        for (int i = 0; i < 5 && !gd.stack.isEmpty(); i++) {
            harness.passBothPriorities();
        }

        harness.assertOnBattlefield(player1, "Apex Devastator");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Each cascaded spell resolves before the next cascade exiles cards, and all four before Apex Devastator")
    void eachHitResolvesBeforeTheNextCascade() {
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        castDevastator(new ApexDevastator());

        for (int resolved = 1; resolved <= 4; resolved++) {
            harness.passBothPriorities();
            assertThat(gd.playerDecks.get(player1.getId())).hasSize(4 - resolved);
            harness.handleCardChosen(player1, 0);
            harness.passBothPriorities();

            assertThat(countPermanentsNamed("Grizzly Bears")).isEqualTo(resolved);
            assertThat(gd.playerDecks.get(player1.getId())).hasSize(4 - resolved);
            harness.assertNotOnBattlefield(player1, "Apex Devastator");
        }

        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Apex Devastator");
    }

    @Test
    @CardUsed({ApexDevastator.class, ArcaneDenial.class, GrizzlyBears.class})
    @DisplayName("All four cascades still resolve after Apex Devastator is countered in response")
    void cascadesResolveAfterDevastatorIsCountered() {
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player2, List.of(new ArcaneDenial()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.BLUE, 1);
        ApexDevastator devastator = new ApexDevastator();
        castDevastator(devastator);

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, devastator.getId());
        harness.assertInGraveyard(player1, "Apex Devastator");

        for (int i = 0; i < 4; i++) {
            harness.passBothPriorities();
            harness.handleCardChosen(player1, 0);
            harness.passBothPriorities();
        }

        assertThat(countPermanentsNamed("Grizzly Bears")).isEqualTo(4);
        harness.assertNotOnBattlefield(player1, "Apex Devastator");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({AcidicSlime.class, ApexDevastator.class, BloodbraidElf.class, GrizzlyBears.class})
    @DisplayName("Each cascade compares with the spell that caused it: a cascaded Bloodbraid Elf with 4, the remaining cascades with 10")
    void nestedCascadeComparesWithItsOwnSpell() {
        ApexDevastator equalManaValue = new ApexDevastator();
        BloodbraidElf elf = new BloodbraidElf();
        AcidicSlime tooExpensiveForElf = new AcidicSlime();
        GrizzlyBears elfHit = new GrizzlyBears();
        harness.setLibrary(player1, List.of(equalManaValue, elf, tooExpensiveForElf, elfHit));
        castDevastator(new ApexDevastator());

        harness.passBothPriorities();
        assertCascadeOffers(elf);
        harness.handleCardChosen(player1, 0);

        harness.passBothPriorities();
        assertCascadeOffers(elfHit);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(equalManaValue, tooExpensiveForElf);

        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Bloodbraid Elf");

        harness.passBothPriorities();
        assertCascadeOffers(tooExpensiveForElf);
        harness.assertNotOnBattlefield(player1, "Apex Devastator");
    }

    private void castDevastator(ApexDevastator devastator) {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(devastator));
        harness.addMana(player1, ManaColor.COLORLESS, 8);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
    }

    private void assertCascadeOffers(Card card) {
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(card);
    }

    private long countPermanentsNamed(String name) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals(name))
                .count();
    }
}
