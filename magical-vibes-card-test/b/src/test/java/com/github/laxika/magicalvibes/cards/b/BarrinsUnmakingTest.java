package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AlloyGolem;
import com.github.laxika.magicalvibes.cards.c.CollectiveRestraint;
import com.github.laxika.magicalvibes.cards.g.GalinasKnight;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlloyGolem.class, BarrinsUnmaking.class, BenalishLancer.class, BlindSeer.class,
        BloodstoneCameo.class, CollectiveRestraint.class, GalinasKnight.class, Island.class})
class BarrinsUnmakingTest extends BaseCardTest {

    @Test
    @DisplayName("Returns a target sharing a uniquely most common color")
    void returnsTargetWithMostCommonColor() {
        Permanent target = addColoredPermanent(player2, "White Target", CardColor.WHITE);
        addColoredPermanent(player1, "White Support", CardColor.WHITE);

        castBarrinsUnmaking(target);

        harness.assertNotOnBattlefield(player2, "White Target");
        harness.assertInHand(player2, "White Target");
    }

    @Test
    @DisplayName("Returns a target sharing a color tied for most common")
    void returnsTargetWithTiedMostCommonColor() {
        Permanent target = addColoredPermanent(player2, "White Target", CardColor.WHITE);
        addColoredPermanent(player1, "Blue Permanent", CardColor.BLUE);

        castBarrinsUnmaking(target);

        harness.assertInHand(player2, "White Target");
    }

