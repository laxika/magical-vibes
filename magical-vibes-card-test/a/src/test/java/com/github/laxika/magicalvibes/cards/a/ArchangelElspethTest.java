package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.EtchedFamiliar;
import com.github.laxika.magicalvibes.cards.f.FlywheelRacer;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.InvasionOfBelenon;
import com.github.laxika.magicalvibes.cards.o.OmenHawker;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.RealmbreakersGrasp;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SoulWarden;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArchangelElspeth.class, GrizzlyBears.class, HillGiant.class, Plains.class, Shock.class,
        OmenHawker.class, RealmbreakersGrasp.class, SoulWarden.class, FlywheelRacer.class,
        EtchedFamiliar.class, AstralCornucopia.class, InvasionOfBelenon.class})
class ArchangelElspethTest extends BaseCardTest {

    @Test
    @DisplayName("+1 creates a lifelinking white Soldier token")
    void plusOneCreatesLifelinkingSoldier() {
        Permanent elspeth = addReadyElspeth(4);

        harness.activateAbility(player1, battlefieldIndex(elspeth), 0, null, null);
        harness.passBothPriorities();

        assertThat(elspeth.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().isToken()
                        && permanent.getCard().hasType(CardType.CREATURE)
                        && permanent.getCard().getSubtypes().contains(CardSubtype.SOLDIER)
                        && permanent.getCard().getPower() == 1
                        && permanent.getCard().getToughness() == 1
                        && gqs.hasKeyword(gd, permanent, Keyword.LIFELINK));
    }

    @Test
    @DisplayName("-2 adds counters, Angel, and indefinite flying to a target creature")
    void minusTwoEnhancesTargetCreature() {
        Permanent elspeth = addReadyElspeth(4);
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.activateAbility(player1, battlefieldIndex(elspeth), 1, null, bears.getId());
        harness.passBothPriorities();

        assertThat(elspeth.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.effectiveCreatureSubtypes(gd, bears)).contains(CardSubtype.ANGEL);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.effectiveCreatureSubtypes(gd, bears)).contains(CardSubtype.ANGEL);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("-2 cannot target a noncreature permanent")
    void minusTwoRejectsNoncreaturePermanent() {
        Permanent elspeth = addReadyElspeth(4);
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(elspeth), 1, null, plains.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("-6 returns qualifying nonland permanents and leaves other cards in the graveyard")
    void minusSixReturnsQualifyingPermanents() {
        Permanent elspeth = addReadyElspeth(6);
        Card bears = new GrizzlyBears();
        Card giant = new HillGiant();
        Card plains = new Plains();
        Card shock = new Shock();
        harness.setGraveyard(player1, List.of(bears, giant, plains, shock));

        harness.activateAbility(player1, battlefieldIndex(elspeth), 2, null, null);
        harness.passBothPriorities();

        assertThat(elspeth.getCounterCount(CounterType.LOYALTY)).isZero();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .contains(giant, plains, shock)
                .doesNotContain(bears);
    }

    @Test
    @DisplayName("-2 can enhance an opposing creature without removing its existing types")
    void minusTwoEnhancesOpposingCreature() {
        Permanent elspeth = addReadyElspeth(4);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new OmenHawker());

        harness.activateAbility(player1, battlefieldIndex(elspeth), 1, null, creature.getId());
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.effectiveCreatureSubtypes(gd, creature))
                .contains(CardSubtype.OCTOPUS, CardSubtype.ADVISOR, CardSubtype.ANGEL);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("-2 still resolves after paying the last loyalty counters")
    void minusTwoResolvesAfterElspethLeaves() {
        Permanent elspeth = addReadyElspeth(2);
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new OmenHawker());

