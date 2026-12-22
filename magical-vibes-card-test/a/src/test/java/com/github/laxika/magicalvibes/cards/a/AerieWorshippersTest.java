package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Crypsis;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.r.RetractionHelix;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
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

@CardUsed({Island.class, AerieWorshippers.class, RetractionHelix.class, Crypsis.class})
class AerieWorshippersTest extends BaseCardTest {

    @Test
    @DisplayName("Paying {2}{U} creates a 2/2 blue Bird enchantment creature token with flying")
    void payingManaCreatesABirdEnchantmentCreatureToken() {
        addTappedWorshippers();

        advanceToWorshippersUpkeep();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);

        Permanent token = findPermanent(player1, "Bird");
        assertThat(token.getCard().isToken()).isTrue();
        assertThat(token.getCard().getColor()).isEqualTo(CardColor.BLUE);
        assertThat(token.getCard().getSubtypes()).contains(CardSubtype.BIRD);
        assertThat(token.getCard().getType()).isEqualTo(CardType.CREATURE);
        assertThat(token.getCard().getAdditionalTypes()).contains(CardType.ENCHANTMENT);
        assertThat(token.getCard().getKeywords()).contains(Keyword.FLYING);
        assertThat(token.getCard().getPower()).isEqualTo(2);
        assertThat(token.getCard().getToughness()).isEqualTo(2);
    }

    @Test
    @DisplayName("Declining to pay with enough mana available creates no token and spends no mana")
    void decliningAffordablePaymentCreatesNoToken() {
        addTappedWorshippers();
        advanceToWorshippersUpkeep();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.passBothPriorities();

        harness.withAutoStop(TurnStep.UPKEEP,
                () -> harness.handleMayAbilityChosen(player1, false));

        assertThat(tokenCount()).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
    }

    @Test
    @DisplayName("Untapping it with a spell triggers the ability, and paying once creates exactly one token")
    void untappingWithASpellTriggers() {
        Permanent worshippers = addTappedWorshippers();
        castCrypsis(worshippers);
        assertThat(worshippers.isTapped()).isFalse();
        assertThat(gd.stack).hasSize(1);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(tokenCount()).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("An untap spell on an already untapped Aerie Worshippers doesn't trigger the ability")
    void untapSpellOnUntappedWorshippersDoesNotTrigger() {
        Permanent worshippers = harness.addToBattlefieldAndReturn(player1, new AerieWorshippers());

        castCrypsis(worshippers);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(tokenCount()).isZero();
    }

    @Test
    @DisplayName("A controller with no way to pay isn't asked and gets no token")
    void noManaCreatesNoTokens() {
        addTappedWorshippers();

        advanceToWorshippersUpkeep();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getName().equals("Bird"));
    }

    @Test
    @DisplayName("Too little generic mana can't pay the cost and creates no token")
    void insufficientGenericManaCreatesNoToken() {
        addTappedWorshippers();
        // An Island: a mana source, so the payment is offered and the pool's mana can be tried.
        harness.addToBattlefield(player1, new Island());
        advanceToWorshippersUpkeep();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.passBothPriorities();

        harness.withAutoStop(TurnStep.UPKEEP,
                () -> harness.handleMayAbilityChosen(player1, true));

        assertThat(countPermanents(player1, "Bird")).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @DisplayName("Colorless mana can't pay the blue part of the cost")
    void genericManaCannotReplaceTheBluePayment() {
        addTappedWorshippers();
        // An Island: a mana source, so the payment is offered and the pool's mana can be tried.
        harness.addToBattlefield(player1, new Island());
        advanceToWorshippersUpkeep();
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.passBothPriorities();

        harness.withAutoStop(TurnStep.UPKEEP,
                () -> harness.handleMayAbilityChosen(player1, true));

        assertThat(countPermanents(player1, "Bird")).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
    }

    @Test
    @DisplayName("An already untapped Aerie Worshippers doesn't trigger during the untap step")
    void alreadyUntappedWorshippersDoesNotTrigger() {
        harness.addToBattlefield(player1, new AerieWorshippers());

        advanceToWorshippersUpkeep();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(countPermanents(player1, "Bird")).isZero();
    }

    @Test
    @DisplayName("The cost can still be paid for a token after Aerie Worshippers leaves the battlefield in response")
    void triggerStillCreatesTokenAfterWorshippersReturnsToHand() {
        Permanent worshippers = addTappedWorshippers();
        advanceToWorshippersUpkeep();
        harness.setHand(player1, List.of(new RetractionHelix()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, worshippers.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, worshippers.getId());
        harness.passBothPriorities();
        harness.assertInHand(player1, "Aerie Worshippers");
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(countPermanents(player1, "Aerie Worshippers")).isZero();
        assertThat(countPermanents(player1, "Bird")).isEqualTo(1);
        assertThat(countPermanents(player2, "Bird")).isZero();
    }

    private void castCrypsis(Permanent target) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Crypsis()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    private long tokenCount() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .count();
    }

    private Permanent addTappedWorshippers() {
        Permanent worshippers = harness.addToBattlefieldAndReturn(player1, new AerieWorshippers());
        worshippers.setSummoningSick(false);
        worshippers.tap();
        return worshippers;
    }

    private void advanceToWorshippersUpkeep() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player1, TurnStep.UPKEEP);
    }
}
