package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.LinkedCopyScope;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentCopierService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Makes each copier a copy of what the subject names, with the copy's exceptions as part of its copiable values
 * (CR 707.9b), keeping the ability that did it when the text says so. A lasting copy is a layer-1 floating effect
 * (CR 613.2a) its duration clock ends, the newest copy left applying again (CR 613.7).
 */
@Component
@RequiredArgsConstructor
public class BecomeCopyOfSubjectEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;
    private final PermanentCopierService permanentCopierService;
    private final GameLogService gameLogService;
    private final DurationClock durationClock;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BecomeCopyOfSubjectEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var become = (BecomeCopyOfSubjectEffect) effect;
        // "For as long as that creature remains tapped" follows the creature named now (CR 611.2b).
        Duration duration = subjectResolutionService.lockDuration(gameData, entry, become, become.duration());
        if (duration == null) {
            return;
        }
        List<Permanent> copiers = subjectResolutionService.permanents(gameData, entry, become, become.copier()).stream()
                .filter(copier -> durationHolds(gameData, entry, become, duration, copier))
                .toList();
        if (copiers.isEmpty()) {
            return;
        }
        Card copied = copied(gameData, entry, become);
        if (copied == null) {
            return;
        }
        String copiedName = copied.getName() == null || copied.getName().isEmpty()
                ? "a nameless permanent" : copied.getName();
        for (Permanent copier : copiers) {
            becomeCopy(gameData, entry, become, duration, copier, copied, copiedName);
        }
    }

    private void becomeCopy(GameData gameData, StackEntry entry, BecomeCopyOfSubjectEffect become, Duration duration,
                            Permanent copier, Card copied, String copiedName) {
        boolean lasting = !duration.equals(Duration.PERMANENT);
        // A copy effect with no duration over one that ends is recorded too, so the older one ending leaves this newer
        // one in place (CR 613.7).
        boolean recorded = lasting || !PermanentCopierService.resolvedCopies(gameData, copier.getId()).isEmpty();
        Card preCopyCard = recorded ? PermanentCopierService.preCopyCard(gameData, copier) : null;
        // "Except it has this ability" keeps this one ability as it was put on the stack, even if the permanent has lost it
        // since (CR 113.7a): read from the resolving ability's card (printed, or copied from another such permanent),
        // one instance however many equal ones it had. A copied permanent that already has it gives the copy a second
        // instance, each functioning independently (CR 707.9a, 113.2c).
        Card keptOn = hasAbility(entry.getCard(), become) ? entry.getCard() : copier.getCard();
        // The kept ability counts as printed on the permanent (CR 607.1a): its "target card exiled with this" stays
        // linked to the exiles of the ability it was linked to, not to those of the copy's own abilities.
        LinkedCopyScope keptFrom = new LinkedCopyScope(keptOn.getCopyScopeId());
        List<ActivatedAbility> keptActivated = !become.keepsThisAbility() ? List.of()
                : keptOn.getActivatedAbilities(Zone.BATTLEFIELD).stream()
                .filter(ability -> contains(ability, become))
                .limit(1)
                .map(ability -> ability.withEffects(ability.getEffects().stream()
                        .map(part -> keptFrom(part, keptFrom)).toList()))
                .toList();
        List<TriggeredAbility> keptTriggered = !become.keepsThisAbility() ? List.of()
                : keptOn.getTriggeredAbilities().stream()
                .filter(ability -> contains(ability, become))
                .limit(1)
                .toList();
        GameText originalName = GameText.of(FaceDownVisibility.ref(gameData, copier));
        CopyExceptions exceptions = become.exceptions();
        permanentCopierService.applyCloneCopy(copier, copied, exceptions.fixedPower(), exceptions.fixedToughness(),
                exceptions.addedCardTypes(), keptActivated, !exceptions.keepsColor());
        permanentCopierService.applyCardTypesOverride(copier, exceptions.cardTypes());
        for (Card copy : PermanentCopierService.halves(copier)) {
            for (TriggeredAbility kept : keptTriggered) {
                copy.addTriggeredAbility(kept);
                kept.effects().forEach(registration -> keepTargetGroup(keptOn, copy, registration.effect()));
            }
            applyExceptions(copy, exceptions);
        }
        // The copy's activated abilities are new instances: "activate only once each turn" counts again (Lazav, the
        // Multifarious's ruling).
        gameData.turnRecords.activatedAbilityUses.remove(copier.getId());
        if (!lasting) {
            // The copied abilities are new abilities, so "choose one that hasn't been chosen" starts over.
            copier.getChosenModeLabels().clear();
        }
        if (lasting) {
            // The copy has a new set of abilities, so a once-each-turn ability it now has has not triggered yet.
            gameData.turnRecords.keyedTriggersFired.remove(copier.getId());
        }
        if (recorded) {
            PermanentCopierService.beginCopy(gameData, entry.getCard().getName(), entry.getSourcePermanentId(),
                    entry.getControllerId(), copier, preCopyCard, duration);
        }
        gameLogService.append(gameData, GameLog.builder().text(originalName)
                .text(" becomes a copy of " + copiedName + durationText(duration) + ".").build());
    }

    /**
     * The exceptions beside the copied values, part of the copy's copiable values (CR 707.9a, 707.9b): a set name, card
     * types and creature types replace the copied ones (CR 205.1a); supertypes, keywords, subtypes, colors and
     * abilities are added, and removed supertypes taken away ("except it isn't legendary"). A kept color is the
     * copier's own, not copied (CR 707.9c).
     */
    private static void applyExceptions(Card copy, CopyExceptions exceptions) {
        if (exceptions.name() != null) {
            copy.setName(exceptions.name());
        }
        if (!exceptions.cardTypes().isEmpty()) {
            copy.setSubtypes(exceptions.creatureTypes());
            if (!exceptions.creatureTypes().isEmpty()) {
                PermanentCopierService.removeCreatureTypeDefiningAbilities(copy);
            }
        }
        if (!exceptions.addedSupertypes().isEmpty()) {
            Set<CardSupertype> supertypes = EnumSet.noneOf(CardSupertype.class);
            supertypes.addAll(copy.getSupertypes());
            supertypes.addAll(exceptions.addedSupertypes());
            copy.setSupertypes(supertypes);
        }
        if (!exceptions.removedSupertypes().isEmpty()) {
            Set<CardSupertype> supertypes = EnumSet.noneOf(CardSupertype.class);
            supertypes.addAll(copy.getSupertypes());
            supertypes.removeAll(exceptions.removedSupertypes());
            copy.setSupertypes(supertypes);
        }
        if (!exceptions.addedKeywords().isEmpty()) {
            Set<Keyword> keywords = EnumSet.noneOf(Keyword.class);
            keywords.addAll(copy.getKeywords());
            keywords.addAll(exceptions.addedKeywords());
            copy.setKeywords(keywords);
        }
        if (!exceptions.addedSubtypes().isEmpty()) {
            // A creature type only on a creature or kindred copy (CR 205.3d).
            boolean creatureTypesAllowed = copy.hasType(CardType.CREATURE) || copy.hasType(CardType.KINDRED);
            List<CardSubtype> subtypes = new ArrayList<>(copy.getSubtypes());
            for (CardSubtype subtype : exceptions.addedSubtypes()) {
                if ((creatureTypesAllowed || !subtype.isCreatureType())
                        && !subtypes.contains(subtype)) {
                    subtypes.add(subtype);
                }
            }
            copy.setSubtypes(subtypes);
        }
        if (!exceptions.addedColors().isEmpty()) {
            Set<CardColor> colors = EnumSet.noneOf(CardColor.class);
            colors.addAll(copy.getColors());
            if (copy.getColor() != null) {
                colors.add(copy.getColor());
            }
            colors.addAll(exceptions.addedColors());
            copy.setColors(List.copyOf(colors));
            copy.setColor(colors.size() == 1 ? colors.iterator().next() : null);
        }
        for (Ability ability : exceptions.addedAbilities()) {
            if (ability instanceof ActivatedAbility activated) {
                copy.addActivatedAbility(activated);
            } else {
                copy.addAbility(ability);
            }
        }
    }

    /**
     * Binds {@code effect} on the copy to the target group it had on the card it was kept from: a kept triggered
     * ability's target ("another target permanent") is declared by the card's target groups, which the copy replaced.
     */
    private static void keepTargetGroup(Card from, Card copy, CardEffect effect) {
        int index = from.getEffectTargetIndex(effect);
        // An equal effect the copied values already bound (a second instance) keeps that equal group.
        if (index < 0 || copy.hasEffectTargetIndex(effect)) {
            return;
        }
        TargetGroup group = from.getTargetGroups().get(index);
        copy.target(group.getFilter(), group.getMinTargets(), group.getMaxTargets()).bindEffect(effect);
    }

    /**
     * Whether the copy's duration has not already ended as the effect would begin (CR 611.2b): "for as long as this
     * Equipment remains attached to it" needs the source on the battlefield attached to the copier, "for as long as
     * that creature remains tapped" that creature on the battlefield and tapped.
     */
    private boolean durationHolds(GameData gameData, StackEntry entry, BecomeCopyOfSubjectEffect become,
                                  Duration duration, Permanent copier) {
        if (duration.anchor() != null) {
            return durationClock.beginsAnchored(gameData, entry, become, duration, copier.getId());
        }
        if (duration.asLongAs() != null && duration.asLongAs().needsSourceTapped()) {
            return durationClock.begins(gameData, entry, duration);
        }
        if (duration.asLongAs() == null || !duration.asLongAs().needsAttachment()) {
            return true;
        }
        Permanent source = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        return source != null && source.isAttached() && copier.getId().equals(source.getAttachedTo());
    }

    private static String durationText(Duration duration) {
        if (duration.equals(Duration.UNTIL_END_OF_TURN)) {
            return " until end of turn";
        }
        if (duration.equals(Duration.UNTIL_YOUR_NEXT_TURN)) {
            return " until its controller's next turn";
        }
        if (duration.unanchored().equals(Duration.WHILE_SOURCE_REMAINS_TAPPED)) {
            return " for as long as it remains tapped";
        }
        return "";
    }

    private Card copied(GameData gameData, StackEntry entry, BecomeCopyOfSubjectEffect become) {
        if (become.card() != null) {
            // The copy needs only information about the card: one a trigger's event put into a zone and that has
            // left it since is copied as it last existed there (CR 608.2h).
            List<LocatedCard> cards = subjectResolutionService.cardsToDuplicate(gameData, entry, become, become.card());
            // "That spell" (CR 707.1) is not copied when it can't be.
            return cards.isEmpty() || cards.getFirst().zone() == Zone.STACK && cards.getFirst().card()
                    .isCantBeCopied() ? null : cards.getFirst().card();
        }
        if (become.orTargetCard() != null) {
            LocatedCard target = subjectResolutionService.targetedGraveyardCard(gameData, entry, entry.getTargetId(),
                    become.orTargetCard().inner(), become.orTargetCard().scope());
            if (target != null) {
                return target.card();
            }
        }
        for (UUID id : subjectResolutionService.permanentIds(gameData, entry, become, become.permanent())) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            // Its copiable values (CR 707.2): a face-down one's are those its face-down status lists (CR 708.2a);
            // "that creature" after it left: as it last existed on the battlefield (CR 608.2h).
            Card card = permanent != null
                    ? permanentCopierService.copiableCard(permanent)
                    : permanentCopierService.lastKnownCopiableCard(gameData, entry, id);
            if (card != null) {
                return card;
            }
        }
        return null;
    }

    /** {@code effect} of a kept activated ability, its copy effects linked as {@link BecomeCopyOfSubjectEffect#keptFrom}. */
    private static CardEffect keptFrom(CardEffect effect, LinkedCopyScope scope) {
        return switch (effect) {
            case BecomeCopyOfSubjectEffect become -> become.keptFrom(scope);
            case SequenceEffect sequence -> sequence.withSteps(sequence.steps().stream()
                    .map(step -> keptFrom(step, scope)).toList());
            case ConditionalEffect conditional -> new ConditionalEffect(conditional.condition(),
                    keptFrom(conditional.wrapped(), scope));
            case null, default -> effect;
        };
    }

    private static boolean hasAbility(Card card, BecomeCopyOfSubjectEffect become) {
        return card != null && (card.getActivatedAbilities(Zone.BATTLEFIELD).stream()
                .anyMatch(ability -> contains(ability, become))
                || card.getTriggeredAbilities().stream().anyMatch(ability -> contains(ability, become)));
    }

    private static boolean contains(ActivatedAbility ability, BecomeCopyOfSubjectEffect become) {
        return ability.getEffects().stream().anyMatch(part -> contains(part, become));
    }

    private static boolean contains(TriggeredAbility ability, BecomeCopyOfSubjectEffect become) {
        return ability.effects().stream().map(EffectRegistration::effect).anyMatch(part -> contains(part, become));
    }

    private static boolean contains(CardEffect effect, BecomeCopyOfSubjectEffect become) {
        return switch (effect) {
            case BecomeCopyOfSubjectEffect same -> same.equals(become);
            case SequenceEffect sequence -> sequence.steps().stream().anyMatch(step -> contains(step, become));
            case ConditionalEffect conditional -> contains(conditional.wrapped(), become);
            case ConditionalReplacementEffect conditional -> contains(conditional.baseEffect(), become)
                    || contains(conditional.upgradedEffect(), become);
            case MayEffect may -> contains(may.wrapped(), become);
            case UnlessPaysEffect pays -> contains(pays.ifPaid(), become) || contains(pays.ifNotPaid(), become);
            case QueueReflexiveAbilityEffect reflexive -> contains(reflexive.effect(), become);
            case null, default -> false;
        };
    }
}
