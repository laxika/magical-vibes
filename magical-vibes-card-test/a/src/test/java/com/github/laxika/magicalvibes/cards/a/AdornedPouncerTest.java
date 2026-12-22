package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CacklingCounterpart;
import com.github.laxika.magicalvibes.cards.c.CrookOfCondemnation;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AdornedPouncer.class, AnointedProcession.class, CacklingCounterpart.class, CrookOfCondemnation.class})
class AdornedPouncerTest extends BaseCardTest {

    private void setUpEternalize() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player1, List.of(new AdornedPouncer()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }

    private Permanent eternalizedToken() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Adorned Pouncer") && p.getCard().isToken())
                .findFirst().orElseThrow();
    }

    @Test
    @DisplayName("Eternalize exiles the source card from the graveyard as a cost")
    void eternalizeExilesSourceAsCost() {
        setUpEternalize();

        harness.activateGraveyardAbility(player1, 0);

        harness.assertNotInGraveyard(player1, "Adorned Pouncer");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Adorned Pouncer"));
    }

    @Test
    @DisplayName("Eternalize creates a 4/4 black Zombie Cat token copy with no mana cost")
    void eternalizeCreatesFourFourBlackZombieCatToken() {
        setUpEternalize();

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities(); // resolve the Eternalize ability

        Permanent token = eternalizedToken();

        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
        assertThat(token.getCard().getColor()).isEqualTo(CardColor.BLACK);
        assertThat(token.getCard().getColors()).contains(CardColor.BLACK);
        assertThat(token.getCard().getSubtypes()).contains(CardSubtype.ZOMBIE, CardSubtype.CAT);
        assertThat(token.getCard().getManaCost()).isEmpty();
    }

    @Test
    @DisplayName("Eternalize token keeps Double strike as a copied keyword")
    void eternalizeTokenKeepsDoubleStrike() {
        setUpEternalize();

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, eternalizedToken(), Keyword.DOUBLE_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Eternalize can only be activated at sorcery speed")
    void eternalizeOnlyAtSorcerySpeed() {
        harness.setGraveyard(player1, List.of(new AdornedPouncer()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        // Opponent's turn — not sorcery speed for player1.
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        Assertions.assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player1, "Adorned Pouncer");
    }

    @Test
    @DisplayName("Eternalize can be activated during your postcombat main phase")
    void eternalizeWorksDuringPostcombatMain() {
        setUpEternalize();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(eternalizedToken().isTapped()).isFalse();
    }

    @Test
    @DisplayName("Eternalize requires two white mana even when enough total mana is available")
    void eternalizeRequiresTwoWhiteMana() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player1, List.of(new AdornedPouncer()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        Assertions.assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player1, "Adorned Pouncer");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({AdornedPouncer.class, CrookOfCondemnation.class})
    @DisplayName("Exiling all graveyards in response doesn't stop an activated eternalize ability")
    void graveyardExileInResponseDoesNotStopEternalize() {
        setUpEternalize();
        addCreatureReady(player2, new CrookOfCondemnation());
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.activateGraveyardAbility(player1, 0);
        harness.activateAbility(player2, 0, 1, null, null);
        harness.passBothPriorities(); // Crook of Condemnation exiles all graveyards
        harness.assertNotOnBattlefield(player1, "Adorned Pouncer");
        harness.passBothPriorities(); // eternalize

        assertThat(gqs.getEffectivePower(gd, eternalizedToken())).isEqualTo(4);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({AdornedPouncer.class, AnointedProcession.class})
    @DisplayName("Anointed Procession makes eternalize create two 4/4 tokens")
    void tokenDoublingCreatesTwoEternalizedTokens() {
        harness.addToBattlefield(player1, new AnointedProcession());
        setUpEternalize();

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Adorned Pouncer")).hasSize(2).allSatisfy(token -> {
            assertThat(token.getCard().isToken()).isTrue();
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
        });
    }

    @Test
    @CardUsed({AdornedPouncer.class, CacklingCounterpart.class})
    @DisplayName("A copy of the eternalized token is also a 4/4 Zombie Cat that is only black and has mana value 0")
    void eternalizeChangesAreCopiable() {
        setUpEternalize();
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        Permanent original = eternalizedToken();
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castInstant(player1, 0, original.getId());
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Adorned Pouncer")).hasSize(2).allSatisfy(token -> {
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
            assertThat(token.getCard().getColors()).containsExactly(CardColor.BLACK);
            assertThat(token.getCard().getSubtypes())
                    .containsExactlyInAnyOrder(CardSubtype.ZOMBIE, CardSubtype.CAT);
            assertThat(token.getCard().getManaValue()).isZero();
            assertThat(gqs.hasKeyword(gd, token, Keyword.DOUBLE_STRIKE)).isTrue();
        });
    }

    @Test
    @DisplayName("Eternalize cannot be activated during combat on your own turn")
    void eternalizeCannotBeActivatedDuringCombat() {
        setUpEternalize();
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        Assertions.assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player1, "Adorned Pouncer");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Eternalize cannot be activated while another ability is on the stack")
    void eternalizeCannotBeActivatedWithAnAbilityOnTheStack() {
        setUpEternalize();
        harness.setGraveyard(player1, List.of(new AdornedPouncer(), new AdornedPouncer()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateGraveyardAbility(player1, 0);

        Assertions.assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        harness.assertNotOnBattlefield(player1, "Adorned Pouncer");
    }

    @Test
    @DisplayName("An unblocked Adorned Pouncer deals its combat damage twice")
    void originalDealsDoubleStrikeCombatDamage() {
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new AdornedPouncer());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        harness.setLife(player2, 20);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);

        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("An unblocked eternalized token deals 4 combat damage twice")
    void eternalizedTokenDealsDoubleStrikeCombatDamage() {
        setUpEternalize();
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        Permanent attacker = eternalizedToken();
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        harness.setLife(player2, 20);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);

        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertLife(player2, 12);
    }
}
