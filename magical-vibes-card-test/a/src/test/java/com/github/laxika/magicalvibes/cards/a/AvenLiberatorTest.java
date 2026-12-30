package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Carbonize;
import com.github.laxika.magicalvibes.model.CardColor;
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

@CardUsed({AvenLiberator.class, Carbonize.class})
class AvenLiberatorTest extends BaseCardTest {

    @Test
    @DisplayName("Turning face up gives a chosen creature you control protection from the chosen color")
    void turningFaceUpProtectsAChosenCreatureFromAChosenColor() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AvenLiberator());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new AvenLiberator());
        harness.setHand(player1, List.of(new AvenLiberator()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent liberator = findPermanents(player1, "Aven Liberator").getLast();
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(liberator));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(target.getId())
                .doesNotContain(opponentCreature.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        harness.handleListChoice(player1, "RED");

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.RED)).isTrue();
        assertThat(liberator.isFaceDown()).isFalse();
    }

    @Test
    @DisplayName("The granted protection wears off at end of turn")
    void protectionWearsOffAtEndOfTurn() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AvenLiberator());
        harness.setHand(player1, List.of(new AvenLiberator()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent liberator = findPermanents(player1, "Aven Liberator").getLast();
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(liberator));
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.BLUE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.BLUE)).isFalse();
    }

    @Test
    @DisplayName("Aven Liberator can target itself, and its controller chooses one of the five colors on resolution")
    void turningFaceUpCanProtectItselfFromWhite() {
        harness.setHand(player1, List.of(new AvenLiberator()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent liberator = findPermanent(player1, "Aven Liberator");
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.turnFaceUp(player1, 0);

        assertThat(liberator.isFaceDown()).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(liberator.getId());
        harness.handlePermanentChosen(player1, liberator.getId());
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, liberator, CardColor.WHITE)).isFalse();
        harness.passBothPriorities();
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.options()).containsExactlyInAnyOrder("WHITE", "BLUE", "BLACK", "RED", "GREEN");
        harness.handleListChoice(player1, "WHITE");

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, liberator, CardColor.WHITE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, liberator, CardColor.RED)).isFalse();
    }

    @Test
    @DisplayName("Turning face up in response to a red spell and choosing red makes that spell's target illegal")
    void protectsCreatureFromSpellAlreadyOnTheStack() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AvenLiberator());
        Permanent liberator = castFaceDownLiberator();
        castCarbonizeAt(target);

        turnLiberatorFaceUp(liberator);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
        assertThat(target.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player2, "Carbonize");
    }

    @Test
    @DisplayName("No color is chosen when the targeted creature leaves before the ability resolves")
    void doesNothingWhenTargetLeavesInResponse() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AvenLiberator());
        Permanent liberator = castFaceDownLiberator();
        turnLiberatorFaceUp(liberator);
        harness.handlePermanentChosen(player1, target.getId());

        castCarbonizeAt(target);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(liberator);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, liberator, CardColor.RED)).isFalse();
    }

    @Test
    @DisplayName("The ability still protects its target when Aven Liberator leaves before it resolves")
    void resolvesAfterSourceLeavesInResponse() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AvenLiberator());
        Permanent liberator = castFaceDownLiberator();
        turnLiberatorFaceUp(liberator);
        harness.handlePermanentChosen(player1, target.getId());

        castCarbonizeAt(liberator);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(target);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "GREEN");

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.GREEN)).isTrue();
    }

    private Permanent castFaceDownLiberator() {
        harness.setHand(player1, List.of(new AvenLiberator()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        return gd.playerBattlefields.get(player1.getId()).getLast();
    }

    private void turnLiberatorFaceUp(Permanent liberator) {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(liberator));
    }

    private void castCarbonizeAt(Permanent target) {
        harness.setHand(player2, List.of(new Carbonize()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, target.getId());
    }

    @Test
    @DisplayName("Casting Aven Liberator face up doesn't trigger its turned-face-up ability")
    void castingFaceUpDoesNotTriggerProtection() {
        harness.setHand(player1, List.of(new AvenLiberator()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Aven Liberator");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
