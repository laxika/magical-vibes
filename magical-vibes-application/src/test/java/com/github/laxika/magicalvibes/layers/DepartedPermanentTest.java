package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.Levitation;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.service.turn.PhasingService;
import com.github.laxika.magicalvibes.model.effect.WrappedStackStaticEffect;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A permanent that isn't on the battlefield: one that left is as it last existed there (CR 608.2h), one that enters or
 * is only thought of is judged as it would exist there (CR 614.12).
 */
@CardUsed({GloriousAnthem.class, GrizzlyBears.class, Levitation.class, MarchOfTheMachines.class, MindStone.class, Pacifism.class, ProdigalSorcerer.class})
class DepartedPermanentTest extends BaseCardTest {

    private Permanent add(Card card) {
        card.setOwnerId(player1.getId());
        Permanent permanent = new Permanent(card);
        permanent.setTimestamp(gd.nextTimestamp());
        gd.playerBattlefields.get(player1.getId()).add(permanent);
        return permanent;
    }

    private void leave(Permanent... permanents) {
        harness.depart(DepartureBatch.moving(List.of(permanents), Destination.graveyard()));
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(permanents);
    }

    @Test
    @DisplayName("A creature that left keeps the power and the ability it had when what gave them leaves later")
    void keepsWhatLaterDepartedSourcesGaveIt() {
        Permanent bears = add(new GrizzlyBears());
        Permanent anthem = add(new GloriousAnthem());
        Permanent levitation = add(new Levitation());

        leave(bears);
        leave(anthem);
        leave(levitation);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("What enters after a creature left does nothing to it")
    void laterSourcesDoNothingToIt() {
        Permanent bears = add(new GrizzlyBears());

        leave(bears);
        add(new GloriousAnthem());
        add(new Levitation());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Creatures that leave together with what boosts them all left with the boost")
    void whatLeavesTogetherIsRecordedAsItWasBefore() {
        Permanent anthem = add(new GloriousAnthem());
        Permanent bears = add(new GrizzlyBears());
        Permanent others = add(new GrizzlyBears());

        leave(anthem, bears, others);

        assertThat(List.of(gqs.getEffectivePower(gd, bears), gqs.getEffectivePower(gd, others))).containsExactly(3, 3);
    }

    @Test
    @DisplayName("A creature card not in play counts as it would be there, and the game's own board stays")
    void aCardNotInPlayIsJudgedAsItWouldBeThere() {
        add(new GloriousAnthem());
        gqs.getEffectivePower(gd, add(new GrizzlyBears()));
        Object board = gd.layeredBoardCache;
        Card card = new GrizzlyBears();
        card.setOwnerId(player1.getId());

        assertThat(gqs.getEffectivePower(gd, new Permanent(card))).isEqualTo(3);
        assertThat(gd.layeredBoardCache).isSameAs(board);
    }

    @Test
    @DisplayName("An entering creature that boosts its controller's creatures boosts itself and nobody else yet")
    void anEnteringCreatureBoostsItselfAlone() {
        Permanent bears = add(new GrizzlyBears());
        Card card = new GrizzlyBears();
        card.addStaticEffect(new StaticBoostEffect(1, 1, Subjects.creaturesYouControl()));
        Permanent entering = new Permanent(card);

        List<Integer> powers = gqs.withEnteringPermanent(gd, player1.getId(), entering,
                () -> List.of(gqs.getEffectivePower(gd, entering), gqs.getEffectivePower(gd, bears)));

        assertThat(powers).containsExactly(3, 2);
    }

    @Test
    @DisplayName("The source an ability on the stack remembers keeps what it had as it left")
    void theSourceOfAnAbilityKeepsWhatItHad() {
        Permanent sorcerer = add(new ProdigalSorcerer());
        sorcerer.setSummoningSick(false);
        Permanent anthem = add(new GloriousAnthem());
        Permanent levitation = add(new Levitation());
        harness.activateAbility(player1, 0, null, player2.getId());
        StackEntry ability = gd.stack.getLast();
        ability.setSourcePermanentSnapshot(new Permanent(sorcerer));

        leave(sorcerer);
        leave(anthem);
        leave(levitation);

        assertThat(gqs.getEffectivePower(gd, ability.getSourcePermanentSnapshot())).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, ability.getSourcePermanentSnapshot(), Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("An Aura put into the graveyard because it enchants nothing keeps what it had as it left")
    void anAuraSweptAwayKeepsWhatItHad() {
        Card card = new Pacifism();
        Permanent aura = add(card);
        Card granting = new GloriousAnthem();
        granting.addStaticEffect(new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.permanentsYouControl()));
        Permanent source = add(granting);
        assertThat(gqs.hasKeyword(gd, aura, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.runStateBasedActions();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(source);
        leave(source);

        assertThat(gqs.hasKeyword(gd, aura, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("An entering creature has what an emblem gives the creatures of the player it enters under")
    void anEmblemAppliesToAnEnteringCreature() {
        gd.emblems.add(new Emblem(player1.getId(),
                List.of(new StaticBoostEffect(1, 1, Subjects.creaturesYouControl())), new GloriousAnthem()));
        Permanent entering = new Permanent(new GrizzlyBears());

        assertThat(gqs.withEnteringPermanent(gd, player1.getId(), entering,
                () -> gqs.getEffectivePower(gd, entering))).isEqualTo(3);
        assertThat(gqs.withEnteringPermanent(gd, player2.getId(), entering,
                () -> gqs.getEffectivePower(gd, entering))).isEqualTo(2);
    }

    @Test
    @DisplayName("An artifact that left is no creature because of what animates artifacts afterwards")
    void whatAnimatesArtifactsLaterLeavesItAlone() {
        Permanent stone = add(new MindStone());
        Permanent snapshot = new Permanent(stone);
        leave(stone);
        snapshot.setLastKnownBonus(stone.getLastKnownBonus());
        add(new MarchOfTheMachines());

        assertThat(gqs.isCreature(gd, snapshot)).isFalse();
        assertThat(gqs.isCreature(gd, new Permanent(new MindStone()))).isTrue();
    }

    private static Card granting(Card card) {
        card.addStaticEffect(new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.permanentsYouControl()));
        return card;
    }

    @Test
    @DisplayName("Auras put into the graveyard together all keep what one of them gave the others")
    void aurasSweptTogetherAreRecordedTogether() {
        Permanent source = add(granting(new Pacifism()));
        Permanent other = add(new Pacifism());

        harness.runStateBasedActions();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gqs.hasKeyword(gd, source, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, other, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("A phased-out creature isn't affected by what starts or ends meanwhile, and is again once it phases in")
    void aPhasedOutCreatureIsAsItWas() {
        Permanent bears = add(new GrizzlyBears());
        Permanent anthem = add(new GloriousAnthem());
        harness.inMutationScope(() -> phasing().phaseOut(gd, List.of(bears)));
        assertThat(gqs.findPermanentById(gd, bears.getId())).isNull();

        add(new Levitation());
        leave(anthem);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();

        harness.inMutationScope(() -> phasing().applyPhasing(gd, player1.getId()));
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("A creature that phased out, came back and then left is as it was the last time")
    void keepsTheNewestRecord() {
        Permanent bears = add(new GrizzlyBears());
        Permanent anthem = add(new GloriousAnthem());
        harness.inMutationScope(() -> phasing().phaseOut(gd, List.of(bears)));
        leave(anthem);
        harness.inMutationScope(() -> phasing().applyPhasing(gd, player1.getId()));
        assertThat(new Permanent(bears).getLastKnownBonus()).isNull();

        leave(bears);
        add(new GloriousAnthem());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("The source an ability on the stack remembers is as it was when the source phased out")
    void theSourceOfAnAbilityPhasesOut() {
        Permanent sorcerer = add(new ProdigalSorcerer());
        sorcerer.setSummoningSick(false);
        Permanent anthem = add(new GloriousAnthem());
        harness.activateAbility(player1, 0, null, player2.getId());
        StackEntry ability = gd.stack.getLast();
        ability.setSourcePermanentSnapshot(new Permanent(sorcerer));

        harness.inMutationScope(() -> phasing().phaseOut(gd, List.of(sorcerer)));
        leave(anthem);

        assertThat(gqs.getEffectivePower(gd, ability.getSourcePermanentSnapshot())).isEqualTo(2);
    }

    private PhasingService phasing() {
        return GameTestEngineContext.get().getBean(PhasingService.class);
    }

    private StackEntry spellWithAPowerOfItsOwn(int power) {
        Card spell = new GrizzlyBears();
        spell.setPower(power);
        spell.addStaticEffect(new WrappedStackStaticEffect(new DynamicStaticBoostEffect(new SourcePower(false, true),
                new Fixed(0), Subjects.allCreatures(), null, false)));
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1.getId(), "a spell", List.of());
        gd.stack.add(entry);
        return entry;
    }

    @Test
    @DisplayName("Spells whose abilities read their own power are judged once each, on and off the battlefield")
    void spellsReadingTheirOwnPowerDontAskForever() {
        Permanent bears = add(new GrizzlyBears());
        StackEntry two = spellWithAPowerOfItsOwn(2);
        spellWithAPowerOfItsOwn(4);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(8);
        assertThat(gqs.getEffectivePower(gd, Permanent.forSpellOnStack(two))).isGreaterThanOrEqualTo(2);
        Permanent entering = new Permanent(new GrizzlyBears());
        assertThat(gqs.withEnteringPermanent(gd, player1.getId(), entering,
                () -> gqs.getEffectivePower(gd, entering))).isEqualTo(8);
    }
}
