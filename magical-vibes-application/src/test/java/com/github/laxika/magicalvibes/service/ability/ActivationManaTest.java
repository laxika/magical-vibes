package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.cards.b.BackFromTheBrink;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KataraBendingProdigy;
import com.github.laxika.magicalvibes.cards.m.MoltensteelDragon;
import com.github.laxika.magicalvibes.cards.p.PithingNeedle;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.cards.s.SuppressionField;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** What {@link AbilityActivationService#activationMana} tells of an activation besides the mana its player has. */
@CardUsed({BackFromTheBrink.class, GrizzlyBears.class, KataraBendingProdigy.class, MoltensteelDragon.class,
        PithingNeedle.class, SerraAngel.class, ShivanDragon.class, SuppressionField.class})
@DisplayName("The mana an activation takes")
class ActivationManaTest extends BaseCardTest {

    private AbilityActivationService activations;

    @BeforeEach
    void playerOnesTurn() {
        activations = GameTestEngineContext.get().getBean(AbilityActivationService.class);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    private Permanent put(Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, card);
        permanent.setSummoningSick(false);
        return permanent;
    }

    private Optional<ActivationMana> manaOf(Permanent source) {
        return activations.activationMana(gd, player1.getId(), source, 0, gd.playerManaPools.get(player1.getId()),
                null, null);
    }

    private static ManaPool pool(ManaColor color, int amount) {
        ManaPool pool = new ManaPool();
        pool.add(color, amount);
        return pool;
    }

    @Test
    @DisplayName("Is told of an activation its player has no mana for, and judged against any pool")
    void judgesAnyPool() {
        ActivationMana mana = manaOf(put(new ShivanDragon())).orElseThrow();

        assertThat(mana.isPaidBy(new ManaPool(), 0, 0)).isFalse();
        assertThat(mana.isPaidBy(pool(ManaColor.GREEN, 3), 0, 0)).isFalse();
        assertThat(mana.isPaidBy(pool(ManaColor.RED, 1), 0, 0)).isTrue();
    }

    @Test
    @DisplayName("Includes what another permanent adds to the cost")
    void includesATax() {
        harness.addToBattlefield(player2, new SuppressionField());
        ActivationMana mana = manaOf(put(new ShivanDragon())).orElseThrow();

        assertThat(mana.isPaidBy(pool(ManaColor.RED, 2), 0, 0)).isFalse();
        assertThat(mana.isPaidBy(pool(ManaColor.RED, 3), 0, 0)).isTrue();
    }

    @Test
    @DisplayName("Is not told of an activation that no mana would allow")
    void refusedWhateverTheMana() {
        Permanent dragon = put(new ShivanDragon());
        Permanent needle = harness.addToBattlefieldAndReturn(player2, new PithingNeedle());
        needle.setChosenName("Shivan Dragon");

        assertThat(manaOf(dragon)).isEmpty();
    }

    @Test
    @DisplayName("Phyrexian mana takes mana or as many symbols paid with life as its player has life for")
    void phyrexianSymbols() {
        ActivationMana mana = manaOf(put(new MoltensteelDragon())).orElseThrow();

        assertThat(mana.mostLifeSymbols()).isEqualTo(1);
        assertThat(mana.isPaidBy(new ManaPool(), 0, 0)).isFalse();
        assertThat(mana.isPaidBy(new ManaPool(), 1, 0)).isTrue();

        harness.setLife(player1, 1);
        assertThat(manaOf(findPermanent(player1, "Moltensteel Dragon")).map(ActivationMana::mostLifeSymbols).orElse(0))
                .isZero();
    }

    @Test
    @DisplayName("A waterbend cost takes mana or taps of untapped permanents, each once")
    void waterbendTaps() {
        Permanent katara = put(new KataraBendingProdigy());
        put(new GrizzlyBears());
        ActivationMana mana = manaOf(katara).orElseThrow();

        assertThat(mana.mostTaps()).isEqualTo(2);
        assertThat(mana.tappable()).hasSize(2);
        assertThat(mana.isPaidBy(pool(ManaColor.BLUE, 4), 0, 1)).isFalse();
        assertThat(mana.isPaidBy(pool(ManaColor.BLUE, 4), 0, 2)).isTrue();
        assertThat(mana.isPaidBy(pool(ManaColor.BLUE, 4), 0, 3)).isTrue();
        assertThat(mana.isPaidBy(pool(ManaColor.BLUE, 3), 0, 3)).isFalse();
    }

    @Test
    @DisplayName("The mana cost of a card exiled for the ability is one of those its player could pay")
    void manaCostOfACardStillToBeChosen() {
        Permanent brink = put(new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new SerraAngel(), new GrizzlyBears()));
        ActivationMana mana = manaOf(brink).orElseThrow();

        assertThat(mana.isPaidBy(pool(ManaColor.GREEN, 2), 0, 0)).isTrue();
        assertThat(mana.isPaidBy(pool(ManaColor.WHITE, 5), 0, 0)).isTrue();
        assertThat(mana.isPaidBy(pool(ManaColor.WHITE, 4), 0, 0)).isFalse();
    }

    @Test
    @DisplayName("An ability that exiles a card and pays its mana cost can't be activated without that mana")
    void refusesACardThatCannotBePaidFor() {
        Permanent brink = put(new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));

        assertThat(activations.canActivateAbility(gd, player1.getId(), brink, 0, pool(ManaColor.GREEN, 1))).isFalse();
        assertThat(activations.canActivateAbility(gd, player1.getId(), brink, 0, pool(ManaColor.GREEN, 2))).isTrue();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }
}
