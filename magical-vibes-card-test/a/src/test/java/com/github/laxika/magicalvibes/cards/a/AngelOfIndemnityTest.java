package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DarksteelMutation;
import com.github.laxika.magicalvibes.cards.h.HauntedMire;
import com.github.laxika.magicalvibes.cards.i.InfernalGrasp;
import com.github.laxika.magicalvibes.cards.s.SagesReverie;
import com.github.laxika.magicalvibes.cards.z.ZulaportCutthroat;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AngelOfIndemnity.class, ZulaportCutthroat.class, InfernalGrasp.class, DarksteelMutation.class,
        HauntedMire.class, SagesReverie.class})
class AngelOfIndemnityTest extends BaseCardTest {

    @Test
    @DisplayName("ETB returns a target permanent card with mana value 4 or less")
    void etbReturnsPermanentFromGraveyard() {
        ZulaportCutthroat target = new ZulaportCutthroat();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(new AngelOfIndemnity()));
        addCastingMana();

        harness.castCreature(player1, 0);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Zulaport Cutthroat");
        harness.assertNotInGraveyard(player1, "Zulaport Cutthroat");
    }

    @Test
    @DisplayName("ETB does not offer a permanent card with mana value above 4")
    void etbRejectsHighManaValuePermanent() {
        harness.setGraveyard(player1, List.of(new AngelOfIndemnity()));
        harness.setHand(player1, List.of(new AngelOfIndemnity()));
        addCastingMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        harness.assertInGraveyard(player1, "Angel of Indemnity");
    }

    @Test
    @DisplayName("Encore creates an untapped hasty copy that is not already attacking")
    void encoreCreatesUntappedHastyCopy() {
        createEncoreCopy();

        Permanent token = findPermanent(player1, "Angel of Indemnity");
        assertThat(token.getCard().isToken()).isTrue();
        // Encore: "They gain haste" is granted to the token, not part of its copiable values.
        assertThat(gqs.hasKeyword(gd, token, Keyword.HASTE)).isTrue();
        assertThat(token.getCard().getKeywords()).doesNotContain(Keyword.HASTE);
        assertThat(token.isTapped()).isFalse();
        assertThat(token.isAttacking()).isFalse();
    }

    private void createEncoreCopy() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player1, List.of(new AngelOfIndemnity()));
        addEncoreMana();

        harness.activateGraveyardAbility(player1, 0);
        harness.assertNotInGraveyard(player1, "Angel of Indemnity");
        harness.inMutationScope(() -> harness.getStackResolutionService().resolveTopOfStack(gd));
    }

    @Test
    @DisplayName("Encore sacrifices its token at the next end step")
    void encoreSacrificesTokenAtNextEndStep() {
        createEncoreCopy();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("ETB cannot return an instant or an opponent's permanent")
    void etbRejectsNonPermanentAndOpponentsGraveyard() {
        harness.setGraveyard(player1, List.of(new InfernalGrasp()));
        harness.setGraveyard(player2, List.of(new ZulaportCutthroat()));
        harness.setHand(player1, List.of(new AngelOfIndemnity()));
        addCastingMana();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        harness.assertInGraveyard(player1, "Infernal Grasp");
        harness.assertInGraveyard(player2, "Zulaport Cutthroat");
    }

    @Test
    @DisplayName("Encore copy triggers the graveyard return ability")
    void encoreCopyReturnsPermanent() {
        ZulaportCutthroat target = new ZulaportCutthroat();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player1, List.of(new AngelOfIndemnity(), target));
        addEncoreMana();
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Zulaport Cutthroat");
        harness.assertNotInGraveyard(player1, "Zulaport Cutthroat");
    }

    @Test
    @DisplayName("Encore cannot be activated during combat")
    void encoreRequiresSorceryTiming() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.setGraveyard(player1, List.of(new AngelOfIndemnity()));
        addEncoreMana();

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Angel of Indemnity");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("ETB does not return a target that leaves the graveyard before resolution")
    void etbDoesNotReturnMissingTarget() {
        ZulaportCutthroat target = new ZulaportCutthroat();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(new AngelOfIndemnity()));
        addCastingMana();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.setGraveyard(player1, List.of());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Zulaport Cutthroat");
        harness.assertOnBattlefield(player1, "Angel of Indemnity");
    }

    @Test
    @DisplayName("ETB can target a land or a permanent card with mana value exactly 4, but nothing else")
    void etbOffersOnlyPermanentCardsWithManaValueFourOrLess() {
        SagesReverie manaValueFour = new SagesReverie();
        HauntedMire land = new HauntedMire();
        harness.setGraveyard(player1, List.of(manaValueFour, land, new InfernalGrasp(), new AngelOfIndemnity()));
        harness.setHand(player1, List.of(new AngelOfIndemnity()));
        addCastingMana();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(manaValueFour.getId(), land.getId());
    }

    @Test
    @DisplayName("An Aura returned by the ETB enters attached to a creature its controller chooses (CR 303.4f)")
    void etbReturnsAuraAttachedToChosenCreature() {
        Permanent host = addCreatureReady(player2, new ZulaportCutthroat());
        DarksteelMutation aura = new DarksteelMutation();
        harness.setGraveyard(player1, List.of(aura));
        harness.setHand(player1, List.of(new AngelOfIndemnity()));
        addCastingMana();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(aura.getId()));
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactlyInAnyOrder(
                host.getId(), findPermanent(player1, "Angel of Indemnity").getId());
        harness.handlePermanentChosen(player1, host.getId());

        assertThat(findPermanent(player1, "Darksteel Mutation").getAttachedTo()).isEqualTo(host.getId());
        harness.assertNotInGraveyard(player1, "Darksteel Mutation");
    }

    @Test
    @DisplayName("Encore exiles the card as a cost, before the ability resolves")
    void encoreExilesCardAsCost() {
        AngelOfIndemnity angel = new AngelOfIndemnity();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player1, List.of(angel));
        addEncoreMana();

        harness.activateGraveyardAbility(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(angel.getId()));
        harness.assertNotOnBattlefield(player1, "Angel of Indemnity");
    }

    @Test
    @DisplayName("The encore token must attack the opponent this turn if able")
    void encoreTokenMustAttack() {
        createEncoreCopy();
        assertThat(findPermanents(player1, "Angel of Indemnity")).hasSize(1);

        assertThatThrownBy(() -> declareAttackers(List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void addCastingMana() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
    }

    private void addEncoreMana() {
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);
    }
}
