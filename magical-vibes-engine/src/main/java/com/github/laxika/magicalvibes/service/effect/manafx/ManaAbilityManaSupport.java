package com.github.laxika.magicalvibes.service.effect.manafx;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaProduction;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardChosenColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardHasteGrantingManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaOfColorsEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ManaCopyRiderEffect;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AnyColorManaChoiceSupport;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.effect.ManaSourceColorSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Describes the source of mana an ability produces ({@link #provenanceOf}) and adds the mana of a mana ability's
 * {@link AwardManaEffect} as that ability's own: the mana a snow source makes is snow mana, and the pool notes what
 * kind of source made it (a creature, a Cave, a Desert, a basic land, a legendary source, an artifact or a Treasure,
 * a source that could make more than one colour) for the spells and abilities that ask how their mana was produced.
 * Every producer adds its mana with that provenance as it adds it.
 * Shared by the mana ability resolving at once in {@code ActivatedAbilityExecutionService} and by the
 * {@code AwardManaEffectHandler} of a mana ability resolving through steps ({@code StackEntry.isManaAbility()}), so
 * both add the same mana.
 */
@Component
@RequiredArgsConstructor
public class ManaAbilityManaSupport {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ManaSourceColorSupport manaSourceColorSupport;
    private final GameLogService gameLogService;

    /**
     * What a mana ability's source is as the ability resolves, read once for every mana it adds.
     *
     * @param creature  the source is a creature
     * @param snow      the source is snow
     * @param cave      the source is a Cave
     * @param desert    the source is a Desert
     * @param basicLand the source is a basic land
     */
    private record Source(boolean creature, boolean snow, boolean cave, boolean desert, boolean basicLand) {
    }

    /** What {@code permanent}, a mana ability's source, is now. */
    private Source sourceOf(GameData gameData, Permanent permanent) {
        return new Source(
                gameQueryService.isCreature(gameData, permanent),
                gameQueryService.hasEffectiveSupertype(gameData, permanent, CardSupertype.SNOW),
                predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, new PermanentHasSubtypePredicate(CardSubtype.CAVE)),
                predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, new PermanentHasSubtypePredicate(CardSubtype.DESERT)),
                permanent.getCard().hasType(CardType.LAND)
                        && gameQueryService.hasEffectiveSupertype(gameData, permanent, CardSupertype.BASIC));
    }

    /**
     * What mana produced by an ability of {@code source}, or by a spell with it as its source, records about its
     * source (CR 106.3: the source of mana an ability produces is the ability's source), as {@code source} is now:
     * snow, a Cave, a Desert, a basic land, a creature, legendary, an artifact or a Treasure, able to produce two or
     * more colors. {@link ManaProvenance#NONE} when there is no source.
     */
    public ManaProvenance provenanceOf(GameData gameData, Permanent source) {
        if (source == null) {
            return ManaProvenance.NONE;
        }
        Source facts = sourceOf(gameData, source);
        boolean artifact = gameQueryService.isArtifact(gameData, source);
        boolean treasure = GameQueryService.permanentHasSubtype(source, CardSubtype.TREASURE);
        return ManaProvenance.NONE
                .withIf(facts.snow(), ManaSourceTrait.SNOW)
                .withIf(facts.cave(), ManaSourceTrait.CAVE)
                .withIf(facts.desert(), ManaSourceTrait.DESERT)
                .withIf(facts.basicLand(), ManaSourceTrait.BASIC_LAND)
                .withIf(facts.creature(), ManaSourceTrait.CREATURE)
                .withIf(gameQueryService.hasEffectiveSupertype(gameData, source, CardSupertype.LEGENDARY),
                        ManaSourceTrait.LEGENDARY)
                .withIf(artifact && !treasure, ManaSourceTrait.ARTIFACT)
                .withIf(artifact && treasure, ManaSourceTrait.TREASURE)
                .withIf(manaSourceColorSupport.canProduceMultipleColors(gameData, source),
                        ManaSourceTrait.MULTICOLORED);
    }

    /**
     * {@link #provenanceOf(GameData, Permanent)} for the permanent {@code permanentId} on the battlefield, or
     * {@code null} when it isn't there.
     */
    public ManaProvenance provenanceOf(GameData gameData, UUID permanentId) {
        Permanent source = permanentId == null ? null : gameQueryService.findPermanentById(gameData, permanentId);
        return source == null ? null : provenanceOf(gameData, source);
    }

    /**
     * Adds {@code amount} mana of {@code award}'s colour (as an effect changing mana types makes it) to
     * {@code playerId}'s pool from {@code permanent}, with {@code provenance}, what {@link #provenanceOf} says of
     * {@code permanent}; nothing when {@code amount} isn't positive. A counted amount is logged with the number it
     * came to.
     */
    public void addAwardedMana(GameData gameData, UUID playerId, Permanent permanent, ManaProvenance provenance,
                               AwardManaEffect award, int amount) {
        if (amount <= 0) {
            return;
        }
        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaColor effectiveColor = ManaProductionSupport.effectiveColor(gameData, playerId, permanent, award.color());
        if (award.tracksProducingSourceForSpellCastTriggers() || gameQueryService.isArtifact(gameData, permanent)) {
            provenance = provenance.withSpellCastTriggerSource(permanent.getId());
        }
        pool.add(effectiveColor, amount, provenance);
        if (!(award.amount() instanceof Fixed)) {
            gameLogService.append(gameData, GameLog.builder()
                    .text(gameData.playerIdToName.get(playerId) + " adds " + amount + " " + award.color().getCode()
                            + " from ")
                    .card(permanent.getCard()).text(".").build());
        }
    }

    /**
     * The spending restriction every mana-producing effect of the ability puts on its mana, or
     * {@code null} when its mana is unrestricted or its effects disagree.
     */
    public static ManaRestriction sharedRestriction(List<CardEffect> effects, ScopedChoices choices) {
        ManaRestriction shared = null;
        for (CardEffect effect : effects) {
            if (!(effect instanceof ManaProducingEffect)) {
                continue;
            }
            ManaRestriction restriction = switch (effect) {
                case AwardRestrictedManaEffect restricted -> restricted.restriction();
                case AwardRestrictedManaOfColorsEffect restricted -> restricted.restriction();
                case AwardAnyColorManaEffect anyColor -> AnyColorManaChoiceSupport.restriction(anyColor, choices);
                case AwardChosenColorManaEffect chosen -> chosen.restriction();
                default -> null;
            };
            if (restriction == null || shared != null && !shared.equals(restriction)) {
                return null;
            }
            shared = restriction;
        }
        return shared;
    }

    /** Every rider the ability puts on its mana, which a replacement of that mana keeps on all of it (CR 106.6a). */
    public static Set<ManaRider> riders(List<CardEffect> effects) {
        Set<ManaRider> riders = new HashSet<>();
        for (CardEffect effect : effects) {
            switch (effect) {
                case ManaCopyRiderEffect copyRider -> riders.add(new ManaRider.Copy(copyRider.rider()));
                case AwardHasteGrantingManaEffect rider -> riders.add(rider.manaRider());
                case AwardAnyColorManaEffect anyColor -> riders.addAll(AnyColorManaChoiceSupport.riders(anyColor));
                default -> { }
            }
        }
        return riders;
    }

    /**
     * Sunken Palace, Pyromancer's Goggles: every unit of mana the ability produces carries its "when this mana is
     * spent ... copy that spell" riders as it is added, including mana a replacement effect added or changed
     * (CR 106.6a); mana already in the pool keeps what it had.
     */
    public static ManaProduction copyRiders(List<CardEffect> effects) {
        Set<ManaRider> riders = new HashSet<>();
        for (CardEffect effect : effects) {
            if (effect instanceof ManaCopyRiderEffect copyRider) {
                riders.add(new ManaRider.Copy(copyRider.rider()));
            }
        }
        return ManaProduction.withRiders(riders);
    }
}
