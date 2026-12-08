import { Injectable, signal } from '@angular/core';
import { Card, Permanent } from './websocket.service';

/**
 * Media query for the game screen's phone layout: portrait phones (narrow
 * viewport) plus small coarse-pointer landscape screens. The CSS phone blocks
 * (game-phone.css, side-panel.component.css) mirror these breakpoints — keep
 * them in sync when changing.
 */
export const PHONE_LAYOUT_MEDIA =
  '(max-width: 700px), ((pointer: coarse) and (max-width: 1024px) and (max-height: 500px))';

/** What a card preview draws: a card, the permanent whose state decorates it, and whether it is a hidden face. */
export interface PreviewTarget {
  card: Card;
  permanent: Permanent | null;
  /** True when `card` is the card a face-down permanent hides, which only a player who may look at it is sent. */
  hiddenFace: boolean;
}

/**
 * What a preview of `card` (the card of `permanent`, if it is one) shows. A face-down permanent the viewer may look
 * at is shown as the card it hides, on its own: the permanent's power, toughness, counters and granted abilities
 * belong to its face-down 2/2 and would misstate the card. Anything else is shown as hovered.
 */
export function previewTarget(card: Card, permanent: Permanent | null): PreviewTarget {
  const hidden = permanent?.hiddenCard;
  return hidden
    ? { card: hidden, permanent: null, hiddenFace: true }
    : { card, permanent, hiddenFace: false };
}

/**
 * Holds the card shown by the phone long-press preview overlay. On phones the
 * side panel's hover preview is hidden (no hover on touch), so card-display
 * components push their card here while a finger holds them down and the game
 * screen renders it as a fullscreen overlay.
 */
@Injectable({ providedIn: 'root' })
export class CardPreviewService {
  readonly previewCard = signal<Card | null>(null);
  readonly previewPermanent = signal<Permanent | null>(null);
  readonly previewHiddenFace = signal(false);

  isPhoneLayout(): boolean {
    return typeof window !== 'undefined' && window.matchMedia(PHONE_LAYOUT_MEDIA).matches;
  }

  show(card: Card, permanent: Permanent | null = null): void {
    const target = previewTarget(card, permanent);
    this.previewCard.set(target.card);
    this.previewPermanent.set(target.permanent);
    this.previewHiddenFace.set(target.hiddenFace);
  }

  clear(): void {
    this.previewCard.set(null);
    this.previewPermanent.set(null);
    this.previewHiddenFace.set(false);
  }
}
