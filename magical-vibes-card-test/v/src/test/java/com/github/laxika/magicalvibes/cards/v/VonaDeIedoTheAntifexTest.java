package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.d.DarksteelMyr;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.cards.r.RealitySmasher;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({VonaDeIedoTheAntifex.class, Forest.class, GrizzlyBears.class, ThayanEvokers.class, RealitySmasher.class,
        DarksteelMyr.class})
class VonaDeIedoTheAntifexTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys the target, and discarding a card conjures a usable duplicate of it")
    void destroysTargetAndDiscardingConjuresAUsableDuplicate() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, new ArrayList<>(List.of(new VonaDeIedoTheAntifex(), new Forest())));
        addMana();

        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).contains(target.getCard());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class)).isNotNull();
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        Card duplicate = gd.playerHands.get(player1.getId()).getFirst();
        assertThat(duplicate.getName()).isEqualTo(target.getCard().getName());
        assertThat(duplicate.getId()).isNotEqualTo(target.getCard().getId());
        // "Mana of any type can be spent to cast this spell": any type, not spent as though of any color.
        assertThat(harness.getCastingPermissionService().canSpendAnyManaTypeFromCard(duplicate)).isTrue();
        assertThat(gd.perpetualAnyColorManaForCastCardIds).doesNotContain(duplicate.getId());
    }

    @Test
    @DisplayName("The duplicate can be cast with mana of any type, colored mana paying its colorless cost")
    void duplicatePaysAColorlessCostWithColoredMana() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new RealitySmasher());
        harness.setHand(player1, new ArrayList<>(List.of(new VonaDeIedoTheAntifex(), new Forest())));
        addMana();

        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        harness.assertInHand(player1, "Reality Smasher");
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 5);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Reality Smasher");
    }

    @Test
    @DisplayName("An indestructible target isn't destroyed, and discarding still conjures a duplicate of that permanent")
    void indestructibleTargetStillGivesADuplicate() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new DarksteelMyr());
        harness.setHand(player1, new ArrayList<>(List.of(new VonaDeIedoTheAntifex(), new Forest())));
        addMana();

        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Darksteel Myr");
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Darksteel Myr");
    }

    @Test
    @DisplayName("With no card in hand, no discard is offered and nothing is conjured")
    void emptyHandOffersNoDiscard() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, new ArrayList<>(List.of(new VonaDeIedoTheAntifex())));
        addMana();

        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(target.getCard());
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The discard is chosen while the enter ability resolves, with no new object put on the stack")
    void theDiscardIsChosenAsTheAbilityResolvesWithNothingPutOnTheStack() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, new ArrayList<>(List.of(new VonaDeIedoTheAntifex(), new Forest())));
        addMana();

        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).contains(target.getCard());
        // The only stack object is Vona's enter ability itself, still resolving while the may is asked (CR 608.2n).
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Vona de Iedo, the Antifex"));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Declining the discard conjures nothing and keeps the hand")
    void decliningDiscardDoesNotConjure() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Forest forest = new Forest();
        harness.setHand(player1, new ArrayList<>(List.of(new VonaDeIedoTheAntifex(), forest)));
        addMana();

        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest);
    }

    @Test
    @DisplayName("Cannot target a permanent you control")
    void cannotTargetOwnPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new VonaDeIedoTheAntifex()));
        addMana();

        assertThatThrownBy(() -> harness.castCreature(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("opponent controls");
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }

    @Test
    @DisplayName("Conjuring the duplicate triggers conjure abilities")
    void discardingToConjureTheDuplicateTriggersConjureAbilities() {
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, new ArrayList<>(List.of(new VonaDeIedoTheAntifex(), new Forest())));
        addMana();

        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Grizzly Bears");
        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining the discard triggers no conjure abilities")
    void decliningTheDiscardDoesNotTriggerConjureAbilities() {
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, new ArrayList<>(List.of(new VonaDeIedoTheAntifex(), new Forest())));
        addMana();

        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }
}
