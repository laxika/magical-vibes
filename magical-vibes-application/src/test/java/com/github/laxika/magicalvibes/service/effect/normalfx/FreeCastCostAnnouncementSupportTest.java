package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.a.ArcticMerfolk;
import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.d.DemandAnswers;
import com.github.laxika.magicalvibes.cards.d.DwarvenLandslide;
import com.github.laxika.magicalvibes.cards.d.DesperatePlea;
import com.github.laxika.magicalvibes.cards.f.FallingTimber;
import com.github.laxika.magicalvibes.cards.f.FinalShowdown;
import com.github.laxika.magicalvibes.cards.i.InscriptionOfRuin;
import com.github.laxika.magicalvibes.cards.p.PyrrhicStrike;
import com.github.laxika.magicalvibes.cards.t.ThievingSkydiver;
import com.github.laxika.magicalvibes.cards.v.VillageRites;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class FreeCastCostAnnouncementSupportTest {

    @Nested
    @DisplayName("Whether kicking a spell changes its targets")
    class KickerChangesTargets {

        @Test
        @DisplayName("A kicker that raises a target group's count changes the targets")
        void kickedTargetCountChangesTargets() {
            FallingTimber fallingTimber = new FallingTimber();

            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargetGroups(fallingTimber)).isTrue();
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargets(fallingTimber)).isTrue();
        }

        @Test
        @DisplayName("A kicker that adds a target group used only when kicked changes the targets")
        void kickedOnlyTargetGroupChangesTargets() {
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargets(new DwarvenLandslide())).isTrue();
        }

        @Test
        @DisplayName("A kicker that changes only the damage dealt leaves the targets alone")
        void kickedDamageLeavesTargetsAlone() {
            BurstLightning burstLightning = new BurstLightning();

            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargetGroups(burstLightning)).isFalse();
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesEffectTargets(burstLightning)).isFalse();
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargets(burstLightning)).isFalse();
        }

        @Test
        @DisplayName("A kicker that adds a target to the spell's enters trigger changes no target of the cast")
        void enterTriggerTargetGroupLeavesCastTargetsAlone() {
            ThievingSkydiver thievingSkydiver = new ThievingSkydiver();

            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargetGroups(thievingSkydiver)).isFalse();
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargets(thievingSkydiver)).isFalse();
        }

        @Test
        @DisplayName("A permanent spell's kicker that adds a counter leaves its (absent) targets alone")
        void untargetedPermanentKickerLeavesTargetsAlone() {
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargets(new ArcticMerfolk())).isFalse();
        }
    }

    @Nested
    @DisplayName("Whether kicking a spell changes how many modes it chooses")
    class KickerChangesModeCount {

        @Test
        @DisplayName("A modal spell that chooses any number of modes when kicked changes its mode count")
        void anyNumberWhenKickedChangesModeCount() {
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesModeCount(new InscriptionOfRuin())).isTrue();
        }

        @Test
        @DisplayName("A modal spell whose mode count is fixed doesn't change it")
        void fixedModeCountIsUnchanged() {
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesModeCount(new DesperatePlea())).isFalse();
        }

        @Test
        @DisplayName("A spell that isn't modal doesn't change a mode count")
        void nonModalSpellIsUnchanged() {
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesModeCount(new BurstLightning())).isFalse();
        }
    }

    @Nested
    @DisplayName("Whether a paused cast pays a kicker's mana with its mana cost")
    class PaysKickerManaWithManaCost {

        @Test
        @DisplayName("A graveyard cast that pays its mana cost pays the kicker's mana with it")
        void paidGraveyardCastPaysWithManaCost() {
            assertThat(FreeCastCostAnnouncementSupport.paysKickerManaWithManaCost(graveyardCast(false))).isTrue();
        }

        @Test
        @DisplayName("A graveyard cast without paying its mana cost pays the kicker's mana as it is accepted")
        void freeGraveyardCastPaysAsAccepted() {
            assertThat(FreeCastCostAnnouncementSupport.paysKickerManaWithManaCost(graveyardCast(true))).isFalse();
        }

        @Test
        @DisplayName("A graveyard cast for generic mana rather than its mana cost pays the kicker's mana as it is accepted")
        void genericCostGraveyardCastPaysAsAccepted() {
            CastCardEffect castEffect = CastCardEffect.of(Subjects.targetCard(new CardIsSelfPredicate(),
                    GraveyardSearchScope.CONTROLLERS_GRAVEYARD)).byPayingRatherThanManaCost(2);
            PendingMayAbility ability = new PendingMayAbility(new BurstLightning(), UUID.randomUUID(),
                    List.of(castEffect), GameText.plain("Cast it?"));

            assertThat(FreeCastCostAnnouncementSupport.paysKickerManaWithManaCost(
                    new PayFreeCastCostIncreaseEffect.GraveyardCardCast(ability, castEffect, null, null))).isFalse();
        }

        @Test
        @DisplayName("A queued free cast pays the kicker's mana as it is accepted")
        void queuedCastPaysAsAccepted() {
            assertThat(FreeCastCostAnnouncementSupport.paysKickerManaWithManaCost(
                    new PayFreeCastCostIncreaseEffect.QueueCast())).isFalse();
        }

        private PayFreeCastCostIncreaseEffect.GraveyardCardCast graveyardCast(boolean withoutPayingManaCost) {
            CastCardEffect castEffect = withoutPayingManaCost
                    ? CastCardEffect.of(Subjects.targetCard(new CardIsSelfPredicate(),
                    GraveyardSearchScope.CONTROLLERS_GRAVEYARD)).withoutPayingItsManaCost()
                    : CastCardEffect.of(Subjects.targetCard(new CardIsSelfPredicate(),
                    GraveyardSearchScope.CONTROLLERS_GRAVEYARD));
            PendingMayAbility ability = new PendingMayAbility(new BurstLightning(), UUID.randomUUID(),
                    List.of(castEffect), GameText.plain("Cast it?"));
            return new PayFreeCastCostIncreaseEffect.GraveyardCardCast(ability, castEffect, null, null);
        }
    }

    @Nested
    @DisplayName("An optional additional cost whose payment chooses every mode")
    class OptionalAllModesCost {

        @Test
        @DisplayName("Pyrrhic Strike's optional blight is the cost that chooses both modes")
        void pyrrhicStrikeHasOne() {
            assertThat(FreeCastCostAnnouncementSupport.optionalAllModesCost(new PyrrhicStrike())).isNotNull();
        }

        @Test
        @DisplayName("A spree spell has none")
        void spreeSpellHasNone() {
            assertThat(FreeCastCostAnnouncementSupport.optionalAllModesCost(new FinalShowdown())).isNull();
        }

        @Test
        @DisplayName("It counts as paid only when its pay answer was announced")
        void paidOnlyWhenAnnounced() {
            PyrrhicStrike strike = new PyrrhicStrike();
            GameData gameData = new GameData(UUID.randomUUID(), "Game", UUID.randomUUID(), "Alice");

            assertThat(FreeCastCostAnnouncementSupport.optionalAllModesCostPaid(gameData, strike, strike.getId()))
                    .isFalse();
            gameData.freeCastAnnouncedCostWays.put(strike.getId(), FreeCastCostAnnouncementSupport.optionalCostLabel(
                    FreeCastCostAnnouncementSupport.optionalAllModesCost(strike)));
            assertThat(FreeCastCostAnnouncementSupport.optionalAllModesCostPaid(gameData, strike, strike.getId()))
                    .isTrue();
            gameData.freeCastAnnouncedCostWays.put(strike.getId(), FreeCastCostAnnouncementSupport.DECLINE_OPTIONAL_COST);
            assertThat(FreeCastCostAnnouncementSupport.optionalAllModesCostPaid(gameData, strike, strike.getId()))
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("A kicker's mana as a free cast announced it")
    class AnnouncedKickerMana {

        @Test
        @DisplayName("A kicker with {X} costs the X announced")
        void xIsTheAnnouncedValue() {
            GameData gameData = new GameData(UUID.randomUUID(), "Game", UUID.randomUUID(), "Alice");
            UUID cardId = UUID.randomUUID();
            gameData.freeCastKickerXValues.put(cardId, 3);

            assertThat(FreeCastCostAnnouncementSupport.announcedKickerMana(gameData, new KickerEffect("{X}{G}"),
                    cardId)).isEqualTo("{3}{G}");
        }

        @Test
        @DisplayName("A kicker without {X} costs its printed mana")
        void fixedKickerIsUnchanged() {
            GameData gameData = new GameData(UUID.randomUUID(), "Game", UUID.randomUUID(), "Alice");

            assertThat(FreeCastCostAnnouncementSupport.announcedKickerMana(gameData, new KickerEffect("{4}"),
                    UUID.randomUUID())).isEqualTo("{4}");
        }
    }

    @Nested
    @DisplayName("Whether a spell has an \"[A] or [B]\" cost whose ways take objects")
    class HasObjectCostWays {

        @Test
        @DisplayName("A discard-or-sacrifice cost takes objects")
        void discardOrSacrificeTakesObjects() {
            assertThat(FreeCastCostAnnouncementSupport.hasObjectCostWays(new DemandAnswers())).isTrue();
        }

        @Test
        @DisplayName("A lone sacrifice is not an \"[A] or [B]\" cost")
        void loneSacrificeIsNotACostWithWays() {
            assertThat(FreeCastCostAnnouncementSupport.hasObjectCostWays(new VillageRites())).isFalse();
        }

        @Test
        @DisplayName("A spell without additional costs has none")
        void noAdditionalCost() {
            assertThat(FreeCastCostAnnouncementSupport.hasObjectCostWays(new BurstLightning())).isFalse();
        }
    }

    @Nested
    @DisplayName("The cost a resolution cast announced it pays")
    class AnnouncedAlternativeCost {

        private final GameData gameData = new GameData(UUID.randomUUID(), "Game", UUID.randomUUID(), "Alice");
        private final UUID cardId = UUID.randomUUID();

        @Test
        @DisplayName("A cast that announced nothing pays its mana cost")
        void nothingAnnounced() {
            assertThat(FreeCastCostAnnouncementSupport.announcedAlternativeCostId(gameData, cardId)).isNull();
            assertThat(FreeCastCostAnnouncementSupport.announcesAlternativeCost(gameData, cardId)).isFalse();
        }

        @Test
        @DisplayName("A cast that named its mana cost announces no alternative cost")
        void manaCostNamed() {
            gameData.resolutionCastAlternativeCostIds.put(cardId, HandAlternativeCost.MANA_COST_ID);

            assertThat(FreeCastCostAnnouncementSupport.announcedAlternativeCostId(gameData, cardId))
                    .isEqualTo(HandAlternativeCost.MANA_COST_ID);
            assertThat(FreeCastCostAnnouncementSupport.announcesAlternativeCost(gameData, cardId)).isFalse();
        }

        @Test
        @DisplayName("A cast that named a permanent's cost announces it, until the announcement is forgotten")
        void permanentsCostNamedUntilForgotten() {
            String jodahsCost = HandAlternativeCost.permanentCostId(UUID.randomUUID());
            gameData.resolutionCastAlternativeCostIds.put(cardId, jodahsCost);

            assertThat(FreeCastCostAnnouncementSupport.announcedAlternativeCostId(gameData, cardId))
                    .isEqualTo(jodahsCost);
            assertThat(FreeCastCostAnnouncementSupport.announcesAlternativeCost(gameData, cardId)).isTrue();

            FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardId);
            assertThat(FreeCastCostAnnouncementSupport.announcedAlternativeCostId(gameData, cardId)).isNull();
        }
    }
}
