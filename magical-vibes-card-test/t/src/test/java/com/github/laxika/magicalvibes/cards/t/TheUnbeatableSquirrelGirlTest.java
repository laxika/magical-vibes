package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.s.SoulWarden;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TheUnbeatableSquirrelGirl.class, SoulWarden.class})
class TheUnbeatableSquirrelGirlTest extends BaseCardTest {

    @Test
    @DisplayName("Creates a Squirrel token when it enters")
    void enteringCreatesSquirrelToken() {
        castSquirrelGirl();

        List<Permanent> squirrels = squirrelTokens(player1);
        assertThat(squirrels).hasSize(1);
        assertThat(squirrels.getFirst().getCard().getColor()).isEqualTo(CardColor.GREEN);
        assertThat(squirrels.getFirst().getCard().getSubtypes()).contains(CardSubtype.SQUIRREL);
        assertThat(gqs.getEffectivePower(gd, squirrels.getFirst())).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, squirrels.getFirst())).isEqualTo(1);
    }

    @Test
    @DisplayName("Creates a Squirrel token when it attacks")
    void attackingCreatesSquirrelToken() {
        addCreatureReady(player1, new TheUnbeatableSquirrelGirl());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(squirrelTokens(player1)).hasSize(1);
    }

    @Test
    @DisplayName("Creates one token for each Squirrel controlled when activated")
    void activatedAbilityCountsControlledSquirrels() {
        castSquirrelGirl();
        Permanent squirrelGirl = findPermanent(player1, "The Unbeatable Squirrel Girl");
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(squirrelGirl), null, null);
        harness.passBothPriorities();

        assertThat(squirrelTokens(player1)).hasSize(3);
    }

    @Test
    @DisplayName("Opponent's Squirrels do not increase the token count")
    void activatedAbilityIgnoresOpponentsSquirrels() {
        castSquirrelGirl();
        addCreatureReady(player2, new TheUnbeatableSquirrelGirl());
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(squirrelTokens(player1)).hasSize(3);
        assertThat(squirrelTokens(player2)).isEmpty();
    }

    @Test
    @DisplayName("Each activation counts Squirrels when it resolves")
    void stackedActivationsCountNewlyCreatedSquirrels() {
        addCreatureReady(player1, new TheUnbeatableSquirrelGirl());
        harness.addMana(player1, ManaColor.GREEN, 8);

        harness.activateAbility(player1, 0, null, null);
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(squirrelTokens(player1)).hasSize(3);
    }

    @Test
    @DisplayName("Activation still resolves after the source leaves and counts remaining Squirrels")
    void activatedAbilityCountsRemainingSquirrelsWithoutSource() {
        castSquirrelGirl();
        Permanent source = findPermanent(player1, "The Unbeatable Squirrel Girl");
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.activateAbility(player1, 0, null, null);
        gd.playerBattlefields.get(player1.getId()).remove(source);
        gd.playerGraveyards.get(player1.getId()).add(source.getCard());

        resolveAllTriggers();

        assertThat(squirrelTokens(player1)).hasSize(2);
    }

    @Test
    @DisplayName("Activation creates no tokens if no Squirrels remain on resolution")
    void activatedAbilityWithNoRemainingSquirrels() {
        Permanent source = addCreatureReady(player1, new TheUnbeatableSquirrelGirl());
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.activateAbility(player1, 0, null, null);
        gd.playerBattlefields.get(player1.getId()).remove(source);
        gd.playerGraveyards.get(player1.getId()).add(source.getCard());

        resolveAllTriggers();

        assertThat(squirrelTokens(player1)).isEmpty();
    }

    @Test
    @DisplayName("Each token created by one activation triggers another creature's enters ability once")
    void eachCreatedTokenTriggersSoulWarden() {
        addCreatureReady(player1, new TheUnbeatableSquirrelGirl());
        addCreatureReady(player2, new SoulWarden());
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());
        harness.addMana(player1, ManaColor.GREEN, 12);

        for (int activation = 0; activation < 3; activation++) {
            harness.activateAbility(player1, 0, null, null);
            resolveAllTriggers();
        }

        assertThat(squirrelTokens(player1)).hasSize(7);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore + 7);
    }

    private void castSquirrelGirl() {
        harness.setHand(player1, List.of(new TheUnbeatableSquirrelGirl()));
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
    }

    private List<Permanent> squirrelTokens(com.github.laxika.magicalvibes.model.Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .filter(permanent -> permanent.getCard().getSubtypes().contains(CardSubtype.SQUIRREL))
                .toList();
    }
}
