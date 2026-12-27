import { HttpContext, HttpContextToken } from '@angular/common/http';

/** Appels dont l'échec est prévu et géré par l'appelant : pas de message d'erreur à l'écran. */
export const SILENT_REQUEST = new HttpContextToken<boolean>(() => false);

export function silentRequest(): HttpContext {
  return new HttpContext().set(SILENT_REQUEST, true);
}