    @Test
    @DisplayName("Returns a multicolored target sharing one of the most common colors")
    void returnsMulticoloredTargetSharingMostCommonColor() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GalinasKnight());
        harness.addToBattlefield(player1, new BenalishLancer());

        castBarrinsUnmaking(target);

        harness.assertNotOnBattlefield(player2, "Galina's Knight");
        harness.assertInHand(player2, "Galina's Knight");
    }

    @Test
    @DisplayName("Does nothing when the target is colorless")
    void doesNothingForColorlessTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BloodstoneCameo());
        harness.addToBattlefield(player1, new BenalishLancer());

        castBarrinsUnmaking(target);

        harness.assertOnBattlefield(player2, "Bloodstone Cameo");
        harness.assertNotInHand(player2, "Bloodstone Cameo");
    }

    @Test
    @DisplayName("Does nothing when the target shares no most common color")
    void doesNothingForLessCommonColor() {
        Permanent target = addColoredPermanent(player2, "White Target", CardColor.WHITE);
        addColoredPermanent(player1, "Blue Permanent 1", CardColor.BLUE);
        addColoredPermanent(player1, "Blue Permanent 2", CardColor.BLUE);

        castBarrinsUnmaking(target);

        harness.assertOnBattlefield(player2, "White Target");
        harness.assertNotInHand(player2, "White Target");
    }

    @Test
    @DisplayName("Checks the most common color when the spell resolves")
    void checksMostCommonColorAtResolution() {
        Permanent target = addColoredPermanent(player2, "White Target", CardColor.WHITE);
        harness.setHand(player1, List.of(new BarrinsUnmaking()));
        addCastingMana();
        harness.castInstant(player1, 0, target.getId());

        addColoredPermanent(player1, "Blue Permanent 1", CardColor.BLUE);
        addColoredPermanent(player1, "Blue Permanent 2", CardColor.BLUE);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "White Target");
        harness.assertNotInHand(player2, "White Target");
    }

    @Test
    @DisplayName("Counts colors supplied by continuous effects when resolving")
    void countsColorsSuppliedByContinuousEffects() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BenalishLancer());
        harness.addToBattlefield(player1, new BlindSeer());
        addColoredPermanent(player1, "Blue Support", CardColor.BLUE);
        Permanent alloyGolem = harness.addToBattlefieldAndReturn(player1, new AlloyGolem());
        alloyGolem.setChosenColor(CardColor.WHITE);
        assertThat(gqs.getEffectiveColors(gd, alloyGolem)).containsExactly(CardColor.WHITE);
        assertThat(gd.playerBattlefields.values().stream().flatMap(List::stream)
                .filter(permanent -> gqs.getEffectiveColors(gd, permanent).contains(CardColor.WHITE)))
                .hasSize(2);
        assertThat(gd.playerBattlefields.values().stream().flatMap(List::stream)
                .filter(permanent -> gqs.getEffectiveColors(gd, permanent).contains(CardColor.BLUE)))
                .hasSize(2);

        castBarrinsUnmaking(target);

        harness.assertNotOnBattlefield(player2, "Benalish Lancer");
        harness.assertInHand(player2, "Benalish Lancer");
    }

    @Test
    @DisplayName("Counts the target itself and ignores colorless permanents")
    void returnsOnlyColoredPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BenalishLancer());
        harness.addToBattlefield(player1, new BloodstoneCameo());
        harness.addToBattlefield(player2, new BloodstoneCameo());

        castBarrinsUnmaking(target);

        harness.assertNotOnBattlefield(player2, "Benalish Lancer");
        harness.assertInHand(player2, "Benalish Lancer");
    }

    @Test
    @DisplayName("Does nothing when all permanents are colorless")
    void doesNothingOnEntirelyColorlessBattlefield() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BloodstoneCameo());
        harness.addToBattlefield(player1, new BloodstoneCameo());

        castBarrinsUnmaking(target);

        harness.assertOnBattlefield(player2, "Bloodstone Cameo");
        harness.assertNotInHand(player2, "Bloodstone Cameo");
    }

    @Test
    @DisplayName("Can target a less common color that becomes tied before resolution")
    void returnsTargetThatBecomesEligibleBeforeResolution() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BenalishLancer());
        harness.addToBattlefield(player1, new BlindSeer());
        harness.addToBattlefield(player1, new GalinasKnight());
        harness.addToBattlefield(player2, new GalinasKnight());
        Permanent alloyGolem = harness.addToBattlefieldAndReturn(player1, new AlloyGolem());
        alloyGolem.setChosenColor(CardColor.BLUE);
        harness.setHand(player1, List.of(new BarrinsUnmaking()));
        addCastingMana();
        harness.castInstant(player1, 0, target.getId());

        harness.addToBattlefield(player1, new BenalishLancer());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Benalish Lancer");
        harness.assertInHand(player2, "Benalish Lancer");
    }

    @Test
    @DisplayName("Returns a permanent controlled by another player to its owner's hand")
    void returnsStolenPermanentToOwnersHand() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BenalishLancer());
        setOwnerAndController(target, player2, player1);

        castBarrinsUnmaking(target);

        harness.assertNotOnBattlefield(player1, "Benalish Lancer");
        harness.assertInHand(player2, "Benalish Lancer");
        harness.assertNotInHand(player1, "Benalish Lancer");
    }

    @Test
    @DisplayName("Can return the caster's own noncreature permanent")
    void returnsOwnEnchantment() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new CollectiveRestraint());

        castBarrinsUnmaking(target);

        harness.assertNotOnBattlefield(player1, "Collective Restraint");
        harness.assertInHand(player1, "Collective Restraint");
        harness.assertInGraveyard(player1, "Barrin's Unmaking");
    }

    @Test
    @DisplayName("Can target a land but does nothing because an Island is colorless")
    void doesNothingToIsland() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.addToBattlefield(player1, new CollectiveRestraint());

        castBarrinsUnmaking(target);

        harness.assertOnBattlefield(player2, "Island");
        harness.assertNotInHand(player2, "Island");
        harness.assertInGraveyard(player1, "Barrin's Unmaking");
    }

    @Test
    @DisplayName("Cannot target a player")
    void cannotTargetPlayer() {
        harness.setHand(player1, List.of(new BarrinsUnmaking()));
        addCastingMana();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent addColoredPermanent(Player owner, String name, CardColor... colors) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setColor(colors.length == 0 ? null : colors[0]);
        card.setColors(List.of(colors));
        card.setPower(1);
        card.setToughness(1);
        return harness.addToBattlefieldAndReturn(owner, card);
    }

    private void addCastingMana() {
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }

    private void castBarrinsUnmaking(Permanent target) {
        harness.setHand(player1, List.of(new BarrinsUnmaking()));
        addCastingMana();
        harness.castAndResolveInstant(player1, 0, target.getId());
    }
}
