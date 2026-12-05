// First-visit onboarding (#450 R18), ported from onboarding_panel.gd: six pages, Skip, Back and Next/Begin. Shown on
// the Sanctuary until finished or skipped once, and never while tutorial hints are off (Settings › Gameplay).
import { h } from './dom';
import { t } from './i18n';
import { getSetting } from './settings';

const SEEN = 'luna.onboarding.seen';
const PAGES = 6;

export const shouldOnboard = (): boolean => getSetting('hints') && localStorage.getItem(SEEN) !== '1';

export function onboardingPanel(onDone: () => void): HTMLElement {
  let page = 0;
  const title = h('h2', { id: 'onboarding-title' });
  const body = h('p');
  const progress = h('p', { class: 'progress' });
  const finish = () => {
    localStorage.setItem(SEEN, '1');
    panel.remove();
    onDone();
  };
  const back = h('button', { id: 'onboarding-back', click: () => show(page - 1) }, t('ui.onboarding.back'));
  const next = h('button', { id: 'onboarding-next', click: () => (page < PAGES - 1 ? show(page + 1) : finish()) });
  const panel = h(
    'section',
    { class: 'panel onboarding', id: 'onboarding', role: 'dialog', 'aria-labelledby': 'onboarding-title' },
    title,
    body,
    progress,
    h(
      'div',
      { class: 'row' },
      h('button', { id: 'onboarding-skip', click: finish }, t('ui.onboarding.skip')),
      back,
      next,
    ),
  );
  function show(index: number): void {
    page = Math.min(Math.max(index, 0), PAGES - 1);
    title.textContent = t(`ui.onboarding.p${String(page + 1)}_title`);
    body.textContent = t(`ui.onboarding.p${String(page + 1)}_body`);
    progress.textContent = `${String(page + 1)} / ${String(PAGES)}`;
    back.disabled = page === 0;
    next.textContent = t(page === PAGES - 1 ? 'ui.onboarding.begin' : 'ui.onboarding.next');
    panel.dataset['page'] = String(page);
  }
  show(0);
  return panel;
}