        harness.activateAbility(player1, battlefieldIndex(elspeth), 1, null, creature.getId());
        harness.assertNotOnBattlefield(player1, "Archangel Elspeth");
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.effectiveCreatureSubtypes(gd, creature)).contains(CardSubtype.ANGEL);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("-6 returns all qualifying creatures simultaneously regardless of graveyard order")
    void minusSixReturnsCreaturesSimultaneously() {
        Permanent elspeth = addReadyElspeth(6);
        Card creature = new GrizzlyBears();
        Card warden = new SoulWarden();
        harness.setLife(player1, 20);
        harness.setGraveyard(player1, List.of(creature, warden));

        harness.activateAbility(player1, battlefieldIndex(elspeth), 2, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Soul Warden");
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("-6 lets a returning Aura's controller choose a legal attachment")
    void minusSixChoosesAuraAttachment() {
        Permanent elspeth = addReadyElspeth(6);
        Permanent first = harness.addToBattlefieldAndReturn(player1, new OmenHawker());
        Permanent chosen = harness.addToBattlefieldAndReturn(player2, new OmenHawker());
        Card aura = new RealmbreakersGrasp();
        harness.setGraveyard(player1, List.of(aura));

        harness.activateAbility(player1, battlefieldIndex(elspeth), 2, null, null);
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactlyInAnyOrder(first.getId(), chosen.getId());
        harness.handlePermanentChosen(player1, chosen.getId());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(permanent -> {
                    assertThat(permanent.getCard().getId()).isEqualTo(aura.getId());
                    assertThat(permanent.getAttachedTo()).isEqualTo(chosen.getId());
                });
    }

    @Test
    @DisplayName("-6 leaves an Aura in the graveyard if there is no legal attachment")
    void minusSixLeavesAuraWithoutLegalAttachment() {
        Permanent elspeth = addReadyElspeth(6);
        Card aura = new RealmbreakersGrasp();
        harness.setGraveyard(player1, List.of(aura));

        harness.activateAbility(player1, battlefieldIndex(elspeth), 2, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Realmbreaker's Grasp");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(aura);
    }

    @Test
    @DisplayName("-6 ignores the opponent's graveyard")
    void minusSixIgnoresOpposingGraveyard() {
        Permanent elspeth = addReadyElspeth(6);
        Card own = new OmenHawker();
        Card opposing = new OmenHawker();
        harness.setGraveyard(player1, List.of(own));
        harness.setGraveyard(player2, List.of(opposing));

        harness.activateAbility(player1, battlefieldIndex(elspeth), 2, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(own.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(opposing.getId()));
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opposing);
    }

    @Test
    @DisplayName("-2 on a crewed Vehicle stops making it an Angel once it is no longer a creature (CR 205.3d)")
    void minusTwoAngelTypeEndsWhileVehicleIsNotACreature() {
        Permanent racer = enhanceCrewedRacer();

        assertThat(gqs.isCreature(gd, racer)).isFalse();
        assertThat(racer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, racer, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, racer, CardSubtype.VEHICLE)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, racer, CardSubtype.ANGEL)).isFalse();
    }

    @Test
    @DisplayName("-2 on a crewed Vehicle makes it an Angel again when it is crewed on a later turn")
    void minusTwoAngelTypeReturnsWhenVehicleIsCrewedAgain() {
        Permanent racer = enhanceCrewedRacer();
        addCreatureReady(player1, new EtchedFamiliar());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.activateAbility(player1, battlefieldIndex(racer), 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, racer)).isTrue();
        assertThat(gqs.effectiveCreatureSubtypes(gd, racer)).contains(CardSubtype.ANGEL);
        assertThat(gqs.hasKeyword(gd, racer, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("-6 treats X as 0 for a card with {X} in its mana cost")
    void minusSixReturnsCardWithXInManaCost() {
        Permanent elspeth = addReadyElspeth(6);
        harness.setGraveyard(player1, List.of(new AstralCornucopia()));

        harness.activateAbility(player1, battlefieldIndex(elspeth), 2, null, null);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Astral Cornucopia");
        harness.assertNotInGraveyard(player1, "Astral Cornucopia");
    }

    @Test
    @DisplayName("-6 returns a battle with its defense counters and its enters ability triggers")
    void minusSixReturnsBattle() {
        Permanent elspeth = addReadyElspeth(6);
        Card battle = new InvasionOfBelenon();
        harness.setGraveyard(player1, List.of(battle));

        harness.activateAbility(player1, battlefieldIndex(elspeth), 2, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(permanent -> {
                    assertThat(permanent.getCard().getId()).isEqualTo(battle.getId());
                    assertThat(permanent.getCounterCount(CounterType.DEFENSE)).isEqualTo(5);
                });
        harness.assertOnBattlefield(player1, "Knight");
    }

    /** Crews a Flywheel Racer, uses Elspeth's -2 on it and lets the crew animation end with the turn. */
    private Permanent enhanceCrewedRacer() {
        Permanent elspeth = addReadyElspeth(4);
        Permanent racer = addCreatureReady(player1, new FlywheelRacer());
        addCreatureReady(player1, new EtchedFamiliar());
        harness.activateAbility(player1, battlefieldIndex(racer), 1, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, battlefieldIndex(elspeth), 1, null, racer.getId());
        harness.passBothPriorities();
        assertThat(gqs.effectiveCreatureSubtypes(gd, racer)).contains(CardSubtype.ANGEL);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        return racer;
    }

    private Permanent addReadyElspeth(int loyalty) {
        Permanent elspeth = harness.addToBattlefieldAndReturn(player1, new ArchangelElspeth());
        elspeth.setCounterCount(CounterType.LOYALTY, loyalty);
        elspeth.setSummoningSick(false);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return elspeth;
    }
}
