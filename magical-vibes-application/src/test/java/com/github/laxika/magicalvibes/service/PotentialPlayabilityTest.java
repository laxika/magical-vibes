package com.github.laxika.magicalvibes.service;

import java.util.Set;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.cards.a.AncientZiggurat;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.InfernalDarkness;
import com.github.laxika.magicalvibes.cards.w.WanderwineHub;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.ManaSpendRestriction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@code GameActionAvailabilityService.getPotentialPlayableCardIndices}: hand cards the player could
 * cast if they also tapped their untapped mana sources (MTGO-style click-to-cast), plus
 * {@code getPotentialManaTotal} used by the frontend to cap X.
 */
class PotentialPlayabilityTest extends BaseCardTest {

    private GameActionAvailabilityService broadcast() {
        return harness.getGameActionAvailabilityService();
    }

    private static Card createCreature(String manaCost, CardColor color) {
        Card card = new Card();
        card.setName("Test Creature " + manaCost);
        card.setType(CardType.CREATURE);
        card.setManaCost(manaCost);
        card.setColor(color);
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    @Test
    @DisplayName("A card affordable only by tapping lands is potentially playable but not strictly playable")
    void unaffordableCardIsPotentiallyPlayable() {
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(createCreature("{1}{G}", CardColor.GREEN)));
        harness.ensurePriority(player1);

        List<Integer> strict = broadcast().getPlayableCardIndices(gd, player1.getId());
        assertThat(strict).isEmpty();
        assertThat(broadcast().getPotentialPlayableCardIndices(gd, player1.getId(), strict)).containsExactly(0);
    }

    @Test
    @DisplayName("A card whose colors the lands can't produce is not potentially playable")
    void wrongColorsAreNotPotentiallyPlayable() {
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(createCreature("{R}", CardColor.RED)));
        harness.ensurePriority(player1);

        List<Integer> strict = broadcast().getPlayableCardIndices(gd, player1.getId());
        assertThat(broadcast().getPotentialPlayableCardIndices(gd, player1.getId(), strict)).isEmpty();
    }

    @Test
    @DisplayName("Strictly playable cards stay in the potential list (floating mana)")
    void strictlyPlayableCardsAreIncluded() {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.setHand(player1, List.of(createCreature("{G}", CardColor.GREEN)));
        harness.ensurePriority(player1);

        List<Integer> strict = broadcast().getPlayableCardIndices(gd, player1.getId());
        assertThat(strict).containsExactly(0);
        assertThat(broadcast().getPotentialPlayableCardIndices(gd, player1.getId(), strict)).containsExactly(0);
    }

    @Test
    @DisplayName("Tapped lands don't count toward potential mana")
    void tappedLandsDontCount() {
        harness.addToBattlefield(player1, new Forest());
        harness.ensurePriority(player1);
        harness.tapPermanent(player1, 0);
        // The G from the tap is floating, but the land itself contributes nothing further
        assertThat(broadcast().getPotentialManaTotal(gd, player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A dual land counts once toward the potential total despite producing either color")
    void dualLandCountsOnce() {
        harness.addToBattlefield(player1, new WanderwineHub());
        harness.addToBattlefield(player1, new Forest());
        harness.ensurePriority(player1);

        assertThat(broadcast().getPotentialManaTotal(gd, player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("The mana of every left out permanent is missing from the potential pool")
    void leavesOutTheManaOfExcludedPermanents() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        PotentialManaService potentialMana = harness.getGameActionAvailabilityService().potentialManaService();

        assertThat(potentialMana.buildVirtualManaPoolWithout(gd, player1.getId(), Set.of()).getTotal()).isEqualTo(3);
        assertThat(potentialMana.buildVirtualManaPoolWithout(gd, player1.getId(),
                Set.of(first.getId(), second.getId())).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("Fixed-color land replacement preserves restricted activated mana quantity")
    void fixedColorReplacementCountsRestrictedActivatedLandMana() {
        Card land = new Card();
        land.setName("Restricted Mana Land");
        land.setType(CardType.LAND);
        land.addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardAnyColorManaEffect(1, ManaSpendRestriction.CHOSEN_SUBTYPE_CREATURE)),
                "{T}: Add one mana of any color with a spending restriction."));

        harness.addToBattlefield(player1, new InfernalDarkness());
        harness.addToBattlefieldAndReturn(player1, land).setChosenSubtype(CardSubtype.BEAR);
        harness.ensurePriority(player1);

        assertThat(broadcast().getPotentialManaTotal(gd, player1.getId())).isEqualTo(1);
        assertThat(harness.getGameActionAvailabilityService().potentialManaService()
                .buildVirtualManaPool(gd, player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A creature only a land's mana for creature spells pays for is castable by tapping it, an instant isn't")
    void restrictedManaMakesWhatItPaysForPlayable() {
        harness.addToBattlefield(player1, new AncientZiggurat());
        harness.addToBattlefield(player1, new AncientZiggurat());
        harness.setHand(player1, List.of(new GrizzlyBears(), new Shock()));
        harness.ensurePriority(player1);

        assertThat(broadcast().getPotentialPlayableCardIndices(gd, player1.getId(), List.of())).containsExactly(0);
    }
}
