// Routes and their lifecycle. Each screen gets an AbortSignal that aborts when it is left, so its listeners,
// timers, requests and renderers stop, and a late reply cannot change the next screen.
import type { ApiClient } from '../shared/api';
import { h } from '../shared/dom';
import { t } from '../shared/i18n';
import type { RouteName, Screen } from '../shared/screen';

// Each feature is its own chunk: the boot path loads only the router and the first screen.
const ROUTES: Record<RouteName, () => Promise<{ default: Screen }>> = {
  title: () => import('../features/title/title-screen'),
  settings: () => import('../features/settings/settings-screen'),
  'sign-in': () => import('../features/account/sign-in-screen'),
  guild: () => import('../features/guild/guild-screen'),
  local: () => import('../features/local/local-screen'),
  campaign: () => import('../features/local/campaign-screen'),
  sanctuary: () => import('../features/online/sanctuary-screen'),
  credits: () => import('../features/title/credits-screen'),
};

/** Routes a signed-out visitor may open. */
const PUBLIC = new Set<RouteName>(['title', 'settings', 'sign-in', 'credits']);

export function createRouter(root: HTMLElement, api: ApiClient, announce: (text: string) => void) {
  let current: AbortController | undefined;
  let entries = 0;

  async function go(route: RouteName, next?: RouteName): Promise<void> {
    // Playing needs an account (#503, D-71): a play route signed out goes to sign-in and comes back after.
    if (!PUBLIC.has(route) && !api.signedIn) return go('sign-in', route);
    current?.abort();
    const leave = new AbortController();
    current = leave;
    entries++;
    // Read by tools/e2e.mjs: one entry per navigation, so a duplicated callback shows as an extra entry.
    document.body.dataset['route'] = route;
    document.body.dataset['entries'] = String(entries);
    root.replaceChildren(h('p', { class: 'loading' }, t('web.loading')));
    try {
      const screen = (await ROUTES[route]()).default;
      if (leave.signal.aborted) return;
      root.replaceChildren();
      await screen({ root, signal: leave.signal, api, next, go: (r, n) => void go(r, n), announce });
    } catch (error) {
      if (leave.signal.aborted) return;
      console.error(error);
      root.replaceChildren(
        h(
          'section',
          { class: 'panel form', role: 'alert' },
          h('p', {}, t('ui.common.open_scene_failed', route)),
          h('button', { click: () => void go(route, next) }, t('web.retry')),
        ),
      );
    }
  }

  return { go };
}
