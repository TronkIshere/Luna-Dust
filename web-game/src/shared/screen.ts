// The contract between the app router and a feature screen. Features import this, never the router.
import type { ApiClient } from './api';

export type RouteName = 'title' | 'settings' | 'sign-in' | 'guild' | 'local' | 'campaign' | 'sanctuary' | 'credits';

export interface ScreenContext {
  readonly root: HTMLElement;
  /** Aborts when the screen is left: listeners, timers, requests and renderers tied to it stop. */
  readonly signal: AbortSignal;
  readonly api: ApiClient;
  /** The route to return to after a detour such as sign-in. */
  readonly next: RouteName | undefined;
  readonly go: (route: RouteName, next?: RouteName) => void;
  readonly announce: (text: string) => void;
}

export type Screen = (context: ScreenContext) => void | Promise<void>;
