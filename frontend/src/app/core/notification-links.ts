import { AppNotification } from './notification.service';

/** Dove porta il clic su una notifica. */
export function notificationLink(n: AppNotification): unknown[] {
  if (n.type === 'PROOF_SUBMITTED') return ['/my/reviews'];
  if (n.participationId) return ['/participations', n.participationId];
  if (n.missionId) return ['/missions', n.missionId];
  return ['/notifications'];
}
