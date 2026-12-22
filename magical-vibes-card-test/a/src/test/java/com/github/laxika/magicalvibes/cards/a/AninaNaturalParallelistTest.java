package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.f.Fireball;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Pterafractyl;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ConjureCandidates;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AninaNaturalParallelist.class, Fireball.class, GrizzlyBears.class, Pterafractyl.class})
class AninaNaturalParallelistTest extends BaseCardTest {

    private ConjureCandidates conjureCandidates;

    /**
     * A random creature can ask for a choice as it enters or bring other permanents with it, so the creatures with
     * mana value 2 are pinned to a vanilla one.
     */
    @BeforeEach
    void pinConjuredCreature() {
        conjureCandidates = ConjureCandidates.pinning()
                .pin(CardType.CREATURE, 2, new CardPrinting("10E", "268", GrizzlyBears.class.getName(),
                        "GrizzlyBears", false, GrizzlyBears::new));
    }

    @AfterEach
    void restoreConjuredCreatures() {
        conjureCandidates.restore();
    }

    @Test
    @DisplayName("Casting a spell with {X} conjures a creature with mana value X before the spell resolves")
    void castsXSpellAndConjuresCreatureWithMatchingManaValue() {
        addReadyAnina();
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player1, List.of(new Fireball()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castSorcery(player1, 0, 2, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        Permanent conjured = findPermanent(player1, "Grizzly Bears");
        assertThat(conjured.getCard().isToken()).isFalse();
        assertThat(conjured.getCard().getOwnerId()).isEqualTo(player1.getId());
        assertThat(gd.stack).hasSize(1);
        harness.assertLife(player2, 20);

        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(1);
    }

    @Test
    @DisplayName("A creature spell with {X} can be cast with its mana and conjures by X, not by the spell's mana value")
    void creatureSpellWithXConjuresByChosenX() {
        addReadyAnina();
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setHand(player1, List.of(new Pterafractyl()));

        harness.castCreatureForX(player1, 0, 2, List.of());

        assertThat(gd.playerManaPools.get(player1.getId())
                .getRestrictedManaTotal(ManaRestriction.XSpellCosts.class::isInstance)).isZero();
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(1);
        harness.assertNotOnBattlefield(player1, "Pterafractyl");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Still conjures if Anina leaves the battlefield before the ability resolves")
    void conjuresAfterAninaLeavesTheBattlefield() {
        Permanent anina = addReadyAnina();
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0, 2, player2.getId());
        gd.playerBattlefields.get(player1.getId()).remove(anina);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(1);
    }

    @Test
    @DisplayName("{T} adds {G}{U} that can only be spent on spells with {X}")
    void tapAbilityAddsGreenAndBlueManaRestrictedToXSpells() {
        addReadyAnina();

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.XSpellCosts.class::isInstance, ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.XSpellCosts.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Its mana can't pay for a spell without {X}")
    void restrictedManaCannotCastSpellWithoutX() {
        addReadyAnina();
        harness.activateAbility(player1, 0, null, null);
        harness.setHand(player1, List.of(new GrizzlyBears()));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Casting a spell without {X} doesn't conjure")
    void castingSpellWithoutXDoesNotTriggerConjuring() {
        addReadyAnina();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("An opponent's spell with {X} doesn't conjure")
    void opponentsXSpellDoesNotTriggerConjuring() {
        addReadyAnina();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Fireball()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castSorcery(player2, 0, 1, player1.getId());

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A spell cast with X of 0 still triggers")
    void choosingZeroForXStillTriggersConjuring() {
        addReadyAnina();
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castSorcery(player1, 0, 0, player2.getId());

        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("Both of its mana can pay for the same spell with {X}")
    void bothRestrictedManaCanPayForTheSameXSpell() {
        Permanent anina = addReadyAnina();
        harness.activateAbility(player1, 0, null, null);
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castSorcery(player1, 0, 2, player2.getId());

        assertThat(anina.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedManaTotal(ManaRestriction.XSpellCosts.class::isInstance)).isZero();
        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("Can't use {T} while summoning sick")
    void summoningSickAninaCannotActivateTapAbility() {
        harness.addToBattlefield(player1, new AninaNaturalParallelist());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedManaTotal(ManaRestriction.XSpellCosts.class::isInstance)).isZero();
    }

    private Permanent addReadyAnina() {
        return addCreatureReady(player1, new AninaNaturalParallelist());
    }
}
