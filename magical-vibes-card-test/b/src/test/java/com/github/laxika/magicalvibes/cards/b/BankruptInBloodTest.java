package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.Absorb;
import com.github.laxika.magicalvibes.cards.a.AngelOfJubilation;
import com.github.laxika.magicalvibes.cards.a.AxebaneBeast;
import com.github.laxika.magicalvibes.cards.m.MidnightReaper;
import com.github.laxika.magicalvibes.cards.s.ScrabblingClaws;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BankruptInBlood.class, AxebaneBeast.class, Absorb.class, ScrabblingClaws.class, BloodbraidElf.class,
        MidnightReaper.class, AngelOfJubilation.class})
class BankruptInBloodTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrifices two creatures as an additional cost and draws three cards")
    void sacrificesTwoCreaturesAndDrawsThreeCards() {
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());

        harness.setHand(player1, List.of(new BankruptInBlood()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        int libraryBefore = gd.playerDecks.get(player1.getId()).size();

        harness.castSorceryWithSacrifices(player1, 0, null,
                List.of(firstCreature.getId(), secondCreature.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(libraryBefore - 3);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Axebane Beast");
    }

    @Test
    @DisplayName("Cannot cast without sacrificing two creatures")
    void cannotCastWithoutTwoCreatures() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());

        harness.setHand(player1, List.of(new BankruptInBlood()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifices(player1, 0, null,
                List.of(creature.getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Axebane Beast");
    }

    @Test
    @DisplayName("Cannot sacrifice an opponent's creature")
    void cannotSacrificeOpponentsCreature() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new AxebaneBeast());

        harness.setHand(player1, List.of(new BankruptInBlood()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifices(player1, 0, null,
                List.of(ownCreature.getId(), opponentCreature.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("control");

        harness.assertOnBattlefield(player1, "Axebane Beast");
        harness.assertOnBattlefield(player2, "Axebane Beast");
    }

    @Test
    @DisplayName("Tapped creatures are sacrificed during casting, before any cards are drawn")
    void sacrificesTappedCreaturesBeforeResolution() {
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        firstCreature.tap();
        secondCreature.tap();
        harness.setHand(player1, List.of(new BankruptInBlood()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int libraryBefore = gd.playerDecks.get(player1.getId()).size();

        harness.castSorceryWithSacrifices(player1, 0, null,
                List.of(firstCreature.getId(), secondCreature.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(libraryBefore);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(libraryBefore - 3);
        harness.assertInGraveyard(player1, "Bankrupt in Blood");
    }

    @Test
    @DisplayName("Cannot sacrifice the same creature twice")
    void cannotSacrificeSameCreatureTwice() {
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        harness.setHand(player1, List.of(new BankruptInBlood()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifices(player1, 0, null,
                List.of(firstCreature.getId(), firstCreature.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(firstCreature, secondCreature);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        harness.assertInHand(player1, "Bankrupt in Blood");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot pay the additional cost by sacrificing three creatures")
    void cannotSacrificeThreeCreatures() {
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        Permanent thirdCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        harness.setHand(player1, List.of(new BankruptInBlood()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifices(player1, 0, null,
                List.of(firstCreature.getId(), secondCreature.getId(), thirdCreature.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .containsExactly(firstCreature, secondCreature, thirdCreature);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        harness.assertInHand(player1, "Bankrupt in Blood");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot sacrifice a noncreature permanent for the additional cost")
    void cannotSacrificeNoncreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new ScrabblingClaws());
        harness.setHand(player1, List.of(new BankruptInBlood()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifices(player1, 0, null,
                List.of(creature.getId(), artifact.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(creature, artifact);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        harness.assertInHand(player1, "Bankrupt in Blood");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Countering the spell does not refund the creatures and prevents the draw")
    void counteringDoesNotRefundSacrificesOrDrawCards() {
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        BankruptInBlood spell = new BankruptInBlood();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player2, List.of(new Absorb()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);
        int libraryBefore = gd.playerDecks.get(player1.getId()).size();

        harness.castSorceryWithSacrifices(player1, 0, null,
                List.of(firstCreature.getId(), secondCreature.getId()));
        harness.castInstant(player2, 0, spell.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
        harness.assertInGraveyard(player1, "Bankrupt in Blood");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(libraryBefore);
    }

    @Test
    @DisplayName("Creatures sacrificed together see each other die, and their triggers resolve before the spell")
    void deathTriggersFromTheCostResolveBeforeTheSpell() {
        Permanent reaper = harness.addToBattlefieldAndReturn(player1, new MidnightReaper());
        Permanent beast = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        harness.setLibrary(player1, List.of(new AxebaneBeast(), new AxebaneBeast(), new AxebaneBeast(),
                new AxebaneBeast(), new AxebaneBeast()));
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new BankruptInBlood()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorceryWithSacrifices(player1, 0, null, List.of(reaper.getId(), beast.getId()));

        assertThat(gd.stack).hasSize(3);

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        harness.assertLife(player1, 18);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(5);
        harness.assertLife(player1, 18);
        harness.assertInGraveyard(player1, "Bankrupt in Blood");
    }

    @Test
    @DisplayName("Cannot be cast while an opponent's Angel of Jubilation stops creatures being sacrificed for costs")
    void cannotCastWhileCreaturesCannotBeSacrificedForCosts() {
        harness.addToBattlefield(player2, new AngelOfJubilation());
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        harness.setHand(player1, List.of(new BankruptInBlood()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifices(player1, 0, null,
                List.of(firstCreature.getId(), secondCreature.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(firstCreature, secondCreature);
        harness.assertInHand(player1, "Bankrupt in Blood");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A cascade cast asks which two creatures to sacrifice among three, sacrifices them and draws three")
    void cascadeCastAsksWhichCreaturesToSacrifice() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        Permanent kept = harness.addToBattlefieldAndReturn(player1, new AxebaneBeast());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setLibrary(player1, List.of(new BankruptInBlood(), new AxebaneBeast(), new AxebaneBeast(),
                new AxebaneBeast()));
        harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactlyInAnyOrder(first.getId(), second.getId(), kept.getId());
        assertThat(choice.maxCount()).isEqualTo(2);
        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getId)
                .contains(kept.getId()).doesNotContain(first.getId(), second.getId());
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }
}
